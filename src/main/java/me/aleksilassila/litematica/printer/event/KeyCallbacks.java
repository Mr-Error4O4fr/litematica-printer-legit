package me.aleksilassila.litematica.printer.event;

import fi.dy.masa.malilib.hotkeys.KeyCallbackToggleBooleanConfigWithMessage;
import me.aleksilassila.litematica.printer.config.Configs;
import me.aleksilassila.litematica.printer.config.Hotkeys;
import net.minecraft.client.Minecraft;

public class KeyCallbacks {
    public static void init(Minecraft mc) {
        Hotkeys.TOGGLE_PRINTING_MODE.getKeybind().setCallback(new KeyCallbackToggleBooleanConfigWithMessage(Configs.PRINT_MODE));
        Hotkeys.TOGGLE_LEGIT_MODE.getKeybind().setCallback(new KeyCallbackToggleBooleanConfigWithMessage(Configs.LEGIT_MODE));
        Hotkeys.TOGGLE_ROTATE.getKeybind().setCallback(new KeyCallbackToggleBooleanConfigWithMessage(Configs.ROTATE));
        Hotkeys.TOGGLE_SILENT_ROTATION.getKeybind().setCallback(new KeyCallbackToggleBooleanConfigWithMessage(Configs.SILENT_ROTATION));
        Hotkeys.TOGGLE_HOTBAR_ONLY.getKeybind().setCallback(new KeyCallbackToggleBooleanConfigWithMessage(Configs.HOTBAR_ONLY));
        Hotkeys.TOGGLE_INTERACT_BLOCKS.getKeybind().setCallback(new KeyCallbackToggleBooleanConfigWithMessage(Configs.INTERACT_BLOCKS));
        Hotkeys.TOGGLE_PRINTING_DEBUG.getKeybind().setCallback(new KeyCallbackToggleBooleanConfigWithMessage(Configs.PRINT_DEBUG));
    }
}
