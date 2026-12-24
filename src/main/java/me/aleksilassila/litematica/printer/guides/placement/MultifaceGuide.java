package me.aleksilassila.litematica.printer.guides.placement;

import me.aleksilassila.litematica.printer.SchematicBlockState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Vines, glow lichen, sculk veins and resin clumps with several faces: every click adds one face, so a
 * result with only faces of the schematic is accepted if it has more of them than the block has now.
 * Each click adds a face, so this ends; a block with a face the schematic lacks is left alone.
 */
public class MultifaceGuide extends GeneralPlacementGuide {
    public MultifaceGuide(SchematicBlockState state) {
        super(state);
    }

    @Override
    public boolean canExecute(LocalPlayer player) {
        if (currentState.getBlock() == targetState.getBlock() && !facesWithin(currentState, targetState)) {
            return false;
        }
        return super.canExecute(player);
    }

    @Override
    protected boolean isAcceptable(BlockState result) {
        if (result.getBlock() != targetState.getBlock() || !facesWithin(result, targetState)) {
            return false;
        }
        return currentState.getBlock() != targetState.getBlock() || !facesWithin(result, currentState);
    }

    /** Every face of {@code state} is also one of {@code other}. */
    private static boolean facesWithin(BlockState state, BlockState other) {
        for (Direction direction : Direction.values()) {
            BooleanProperty face = PipeBlock.PROPERTY_BY_DIRECTION.get(direction);
            // Vines have no bottom face
            if (state.hasProperty(face) && state.getValue(face) && !other.getValue(face)) {
                return false;
            }
        }
        return true;
    }
}
