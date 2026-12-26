package me.aleksilassila.litematica.printer.legit;

import me.aleksilassila.litematica.printer.Printer;
import me.aleksilassila.litematica.printer.config.Settings;
import me.aleksilassila.litematica.printer.mixin.LocalPlayerAccessor;
import me.aleksilassila.litematica.printer.mixin.MinecraftInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * Runs once per client tick in the keybind phase (see MinecraftMixin) and does at most one step:
 * <ul>
 *   <li>IDLE: find the next plan</li>
 *   <li>AIM: select the slot and sneak state, turn the camera onto the aim point, and once the vanilla
 *       crosshair ({@code Minecraft.hitResult}, computed this tick from last tick's rotation) shows the planned
 *       block face, click with vanilla's own {@code startUseItem}</li>
 *   <li>SWAP_*: bring an item from the main inventory into the hotbar, standing still, one packet per tick</li>
 * </ul>
 * Nothing here sends a packet of its own except the inventory swap; rotation, sneaking and the slot travel
 * in vanilla's normal packets.
 * <p>
 * With silentRotation only the head turns (what the server and others see) and the camera on screen stays
 * with the mouse (SilentCamera). When there is nothing to do for a moment, the head turns back to the camera
 * the same smooth way, then both are coupled again.
 */
public class PrinterController {
    private enum State {IDLE, AIM, SWAP_STOP, SWAP_CLICK, SWAP_CLOSE}

    private static final int MAX_AIM_TICKS = 40;
    private static final int MAX_REPLANS = 3;
    private static final int TELEPORT_PAUSE_TICKS = 3;
    private static final int SNEAK_RELEASE_TICKS = 4;
    /** Ticks without work before the head turns back to the camera (silentRotation). */
    private static final int RETURN_AFTER_IDLE_TICKS = 15;
    /** How long a click that was not predicted waits for the server, on top of twice the ping. */
    private static final int ANSWER_TICKS = 20;
    /** Without a click for this long the action bar says why, then again after STATUS_EVERY_TICKS. */
    private static final int STATUS_AFTER_TICKS = 40;
    private static final int STATUS_EVERY_TICKS = 100;
    private static final int CAMERA_MESSAGE_EVERY_TICKS = 100;

    /** True only while the printer itself calls startUseItem, so MinecraftMixin lets that click through. */
    private static boolean printerClicking = false;

    private final Printer printer;
    private final Minecraft mc;
    private final LocalPlayer player;
    private final RotationManager rotation = new RotationManager();
    private final SilentCamera camera = new SilentCamera();
    private int idleTicks;

    // Grim's DuplicateRotPlace flags two placements whose last yaw change (> 2 degrees) is exactly equal.
    // On the mouse grid that happens by chance, so turns avoid the previous value and a click waits if it
    // would repeat it. Grim only compares when the player turned (yaw or pitch) since the last placement.
    private float yawAtLastHook = Float.NaN;
    private float pitchAtLastHook = Float.NaN;
    private float lastYawDelta = 0;
    private float yawDeltaAtLastClick = -1;
    private boolean turnedSinceClick = false;

    // The views of the last ticks. A click right after a turn would be wrong if the server still had an older
    // view (seen on a test server in the first ticks of a run), see staleViewWouldChange.
    private static final int VIEW_TICKS = 3;
    private final float[] recentYaw = new float[VIEW_TICKS + 1];
    private final float[] recentPitch = new float[VIEW_TICKS + 1];
    private final int[] recentTick = new int[VIEW_TICKS + 1];

    // While moving, a planned face can get out of sight or reach before the head is there
    private int droppedTick = -100;

    private State state = State.IDLE;
    private PrinterPlan plan;
    private BlockState stateBeforeClick;
    private int stateTicks;
    private int replans;
    /** Debug: what the ticks of the current plan were spent on (turning, delay, slot, sneak, crosshair). */
    private final int[] waited = new int[5];

    private int tick;
    private int lastHookTick = -100;
    private int lastClickTick = -100;
    private int inactiveTick = -100;
    private int statusTick = -1000;
    private int cameraToldTick = -1000;
    private int slotChangedTick = -100;
    private int pauseTicks;

    private boolean forceSneak;
    private int ticksSinceSneakNeeded;

    /** Blocks placed into air that Grim only enters into its world with the next movement packet. */
    private final Set<BlockPos> unreplayed = new HashSet<>();

    private int swapFrom = -1;
    private int swapTo = -1;
    /** Tick each hotbar slot was last used for a click, to replace the least recently used one. */
    private final int[] hotbarLastUsed = new int[9];

    public PrinterController(Printer printer, Minecraft mc, LocalPlayer player) {
        this.printer = printer;
        this.mc = mc;
        this.player = player;
    }

    // ---- queried by mixins ----

    public boolean forcesSneak() {
        return forceSneak && tick - lastHookTick <= 1;
    }

    public boolean suppressesMovement() {
        return (state == State.SWAP_STOP || state == State.SWAP_CLICK || state == State.SWAP_CLOSE) && tick - lastHookTick <= 1;
    }

    public boolean isAiming() {
        return state == State.AIM && PrintSettings.autoRotate() && tick - lastHookTick <= 1;
    }

    /** Without silentRotation the visible camera is turned by the printer, so the mouse must not fight it. */
    public boolean locksMouse() {
        return isAiming() && !camera.isDecoupled();
    }

    public SilentCamera camera() {
        return camera;
    }

    public static boolean isPrinterClicking() {
        return printerClicking;
    }

    public int tick() {
        return tick;
    }

    public void onMovePacketSent() {
        unreplayed.clear();
    }

    public void onUseItemSent() {
        rotation.hold();
    }

    public void onTickEndSent() {
        rotation.release();
    }

    public void onClientTickStart() {
        tick++;
        if (pauseTicks > 0) {
            pauseTicks--;
        }
    }

    /**
     * Teleport or setback from the server: position (and maybe rotation) changed, so the aim is void.
     * If the server turned the player, the camera takes that rotation, as in vanilla.
     */
    public void onServerTeleport(boolean rotationChanged) {
        pauseTicks = TELEPORT_PAUSE_TICKS;
        if (rotationChanged) {
            camera.couple();
        }
        if (state == State.AIM) {
            Printer.printDebug("Teleport, breche Zielen ab: {}", plan);
            toIdle();
        }
    }

    // ---- tick ----

    public void onKeybindPhase() {
        lastHookTick = tick;
        float yaw = player.getYRot();
        float pitch = player.getXRot();
        if (!Float.isNaN(yawAtLastHook) && (yaw != yawAtLastHook || pitch != pitchAtLastHook)) {
            lastYawDelta = Math.abs(yaw - yawAtLastHook);
            turnedSinceClick = true;
        }
        yawAtLastHook = yaw;
        pitchAtLastHook = pitch;
        recentYaw[tick % recentYaw.length] = yaw;
        recentPitch[tick % recentPitch.length] = pitch;
        recentTick[tick % recentTick.length] = tick;
        if (camera.isDecoupled() && !PrintSettings.silentRotation()) {
            camera.couple(); // option switched off while the head was turned away
        }
        printer.schematic.tick(player, tick); // also when off: the last clicks are answered later
        boolean enabled = printer.isPrintingEnabled();
        // A free camera (Tweakeroo and others): the crosshair is the camera's, not the player's, and turns of
        // the player may move that camera instead. So the head stays as it is, also no turning back.
        boolean cameraAway = mc.getCameraEntity() != player;
        if (cameraAway) {
            camera.couple();
            if (enabled) {
                tellCameraAway();
            }
        }
        if (!enabled || cameraAway || shouldPause()) {
            inactiveTick = tick;
            if (state == State.SWAP_CLOSE) {
                // The swap click is out: close as in the next tick, the player still stands this tick
                swapClose();
            }
            reset();
            returnHeadToCamera();
            return;
        }
        switch (state) {
            case IDLE -> idle();
            case AIM -> aim();
            case SWAP_STOP -> swapStop();
            case SWAP_CLICK -> swapClick();
            case SWAP_CLOSE -> swapClose();
        }
    }

    private boolean shouldPause() {
        if (pauseTicks > 0 || mc.gameMode == null) return true;
        if (player.isSpectator() || player.isPassenger() || player.isFallFlying() || !player.getAbilities().mayBuild) return true;
        if (player.isUsingItem() || player.isHandsBusy() || mc.gameMode.isDestroying()) return true;
        // The player is clicking himself
        return mc.options.keyUse.isDown() || mc.options.keyAttack.isDown();
    }

    private void tellCameraAway() {
        if (tick - cameraToldTick < CAMERA_MESSAGE_EVERY_TICKS) {
            return;
        }
        cameraToldTick = tick;
        Component message = Component.translatable("litematica-printer.message.camera_away");
        player.sendOverlayMessage(message);
        Printer.printDebug("Status: {}", message.getString());
    }

    private void idle() {
        releaseSneakIfUnused();
        // Also while plans keep coming that never get to a click (no slot to swap into, hotbarOnly)
        showStatus();
        PrinterPlan next = printer.findPlan();
        if (next != null) {
            idleTicks = 0;
            start(next);
        } else if (++idleTicks >= RETURN_AFTER_IDLE_TICKS) {
            returnHeadToCamera();
        }
    }

    /** Printing is on but nothing has been clicked for a while: say why, now and then. */
    private void showStatus() {
        if (!Settings.SHOW_SKIP_REASON.get() || tick - statusTick < STATUS_EVERY_TICKS
                || tick - Math.max(lastClickTick, inactiveTick) < STATUS_AFTER_TICKS) {
            return;
        }
        Component message = printer.statusMessage();
        if (message != null) {
            statusTick = tick;
            player.sendOverlayMessage(message);
            Printer.printDebug("Status: {}", message.getString());
        }
    }

    /** silentRotation: turns the head back to where the camera looks, then couples both again. */
    private void returnHeadToCamera() {
        if (!camera.isDecoupled()) {
            return;
        }
        double onePixel = RotationManager.turnPerPixel(mc) * 0.15;
        if (RotationManager.distance(player, camera.yaw(), camera.pitch()) <= onePixel) {
            camera.couple(); // the picture moves by less than one mouse step
            return;
        }
        rotation.step(mc, player, camera.yaw(), camera.pitch(), PrintSettings.smoothRotation(), yawDeltaAtLastClick);
    }

    private void start(PrinterPlan next) {
        plan = next;
        replans = 0;
        stateTicks = 0;
        java.util.Arrays.fill(waited, 0);
        stateBeforeClick = player.level().getBlockState(next.target());
        Printer.printDebug("Plan: {}", next);

        boolean creative = player.getAbilities().instabuild;
        if (!creative && !Inventory.isHotbarSlot(next.slot())) {
            if (PrintSettings.hotbarOnly()) {
                printer.skip(next.target(), 40, PlanRequest.SkipReason.NOT_IN_HOTBAR);
                plan = null;
                return;
            }
            if (!beginSwap(next.slot())) {
                printer.skip(next.target(), 40, PlanRequest.SkipReason.NO_SLOT);
                plan = null;
            }
            return;
        }

        prepare(next);
        state = State.AIM;
        aim();
    }

    /** Slot and sneak state for the click. Both reach the server in vanilla packets before the click. */
    private void prepare(PrinterPlan p) {
        Inventory inventory = player.getInventory();
        if (player.getAbilities().instabuild) {
            if (!p.item().isEmpty() && !ItemStack.isSameItem(player.getMainHandItem(), p.item())) {
                CreativePick.pick(mc, player, p.item());
                slotChangedTick = tick;
            }
        } else if (inventory.getSelectedSlot() != p.slot()) {
            inventory.setSelectedSlot(p.slot());
            slotChangedTick = tick;
        }

        if (p.sneak()) {
            ticksSinceSneakNeeded = 0;
            if (!mc.options.keyShift.isDown()) {
                forceSneak = true;
            }
        } else if (p.mustNotSneak()) {
            forceSneak = false;
        }
    }

    private void aim() {
        stateTicks++;
        if (stateTicks > MAX_AIM_TICKS) {
            printer.skip(plan.target(), 40, null);
            Printer.printDebug("Zielen dauert zu lange, ueberspringe {}", plan);
            toIdle();
            return;
        }
        if (!player.level().getBlockState(plan.target()).equals(stateBeforeClick)) {
            toIdle(); // changed in the meantime (server, another player), plan again
            return;
        }

        boolean settled = true;
        float[] want = null;
        if (PrintSettings.autoRotate()) {
            want = Aim.rotationTo(eyeAtClick(), plan.aimPoint(), player.getYRot());
            if (isLost(want)) {
                if (!replan()) {
                    drop();
                    return;
                }
                want = Aim.rotationTo(eyeAtClick(), plan.aimPoint(), player.getYRot());
            }
            settled = rotation.isSettled(mc, player, want[0], want[1]);
        }

        int wait = waitReason();
        boolean ready = wait < 0;
        if (!ready && (settled || crosshairOnPlannedFace())) {
            waited[wait]++;
        } else if (!settled) {
            waited[0]++;
        }
        boolean unknownSupport = unreplayed.contains(plan.hit().getBlockPos());
        // Like a player: click as soon as the crosshair is on the planned face, even while still turning or
        // walking (the result is checked with the real crosshair hit, so that is exact).
        if (ready && !unknownSupport && !settled && crosshairOnPlannedFace() && !repeatsLastYawDelta() && !staleViewWouldChange()
                && tryClick(false)) {
            return;
        }
        if (settled) {
            if (unknownSupport) {
                // Without a movement packet since that placement Grim sees air there (AirLiquidPlace). A still
                // head sends none, so move it one mouse step. Without rotation: wait, one comes every second.
                if (PrintSettings.autoRotate()) {
                    if (PrintSettings.silentRotation()) {
                        camera.decouple(player);
                    }
                    rotation.nudge(mc, player);
                }
                return;
            }
            if (!ready) {
                return; // slot or sneak state still on its way to the server
            }
            if (repeatsLastYawDelta()) {
                rotation.nudge(mc, player); // one mouse step, so the next click has a different last turn
                return;
            }
            if (staleViewWouldChange()) {
                // The server was seen without the new view. Vanilla only sends a rotation that changed, so move
                // one mouse step: it goes out again while we wait.
                if (PrintSettings.autoRotate()) {
                    rotation.nudge(mc, player);
                }
                waited[0]++;
                return;
            }
            if (tryClick(true)) {
                return;
            }
            waited[4]++;
            // Close but the crosshair is just beside the face: correct the last bit pixel by pixel first
            if (want != null && RotationManager.distance(player, want[0], want[1]) > RotationManager.turnPerPixel(mc) * 0.15) {
                if (PrintSettings.silentRotation()) {
                    camera.decouple(player);
                }
                rotation.step(mc, player, want[0], want[1], false, yawDeltaAtLastClick);
                return;
            }
            if (++replans > MAX_REPLANS || !replan()) {
                printer.skip(plan.target(), 20, PlanRequest.SkipReason.BLOCKED);
                Printer.printDebug("Fadenkreuz trifft nicht, ueberspringe {}", plan);
                toIdle();
            }
            return;
        }
        if (PrintSettings.silentRotation()) {
            camera.decouple(player);
        }
        rotation.step(mc, player, want[0], want[1], PrintSettings.smoothRotation(), yawDeltaAtLastClick);
    }

    /** The eye the next crosshair ray starts from, with the sneak state the click will have. */
    private Vec3 eyeAtClick() {
        return Aim.nextEye(player, plan.sneak() || (!plan.mustNotSneak() && player.isShiftKeyDown()));
    }

    /** Walked past: the planned point can't be hit from where the eye will be, not even looking right at it. */
    private boolean isLost(float[] want) {
        if (!PrintSettings.lineOfSight() || !Aim.isMoving(player)) {
            return false;
        }
        BlockHitResult would = Aim.trace(player, eyeAtClick(), want[0], want[1], PrintSettings.reach(player));
        return would.getType() != HitResult.Type.BLOCK || !would.getBlockPos().equals(plan.hit().getBlockPos())
                || would.getDirection() != plan.hit().getDirection();
    }

    /** No other point works either: leave the block for a moment and take the next one in the same tick. */
    private void drop() {
        Printer.printDebug("Vorbeigelaufen, lasse {}", plan);
        printer.skip(plan.target(), 3, null);
        toIdle();
        if (droppedTick != tick) { // once per tick, the next tick goes on anyway
            droppedTick = tick;
            PrinterPlan next = printer.findPlan();
            if (next != null) {
                start(next);
            }
        }
    }

    /** -1 when the click may happen, otherwise what it waits for: 1 delay, 2 slot/item, 3 sneak state. */
    private int waitReason() {
        if (tick - lastClickTick < PrintSettings.placeDelayTicks()) return 1;
        // A hotbar change and the click may share a tick: useItemOn sends the slot first, like a number key
        // and a click in vanilla. (Grim's PacketOrderE forbids the other order, a change after a click, which
        // the delay above rules out.) Creative picks send their own item packet and keep a tick in between.
        if (player.getAbilities().instabuild && tick <= slotChangedTick) return 2;
        if (!player.getAbilities().instabuild && player.getInventory().getSelectedSlot() != plan.slot()) return 2;
        if (!ItemStack.isSameItem(player.getMainHandItem(), plan.item())) return 2;

        Input sent = ((LocalPlayerAccessor) player).printer$getLastSentInput();
        boolean serverSneaks = sent != null && sent.shift();
        if (plan.sneak() && !(player.isShiftKeyDown() && serverSneaks)) return 3;
        if (plan.mustNotSneak() && (player.isShiftKeyDown() || serverSneaks)) return 3;
        return -1;
    }

    /**
     * True if the block would come out differently (facing) should the server still use the view of one of
     * the last ticks. Blocks that don't depend on the view are clicked without waiting.
     */
    private boolean staleViewWouldChange() {
        if (!crosshairOnPlannedFace()) {
            return false;
        }
        for (int age = 1; age <= VIEW_TICKS; age++) {
            int i = Math.floorMod(tick - age, recentYaw.length);
            if (recentTick[i] == tick - age && (recentYaw[i] != player.getYRot() || recentPitch[i] != player.getXRot())
                    && !plan.guide().sameWithView(player, (BlockHitResult) mc.hitResult, plan, recentYaw[i], recentPitch[i])) {
                return true;
            }
        }
        return false;
    }

    private boolean repeatsLastYawDelta() {
        return turnedSinceClick && lastYawDelta > 2.0F && Math.abs(lastYawDelta - yawDeltaAtLastClick) < 0.01F;
    }

    private boolean crosshairOnPlannedFace() {
        return mc.hitResult instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK
                && b.getBlockPos().equals(plan.hit().getBlockPos()) && b.getDirection() == plan.hit().getDirection();
    }

    /** Clicks if the vanilla crosshair shows the planned face and the result is still right from here. */
    private boolean tryClick(boolean logMisses) {
        BlockHitResult hit;
        if (PrintSettings.lineOfSight()) {
            if (!crosshairOnPlannedFace()) {
                if (logMisses) {
                    Printer.printDebug("Fadenkreuz zeigt auf {} statt {} {} (Rotation {}/{}, Ziel {})", describe(mc.hitResult),
                            plan.hit().getBlockPos().toShortString(), plan.hit().getDirection(), player.getYRot(), player.getXRot(), plan.aimPoint());
                }
                return false;
            }
            hit = (BlockHitResult) mc.hitResult;
            if (!stillHitsWhileMoving(hit)) {
                return false;
            }
        } else {
            hit = plan.hit(); // fast mode without line of sight: click the planned face directly
        }
        if (!plan.guide().confirm(player, hit, plan)) {
            if (logMisses) {
                Printer.printDebug("Ergebnis von hier stimmt nicht mehr: {} bei {}", plan, hit.getLocation());
            }
            return false;
        }

        mc.hitResult = hit;
        Printer.printDebug("Klick: {} bei {} nach {} Ticks (drehen {}, Pause {}, Slot {}, Schleichen {}, Fadenkreuz {})",
                plan, hit.getLocation(), stateTicks, waited[0], waited[1], waited[2], waited[3], waited[4]);
        printerClicking = true;
        try {
            ((MinecraftInvoker) mc).printer$startUseItem();
        } finally {
            printerClicking = false;
        }
        lastClickTick = tick;
        int selected = player.getInventory().getSelectedSlot();
        if (Inventory.isHotbarSlot(selected)) {
            hotbarLastUsed[selected] = tick;
        }
        printer.onClicked(plan.target());
        printer.clicked(plan.target(), stateBeforeClick);
        printer.schematic.onClicked(plan.target(), stateBeforeClick, tick);
        BlockState now = player.level().getBlockState(plan.target());
        if (now.equals(stateBeforeClick)) {
            // Not predicted (note block, lever, ender eye): a second click now would be one too many
            printer.awaitAnswer(plan.target(), stateBeforeClick, tick + answerTicks());
        } else if (stateBeforeClick.isAir() || stateBeforeClick.getBlock() instanceof LiquidBlock) {
            unreplayed.add(plan.target());
        }
        toIdle();
        continueAfterClick();
        return true;
    }

    private int answerTicks() {
        PlayerInfo info = player.connection.getPlayerInfo(player.getUUID());
        return ANSWER_TICKS + (info == null ? 0 : info.getLatency() / 25);
    }

    /**
     * Uses the click tick to start on the next block instead of wasting it. Grim checks the click with the
     * rotation before this tick (lastYaw/lastPitch), the turn in this tick doesn't change that. Grim also
     * handles the click before the rotation of the same movement packet, so DuplicateRotPlace pairs the
     * click with the turn of the ticks before (lastYawDelta); this tick's turn belongs to the next click
     * and is checked there.
     */
    private void continueAfterClick() {
        if (turnedSinceClick) {
            yawDeltaAtLastClick = lastYawDelta;
            turnedSinceClick = false;
        }
        PrinterPlan next = printer.findPlan();
        if (next != null) {
            idleTicks = 0;
            start(next); // aiming can't click again this tick: readyToClick waits for placeDelayTicks
        }
    }

    /**
     * Grim checks a placement with the rotation the click was made with, but from the position after this
     * tick's movement. While walking, the ray from there must still hit the clicked block (its full cube).
     */
    private boolean stillHitsWhileMoving(BlockHitResult hit) {
        Vec3 motion = player.getDeltaMovement();
        if (motion.horizontalDistanceSqr() < 1.0E-4 && Math.abs(motion.y) < 0.1) {
            return true;
        }
        AABB cube = new AABB(hit.getBlockPos());
        Vec3 view = player.getViewVector(1.0F);
        double reach = PrintSettings.reach(player);
        for (double k : new double[]{1.0, 1.2}) {
            Vec3 eye = player.getEyePosition().add(motion.scale(k));
            if (!cube.contains(eye) && cube.clip(eye, eye.add(view.scale(reach))).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private boolean replan() {
        PrinterPlan next = plan.guide().plan(player, new PlanRequest(PrintSettings.autoRotate() ? null : crosshairBlock()));
        if (next == null) {
            return false;
        }
        // The item may have left the hotbar meanwhile (another mod or the player moved it): prepare() can't select
        // an inventory slot, the next findPlan() swaps it in as usual
        if (!player.getAbilities().instabuild && !Inventory.isHotbarSlot(next.slot())) {
            Printer.printDebug("Item nicht mehr in der Hotbar: {}", next);
            return false;
        }
        Printer.printDebug("Neu geplant: {}", next);
        plan = next;
        prepare(next);
        return true;
    }

    private static String describe(HitResult hit) {
        if (hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK) {
            return b.getBlockPos().toShortString() + " " + b.getDirection() + " @" + b.getLocation();
        }
        return hit == null ? "nichts" : hit.getType().toString();
    }

    public BlockHitResult crosshairBlock() {
        return mc.hitResult instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK ? b : null;
    }

    private void releaseSneakIfUnused() {
        if (forceSneak && ++ticksSinceSneakNeeded >= SNEAK_RELEASE_TICKS) {
            forceSneak = false;
        }
    }

    // ---- inventory swap: like opening the inventory, swapping with a number key, closing it ----

    private boolean beginSwap(int from) {
        Inventory inventory = player.getInventory();
        swapFrom = from;
        swapTo = -1;
        // An empty hotbar slot, otherwise the item the blocks in reach need least, of those the one used
        // longest ago. Every swap stops the player for a few ticks, so swap back and forth as little as possible.
        // Only the slots SwapSlots allows: sword, tools and food stay.
        boolean[] usable = SwapSlots.usable(inventory);
        int fewest = 0;
        for (int i = 0; i < 9; i++) {
            if (!usable[i]) {
                continue;
            }
            if (inventory.getItem(i).isEmpty()) {
                swapTo = i;
                break;
            }
            int needed = printer.demand(inventory.getItem(i).getItem());
            if (swapTo == -1 || needed < fewest || needed == fewest && hotbarLastUsed[i] < hotbarLastUsed[swapTo]) {
                swapTo = i;
                fewest = needed;
            }
        }
        if (swapTo == -1) {
            return false;
        }
        hotbarLastUsed[swapTo] = tick;
        forceSneak = false;
        state = State.SWAP_STOP;
        stateTicks = 0;
        Printer.printDebug("Hole Item aus Slot {} in Hotbar-Slot {}", swapFrom, swapTo);
        return true;
    }

    private void swapStop() {
        stateTicks++;
        boolean still = player.getDeltaMovement().horizontalDistanceSqr() < 1.0E-3 && !player.isSprinting() && !player.isShiftKeyDown();
        if (still || stateTicks > 10) {
            state = State.SWAP_CLICK;
        }
    }

    private void swapClick() {
        mc.gameMode.handleContainerInput(player.inventoryMenu.containerId, swapFrom, swapTo, ContainerInput.SWAP, player);
        state = State.SWAP_CLOSE;
    }

    private void swapClose() {
        player.connection.send(new ServerboundContainerClosePacket(player.inventoryMenu.containerId));
        toIdle();
    }

    // ---- helpers ----

    private void toIdle() {
        state = State.IDLE;
        plan = null;
        stateTicks = 0;
    }

    private void reset() {
        toIdle();
        forceSneak = false;
    }
}
