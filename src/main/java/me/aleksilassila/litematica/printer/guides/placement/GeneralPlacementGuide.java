package me.aleksilassila.litematica.printer.guides.placement;

import me.aleksilassila.litematica.printer.SchematicBlockState;
import me.aleksilassila.litematica.printer.legit.Aim;
import me.aleksilassila.litematica.printer.legit.AimSearch;
import me.aleksilassila.litematica.printer.legit.PlanRequest;
import me.aleksilassila.litematica.printer.legit.PrintSettings;
import me.aleksilassila.litematica.printer.legit.PrinterPlan;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Places a block by clicking one of its neighbours. Subclasses restrict which neighbours may be clicked
 * ({@link #getPossibleSides}) and what result is acceptable; the orientation itself is not faked anymore.
 * For every visible point on every allowed neighbour face the guide computes the rotation a player would
 * need, casts the vanilla crosshair ray and simulates the placement with exactly that rotation. The first
 * candidate (least turning, most central) that yields the wanted state becomes the plan. If none does, the
 * block is skipped and tried again later, maybe from another position.
 */
public class GeneralPlacementGuide extends PlacementGuide {
    private static final double ROBUST_OFFSET = 0.07;
    private static final float[][] ROTATION_OFFSETS = {{1.5F, 0}, {-1.5F, 0}, {0, 1.5F}, {0, -1.5F}};

    public GeneralPlacementGuide(SchematicBlockState state) {
        super(state);
    }

    protected List<Direction> getPossibleSides() {
        return Arrays.asList(Direction.values());
    }

    protected boolean getRequiresSupport() {
        return false;
    }

    protected boolean getRequiresExplicitShift() {
        return false;
    }

    /** Clicking only works without sneaking (e.g. adding a candle: sneaking disables the replacement). */
    protected boolean mustNotSneak() {
        return false;
    }

    /** Extra aim points for a clicked face, for blocks that need a specific yaw. */
    protected void addExtraPoints(List<AimSearch.Candidate> out, LocalPlayer player, BlockPos clicked, BlockState clickedState,
                                  Direction face, boolean sneak, PlanRequest request) {
    }

    protected List<AimSearch.Candidate> getCandidates(LocalPlayer player, PlanRequest request) {
        List<AimSearch.Candidate> candidates = new ArrayList<>();
        boolean anySupport = false;
        for (Direction side : getPossibleSides()) {
            BlockPos clicked = state.blockPos.relative(side);
            BlockState clickedState = state.world.getBlockState(clicked);
            if (!canBeClicked(state.world, clicked) || clickedState.canBeReplaced()) {
                continue; // e.g. grass, which would be replaced instead of clicked
            }
            anySupport = true;
            Direction face = side.getOpposite();
            boolean sneak = getRequiresExplicitShift() || isInteractive(clickedState.getBlock());
            AimSearch.addFace(candidates, player, clicked, clickedState, face, sneak, request);
            addExtraPoints(candidates, player, clicked, clickedState, face, sneak, request);
        }

        if (PrintSettings.airPlace() && !getRequiresSupport()) {
            addAirCandidate(candidates);
        } else if (!anySupport) {
            request.note(PlanRequest.SkipReason.NO_SUPPORT);
        }
        candidates.sort(Comparator.comparingDouble(AimSearch.Candidate::cost));
        return candidates;
    }

    @Nullable
    @Override
    public PrinterPlan plan(LocalPlayer player, PlanRequest request) {
        Optional<ItemStack> requiredItem = getRequiredItem(player);
        int slot = getRequiredItemStackSlot(player);
        if (requiredItem.isEmpty() || slot == -1) {
            request.note(PlanRequest.SkipReason.NO_ITEM);
            return null;
        }
        if (mustNotSneak() && isUserSneaking()) {
            request.note(PlanRequest.SkipReason.MUST_NOT_SNEAK);
            return null;
        }

        for (AimSearch.Candidate candidate : getCandidates(player, request)) {
            AimSearch.Resolved resolved = AimSearch.resolve(player, candidate, request);
            if (resolved == null) {
                continue;
            }
            float[] rotation = new float[]{resolved.yaw(), resolved.pitch()};
            BlockState result = simulate(player, requiredItem.get(), resolved.hit(), rotation, resolved.sneakState());
            if (result == null) {
                request.note(PlanRequest.SkipReason.CANNOT_PLACE);
                continue;
            }
            if (!isAcceptable(result)) {
                request.note(PlanRequest.SkipReason.WRONG_RESULT);
                continue;
            }
            if (request.fixedHit == null && !isRobust(player, requiredItem.get(), resolved)) {
                request.note(PlanRequest.SkipReason.WRONG_RESULT);
                continue; // too close to a boundary (half of a slab, facing sector), the real click could land on the other side
            }
            return new PrinterPlan(this, state.blockPos, resolved.hit(), candidate.point(), candidate.sneak(),
                    mustNotSneak(), slot, requiredItem.get());
        }
        return null;
    }

    /**
     * The real crosshair lands within a few hundredths of a block of the aim point (mouse grid, settle
     * tolerance, movement). The result must not change there, neither for a slightly moved hit point nor
     * for a slightly different rotation.
     */
    private boolean isRobust(LocalPlayer player, ItemStack item, AimSearch.Resolved resolved) {
        BlockHitResult hit = resolved.hit();
        float[] rotation = {resolved.yaw(), resolved.pitch()};
        for (Vec3 point : Aim.nearbyOnFace(hit.getLocation(), hit.getDirection(), ROBUST_OFFSET)) {
            BlockHitResult moved = new BlockHitResult(point, hit.getDirection(), hit.getBlockPos(), false);
            BlockState result = simulate(player, item, moved, rotation, resolved.sneakState());
            if (result == null || !isAcceptable(result)) {
                return false;
            }
        }
        for (float[] offset : ROTATION_OFFSETS) {
            float[] turned = {resolved.yaw() + offset[0], Math.max(-90.0F, Math.min(90.0F, resolved.pitch() + offset[1]))};
            BlockState result = simulate(player, item, hit, turned, resolved.sneakState());
            if (result == null || !isAcceptable(result)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isUserSneaking() {
        return Minecraft.getInstance().options.keyShift.isDown();
    }

    /** Fast mode only: clicking the target position itself, which a real crosshair can't do. */
    private void addAirCandidate(List<AimSearch.Candidate> candidates) {
        List<Direction> sides = getPossibleSides();
        if (sides.isEmpty()) {
            return;
        }
        Direction hitSide;
        if (targetState.hasProperty(RotatedPillarBlock.AXIS)) {
            Direction.Axis axis = targetState.getValue(RotatedPillarBlock.AXIS);
            hitSide = axis == Direction.Axis.Y ? Direction.DOWN : axis == Direction.Axis.X ? Direction.WEST : Direction.NORTH;
        } else {
            hitSide = Direction.DOWN;
        }
        candidates.add(new AimSearch.Candidate(state.blockPos, hitSide, Vec3.atCenterOf(state.blockPos), false, 1000));
    }
}
