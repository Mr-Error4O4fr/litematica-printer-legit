package me.aleksilassila.litematica.printer;

import me.aleksilassila.litematica.printer.config.Keys;
import me.aleksilassila.litematica.printer.config.LitematicaBindings;
import me.aleksilassila.litematica.printer.config.SettingsCommand;
import me.aleksilassila.litematica.printer.config.StandaloneConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class LitematicaMixinMod implements ModInitializer {
    public static Printer printer;
    private static boolean toldMissing;

    @Override
    public void onInitialize() {
        if (Mods.LITEMATICA) {
            LitematicaBindings.init();
        } else {
            StandaloneConfig.init();
        }
        Keys.register();
        if (!Mods.LITEMATICA && FabricLoader.getInstance().isModLoaded("fabric-command-api-v2")) {
            SettingsCommand.register();
        }
        Printer.LOGGER.info("{} initialized (Litematica: {}, BuildPrint: {}).", PrinterReference.MOD_STRING,
                Mods.LITEMATICA, Mods.BUILDPRINT);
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
        if (!Mods.LITEMATICA && !Mods.BUILDPRINT && !toldMissing) {
            toldMissing = true;
            mc.player.sendSystemMessage(Component.translatable("litematica-printer.message.no_schematic_mod"));
        }
        if (printer == null || printer.player != mc.player) {
            Printer.printDebug("Initializing printer, player: {}, client: {}", mc.player, mc);
            printer = new Printer(mc, mc.player);
        }
        Keys.handle(mc);
        printer.controller.onKeybindPhase();
    }
}
