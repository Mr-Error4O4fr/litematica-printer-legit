package me.aleksilassila.litematica.printer.config;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.aleksilassila.litematica.printer.Mods;

/** Mod Menu's settings button. With Litematica the settings are in Litematica's menu. */
public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        if (Mods.LITEMATICA) {
            return parent -> null;
        }
        return SettingsScreen::new;
    }
}
