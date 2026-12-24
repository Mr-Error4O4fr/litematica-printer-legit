package me.aleksilassila.litematica.printer.legit;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/** Geometry for aiming like a player: eye position, rotation to a point, the vanilla crosshair ray. */
public final class Aim {
    private static final double EPS = 1.0E-4;
    /** Where on a face to aim, as fraction of its width. Never on the edge. */
    private static final double[] FRACTIONS = {0.5, 0.3, 0.7, 0.15, 0.85};

    private Aim() {
    }

    /** Eye position the player will have with the given sneak state (crouching lowers the eye). */
    public static Vec3 eyeFor(LocalPlayer player, boolean sneak) {
        if (sneak == player.isCrouching() || player.getAbilities().flying || player.isSwimming() || player.isFallFlying()) {
            return player.getEyePosition();
        }
        return player.position().add(0, player.getEyeHeight(sneak ? Pose.CROUCHING : Pose.STANDING), 0);
    }

    /**
     * Where the next crosshair ray starts: the click comes a tick after the planning, after this tick's
     * movement. Standing on the ground there is only the walking (the small downward velocity is gravity
     * that the ground stops).
     */
    public static Vec3 nextEye(LocalPlayer player, boolean sneak) {
        Vec3 motion = player.getDeltaMovement();
        return eyeFor(player, sneak).add(motion.x, player.onGround() ? 0 : motion.y, motion.z);
    }

    public static boolean isMoving(LocalPlayer player) {
        return player.getDeltaMovement().horizontalDistanceSqr() > 2.5E-3 || !player.onGround();
    }

    /** Yaw/pitch from the eye to the point. Yaw is continued from {@code currentYaw}, never wrapped to 0..360. */
    public static float[] rotationTo(Vec3 eye, Vec3 point, float currentYaw) {
        double dx = point.x - eye.x;
        double dy = point.y - eye.y;
        double dz = point.z - eye.z;
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG);
        return new float[]{currentYaw + Mth.wrapDegrees(yaw - currentYaw), Math.clamp(pitch, -90.0F, 90.0F)};
    }

    /** The crosshair ray vanilla's pick() casts for this rotation (outline shapes, no fluids). */
    public static BlockHitResult trace(LocalPlayer player, Vec3 eye, float yaw, float pitch, double range) {
        Vec3 end = eye.add(Entity.calculateViewVector(pitch, yaw).scale(range));
        return player.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    }

    /** Angle in degrees between where the player looks and the direction to the point. */
    public static double angleTo(LocalPlayer player, Vec3 eye, Vec3 point) {
        Vec3 look = player.getViewVector(1.0F);
        Vec3 to = point.subtract(eye).normalize();
        return Math.toDegrees(Math.acos(Math.clamp(look.dot(to), -1.0, 1.0)));
    }

    /**
     * Points to aim at on one face of the block's outline shape, for every box of the shape whose face is
     * turned towards the eye (the only faces a player can click). Each point carries an edge penalty so that
     * points near the middle of a face win over points near an edge.
     */
    public static List<AimPoint> facePoints(LocalPlayer player, BlockPos pos, BlockState state, Direction face, Vec3 eye) {
        List<AimPoint> out = new ArrayList<>();
        VoxelShape shape = state.getShape(player.level(), pos, CollisionContext.of(player));
        if (shape.isEmpty()) {
            return out;
        }

        Direction.Axis axis = face.getAxis();
        boolean positive = face.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        Direction.Axis u = axis == Direction.Axis.X ? Direction.Axis.Y : Direction.Axis.X;
        Direction.Axis v = axis == Direction.Axis.Z ? Direction.Axis.Y : Direction.Axis.Z;

        for (AABB local : shape.toAabbs()) {
            AABB box = local.move(pos);
            double plane = positive ? box.max(axis) : box.min(axis);
            double eyeCoord = eye.get(axis);
            if (positive ? eyeCoord <= plane + EPS : eyeCoord >= plane - EPS) {
                continue; // face turned away from the eye
            }
            for (double fu : FRACTIONS) {
                for (double fv : FRACTIONS) {
                    double cu = Mth.lerp(fu, box.min(u), box.max(u));
                    double cv = Mth.lerp(fv, box.min(v), box.max(v));
                    out.add(new AimPoint(at(axis, plane, u, cu, v, cv), box, Math.abs(fu - 0.5) + Math.abs(fv - 0.5)));
                }
            }
        }
        return out;
    }

    /**
     * Point on an UP/DOWN face where the horizontal look direction equals {@code yaw}. Used for blocks whose
     * state depends on the exact yaw (signs, banners, skulls: 16 steps of 22.5 degrees).
     */
    public static Vec3 pointAlongYaw(Vec3 eye, AABB box, Direction face, float yaw) {
        if (face.getAxis() != Direction.Axis.Y) {
            return null;
        }
        double dx = -Mth.sin(yaw * Mth.DEG_TO_RAD);
        double dz = Mth.cos(yaw * Mth.DEG_TO_RAD);
        double inset = 0.06;
        double minX = box.minX + inset, maxX = box.maxX - inset, minZ = box.minZ + inset, maxZ = box.maxZ - inset;
        double t0 = 0, t1 = Double.MAX_VALUE;
        double[][] slabs = {{eye.x, dx, minX, maxX}, {eye.z, dz, minZ, maxZ}};
        for (double[] s : slabs) {
            if (Math.abs(s[1]) < 1.0E-9) {
                if (s[0] < s[2] || s[0] > s[3]) return null;
                continue;
            }
            double a = (s[2] - s[0]) / s[1];
            double b = (s[3] - s[0]) / s[1];
            t0 = Math.max(t0, Math.min(a, b));
            t1 = Math.min(t1, Math.max(a, b));
        }
        if (t1 <= t0) {
            return null;
        }
        double t = (t0 + t1) / 2;
        double y = face == Direction.UP ? box.maxY : box.minY;
        return new Vec3(eye.x + dx * t, y, eye.z + dz * t);
    }

    /** Four points {@code distance} away from {@code point} within the plane of {@code face}. */
    public static List<Vec3> nearbyOnFace(Vec3 point, Direction face, double distance) {
        Direction.Axis axis = face.getAxis();
        Direction.Axis u = axis == Direction.Axis.X ? Direction.Axis.Y : Direction.Axis.X;
        Direction.Axis v = axis == Direction.Axis.Z ? Direction.Axis.Y : Direction.Axis.Z;
        List<Vec3> out = new ArrayList<>(4);
        for (Direction.Axis a : new Direction.Axis[]{u, v}) {
            Vec3 step = new Vec3(a == Direction.Axis.X ? distance : 0, a == Direction.Axis.Y ? distance : 0, a == Direction.Axis.Z ? distance : 0);
            out.add(point.add(step));
            out.add(point.subtract(step));
        }
        return out;
    }

    private static Vec3 at(Direction.Axis axis, double plane, Direction.Axis u, double cu, Direction.Axis v, double cv) {
        double x = axis == Direction.Axis.X ? plane : (u == Direction.Axis.X ? cu : cv);
        double y = axis == Direction.Axis.Y ? plane : (u == Direction.Axis.Y ? cu : cv);
        double z = axis == Direction.Axis.Z ? plane : (u == Direction.Axis.Z ? cu : cv);
        return new Vec3(x, y, z);
    }

    public record AimPoint(Vec3 point, AABB box, double edgePenalty) {
    }
}
