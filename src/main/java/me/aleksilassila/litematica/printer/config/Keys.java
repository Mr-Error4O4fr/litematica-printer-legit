package me.aleksilassila.litematica.printer.config;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import me.aleksilassila.litematica.printer.PrinterReference;

/**
 * The printer's two keys, in Minecraft's own controls menu (with and without Litematica): printing on/off
 * and turbo.
 */
public final class Keys {
    private static KeyMapping printing;
    private static KeyMapping turbo;
    /** Set by /printerlegit: the chat is still open then, so the screen opens in the next keybind phase. */
    static boolean openSettings;

    private Keys() {
    }

    public static void register() {
        KeyMapping.Category category =
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(PrinterReference.MOD_ID, "printer"));
        printing = add(category, "togglePrinting", InputConstants.KEY_V);
        turbo = add(category, "turbo", InputConstants.UNKNOWN.getValue());
    }

    private static KeyMapping add(KeyMapping.Category category, String name, int key) {
        KeyMapping mapping = new KeyMapping("key.litematica-printer." + name, InputConstants.Type.KEYBOARD, key, category);
        KeyMappingHelper.registerKeyMapping(mapping);
        return mapping;
    }

    /** Once per tick in the keybind phase, which only runs without an open screen. */
    public static void handle(Minecraft mc) {
        while (printing.consumeClick()) {
            Settings.toggle(Settings.PRINT_MODE);
        }
        while (turbo.consumeClick()) {
            Settings.toggle(Settings.TURBO);
        }
        if (openSettings) {
            openSettings = false;
            mc.gui.setScreen(new SettingsScreen(null));
        }
    }
}
