package me.aleksilassila.litematica.printer.guides.placement;

import me.aleksilassila.litematica.printer.SchematicBlockState;
import me.aleksilassila.litematica.printer.guides.Guide;
import me.aleksilassila.litematica.printer.legit.AimSearch;
import me.aleksilassila.litematica.printer.legit.PlanRequest;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

/**
 * Adds to the block that is already there by clicking the block itself: snow layers, sea pickles, candles,
 * turtle eggs, petals, wildflowers, leaf litter and the second half of a double slab. The clicked face
 * matters (snow needs the top, a bottom slab needs its top or upper side), the simulation picks a face that
 * works. For eggs, petals and leaf litter this guide also places the first one, against a neighbour.
 */
public class BlockReplacementGuide extends GeneralPlacementGuide {
    private static final HashMap<IntegerProperty, Item> increasingProperties = new HashMap<>();

    static {
        increasingProperties.put(SnowLayerBlock.LAYERS, null);
        increasingProperties.put(SeaPickleBlock.PICKLES, null);
        increasingProperties.put(CandleBlock.CANDLES, null);
        increasingProperties.put(TurtleEggBlock.EGGS, null);
        increasingProperties.put(BlockStateProperties.FLOWER_AMOUNT, null);
        increasingProperties.put(BlockStateProperties.SEGMENT_AMOUNT, null);
    }

    private Integer currentLevel = null;
    private Integer targetLevel = null;
    private IntegerProperty increasingProperty = null;

    public BlockReplacementGuide(SchematicBlockState state) {
        super(state);

        for (IntegerProperty property : increasingProperties.keySet()) {
            if (targetState.hasProperty(property) && currentState.hasProperty(property)) {
                currentLevel = currentState.getValue(property);
                targetLevel = targetState.getValue(property);
                increasingProperty = property;
                break;
            }
        }
    }

    /**
     * The first egg, petal or leaf of a block that should hold several. Snow, pickles and candles get theirs
     * from the guesser guides, which ignore the amount.
     */
    private boolean isFirstOfSeveral() {
        Block block = targetState.getBlock();
        return currentState.getBlock() != block
                && (block instanceof TurtleEggBlock || block instanceof SegmentableBlock);
    }

    /** Sneaking turns "add to this block" into a normal placement next to it. */
    @Override
    protected boolean mustNotSneak() {
        return !isFirstOfSeveral();
    }

    @Override
    protected List<AimSearch.Candidate> getCandidates(LocalPlayer player, PlanRequest request) {
        if (isFirstOfSeveral()) {
            return super.getCandidates(player, request);
        }
        List<AimSearch.Candidate> candidates = new ArrayList<>();
        for (Direction face : Direction.values()) {
            AimSearch.addFace(candidates, player, state.blockPos, currentState, face, false, request);
        }
        candidates.sort(Comparator.comparingDouble(AimSearch.Candidate::cost));
        return candidates;
    }

    @Override
    protected boolean isAcceptable(BlockState result) {
        if (isFirstOfSeveral()) {
            // Everything but the amount must be right at once (petals face where the player looks)
            return result.is(targetState.getBlock()) && statesEqualIgnoreProperties(result, targetState,
                    TurtleEggBlock.EGGS, TurtleEggBlock.HATCH, BlockStateProperties.FLOWER_AMOUNT,
                    BlockStateProperties.SEGMENT_AMOUNT);
        }
        if (increasingProperty != null && result.is(currentState.getBlock()) && result.hasProperty(increasingProperty)) {
            int level = result.getValue(increasingProperty);
            return level == currentLevel + 1 && level <= targetLevel;
        }
        return statesEqual(result, targetState);
    }

    @Override
    public boolean canExecute(LocalPlayer player) {
        if (isFirstOfSeveral()) {
            return super.canExecute(player);
        }
        if (Guide.getProperty(targetState, SlabBlock.TYPE).orElse(null) == SlabType.DOUBLE && Guide.getProperty(currentState, SlabBlock.TYPE).orElse(SlabType.DOUBLE) != SlabType.DOUBLE) {
            return super.canExecute(player);
        }

        if (currentLevel == null || targetLevel == null || increasingProperty == null) return false;
        if (!statesEqualIgnoreProperties(currentState, targetState, CandleBlock.LIT, TurtleEggBlock.HATCH,
                increasingProperty)) return false;
        if (currentLevel >= targetLevel) return false;

        return super.canExecute(player);
    }
}
