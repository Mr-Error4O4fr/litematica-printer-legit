package me.aleksilassila.litematica.printer;

import me.aleksilassila.litematica.printer.config.VanillaKeys;
import me.aleksilassila.litematica.printer.event.KeyCallbacks;
import net.fabricmc.api.ModInitializer;
import net.minecraft.client.Minecraft;

public class LitematicaMixinMod implements ModInitializer {
    public static Printer printer;

    @Override
    public void onInitialize() {
        KeyCallbacks.init(Minecraft.getInstance());
        VanillaKeys.register();
        Printer.LOGGER.info("{} initialized.", PrinterReference.MOD_STRING);
    }

    public static void onClientTickStart() {
        // Left the world or respawned: don't keep the old player and its level in memory
        if (printer != null && printer.player != Minecraft.getInstance().player) {
            printer = null;
        }
        if (printer != null) {
            printer.controller.onClientTickStart();
        }
    }

    /** Called once per client tick after vanilla handled the keybinds (see MinecraftMixin). */
    public static void onKeybindPhase(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (printer == null || printer.player != mc.player) {
            Printer.printDebug("Initializing printer, player: {}, client: {}", mc.player, mc);
            printer = new Printer(mc, mc.player);
        }
        VanillaKeys.handle();
        printer.controller.onKeybindPhase();
    }
}
