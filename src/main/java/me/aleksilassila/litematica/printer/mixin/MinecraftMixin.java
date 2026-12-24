package me.aleksilassila.litematica.printer.mixin;

import me.aleksilassila.litematica.printer.LitematicaMixinMod;
import me.aleksilassila.litematica.printer.legit.PrinterController;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The printer acts where vanilla handles the use key: after {@code pick()} computed the crosshair and before
 * {@code tickEntities()}/{@code sendChanges()} send this tick's input and movement packet. Rotations set here
 * travel in this tick's movement packet, clicks happen in the vanilla packet order.
 * {@code handleKeybinds} only runs while no screen or overlay is open, so printing pauses there by itself.
 */
@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void printer$tickStart(CallbackInfo ci) {
        LitematicaMixinMod.onClientTickStart();
    }

    @Inject(method = "handleKeybinds", at = @At("TAIL"))
    private void printer$afterKeybinds(CallbackInfo ci) {
        LitematicaMixinMod.onKeybindPhase((Minecraft) (Object) this);
    }

    // While the head points somewhere else than the camera (silentRotation), the player's own clicks would
    // hit what the head looks at. They wait until head and camera are together again (a few ticks).

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void printer$holdAttack(CallbackInfoReturnable<Boolean> cir) {
        if (headTurnedAway()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void printer$holdMining(boolean leftClick, CallbackInfo ci) {
        if (leftClick && headTurnedAway()) {
            ci.cancel();
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void printer$holdUse(CallbackInfo ci) {
        if (!PrinterController.isPrinterClicking() && headTurnedAway()) {
            ci.cancel();
        }
    }

    @Inject(method = "pickBlockOrEntity", at = @At("HEAD"), cancellable = true)
    private void printer$holdPick(CallbackInfo ci) {
        if (headTurnedAway()) {
            ci.cancel();
        }
    }

    private static boolean headTurnedAway() {
        return LitematicaMixinMod.printer != null && LitematicaMixinMod.printer.controller.camera().isDecoupled();
    }
}
