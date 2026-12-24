package me.aleksilassila.litematica.printer.guides.placement;

import me.aleksilassila.litematica.printer.SchematicBlockState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Set;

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
     * Properties a placed block never has right away: the world sets them (powered, wall connections, stair
     * shape, snow, growth, redstone, what was put in or eaten), or CycleStateGuide clicks them into place
     * afterwards (repeater delay, comparator mode, note, open, daylight sensor mode).
     * <p>
     * Only used to accept a placement. Not in {@link #statesEqualIgnoreProperties}: candle and click guides
     * need to see these differences.
     */
    private static final Set<Property<?>> SET_AFTER_PLACING = Set.of(
            BlockStateProperties.POWERED, BlockStateProperties.DELAY, BlockStateProperties.MODE_COMPARATOR,
            BlockStateProperties.NOTE, BlockStateProperties.OPEN, BlockStateProperties.INVERTED,
            // Wall (and pale moss carpet) sides, stairs and fence gates follow their neighbours
            BlockStateProperties.NORTH_WALL, BlockStateProperties.EAST_WALL, BlockStateProperties.SOUTH_WALL,
            BlockStateProperties.WEST_WALL, BlockStateProperties.STAIRS_SHAPE, BlockStateProperties.IN_WALL,
            BlockStateProperties.SNOWY,
            // Redstone
            BlockStateProperties.ENABLED, BlockStateProperties.EXTENDED, BlockStateProperties.TRIGGERED,
            BlockStateProperties.CRAFTING, BlockStateProperties.LIT,
            // Growth and use
            BlockStateProperties.BERRIES, BlockStateProperties.HATCH, BlockStateProperties.LEVEL_HONEY,
            BlockStateProperties.LEVEL_COMPOSTER, BlockStateProperties.RESPAWN_ANCHOR_CHARGES,
            BlockStateProperties.BITES, BlockStateProperties.HAS_BOOK, BlockStateProperties.HAS_RECORD
    );

    @Override
    protected boolean isAcceptable(BlockState result) {
        if (isEarlierStage(result)) {
            return true;
        }
        BlockState settled = withComingNeighbours(result);
        return statesEqual(settled, targetState) || correctChestPlacement(targetState, settled)
                || statesEqual(stripped(settled), stripped(targetState));
    }

    /** The state with all properties the world sets later at their defaults; the guide's own statesEqual still applies. */
    private static BlockState stripped(BlockState state) {
        Block block = state.getBlock();
        BlockState defaults = block.defaultBlockState();
        for (Property<?> property : state.getProperties()) {
            if (SET_AFTER_PLACING.contains(property)
                    // The post of a wall depends on its neighbours; "up" means something else on other blocks
                    || property == BlockStateProperties.UP && block instanceof WallBlock
                    // Plants start at age 0 (vines and kelp at a random one) and grow
                    || property.getName().equals("age") && grows(block)) {
                state = copy(state, defaults, property);
            }
        }
        return state;
    }

    /** Not every block with an age: a chorus flower would grow the build, fire would burn out and be lit again. */
    private static boolean grows(Block block) {
        return block instanceof CropBlock || block instanceof StemBlock || block instanceof SugarCaneBlock
                || block instanceof NetherWartBlock || block instanceof SweetBerryBushBlock
                || block instanceof CocoaBlock || block instanceof PitcherCropBlock
                || block instanceof GrowingPlantHeadBlock;
    }

    /**
     * Mushroom blocks and chorus plants change their faces when the neighbour arrives. A face that only
     * differs because a neighbour of the schematic is still missing counts as right. All other faces must
     * match: a mushroom face never comes back, and most faces of naturally grown mushrooms can't be placed.
     */
    private BlockState withComingNeighbours(BlockState result) {
        Block block = result.getBlock();
        boolean mushroom = block instanceof HugeMushroomBlock;
        if (block != targetState.getBlock() || !mushroom && !(block instanceof ChorusPlantBlock)) {
            return result;
        }
        for (Direction direction : Direction.values()) {
            BooleanProperty face = PipeBlock.PROPERTY_BY_DIRECTION.get(direction);
            boolean wanted = targetState.getValue(face);
            if (result.getValue(face) == wanted) {
                continue;
            }
            BlockState neighbour = state.schematic.getBlockState(state.blockPos.relative(direction));
            boolean comes = mushroom
                    // Closes towards its own kind, never opens again
                    ? !wanted && neighbour.is(block)
                    : wanted && (neighbour.is(block) || neighbour.is(Blocks.CHORUS_FLOWER)
                    || direction == Direction.DOWN && neighbour.is(BlockTags.SUPPORTS_CHORUS_PLANT));
            if (comes) {
                result = result.setValue(face, wanted);
            }
        }
        return result;
    }

    /**
     * Blocks that only get their final form afterwards: a vine or kelp body is placed as the head and turns
     * into the body when the next one is placed beyond it, an attached stem starts as a normal stem.
     */
    private boolean isEarlierStage(BlockState result) {
        Block target = targetState.getBlock();
        if (target == Blocks.ATTACHED_MELON_STEM) {
            return result.is(Blocks.MELON_STEM);
        }
        if (target == Blocks.ATTACHED_PUMPKIN_STEM) {
            return result.is(Blocks.PUMPKIN_STEM);
        }
        if (target == Blocks.KELP_PLANT) {
            return isHeadOfBody(result, Blocks.KELP, Blocks.KELP_PLANT, Direction.UP);
        }
        if (target == Blocks.TWISTING_VINES_PLANT) {
            return isHeadOfBody(result, Blocks.TWISTING_VINES, Blocks.TWISTING_VINES_PLANT, Direction.UP);
        }
        if (target == Blocks.WEEPING_VINES_PLANT) {
            return isHeadOfBody(result, Blocks.WEEPING_VINES, Blocks.WEEPING_VINES_PLANT, Direction.DOWN);
        }
        if (target == Blocks.CAVE_VINES_PLANT) {
            return isHeadOfBody(result, Blocks.CAVE_VINES, Blocks.CAVE_VINES_PLANT, Direction.DOWN);
        }
        return false;
    }

    private boolean isHeadOfBody(BlockState result, Block head, Block body, Direction growth) {
        BlockState next = state.schematic.getBlockState(state.blockPos.relative(growth));
        return result.is(head) && (next.is(head) || next.is(body));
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
