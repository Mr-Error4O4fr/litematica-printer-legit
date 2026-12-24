package me.aleksilassila.litematica.printer.guides.placement;

import me.aleksilassila.litematica.printer.BlockHelper;
import me.aleksilassila.litematica.printer.SchematicBlockState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * Concrete from concrete powder where water turns the powder into concrete at once. The simulation in
 * GeneralPlacementGuide only accepts a click whose result is the concrete itself, so no powder stays behind.
 */
public class ConcretePowderGuide extends GeneralPlacementGuide {
    public ConcretePowderGuide(SchematicBlockState state) {
        super(state);
    }

    @Override
    public boolean canExecute(LocalPlayer player) {
        return BlockHelper.concretePowder(targetState.getBlock()) != null && nextToWater()
                && super.canExecute(player);
    }

    /** Cheap pre-check; the exact rule (ConcretePowderBlock.getStateForPlacement) is applied by the simulation. */
    private boolean nextToWater() {
        if (currentState.getFluidState().is(FluidTags.WATER)) {
            return true;
        }
        for (Direction d : Direction.values()) {
            if (d != Direction.DOWN && state.world.getFluidState(state.blockPos.relative(d)).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected @Nonnull List<ItemStack> getRequiredItems() {
        Block powder = BlockHelper.concretePowder(targetState.getBlock());
        return powder == null ? List.of() : List.of(new ItemStack(powder));
    }
}
