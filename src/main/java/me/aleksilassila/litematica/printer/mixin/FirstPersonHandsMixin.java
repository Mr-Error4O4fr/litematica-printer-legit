package me.aleksilassila.litematica.printer.mixin;

import me.aleksilassila.litematica.printer.LitematicaMixinMod;
import me.aleksilassila.litematica.printer.legit.SilentCamera;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The hand sways with the difference between view rotation and its delayed copy (bob). While the head is
// turned by the printer, the hand stays still in front of the mouse-only camera instead.
@Mixin(FirstPersonHandsAndItems.class)
public class FirstPersonHandsMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void printer$handFollowsCamera(LocalPlayer player, float partialTick, FirstPersonHandsAndItemsRenderState state, CallbackInfo ci) {
        if (LitematicaMixinMod.printer == null || LitematicaMixinMod.printer.player != player) {
            return;
        }
        SilentCamera camera = LitematicaMixinMod.printer.controller.camera();
        if (camera.isDecoupled()) {
            state.viewXRot = camera.pitch();
            state.viewYRot = camera.yaw();
            state.xBob = camera.pitch();
            state.yBob = camera.yaw();
        }
    }
}
