package me.aleksilassila.litematica.printer.guides.placement;

import me.aleksilassila.litematica.printer.SchematicBlockState;
import me.aleksilassila.litematica.printer.legit.Aim;
import me.aleksilassila.litematica.printer.legit.AimSearch;
import me.aleksilassila.litematica.printer.legit.PlanRequest;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Skulls, signs (also hanging ones) and banners. Standing ones take their rotation (16 steps of 22.5 degrees) from the player's
 * yaw, so besides the normal aim points the guide looks for points on the clicked top face that lie exactly
 * in the needed yaw direction as seen from the eye. Whether a point really gives the right rotation is
 * decided by the placement simulation, which is why both possible conventions (yaw and yaw + 180) are tried.
 */
public class RotatingBlockGuide extends GeneralPlacementGuide {
    public RotatingBlockGuide(SchematicBlockState state) {
        super(state);
    }

    @Override
    protected List<Direction> getPossibleSides() {
        Block block = state.targetState.getBlock();
        if (block instanceof CeilingHangingSignBlock) {
            return Collections.singletonList(Direction.UP);
        }
        if (block instanceof WallHangingSignBlock) {
            // Hangs between the blocks at its sides and can be placed against any face that gives that
            return Arrays.asList(Direction.values());
        }
        if (block instanceof WallSkullBlock || block instanceof WallSignBlock || block instanceof WallBannerBlock) {
            Optional<Direction> side = getProperty(state.targetState, BlockStateProperties.HORIZONTAL_FACING)
                    .map(Direction::getOpposite);
            return side.map(Collections::singletonList).orElseGet(Collections::emptyList);
        }

        return Collections.singletonList(Direction.DOWN);
    }

    /** Under a full block a hanging sign only gets "attached" from a sneaking player. */
    @Override
    protected boolean getRequiresExplicitShift() {
        return targetState.getBlock() instanceof CeilingHangingSignBlock
                && targetState.getValue(BlockStateProperties.ATTACHED);
    }

    @Override
    public boolean skipOtherGuides() {
        return true;
    }

    @Override
    protected void addExtraPoints(List<AimSearch.Candidate> out, LocalPlayer player, BlockPos clicked, BlockState clickedState,
                                  Direction face, boolean sneak, PlanRequest request) {
        Optional<Integer> rotation = getProperty(state.targetState, BlockStateProperties.ROTATION_16);
        if (rotation.isEmpty() || face.getAxis() != Direction.Axis.Y) {
            return;
        }
        Vec3 eye = Aim.eyeFor(player, AimSearch.sneakState(player, sneak));
        float base = rotation.get() * 22.5F;
        for (AABB local : clickedState.getShape(state.world, clicked, CollisionContext.of(player)).toAabbs()) {
            AABB box = local.move(clicked);
            for (float yaw : new float[]{base, base + 180.0F, base - 6.0F, base + 6.0F, base + 174.0F, base + 186.0F}) {
                AimSearch.addPoint(out, player, clicked, face, Aim.pointAlongYaw(eye, box, face, yaw), sneak, request);
            }
        }
    }
}
