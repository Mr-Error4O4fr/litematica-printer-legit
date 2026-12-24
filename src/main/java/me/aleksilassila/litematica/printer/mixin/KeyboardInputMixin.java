package me.aleksilassila.litematica.printer.mixin;

import me.aleksilassila.litematica.printer.LitematicaMixinMod;
import me.aleksilassila.litematica.printer.legit.PrinterController;
import me.aleksilassila.litematica.printer.legit.SilentCamera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sneaking and standing still go through the normal input, like a pressed or released key: the client then
 * really moves sneaking (speed, edge stop, eye height) and vanilla sends exactly one PlayerInput packet.
 * <p>
 * With silentRotation the head can point elsewhere than the camera. The keys mean "move relative to the
 * camera", but the game (and Grim's prediction) moves relative to the head's yaw. So the keys are replaced
 * by the real key combination (one of the eight directions) that comes closest to the wanted direction for
 * the head's yaw, and the move vector is rebuilt exactly as KeyboardInput.tick does it. Every movement stays
 * one a vanilla client could make; the direction is off by at most 22.5 degrees.
 */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends ClientInput {
    @Inject(method = "tick", at = @At("TAIL"))
    private void printer$overrideInput(CallbackInfo ci) {
        if (LitematicaMixinMod.printer == null) {
            return;
        }
        PrinterController controller = LitematicaMixinMod.printer.controller;
        Input k = this.keyPresses;
        boolean shift = k.shift() || controller.forcesSneak();
        boolean stop = controller.suppressesMovement();

        if (stop) {
            this.keyPresses = new Input(false, false, false, false, false, false, false);
            this.moveVector = Vec2.ZERO;
            return;
        }
        if (shift != k.shift()) {
            k = new Input(k.forward(), k.backward(), k.left(), k.right(), k.jump(), shift, k.sprint());
            this.keyPresses = k;
        }

        SilentCamera camera = controller.camera();
        int forward = impulse(k.forward(), k.backward());
        int strafe = impulse(k.left(), k.right());
        if (camera.isDecoupled() && (forward != 0 || strafe != 0) && Minecraft.getInstance().player != null) {
            float headYaw = Minecraft.getInstance().player.getYRot();
            double[] wanted = direction(strafe, forward, camera.yaw());

            int bestForward = forward;
            int bestStrafe = strafe;
            double bestDot = -2;
            for (int f = -1; f <= 1; f++) {
                for (int s = -1; s <= 1; s++) {
                    if (f == 0 && s == 0) continue;
                    double[] d = direction(s, f, headYaw);
                    double dot = d[0] * wanted[0] + d[1] * wanted[1];
                    if (dot > bestDot + 1.0E-9) {
                        bestDot = dot;
                        bestForward = f;
                        bestStrafe = s;
                    }
                }
            }
            this.keyPresses = new Input(bestForward > 0, bestForward < 0, bestStrafe > 0, bestStrafe < 0, k.jump(), k.shift(), k.sprint());
            this.moveVector = new Vec2(bestStrafe, bestForward).normalized();
        }
    }

    private static int impulse(boolean positive, boolean negative) {
        return positive == negative ? 0 : positive ? 1 : -1;
    }

    /** World direction (x, z) of an input, as Entity.getInputVector turns it by the yaw. */
    private static double[] direction(int strafe, int forward, float yaw) {
        double sin = Mth.sin(yaw * Mth.DEG_TO_RAD);
        double cos = Mth.cos(yaw * Mth.DEG_TO_RAD);
        double x = strafe * cos - forward * sin;
        double z = forward * cos + strafe * sin;
        double length = Math.sqrt(x * x + z * z);
        return new double[]{x / length, z / length};
    }
}
