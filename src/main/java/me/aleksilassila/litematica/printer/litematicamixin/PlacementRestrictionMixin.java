package me.aleksilassila.litematica.printer.litematicamixin;

import fi.dy.masa.litematica.util.EasyPlaceUtils;
import me.aleksilassila.litematica.printer.legit.PrinterController;
import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Litematica's placementRestriction cancels clicks that don't match the schematic at first sight, also the
 * printer's own: dirt before the shovel makes it a path, concrete powder before the water. The printer only
 * clicks towards the schematic, so its clicks pass. The player's own clicks stay restricted.
 */
@Mixin(value = EasyPlaceUtils.class, remap = false)
public class PlacementRestrictionMixin {
    @Inject(method = "handlePlacementRestriction()Z", at = @At("HEAD"), cancellable = true)
    private static void printer$allowPrinterClick(CallbackInfoReturnable<Boolean> cir) {
        if (PrinterController.isPrinterClicking()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "handlePlacementRestriction(Lnet/minecraft/client/Minecraft;)Z", at = @At("HEAD"), cancellable = true)
    private static void printer$allowPrinterClick(Minecraft mc, CallbackInfoReturnable<Boolean> cir) {
        if (PrinterController.isPrinterClicking()) {
            cir.setReturnValue(false);
        }
    }
}
