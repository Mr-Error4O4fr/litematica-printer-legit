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
    public static final ConfigBoolean PRINT_MODE = new ConfigBoolean("printingMode", Settings.PRINT_MODE.def).apply(GENERIC_KEY);
    public static final ConfigBoolean PRINT_DEBUG = new ConfigBoolean("printingDebug", Settings.PRINT_DEBUG.def).apply(GENERIC_KEY);
    public static final ConfigBoolean LEGIT_MODE = new ConfigBoolean("legitMode", Settings.LEGIT_MODE.def).apply(GENERIC_KEY);
    public static final ConfigBoolean TURBO = new ConfigBoolean("turbo", Settings.TURBO.def).apply(GENERIC_KEY);
    public static final ConfigInteger PLACE_DELAY_TICKS = new ConfigInteger("placeDelayTicks", Settings.PLACE_DELAY_TICKS.def, (int) Settings.PLACE_DELAY_TICKS.min, (int) Settings.PLACE_DELAY_TICKS.max).apply(GENERIC_KEY);
    public static final ConfigDouble PRINTING_RANGE = new ConfigDouble("printingRange", Settings.PRINTING_RANGE.def, Settings.PRINTING_RANGE.min, Settings.PRINTING_RANGE.max).apply(GENERIC_KEY);
    public static final ConfigDouble REACH_MARGIN = new ConfigDouble("reachMargin", Settings.REACH_MARGIN.def, Settings.REACH_MARGIN.min, Settings.REACH_MARGIN.max).apply(GENERIC_KEY);
    public static final ConfigBoolean ROTATE = new ConfigBoolean("rotate", Settings.ROTATE.def).apply(GENERIC_KEY);
    public static final ConfigBoolean SILENT_ROTATION = new ConfigBoolean("silentRotation", Settings.SILENT_ROTATION.def).apply(GENERIC_KEY);
    public static final ConfigDouble ROTATION_SPEED = new ConfigDouble("rotationSpeed", Settings.ROTATION_SPEED.def, Settings.ROTATION_SPEED.min, Settings.ROTATION_SPEED.max).apply(GENERIC_KEY);
    public static final ConfigDouble ROTATION_JITTER = new ConfigDouble("rotationJitter", Settings.ROTATION_JITTER.def, Settings.ROTATION_JITTER.min, Settings.ROTATION_JITTER.max).apply(GENERIC_KEY);
    public static final ConfigBoolean HOTBAR_ONLY = new ConfigBoolean("hotbarOnly", Settings.HOTBAR_ONLY.def).apply(GENERIC_KEY);
    public static final ConfigStringList EXCLUDE_BLOCKS = new ConfigStringList("excludeBlocks", ImmutableList.copyOf(Settings.EXCLUDE_BLOCKS.def)).apply(GENERIC_KEY);
    public static final ConfigBoolean SHOW_SKIP_REASON = new ConfigBoolean("showSkipReason", Settings.SHOW_SKIP_REASON.def).apply(GENERIC_KEY);
    public static final ConfigBoolean REQUIRE_LINE_OF_SIGHT = new ConfigBoolean("requireLineOfSight", Settings.REQUIRE_LINE_OF_SIGHT.def).apply(GENERIC_KEY);
    public static final ConfigBoolean REPLACE_FLUIDS_SOURCE_BLOCKS = new ConfigBoolean("replaceFluidSourceBlocks", Settings.REPLACE_FLUIDS_SOURCE_BLOCKS.def).apply(GENERIC_KEY);
    public static final ConfigBoolean STRIP_LOGS = new ConfigBoolean("stripLogs", Settings.STRIP_LOGS.def).apply(GENERIC_KEY);
    public static final ConfigBoolean INTERACT_BLOCKS = new ConfigBoolean("interactBlocks", Settings.INTERACT_BLOCKS.def).apply(GENERIC_KEY);
    public static final ConfigBoolean PRINT_IN_AIR = new ConfigBoolean("printInAir", Settings.PRINT_IN_AIR.def).apply(GENERIC_KEY);
    public static final ConfigBoolean USE_LITEMATICA = new ConfigBoolean("useLitematica", Settings.USE_LITEMATICA.def).apply(GENERIC_KEY);
    public static final ConfigBoolean USE_BUILDPRINT = new ConfigBoolean("useBuildPrint", Settings.USE_BUILDPRINT.def).apply(GENERIC_KEY);

    /** The printer's own options, in menu order. */
    public static List<IConfigBase> printerOptions() {
        return List.of(PRINT_MODE, PRINT_DEBUG, LEGIT_MODE, TURBO,
                PLACE_DELAY_TICKS, PRINTING_RANGE, REACH_MARGIN, ROTATE,
                SILENT_ROTATION, ROTATION_SPEED, ROTATION_JITTER, HOTBAR_ONLY,
                EXCLUDE_BLOCKS, SHOW_SKIP_REASON, REQUIRE_LINE_OF_SIGHT, REPLACE_FLUIDS_SOURCE_BLOCKS,
                STRIP_LOGS, INTERACT_BLOCKS, PRINT_IN_AIR,
                USE_LITEMATICA, USE_BUILDPRINT);
    }

    /** Litematica's Generic tab: its options, then the printer's. */
    public static ImmutableList<IConfigBase> getConfigList() {
        List<IConfigBase> list = new java.util.ArrayList<>(fi.dy.masa.litematica.config.Configs.Generic.OPTIONS);
        list.addAll(printerOptions());
        return ImmutableList.copyOf(list);
    }
}
