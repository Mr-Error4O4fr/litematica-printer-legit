package me.aleksilassila.litematica.printer.guides.interaction;

import me.aleksilassila.litematica.printer.SchematicBlockState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import javax.annotation.Nonnull;
import java.util.Collections;
import java.util.List;

public class CycleStateGuide extends InteractionGuide {
    private static final Property<?>[] changedByClickOrWorld = new Property[]{
            BlockStateProperties.POWERED,
            BlockStateProperties.LIT,
            BlockStateProperties.OPEN,
            BlockStateProperties.DELAY,
            BlockStateProperties.MODE_COMPARATOR,
            BlockStateProperties.NOTE,
            BlockStateProperties.LOCKED,
            BlockStateProperties.IN_WALL
    };

    private static final Property<?>[] propertiesToIgnore = new Property[]{
            BlockStateProperties.POWERED,
            BlockStateProperties.LIT
    };

    public CycleStateGuide(SchematicBlockState state) {
        super(state);
    }

    @Override
    public boolean canExecute(LocalPlayer player) {
        if (!super.canExecute(player))
            return false;

        if (targetState.getBlock() != currentState.getBlock())
            return false;

        // A click never changes where a block faces or sits. One that is wrong there would be clicked forever.
        return statesEqualIgnoreProperties(currentState, targetState, changedByClickOrWorld)
                || gateCanSwingAround();
    }

    /** A closed fence gate takes the direction away from the player who opens it, so it can still turn by 180 degrees. */
    private boolean gateCanSwingAround() {
        if (!(currentState.getBlock() instanceof FenceGateBlock)
                || currentState.getValue(BlockStateProperties.OPEN)
                || !targetState.getValue(BlockStateProperties.OPEN))
            return false;

        return currentState.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite()
                == targetState.getValue(BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override
    protected @Nonnull List<ItemStack> getRequiredItems() {
        return Collections.singletonList(ItemStack.EMPTY);
    }

    @Override
    protected boolean statesEqual(BlockState state1, BlockState state2) {
        if (state2.getBlock() instanceof LeverBlock) {
            return super.statesEqual(state1, state2);
        }

        return statesEqualIgnoreProperties(state1, state2, propertiesToIgnore);
    }
}
