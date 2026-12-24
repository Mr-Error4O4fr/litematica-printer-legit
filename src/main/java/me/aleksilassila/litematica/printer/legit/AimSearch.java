package me.aleksilassila.litematica.printer.legit;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** Candidate clicks for the guides and the check whether the crosshair could really produce them. */
public final class AimSearch {
    private AimSearch() {
    }

    /**
     * @param sneak sneaking is required for this click (clicked block is interactive, or the guide wants it)
     */
    public record Candidate(BlockPos clicked, Direction face, Vec3 point, boolean sneak, double cost) {
    }

    /**
     * The controller fine-aims to within one mouse step (0.15 degrees at default sensitivity) before it gives
     * up on a plan, so the ray must still hit the face that much off. More would rule out faces seen at a
     * flat angle (a chest lid seen while sneaking).
     */
    private static final float SIGHT_TOLERANCE = 0.2F;

    private static boolean hits(BlockHitResult hit, Candidate c) {
        return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(c.clicked()) && hit.getDirection() == c.face();
    }

    /** No ray that only just slips past an edge: slightly turned rays must hit the same face too. */
    private static boolean clearAround(LocalPlayer player, Vec3 eye, float[] rot, double reach, Candidate c) {
        float t = SIGHT_TOLERANCE;
        float[][] offsets = {{t, 0}, {-t, 0}, {0, t}, {0, -t}};
        for (float[] o : offsets) {
            if (!hits(Aim.trace(player, eye, rot[0] + o[0], rot[1] + o[1], reach), c)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Grim looks from where the player is after the click tick's movement. Walking, the ray from there (one
     * more tick of movement) must still hit the clicked block's full cube, so aim points that only work for
     * an instant are not planned.
     */
    private static boolean survivesWalking(LocalPlayer player, Vec3 eye, float[] rot, double reach, Candidate c) {
        if (!Aim.isMoving(player)) {
            return true;
        }
        Vec3 motion = player.getDeltaMovement();
        Vec3 after = eye.add(motion.x, player.onGround() ? 0 : motion.y, motion.z);
        AABB cube = new AABB(c.clicked());
        Vec3 view = Entity.calculateViewVector(rot[1], rot[0]);
        return cube.contains(after) || cube.clip(after, after.add(view.scale(reach))).isPresent();
    }

    public record Resolved(BlockHitResult hit, float yaw, float pitch, boolean sneakState) {
    }

    /** Sneak state the player will have when clicking this candidate. */
    public static boolean sneakState(LocalPlayer player, boolean required) {
        return required || player.isShiftKeyDown();
    }

    /** Adds aim points on {@code face} of the block at {@code clicked}, cheapest (least turning, most central) first. */
    public static void addFace(List<Candidate> out, LocalPlayer player, BlockPos clicked, BlockState clickedState,
                               Direction face, boolean sneak, PlanRequest req) {
        if (req.fixedHit != null) {
            if (req.fixedHit.getBlockPos().equals(clicked) && req.fixedHit.getDirection() == face) {
                out.add(new Candidate(clicked, face, req.fixedHit.getLocation(), sneak, 0));
            }
            return;
        }
        Vec3 eye = Aim.nextEye(player, sneakState(player, sneak));
        List<Aim.AimPoint> points = Aim.facePoints(player, clicked, clickedState, face, eye);
        if (points.isEmpty()) {
            req.note(PlanRequest.SkipReason.NO_VISIBLE_FACE);
        }
        for (Aim.AimPoint p : points) {
            out.add(new Candidate(clicked, face, p.point(), sneak, cost(player, eye, p.point(), p.edgePenalty())));
        }
    }

    public static void addPoint(List<Candidate> out, LocalPlayer player, BlockPos clicked, Direction face, Vec3 point,
                                boolean sneak, PlanRequest req) {
        if (req.fixedHit != null || point == null) {
            return;
        }
        Vec3 eye = Aim.nextEye(player, sneakState(player, sneak));
        out.add(new Candidate(clicked, face, point, sneak, cost(player, eye, point, 0) - 5));
    }

    private static double cost(LocalPlayer player, Vec3 eye, Vec3 point, double edgePenalty) {
        return Aim.angleTo(player, eye, point) + edgePenalty * 12;
    }

    /**
     * The crosshair result this candidate gives: rotation from the eye to the point, then the same ray
     * vanilla's pick() casts. Null (with a reason noted) if it is out of reach or something else is hit first.
     */
    public static @Nullable Resolved resolve(LocalPlayer player, Candidate c, PlanRequest req) {
        boolean sneakState = sneakState(player, c.sneak());
        if (req.fixedHit != null) {
            return new Resolved(req.fixedHit, player.getYRot(), player.getXRot(), sneakState);
        }
        Vec3 eye = Aim.nextEye(player, sneakState);
        double reach = PrintSettings.reach(player);
        if (eye.distanceTo(c.point()) > reach) {
            req.note(PlanRequest.SkipReason.OUT_OF_REACH);
            return null;
        }
        float[] rot = Aim.rotationTo(eye, c.point(), player.getYRot());
        if (PrintSettings.lineOfSight()) {
            BlockHitResult hit = Aim.trace(player, eye, rot[0], rot[1], reach);
            if (!hits(hit, c) || !clearAround(player, eye, rot, reach, c) || !survivesWalking(player, eye, rot, reach, c)) {
                req.note(PlanRequest.SkipReason.BLOCKED);
                return null;
            }
            return new Resolved(hit, rot[0], rot[1], sneakState);
        }
        return new Resolved(new BlockHitResult(c.point(), c.face(), c.clicked(), false), rot[0], rot[1], sneakState);
    }
}
