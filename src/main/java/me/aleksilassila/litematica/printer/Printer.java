package me.aleksilassila.litematica.printer;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import me.aleksilassila.litematica.printer.config.Configs;
import me.aleksilassila.litematica.printer.config.Hotkeys;
import me.aleksilassila.litematica.printer.guides.Guide;
import me.aleksilassila.litematica.printer.guides.Guides;
import me.aleksilassila.litematica.printer.guides.interaction.InteractionGuide;
import me.aleksilassila.litematica.printer.guides.placement.PlacementGuide;
import me.aleksilassila.litematica.printer.legit.Aim;
import me.aleksilassila.litematica.printer.legit.Backoff;
import me.aleksilassila.litematica.printer.legit.ExcludeList;
import me.aleksilassila.litematica.printer.legit.PlanRequest;
import me.aleksilassila.litematica.printer.legit.PrintSettings;
import me.aleksilassila.litematica.printer.legit.PrinterController;
import me.aleksilassila.litematica.printer.legit.PrinterPlan;
import me.aleksilassila.litematica.printer.legit.SkipStatus;
import me.aleksilassila.litematica.printer.legit.ServerSwitch;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Printer {
    public static final Logger LOGGER = LogManager.getLogger(PrinterReference.MOD_ID);
    /** Limits for one tick of searching, keeps the frame time low with large schematics. */
    private static final int POSITIONS_PER_TICK = 48;
    private static final long SEARCH_NANOS_PER_TICK = 4_000_000L;
    private static final int RETRY_TICKS = 10;
    private static final int RETRY_TICKS_MOVING = 2;

    @Nonnull
    public final LocalPlayer player;
    public final PrinterController controller;
    private final Guides interactionGuides = new Guides();
    private final ServerSwitch serverSwitch = new ServerSwitch();

    private int tick = 0;
    private final Map<BlockPos, Integer> retryAt = new HashMap<>();
    private Vec3 retryOrigin = null;
    private final Map<BlockPos, PlanRequest.SkipReason> lastReason = new HashMap<>();
    /** Clicks the client could not predict (note block, lever): state before the click and until when to wait. */
    private final Map<BlockPos, Await> awaiting = new HashMap<>();
    private record Await(BlockState before, int until) {
    }
    /** How many blocks in reach still need each item, from the last search. */
    private final Map<Item, Integer> demand = new HashMap<>();
    private final Backoff backoff = new Backoff();
    private final SkipStatus status = new SkipStatus();
    private List<BlockPos> lastPositions = List.of();

    public Printer(@Nonnull Minecraft client, @Nonnull LocalPlayer player) {
        this.player = player;
        this.controller = new PrinterController(this, client, player);
    }

    public boolean isPrintingEnabled() {
        if (SchematicWorldHandler.getSchematicWorld() == null) {
            return false;
        }
        return serverSwitch.allows(player,
                Configs.PRINT_MODE.getBooleanValue() || Hotkeys.PRINT.getKeybind().isPressed());
    }

    /** Next click to do, or null. Without auto-rotation only the block under the crosshair is considered. */
    public @Nullable PrinterPlan findPlan() {
        tick++;
        WorldSchematic worldSchematic = SchematicWorldHandler.getSchematicWorld();
        if (worldSchematic == null) {
            return null;
        }
        if (retryAt.size() > 4096) {
            retryAt.values().removeIf(t -> t < tick);
        }
        // Moved since the last skips: what was out of reach or hidden may work now, try it right away
        if (retryOrigin == null || player.getEyePosition().distanceTo(retryOrigin) > 0.75) {
            retryAt.clear();
            retryOrigin = player.getEyePosition();
        }

        BlockHitResult fixedHit = PrintSettings.autoRotate() ? null : controller.crosshairBlock();
        if (!PrintSettings.autoRotate() && fixedHit == null) {
            return null;
        }
        PlanRequest request = new PlanRequest(fixedHit);
        List<BlockPos> positions = fixedHit != null
                ? List.of(fixedHit.getBlockPos().relative(fixedHit.getDirection()), fixedHit.getBlockPos())
                : getReachablePositions(worldSchematic);
        lastPositions = positions;
        backoff.purge(player.level(), controller.tick());

        int budget = POSITIONS_PER_TICK;
        long deadline = System.nanoTime() + SEARCH_NANOS_PER_TICK;
        Vec3 eye = player.getEyePosition();
        double reach = PrintSettings.reach(player);
        List<BlockPos> pending = fixedHit == null ? pendingInReach(worldSchematic, positions, eye, reach) : List.of();
        for (BlockPos position : positions) {
            if (retryAt.getOrDefault(position, Integer.MIN_VALUE) > tick || isAwaiting(position)) {
                continue;
            }
            SchematicBlockState state = new SchematicBlockState(player.level(), worldSchematic, position);
            if (state.targetState.equals(state.currentState) || state.targetState.isAir()
                    || ExcludeList.excludes(state.targetState, state.currentState)) {
                continue;
            }
            if (budget <= 0 || System.nanoTime() > deadline) {
                break;
            }
            // Standing only: walking changes the view anyway, and along a wall there is always a block
            // "behind" the next one, which would make the printer wait until both are out of reach
            if (fixedHit == null && !Aim.isMoving(player) && hasPendingBehind(pending, position, eye)) {
                continue; // build the one behind first, this one would hide its support
            }
            if (backoff.blocks(position, state.currentState, controller.tick())) {
                skip(position, RETRY_TICKS, PlanRequest.SkipReason.REJECTED);
                continue;
            }
            request.reset();
            boolean tried = false;
            for (Guide guide : interactionGuides.getInteractionGuides(state)) {
                boolean allowed = Configs.INTERACT_BLOCKS.getBooleanValue() || !(guide instanceof InteractionGuide);
                if (allowed && guide.canExecute(player)) {
                    tried = true;
                    // Where a block already stands, "cannot be placed" says nothing (it may only be powered)
                    PlanRequest notes = guide instanceof PlacementGuide placement && !placement.canAddHere()
                            ? new PlanRequest(fixedHit) : request;
                    PrinterPlan plan = guide.plan(player, notes);
                    // Interaction guides only hold the item, it is not placed
                    if (plan != null && !(guide instanceof PlacementGuide && ExcludeList.places(plan.item()))) {
                        lastReason.remove(position);
                        status.forget(position);
                        return plan;
                    }
                } else if (allowed) {
                    Item missing = guide.missingItem(player);
                    if (missing != null) {
                        request.noteMissing(missing);
                    }
                }
                if (guide.skipOtherGuides()) {
                    break;
                }
            }
            // Only positions with something to try count: waiting ones and blocks that are placed as far as
            // possible must not use up the tick
            if (tried) {
                budget--;
            }
            if (request.reason() == PlanRequest.SkipReason.NONE && !state.currentState.canBeReplaced()
                    && state.currentState.getBlock() != state.targetState.getBlock()) {
                request.note(PlanRequest.SkipReason.WRONG_BLOCK);
            }
            // Walking, a block out of reach now is in reach a few ticks later
            skip(position, Aim.isMoving(player) ? RETRY_TICKS_MOVING : RETRY_TICKS, request.reason(), request.missing());
        }
        return null;
    }

    /**
     * Whether a block that still has to be placed lies behind this one, seen from the eye: further away and
     * within the angle this block covers. Placing this one first would often hide the support of the one
     * behind (a stone on grass behind a stone, also diagonally). Blocks behind that are out of reach or
     * currently skipped don't count, so nothing waits forever, and only further blocks count, so there is
     * no cycle.
     */
    private boolean hasPendingBehind(List<BlockPos> pending, BlockPos position, Vec3 eye) {
        Vec3 toThis = Vec3.atCenterOf(position).subtract(eye);
        double distance = toThis.length();
        double covered = Math.atan(1.0 / Math.max(distance, 0.5));
        Vec3 direction = toThis.normalize();
        for (BlockPos other : pending) {
            if (other.equals(position) || retryAt.getOrDefault(other, Integer.MIN_VALUE) > tick || isAwaiting(other)) {
                continue;
            }
            // The block behind is usually placed by clicking one of its sides (the top of what it stands on,
            // a wall next to it), so its face centres count as well as its middle
            Vec3 middle = Vec3.atCenterOf(other);
            for (int i = 0; i <= 6; i++) {
                Vec3 point = i == 0 ? middle : middle.add(Vec3.atLowerCornerOf(net.minecraft.core.Direction.from3DDataValue(i - 1).getUnitVec3i()).scale(0.5));
                Vec3 toOther = point.subtract(eye);
                if (toOther.length() < distance + 0.3) {
                    continue;
                }
                double angle = Math.acos(Math.max(-1.0, Math.min(1.0, direction.dot(toOther.normalize()))));
                if (angle < covered) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Positions in reach whose block still differs from the schematic. */
    private List<BlockPos> pendingInReach(WorldSchematic schematic, List<BlockPos> positions, Vec3 eye, double reach) {
        List<BlockPos> pending = new ArrayList<>();
        demand.clear();
        for (BlockPos pos : positions) {
            if (Math.sqrt(new AABB(pos).distanceToSqr(eye)) > reach + 0.5) {
                continue;
            }
            var target = schematic.getBlockState(pos);
            if (!target.isAir() && !target.equals(player.level().getBlockState(pos))) {
                pending.add(pos);
                demand.merge(target.getBlock().asItem(), 1, Integer::sum);
            }
        }
        return pending;
    }

    public int demand(Item item) {
        return demand.getOrDefault(item, 0) + demand.getOrDefault(BlockHelper.concreteFor(item), 0);
    }

    /** The block is missing and its item sits in the main inventory only: placing it means a swap first. */
    private boolean needsSwap(WorldSchematic schematic, BlockPos pos, Set<Item> hotbar) {
        if (!player.level().getBlockState(pos).canBeReplaced()) {
            return false;
        }
        var target = schematic.getBlockState(pos);
        var powder = BlockHelper.concretePowder(target.getBlock());
        return !target.isAir() && !hotbar.contains(target.getBlock().asItem())
                && (powder == null || !hotbar.contains(powder.asItem()));
    }

    /** Leaves a position alone for a while. Logs why when debugging (only when the reason changes). */
    public void skip(BlockPos position, int ticks, @Nullable PlanRequest.SkipReason reason) {
        skip(position, ticks, reason, null);
    }

    private void skip(BlockPos position, int ticks, @Nullable PlanRequest.SkipReason reason, @Nullable Item missing) {
        retryAt.put(position, tick + ticks);
        if (reason != null) {
            status.note(position, reason, missing);
        }
        if (reason != null && Configs.PRINT_DEBUG.getBooleanValue() && lastReason.put(position, reason) != reason) {
            printDebug("Ueberspringe {} ({}): {}", position.toShortString(),
                    SchematicWorldHandler.getSchematicWorld() != null
                            ? SchematicWorldHandler.getSchematicWorld().getBlockState(position).getBlock().getName().getString()
                            : "?", reason.text);
        }
    }

    /** The click changed nothing on the client: leave the block alone until the server answered. */
    public void awaitAnswer(BlockPos position, BlockState before, int untilTick) {
        awaiting.put(position.immutable(), new Await(before, untilTick));
    }

    private boolean isAwaiting(BlockPos position) {
        Await await = awaiting.get(position);
        if (await == null) {
            return false;
        }
        if (controller.tick() < await.until() && player.level().getBlockState(position).equals(await.before())) {
            return true;
        }
        awaiting.remove(position);
        return false;
    }

    /** Why the blocks in reach of the last search still wait (most frequent reason), or null. */
    public @Nullable Component statusMessage() {
        WorldSchematic schematic = SchematicWorldHandler.getSchematicWorld();
        if (schematic == null) {
            return null;
        }
        Vec3 eye = player.getEyePosition();
        double reach = PrintSettings.reach(player);
        return status.message(lastPositions, pos -> {
            BlockState target = schematic.getBlockState(pos);
            BlockState current = player.level().getBlockState(pos);
            return !target.isAir() && !target.equals(current) && !ExcludeList.excludes(target, current)
                    && Math.sqrt(new AABB(pos).distanceToSqr(eye)) <= reach + 0.5;
        });
    }

    /** Remembers the click, so that a block the server keeps refusing is retried less and less often. */
    public void clicked(BlockPos position, BlockState before) {
        backoff.clicked(position, before, controller.tick());
    }

    /** The neighbours may just have got their support, so they are tried again right away. */
    public void onClicked(BlockPos position) {
        retryAt.remove(position);
        for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.values()) {
            retryAt.remove(position.relative(direction));
        }
    }

    /**
     * Positions in reach (measured from the eye, like the server does), sorted so that the printer works
     * where the player looks (small turning angle first) and builds like a player: lower layers before
     * higher ones, and of two blocks in the same direction the one further back first, so that the front
     * block doesn't hide the support of the one behind it. Only positions that still differ from the
     * schematic, so that a finished build costs almost nothing.
     */
    private List<BlockPos> getReachablePositions(WorldSchematic schematic) {
        double reach = PrintSettings.reach(player);
        Vec3 eye = player.getEyePosition();
        int r = (int) Math.ceil(reach) + 1;
        BlockPos center = BlockPos.containing(eye);
        int feetY = player.blockPosition().getY();

        List<BlockPos> positions = new ArrayList<>();
        Map<BlockPos, Double> cost = new HashMap<>();
        // Creative takes any item without a swap; otherwise everything the hotbar has comes first
        Set<Item> hotbar = new HashSet<>();
        for (int i = 0; i < 9; i++) {
            hotbar.add(player.getInventory().getItem(i).getItem());
        }
        boolean preferHotbar = !player.getAbilities().instabuild;
        // Walking: what is falling behind comes first, what lies ahead can still be done in a moment.
        // With turbo turning costs nothing, so the angle hardly matters.
        Vec3 motion = player.getDeltaMovement().multiply(1, 0, 1);
        Vec3 heading = motion.lengthSqr() > 2.5E-3 ? motion.normalize() : Vec3.ZERO;
        double turning = PrintSettings.turbo() ? 0.2 : 1.0;
        for (int y = -r; y <= r; y++) {
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    BlockPos pos = center.offset(x, y, z);
                    // Clicked points lie on the target's own box or at most one block beside it. Without
                    // allocating: with a large range this runs for thousands of positions
                    double dx = Math.max(0, Math.max(pos.getX() - eye.x, eye.x - pos.getX() - 1));
                    double dy = Math.max(0, Math.max(pos.getY() - eye.y, eye.y - pos.getY() - 1));
                    double dz = Math.max(0, Math.max(pos.getZ() - eye.z, eye.z - pos.getZ() - 1));
                    double distanceSqr = dx * dx + dy * dy + dz * dz;
                    if (distanceSqr > (reach + 1) * (reach + 1)
                            || !DataManager.getRenderLayerRange().isPositionWithinRange(pos)) {
                        continue;
                    }
                    double distance = Math.sqrt(distanceSqr);
                    var target = schematic.getBlockState(pos);
                    if (target.isAir() || target.equals(player.level().getBlockState(pos))
                            || ExcludeList.contains(target.getBlock())) {
                        continue;
                    }
                    positions.add(pos);
                    double swap = preferHotbar && needsSwap(schematic, pos, hotbar) ? 1000 : 0;
                    double ahead = heading.dot(Vec3.atCenterOf(pos).subtract(eye)) * 12;
                    cost.put(pos, Aim.angleTo(player, eye, Vec3.atCenterOf(pos)) * turning + ahead
                            + (pos.getY() - feetY) * 8 - distance * 3 + swap);
                }
            }
        }
        positions.sort(Comparator.comparingDouble(cost::get));
        return positions;
    }

    public static void printDebug(String key, Object... args) {
        if (Configs.PRINT_DEBUG.getBooleanValue()) {
            LOGGER.info(key, args);
        }
    }
}
