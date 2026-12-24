package me.aleksilassila.litematica.printer.guides.placement;

import me.aleksilassila.litematica.printer.SchematicBlockState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import java.util.ArrayList;
import java.util.List;

public class SlabGuide extends GeneralPlacementGuide {
    public SlabGuide(SchematicBlockState state) {
        super(state);
    }

    /** A double slab starts as a single one; BlockReplacementGuide adds the second half. */
    @Override
    protected boolean isAcceptable(BlockState result) {
        if (getProperty(targetState, SlabBlock.TYPE).orElse(null) == SlabType.DOUBLE
                && currentState.getBlock() != targetState.getBlock() && result.getBlock() == targetState.getBlock()) {
            return true;
        }
        return super.isAcceptable(result);
    }

    @Override
    protected List<Direction> getPossibleSides() {
        List<Direction> resultList = new ArrayList<>();
        SlabType targetSlabType = getProperty(state.targetState, SlabBlock.TYPE).orElse(SlabType.DOUBLE);

        if (targetSlabType == SlabType.DOUBLE) {
            return super.getPossibleSides();
        }

        Direction[] directionsToCheck = {
                Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
        };

        for (Direction direction : directionsToCheck) {
            SlabType neighborSlabType = getProperty(state.offset(direction).currentState, SlabBlock.TYPE).orElse(SlabType.DOUBLE);

            if (neighborSlabType == SlabType.DOUBLE || neighborSlabType == targetSlabType) {
                resultList.add(direction);
            }
        }

        if (targetSlabType == SlabType.TOP || targetSlabType == SlabType.BOTTOM) {
            Direction verticalDirection = targetSlabType == SlabType.TOP ? Direction.UP : Direction.DOWN;
            SlabType neighborSlabType = getProperty(state.offset(verticalDirection).currentState, SlabBlock.TYPE).orElse(SlabType.DOUBLE);

            if (neighborSlabType == SlabType.DOUBLE || neighborSlabType != targetSlabType) {
                resultList.add(verticalDirection);
            }
        }

        return resultList;
    }

}
