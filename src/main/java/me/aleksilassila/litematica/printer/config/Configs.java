package me.aleksilassila.litematica.printer.config;

import com.google.common.collect.ImmutableList;
import fi.dy.masa.malilib.config.IConfigBase;
import fi.dy.masa.malilib.config.options.ConfigBoolean;
import fi.dy.masa.malilib.config.options.ConfigDouble;
import fi.dy.masa.malilib.config.options.ConfigInteger;
import fi.dy.masa.malilib.config.options.ConfigStringList;
import me.aleksilassila.litematica.printer.PrinterReference;

import java.util.List;

public class Configs {
    private static final String GENERIC_KEY = PrinterReference.MOD_KEY + ".config.generic";

    // Configs settings
    public static final ConfigBoolean PRINT_MODE = new ConfigBoolean("printingMode", false).apply(GENERIC_KEY);
    public static final ConfigBoolean PRINT_DEBUG = new ConfigBoolean("printingDebug", false).apply(GENERIC_KEY);
    public static final ConfigBoolean LEGIT_MODE = new ConfigBoolean("legitMode", true).apply(GENERIC_KEY);
    public static final ConfigBoolean TURBO = new ConfigBoolean("turbo", false).apply(GENERIC_KEY);
    public static final ConfigInteger PLACE_DELAY_TICKS = new ConfigInteger("placeDelayTicks", 3, 1, 20).apply(GENERIC_KEY);
    public static final ConfigDouble PRINTING_RANGE = new ConfigDouble("printingRange", 4.5, 1.0, 10.0).apply(GENERIC_KEY);
    public static final ConfigDouble REACH_MARGIN = new ConfigDouble("reachMargin", 0.25, 0.0, 1.5).apply(GENERIC_KEY);
    public static final ConfigBoolean ROTATE = new ConfigBoolean("rotate", true).apply(GENERIC_KEY);
    public static final ConfigBoolean SILENT_ROTATION = new ConfigBoolean("silentRotation", true).apply(GENERIC_KEY);
    public static final ConfigDouble ROTATION_SPEED = new ConfigDouble("rotationSpeed", 40.0, 5.0, 180.0).apply(GENERIC_KEY);
    public static final ConfigDouble ROTATION_JITTER = new ConfigDouble("rotationJitter", 0.15, 0.0, 1.0).apply(GENERIC_KEY);
    public static final ConfigBoolean HOTBAR_ONLY = new ConfigBoolean("hotbarOnly", false).apply(GENERIC_KEY);
    public static final ConfigStringList EXCLUDE_BLOCKS = new ConfigStringList("excludeBlocks", ImmutableList.of()).apply(GENERIC_KEY);
    public static final ConfigBoolean SHOW_SKIP_REASON = new ConfigBoolean("showSkipReason", true).apply(GENERIC_KEY);
    public static final ConfigBoolean REQUIRE_LINE_OF_SIGHT = new ConfigBoolean("requireLineOfSight", true).apply(GENERIC_KEY);
    public static final ConfigBoolean REPLACE_FLUIDS_SOURCE_BLOCKS = new ConfigBoolean("replaceFluidSourceBlocks", true).apply(GENERIC_KEY);
    public static final ConfigBoolean STRIP_LOGS = new ConfigBoolean("stripLogs", true).apply(GENERIC_KEY);
    public static final ConfigBoolean INTERACT_BLOCKS = new ConfigBoolean("interactBlocks", true).apply(GENERIC_KEY);
    public static final ConfigBoolean PRINT_IN_AIR = new ConfigBoolean("printInAir", false).apply(GENERIC_KEY);

    public static ImmutableList<IConfigBase> getConfigList() {
        List<IConfigBase> list = new java.util.ArrayList<>(fi.dy.masa.litematica.config.Configs.Generic.OPTIONS);
        list.add(PRINT_MODE);
        list.add(PRINT_DEBUG);
        list.add(LEGIT_MODE);
        list.add(TURBO);
        list.add(PLACE_DELAY_TICKS);
        list.add(PRINTING_RANGE);
        list.add(REACH_MARGIN);
        list.add(ROTATE);
        list.add(SILENT_ROTATION);
        list.add(ROTATION_SPEED);
        list.add(ROTATION_JITTER);
        list.add(HOTBAR_ONLY);
        list.add(EXCLUDE_BLOCKS);
        list.add(SHOW_SKIP_REASON);
        list.add(REQUIRE_LINE_OF_SIGHT);
        list.add(REPLACE_FLUIDS_SOURCE_BLOCKS);
        list.add(STRIP_LOGS);
        list.add(INTERACT_BLOCKS);
        list.add(PRINT_IN_AIR);

        return ImmutableList.copyOf(list);
    }
}
