package me.aleksilassila.litematica.printer.guides.interaction;

import me.aleksilassila.litematica.printer.SchematicBlockState;
import me.aleksilassila.litematica.printer.guides.Guide;
import me.aleksilassila.litematica.printer.legit.AimSearch;
import me.aleksilassila.litematica.printer.legit.PlanRequest;
import me.aleksilassila.litematica.printer.legit.PrinterPlan;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A guide that clicks the current block to change its state. It clicks a face of the block that the player
 * can see, at a point the crosshair really reaches, instead of the block centre.
 */
public abstract class InteractionGuide extends Guide {
    public InteractionGuide(SchematicBlockState state) {
        super(state);
    }

    /**
     * Sneaking with an item in hand skips the block's own interaction (cycling a repeater, filling a pot).
     * Guides whose effect comes from the item (axe, hoe, shovel, flint and steel, ender eye) don't care.
     */
    protected boolean mustNotSneak() {
        return true;
    }

    protected boolean faceAllowed(Direction face) {
        return true;
    }

    @Nullable
    @Override
    public PrinterPlan plan(LocalPlayer player, PlanRequest request) {
        ItemStack requiredItem = getRequiredItem(player).orElse(ItemStack.EMPTY);
        int requiredSlot = getRequiredItemStackSlot(player);
        if (requiredSlot == -1) {
            request.note(PlanRequest.SkipReason.NO_ITEM);
            return null;
        }
        if (mustNotSneak() && Minecraft.getInstance().options.keyShift.isDown()) {
            request.note(PlanRequest.SkipReason.MUST_NOT_SNEAK);
            return null;
        }

        List<AimSearch.Candidate> candidates = new ArrayList<>();
        for (Direction face : Direction.values()) {
            if (faceAllowed(face)) {
                AimSearch.addFace(candidates, player, state.blockPos, currentState, face, false, request);
            }
        }
        candidates.sort(Comparator.comparingDouble(AimSearch.Candidate::cost));

        for (AimSearch.Candidate candidate : candidates) {
            AimSearch.Resolved resolved = AimSearch.resolve(player, candidate, request);
            if (resolved != null) {
                return new PrinterPlan(this, state.blockPos, resolved.hit(), candidate.point(), false,
                        mustNotSneak(), requiredSlot, requiredItem);
            }
        }
        return null;
    }

    @Override
    public boolean confirm(LocalPlayer player, BlockHitResult hit, PrinterPlan plan) {
        return hit.getBlockPos().equals(state.blockPos) && faceAllowed(hit.getDirection())
                && ItemStack.isSameItem(player.getMainHandItem(), plan.item());
    }

    /**
     * A dirt path and farmland are 1/16 lower than dirt. Made under the player's feet (or just before stepping
     * on it) Grim flags the drop (Simulation, offset 0.0625), so that block waits until the player is elsewhere.
     */
    protected boolean standsOn(LocalPlayer player) {
        Vec3 motion = player.getDeltaMovement();
        return player.getBoundingBox().inflate(0.05, 0, 0.05).expandTowards(motion.x * 3, -0.5, motion.z * 3)
                .intersects(new AABB(state.blockPos));
    }

    @Override
    abstract protected @Nonnull List<ItemStack> getRequiredItems();
}
