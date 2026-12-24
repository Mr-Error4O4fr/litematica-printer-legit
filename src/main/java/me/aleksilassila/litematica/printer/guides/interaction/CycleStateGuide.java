package me.aleksilassila.litematica.printer.guides.interaction;

import me.aleksilassila.litematica.printer.SchematicBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import javax.annotation.Nonnull;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class CycleStateGuide extends InteractionGuide {
    private static final Property<?>[] changedByClickOrWorld = new Property[]{
            BlockStateProperties.POWERED,
            BlockStateProperties.LIT,
            BlockStateProperties.OPEN,
            BlockStateProperties.DELAY,
            BlockStateProperties.MODE_COMPARATOR,
            BlockStateProperties.NOTE,
            BlockStateProperties.LOCKED,
            BlockStateProperties.IN_WALL,
            BlockStateProperties.INVERTED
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
        if (!statesEqualIgnoreProperties(currentState, targetState, changedByClickOrWorld) && !gateCanSwingAround())
            return false;

        return clickChangesSomething();
    }

    /** Locked, in_wall and power are up to the world, and iron doors don't open by hand. */
    private boolean clickChangesSomething() {
        if (differs(BlockStateProperties.DELAY) || differs(BlockStateProperties.MODE_COMPARATOR)
                || differs(BlockStateProperties.NOTE) || differs(BlockStateProperties.INVERTED))
            return true;

        Block block = currentState.getBlock();
        if (block instanceof LeverBlock)
            return differs(BlockStateProperties.POWERED);

        return differs(BlockStateProperties.OPEN) && block != Blocks.IRON_DOOR && block != Blocks.IRON_TRAPDOOR;
    }

    private boolean differs(Property<?> property) {
        return currentState.hasProperty(property)
                && !currentState.getValue(property).equals(targetState.getValue(property));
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

    /**
     * Without sneaking these blocks take the click themselves, whatever is in the hand (vanilla
     * performUseItemOn: useItemOn passes on to useWithoutItem, the item is never used, so startUseItem doesn't
     * go on to the offhand either). So nothing has to be selected, swapped or picked.
     */
    @Override
    protected @Nonnull List<ItemStack> getRequiredItems() {
        return Collections.singletonList(ItemStack.EMPTY);
    }

    @Override
    protected Optional<ItemStack> getRequiredItem(LocalPlayer player) {
        return Optional.of(player.getMainHandItem().copy());
    }

    @Override
    protected int getRequiredItemStackSlot(LocalPlayer player) {
        return player.getInventory().getSelectedSlot();
    }

    /** The one exception: a head held against the top of a note block is placed on it instead. */
    @Override
    protected boolean faceAllowed(Direction face) {
        LocalPlayer player = Minecraft.getInstance().player;
        return face != Direction.UP || !(currentState.getBlock() instanceof NoteBlock) || player == null
                || !player.getMainHandItem().is(ItemTags.NOTE_BLOCK_TOP_INSTRUMENTS);
    }

    @Override
    protected boolean statesEqual(BlockState state1, BlockState state2) {
        if (state2.getBlock() instanceof LeverBlock) {
            return super.statesEqual(state1, state2);
        }

        return statesEqualIgnoreProperties(state1, state2, propertiesToIgnore);
    }
}
