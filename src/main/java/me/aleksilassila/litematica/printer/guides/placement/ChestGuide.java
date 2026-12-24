package me.aleksilassila.litematica.printer.guides.placement;

import me.aleksilassila.litematica.printer.SchematicBlockState;
import me.aleksilassila.litematica.printer.legit.AimSearch;
import me.aleksilassila.litematica.printer.legit.PlanRequest;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Whilst making this guide, I learned that chests are much like humans.
 * Some prefer to stay single, and some want to connect with another of its
 * kind.
 * Also, that reversing chest connection logic is an enormous pain in the ass. I
 * spent way too long on this.
 * Thanks for coming to my ted talk
 * <p>
 * Legit mode: instead of reversing the connection logic, every clickable face is tried with and without
 * sneaking (sneaking stops a chest from joining its neighbour, a normal click joins a matching neighbour on
 * its own), and the placement simulation tells which click gives the wanted type.
 */
public class ChestGuide extends GeneralPlacementGuide {
    public ChestGuide(SchematicBlockState state) {
        super(state);
    }

    @Override
    public boolean skipOtherGuides() {
        return true;
    }

    @Override
    protected List<AimSearch.Candidate> getCandidates(LocalPlayer player, PlanRequest request) {
        List<AimSearch.Candidate> candidates = new ArrayList<>();
        for (Direction side : getPossibleSides()) {
            BlockPos clicked = state.blockPos.relative(side);
            BlockState clickedState = state.world.getBlockState(clicked);
            if (!canBeClicked(state.world, clicked) || clickedState.canBeReplaced()) {
                continue;
            }
            boolean interactive = isInteractive(clickedState.getBlock());
            AimSearch.addFace(candidates, player, clicked, clickedState, side.getOpposite(), true, request);
            if (!interactive) {
                AimSearch.addFace(candidates, player, clicked, clickedState, side.getOpposite(), false, request);
            }
        }
        if (candidates.isEmpty()) {
            request.note(PlanRequest.SkipReason.NO_SUPPORT);
        }
        // Without sneaking first: fewer sneak toggles, and it is how a player joins a chest
        candidates.sort(Comparator.comparingDouble(c -> c.cost() + (c.sneak() ? 5 : 0)));
        return candidates;
    }

    /**
     * Exactly the target, or the first half of a double chest placed single while its partner isn't
     * there yet (the partner then joins it). A single half next to an already placed partner is wrong.
     */
    @Override
    protected boolean isAcceptable(BlockState result) {
        if (statesEqual(result, targetState)) {
            return true;
        }
        if (!GuesserGuide.correctChestPlacement(targetState, result)) {
            return false;
        }
        BlockPos partnerPos = state.blockPos.relative(ChestBlock.getConnectedDirection(targetState));
        BlockState partner = state.world.getBlockState(partnerPos);
        return !(partner.getBlock() == targetState.getBlock()
                && getProperty(partner, ChestBlock.FACING).equals(getProperty(targetState, ChestBlock.FACING))
                && getProperty(partner, ChestBlock.TYPE).orElse(null) == ChestType.SINGLE);
    }
}
