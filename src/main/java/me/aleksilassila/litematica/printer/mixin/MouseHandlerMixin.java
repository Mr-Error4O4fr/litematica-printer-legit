package me.aleksilassila.litematica.printer.mixin;

import me.aleksilassila.litematica.printer.LitematicaMixinMod;
import me.aleksilassila.litematica.printer.legit.SilentCamera;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
    @Shadow
    private double accumulatedDX;
    @Shadow
    private double accumulatedDY;

    // Without silentRotation the printer turns the visible camera, and the real mouse would fight it.
    // Its movement is dropped (not saved up), so the camera doesn't jump when aiming ends.
    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void printer$lockWhileAiming(double movementTime, CallbackInfo ci) {
        if (LitematicaMixinMod.printer != null && LitematicaMixinMod.printer.controller.locksMouse()) {
            this.accumulatedDX = 0;
            this.accumulatedDY = 0;
            ci.cancel();
        }
    }

    // With silentRotation the mouse keeps turning the camera on screen while the printer turns the head.
    @Redirect(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void printer$turnCamera(LocalPlayer player, double dx, double dy) {
        if (LitematicaMixinMod.printer != null && LitematicaMixinMod.printer.player == player) {
            SilentCamera camera = LitematicaMixinMod.printer.controller.camera();
            if (camera.isDecoupled()) {
                camera.turn(dx, dy);
                return;
            }
        }
        player.turn(dx, dy);
    }
}
