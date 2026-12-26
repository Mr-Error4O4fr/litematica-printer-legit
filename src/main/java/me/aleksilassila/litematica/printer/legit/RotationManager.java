package me.aleksilassila.litematica.printer.legit;

import me.aleksilassila.litematica.printer.config.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

import java.util.Random;

/**
 * Turns the real camera like a mouse would. Every turn is a whole number of mouse "pixels" passed through
 * {@code Entity.turn}, exactly as {@code MouseHandler.turnPlayer} does, so all rotation deltas lie on the
 * sensitivity grid (GCD) and the yaw is never wrapped. Vanilla's sendPosition() then sends the rotation in
 * the normal movement packet, once per tick and only if it changed.
 */
public class RotationManager {
    /** Close enough: the crosshair check decides the rest. */
    private static final double SETTLE_DEGREES = 0.5;

    private final Random random = new Random();
    private boolean held;

    /**
     * A use item packet carries the rotation, and the movement packet of the same tick has to repeat it
     * (Grim's BadPacketsJ). Another mod can send one at any time (auto eat), so no turn until the tick is over.
     */
    public void hold() {
        held = true;
    }

    public void release() {
        held = false;
    }

    /** Turn units per mouse pixel, see MouseHandler.turnPlayer. Entity.turn multiplies them by 0.15. */
    public static double turnPerPixel(Minecraft mc) {
        double s = mc.options.sensitivity().get() * 0.6 + 0.2;
        return s * s * s * 8.0;
    }

    public static double distance(LocalPlayer player, float yaw, float pitch) {
        double dYaw = Mth.wrapDegrees(yaw - player.getYRot());
        double dPitch = pitch - player.getXRot();
        return Math.sqrt(dYaw * dYaw + dPitch * dPitch);
    }

    public boolean isSettled(Minecraft mc, LocalPlayer player, float yaw, float pitch) {
        return distance(player, yaw, pitch) <= Math.max(SETTLE_DEGREES, turnPerPixel(mc) * 0.15);
    }

    /** One mouse step to a random side, smaller than the settle tolerance. */
    public void nudge(Minecraft mc, LocalPlayer player) {
        if (held) {
            return;
        }
        double unit = turnPerPixel(mc);
        player.turn(random.nextBoolean() ? unit : -unit, 0);
    }

    /**
     * Turns one tick towards the target. Smooth: eases in over several ticks with a capped speed and a
     * little noise, so consecutive turns never repeat the same delta. Not smooth: one tick.
     *
     * @param avoidYawDelta yaw change (degrees, absolute) this turn must not have, see
     *                      DuplicateRotPlace in PrinterController; the turn then ends one mouse step further
     */
    public void step(Minecraft mc, LocalPlayer player, float yaw, float pitch, boolean smooth, float avoidYawDelta) {
        double unit = turnPerPixel(mc);
        double degPerPixel = unit * 0.15;
        double dYaw = Mth.wrapDegrees(yaw - player.getYRot());
        double dPitch = Mth.clamp(pitch, -90.0F, 90.0F) - player.getXRot();
        double dist = Math.sqrt(dYaw * dYaw + dPitch * dPitch);
        if (held || dist < 1.0E-6) {
            return;
        }

        double move = dist;
        double sx;
        double sy;
        if (smooth) {
            double maxSpeed = Settings.ROTATION_SPEED.get() * (0.85 + random.nextDouble() * 0.3);
            double ease = 0.6 + random.nextDouble() * 0.3;
            move = Math.min(maxSpeed, Math.max(dist * ease, Math.min(dist, 1.5)));
            sx = dYaw * move / dist;
            sy = dPitch * move / dist;
            double noise = Settings.ROTATION_JITTER.get() * Math.min(move, 8.0) * 0.2;
            sx += (random.nextDouble() * 2 - 1) * noise;
            sy += (random.nextDouble() * 2 - 1) * noise * 0.6;
        } else {
            sx = dYaw;
            sy = dPitch;
        }

        long px = Math.round(sx / degPerPixel);
        long py = Math.round(sy / degPerPixel);
        if (px == 0 && py == 0) {
            if (Math.abs(dYaw) >= Math.abs(dPitch)) {
                px = (long) Math.signum(dYaw);
            } else {
                py = (long) Math.signum(dPitch);
            }
        }
        double yawDelta = Math.abs(px * degPerPixel);
        if (yawDelta > 2.0 && Math.abs(yawDelta - avoidYawDelta) < degPerPixel / 2) {
            px += (long) Math.signum(px);
        }
        player.turn(px * unit, py * unit);
    }
}
