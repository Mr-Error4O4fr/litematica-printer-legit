package me.aleksilassila.litematica.printer.config;

import com.mojang.blaze3d.platform.InputConstants;
import fi.dy.masa.malilib.util.InfoUtils;
import me.aleksilassila.litematica.printer.PrinterReference;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/**
 * Keys that show up in Minecraft's own controls menu. The other printer keys are malilib hotkeys in
 * Litematica's menu (see Hotkeys).
 */
public final class VanillaKeys {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(PrinterReference.MOD_ID, "printer"));
    /** Unbound by default, so it never collides with another mod's key. */
    public static final KeyMapping TURBO = new KeyMapping("key.litematica-printer.turbo",
            InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), CATEGORY);

    private VanillaKeys() {
    }

    public static void register() {
        KeyMappingHelper.registerKeyMapping(TURBO);
    }

    /** Once per tick in the keybind phase, which only runs without an open screen. */
    public static void handle() {
        while (TURBO.consumeClick()) {
            Configs.TURBO.toggleBooleanValue();
            InfoUtils.printBooleanConfigToggleMessage(Configs.TURBO.getPrettyName(), Configs.TURBO.getBooleanValue());
        }
    }
}
