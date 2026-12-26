package me.aleksilassila.litematica.printer.mixin;

import me.aleksilassila.litematica.printer.LitematicaMixinMod;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Only watches. A movement packet makes Grim enter the placements before it into its world; a use item packet
// fixes the rotation until the end of the tick.
@Mixin(ClientCommonPacketListenerImpl.class)
public class ClientCommonPacketListenerImplMixin {
    @Inject(method = "send", at = @At("HEAD"))
    private void printer$send(Packet<?> packet, CallbackInfo ci) {
        if (LitematicaMixinMod.printer == null) {
            return;
        }
        if (packet instanceof ServerboundMovePlayerPacket) {
            LitematicaMixinMod.printer.controller.onMovePacketSent();
        } else if (packet instanceof ServerboundUseItemPacket) {
            LitematicaMixinMod.printer.controller.onUseItemSent();
        } else if (packet instanceof ServerboundClientTickEndPacket) {
            LitematicaMixinMod.printer.controller.onTickEndSent();
        }
    }
}
