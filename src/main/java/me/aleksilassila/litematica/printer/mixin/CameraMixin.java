package me.aleksilassila.litematica.printer.mixin;

import me.aleksilassila.litematica.printer.LitematicaMixinMod;
import me.aleksilassila.litematica.printer.legit.SilentCamera;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// The picture uses the mouse-only camera rotation while the printer turns the head (option silentRotation).
// Only the rendered view changes; the crosshair ray (pick) still uses the head, like on the server.
@Mixin(Camera.class)
public class CameraMixin {
    @Redirect(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
    private float printer$cameraYaw(Entity entity, float partialTick) {
        SilentCamera camera = silentCamera(entity);
        return camera != null ? camera.yaw() : entity.getViewYRot(partialTick);
    }

    @Redirect(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewXRot(F)F"))
    private float printer$cameraPitch(Entity entity, float partialTick) {
        SilentCamera camera = silentCamera(entity);
        return camera != null ? camera.pitch() : entity.getViewXRot(partialTick);
    }

    private static SilentCamera silentCamera(Entity entity) {
        if (LitematicaMixinMod.printer == null || entity != Minecraft.getInstance().player) {
            return null;
        }
        SilentCamera camera = LitematicaMixinMod.printer.controller.camera();
        return camera.isDecoupled() ? camera : null;
    }
}
