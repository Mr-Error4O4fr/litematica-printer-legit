package me.aleksilassila.litematica.printer.config;

import fi.dy.masa.malilib.config.IConfigBase;
import fi.dy.masa.malilib.config.options.ConfigBoolean;
import fi.dy.masa.malilib.config.options.ConfigDouble;
import fi.dy.masa.malilib.config.options.ConfigInteger;
import fi.dy.masa.malilib.config.options.ConfigStringList;
import fi.dy.masa.malilib.util.EquipmentUtils;
import fi.dy.masa.malilib.util.InfoUtils;
import me.aleksilassila.litematica.printer.legit.SwapSlots;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * With Litematica installed: the printer's settings are MaLiLib configs in Litematica's menu, and the pick
 * block settings are Litematica's. Only loaded when Litematica is there.
 */
public final class LitematicaBindings {
    private LitematicaBindings() {
    }

    public static void init() {
        Map<String, ConfigBoolean> switches = new HashMap<>();
        for (IConfigBase config : Configs.printerOptions()) {
            if (config instanceof ConfigBoolean b) {
                switches.put(b.getName(), b);
            }
        }
        for (Option<?> option : Settings.all()) {
            for (IConfigBase config : Configs.printerOptions()) {
                if (config.getName().equals(option.name)) {
                    bind(option, config);
                }
            }
        }

        Settings.PICKABLE_SLOTS.bind(fi.dy.masa.litematica.config.Configs.Generic.PICK_BLOCKABLE_SLOTS::getStringValue,
                fi.dy.masa.litematica.config.Configs.Generic.PICK_BLOCKABLE_SLOTS::setValueFromString);
        Settings.AVOID_DAMAGEABLE.bind(fi.dy.masa.litematica.config.Configs.Generic.PICK_BLOCK_AVOID_DAMAGEABLE::getBooleanValue,
                fi.dy.masa.litematica.config.Configs.Generic.PICK_BLOCK_AVOID_DAMAGEABLE::setBooleanValue);
        Settings.AVOID_TOOLS.bind(fi.dy.masa.litematica.config.Configs.Generic.PICK_BLOCK_AVOID_TOOLS::getBooleanValue,
                fi.dy.masa.litematica.config.Configs.Generic.PICK_BLOCK_AVOID_TOOLS::setBooleanValue);
        SwapSlots.regularTool = EquipmentUtils::isRegularTool;

        Settings.toggleMessage = (option, value) ->
                InfoUtils.printBooleanConfigToggleMessage(switches.get(option.name).getPrettyName(), value);
    }

    @SuppressWarnings("unchecked")
    private static void bind(Option<?> option, IConfigBase config) {
        if (config instanceof ConfigBoolean b) {
            ((Option<Boolean>) option).bind(b::getBooleanValue, b::setBooleanValue);
        } else if (config instanceof ConfigInteger i) {
            ((Option<Integer>) option).bind(i::getIntegerValue, i::setIntegerValue);
        } else if (config instanceof ConfigDouble d) {
            ((Option<Double>) option).bind(d::getDoubleValue, d::setDoubleValue);
        } else if (config instanceof ConfigStringList s) {
            ((Option<List<String>>) option).bind(s::getStrings, s::setStrings);
        }
    }
}
