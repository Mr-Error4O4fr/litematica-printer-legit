package me.aleksilassila.litematica.printer.config;

import com.google.common.collect.ImmutableList;
import fi.dy.masa.malilib.config.options.ConfigHotkey;
import fi.dy.masa.malilib.hotkeys.KeybindSettings;
import me.aleksilassila.litematica.printer.PrinterReference;

import java.util.List;

public class Hotkeys {
    private static final String HOTKEY_KEY = PrinterReference.MOD_KEY + ".config.hotkeys";

    // Hotkeys
    public static final ConfigHotkey PRINT = new ConfigHotkey("print", "V", KeybindSettings.PRESS_ALLOWEXTRA_EMPTY).apply(HOTKEY_KEY);
    public static final ConfigHotkey TOGGLE_PRINTING_MODE = new ConfigHotkey("togglePrintingMode", "CAPS_LOCK", KeybindSettings.PRESS_ALLOWEXTRA_EMPTY).apply(HOTKEY_KEY);
    // Unbound by default, set them in Litematica's hotkey menu
    public static final ConfigHotkey TOGGLE_LEGIT_MODE = new ConfigHotkey("toggleLegitMode", "", KeybindSettings.PRESS_ALLOWEXTRA_EMPTY).apply(HOTKEY_KEY);
    public static final ConfigHotkey TOGGLE_SILENT_ROTATION = new ConfigHotkey("toggleSilentRotation", "", KeybindSettings.PRESS_ALLOWEXTRA_EMPTY).apply(HOTKEY_KEY);
    public static final ConfigHotkey TOGGLE_ROTATE = new ConfigHotkey("toggleRotate", "", KeybindSettings.PRESS_ALLOWEXTRA_EMPTY).apply(HOTKEY_KEY);
    public static final ConfigHotkey TOGGLE_HOTBAR_ONLY = new ConfigHotkey("toggleHotbarOnly", "", KeybindSettings.PRESS_ALLOWEXTRA_EMPTY).apply(HOTKEY_KEY);
    public static final ConfigHotkey TOGGLE_INTERACT_BLOCKS = new ConfigHotkey("toggleInteractBlocks", "", KeybindSettings.PRESS_ALLOWEXTRA_EMPTY).apply(HOTKEY_KEY);
    public static final ConfigHotkey TOGGLE_PRINTING_DEBUG = new ConfigHotkey("togglePrintingDebug", "", KeybindSettings.PRESS_ALLOWEXTRA_EMPTY).apply(HOTKEY_KEY);

    public static List<ConfigHotkey> getHotkeyList() {
        List<ConfigHotkey> list = new java.util.ArrayList<>(fi.dy.masa.litematica.config.Hotkeys.HOTKEY_LIST);
        list.add(PRINT);
        list.add(TOGGLE_PRINTING_MODE);
        list.add(TOGGLE_LEGIT_MODE);
        list.add(TOGGLE_ROTATE);
        list.add(TOGGLE_SILENT_ROTATION);
        list.add(TOGGLE_HOTBAR_ONLY);
        list.add(TOGGLE_INTERACT_BLOCKS);
        list.add(TOGGLE_PRINTING_DEBUG);

        return ImmutableList.copyOf(list);
    }
}
