package me.aleksilassila.litematica.printer.legit;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/**
 * Option "silentRotation": the player's head (what the server and other players see, and what movement and
 * the crosshair ray use) is turned by the printer, while the camera on screen keeps following only the mouse.
 * While decoupled, mouse movement turns this camera rotation instead of the player (same math as
 * Entity.turn), CameraMixin renders it, and KeyboardInputMixin translates the movement keys from the camera's
 * point of view into the closest real key combination for the head's yaw.
 */
public class SilentCamera {
    private boolean decoupled = false;
    private float yaw;
    private float pitch;

    public boolean isDecoupled() {
        return decoupled;
    }

    public float yaw() {
        return yaw;
    }

    public float pitch() {
        return pitch;
    }

    /** Starts at the head's rotation, so the picture doesn't move at that moment. */
    public void decouple(LocalPlayer player) {
        if (!decoupled) {
            yaw = player.getYRot();
            pitch = player.getXRot();
            decoupled = true;
        }
    }

    /** Mouse movement while decoupled, like Entity.turn. */
    public void turn(double dx, double dy) {
        pitch = Mth.clamp(pitch + (float) dy * 0.15F, -90.0F, 90.0F);
        yaw += (float) dx * 0.15F;
    }

    /** Head and camera are together again (or the server set the rotation): the camera takes the head's rotation. */
    public void couple() {
        decoupled = false;
    }
}
