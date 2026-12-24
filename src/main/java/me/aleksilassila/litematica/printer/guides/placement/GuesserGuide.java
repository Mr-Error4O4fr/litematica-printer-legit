package me.aleksilassila.litematica.printer.guides.placement;

import me.aleksilassila.litematica.printer.SchematicBlockState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * This is the placement guide that most blocks will use.
 * It tries every neighbour that can be clicked and every visible point on it, with the rotation a player
 * would need for that point, until the game's own placement logic yields the right block state.
 */
public class GuesserGuide extends GeneralPlacementGuide {
    public GuesserGuide(SchematicBlockState state) {
        super(state);
    }

    @Override
    public boolean canExecute(LocalPlayer player) {
        if (targetState.getBlock() instanceof SlabBlock)
            return false; // Slabs are a special case

        return super.canExecute(player);
    }

    /**
     * Properties a placed block never has right away: the world sets them (powered), or CycleStateGuide
     * clicks them into place afterwards (repeater delay, comparator mode, note, open).
     */
    private static final Property<?>[] SET_AFTER_PLACING = {
            BlockStateProperties.POWERED, BlockStateProperties.DELAY, BlockStateProperties.MODE_COMPARATOR,
            BlockStateProperties.NOTE, BlockStateProperties.OPEN
    };

    @Override
    protected boolean isAcceptable(BlockState result) {
        return statesEqual(result, targetState) || correctChestPlacement(targetState, result)
                || statesEqual(stripped(result), stripped(targetState));
    }

    /** The state with all SET_AFTER_PLACING properties at their defaults; the guide's own statesEqual still applies. */
    private static BlockState stripped(BlockState state) {
        BlockState defaults = state.getBlock().defaultBlockState();
        for (Property<?> property : SET_AFTER_PLACING) {
            if (state.hasProperty(property)) {
                state = copy(state, defaults, property);
            }
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState state, BlockState from, Property<T> property) {
        return state.setValue(property, from.getValue(property));
    }

    /** A half of a double chest may be placed single; the second half connects to it later. */
    static boolean correctChestPlacement(BlockState targetState, BlockState result) {
        if (targetState.hasProperty(ChestBlock.TYPE) && result.hasProperty(ChestBlock.TYPE)
                && result.getValue(ChestBlock.FACING) == targetState.getValue(ChestBlock.FACING)) {
            ChestType targetChestType = targetState.getValue(ChestBlock.TYPE);
            ChestType resultChestType = result.getValue(ChestBlock.TYPE);

            return targetChestType != ChestType.SINGLE && resultChestType == ChestType.SINGLE;
        }

        return false;
    }
}
