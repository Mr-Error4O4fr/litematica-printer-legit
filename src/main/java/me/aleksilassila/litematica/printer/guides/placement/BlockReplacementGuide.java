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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

/**
 * Adds to the block that is already there by clicking the block itself: snow layers, sea pickles, candles,
 * and the second half of a double slab. The clicked face matters (snow needs the top, a bottom slab needs
 * its top or upper side), the simulation picks a face that works.
 */
public class BlockReplacementGuide extends GeneralPlacementGuide {
    private static final HashMap<IntegerProperty, Item> increasingProperties = new HashMap<>();

    static {
        increasingProperties.put(SnowLayerBlock.LAYERS, null);
        increasingProperties.put(SeaPickleBlock.PICKLES, null);
        increasingProperties.put(CandleBlock.CANDLES, null);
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

    /** Sneaking turns "add to this block" into a normal placement next to it. */
    @Override
    protected boolean mustNotSneak() {
        return true;
    }

    @Override
    protected List<AimSearch.Candidate> getCandidates(LocalPlayer player, PlanRequest request) {
        List<AimSearch.Candidate> candidates = new ArrayList<>();
        for (Direction face : Direction.values()) {
            AimSearch.addFace(candidates, player, state.blockPos, currentState, face, false, request);
        }
        candidates.sort(Comparator.comparingDouble(AimSearch.Candidate::cost));
        return candidates;
    }

    @Override
    protected boolean isAcceptable(BlockState result) {
        if (increasingProperty != null && result.is(currentState.getBlock()) && result.hasProperty(increasingProperty)) {
            int level = result.getValue(increasingProperty);
            return level == currentLevel + 1 && level <= targetLevel;
        }
        return statesEqual(result, targetState);
    }

    @Override
    public boolean canExecute(LocalPlayer player) {
        if (Guide.getProperty(targetState, SlabBlock.TYPE).orElse(null) == SlabType.DOUBLE && Guide.getProperty(currentState, SlabBlock.TYPE).orElse(SlabType.DOUBLE) != SlabType.DOUBLE) {
            return super.canExecute(player);
        }

        if (currentLevel == null || targetLevel == null || increasingProperty == null) return false;
        if (!statesEqualIgnoreProperties(currentState, targetState, CandleBlock.LIT, increasingProperty)) return false;
        if (currentLevel >= targetLevel) return false;

        return super.canExecute(player);
    }
}
