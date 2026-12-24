package me.aleksilassila.litematica.printer.mixin;

import me.aleksilassila.litematica.printer.LitematicaMixinMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerRotationPacket;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Teleports and setbacks move or turn the player, so the current aim is void. The handlers first run on
// the netty thread and re-schedule themselves; only the client-thread run is used.
// Whether the server really turned the player is decided by comparing the head before and after: many
// teleports (Grim setbacks, plugin /tp) just send the rotation the server already knows.
@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
    @Unique
    private float printer$yawBefore;
    @Unique
    private float printer$pitchBefore;

    @Inject(method = "handleMovePlayer", at = @At("HEAD"))
    private void printer$beforeTeleport(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
        printer$remember();
    }

    @Inject(method = "handleMovePlayer", at = @At("TAIL"))
    private void printer$teleport(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
        printer$notify();
    }

    @Inject(method = "handleRotatePlayer", at = @At("HEAD"))
    private void printer$beforeRotate(ClientboundPlayerRotationPacket packet, CallbackInfo ci) {
        printer$remember();
    }

    @Inject(method = "handleRotatePlayer", at = @At("TAIL"))
    private void printer$rotate(ClientboundPlayerRotationPacket packet, CallbackInfo ci) {
        printer$notify();
    }

    @Unique
    private void printer$remember() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && Minecraft.getInstance().isSameThread()) {
            printer$yawBefore = player.getYRot();
            printer$pitchBefore = player.getXRot();
        }
    }

    @Unique
    private void printer$notify() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (LitematicaMixinMod.printer != null && player != null) {
            // The server may send the same direction as a wrapped number (e.g. -157 instead of 1203)
            boolean turned = Math.abs(Mth.wrapDegrees(player.getYRot() - printer$yawBefore)) > 1.0E-3F
                    || Math.abs(player.getXRot() - printer$pitchBefore) > 1.0E-3F;
            LitematicaMixinMod.printer.controller.onServerTeleport(turned);
        }
    }
}
