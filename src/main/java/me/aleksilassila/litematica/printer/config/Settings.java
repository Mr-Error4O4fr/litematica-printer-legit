package me.aleksilassila.litematica.printer.config;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * All printer settings, without MaLiLib or Litematica classes: the printer also runs without them.
 */
public final class Settings {
    private static final List<Option<?>> ALL = new ArrayList<>();

    public static final Option<Boolean> PRINT_MODE = bool("printingMode", false);
    public static final Option<Boolean> PRINT_DEBUG = bool("printingDebug", false);
    public static final Option<Boolean> LEGIT_MODE = bool("legitMode", true);
    public static final Option<Boolean> TURBO = bool("turbo", false);
    public static final Option<Integer> PLACE_DELAY_TICKS = add(new Option<>("placeDelayTicks", 3, 1, 20));
    public static final Option<Double> PRINTING_RANGE = add(new Option<>("printingRange", 4.5, 1.0, 10.0));
    public static final Option<Double> REACH_MARGIN = add(new Option<>("reachMargin", 0.25, 0.0, 1.5));
    public static final Option<Boolean> ROTATE = bool("rotate", true);
    public static final Option<Boolean> SILENT_ROTATION = bool("silentRotation", true);
    public static final Option<Double> ROTATION_SPEED = add(new Option<>("rotationSpeed", 40.0, 5.0, 180.0));
    public static final Option<Double> ROTATION_JITTER = add(new Option<>("rotationJitter", 0.15, 0.0, 1.0));
    public static final Option<Boolean> HOTBAR_ONLY = bool("hotbarOnly", false);
    public static final Option<List<String>> EXCLUDE_BLOCKS = add(new Option<List<String>>("excludeBlocks", List.of(), 0, 0));
    public static final Option<Boolean> SHOW_SKIP_REASON = bool("showSkipReason", true);
    public static final Option<Boolean> REQUIRE_LINE_OF_SIGHT = bool("requireLineOfSight", true);
    public static final Option<Boolean> REPLACE_FLUIDS_SOURCE_BLOCKS = bool("replaceFluidSourceBlocks", true);
    public static final Option<Boolean> STRIP_LOGS = bool("stripLogs", true);
    public static final Option<Boolean> INTERACT_BLOCKS = bool("interactBlocks", true);
    public static final Option<Boolean> PRINT_IN_AIR = bool("printInAir", false);
    // Only matter with both schematic mods installed
    public static final Option<Boolean> USE_LITEMATICA = bool("useLitematica", true);
    public static final Option<Boolean> USE_BUILDPRINT = bool("useBuildPrint", true);

    // With Litematica these are Litematica's own pick block settings (not saved by the printer then)
    public static final Option<String> PICKABLE_SLOTS = add(new Option<>("pickBlockableSlots", "1,2,3,4,5", 0, 0));
    public static final Option<Boolean> AVOID_DAMAGEABLE = bool("pickBlockAvoidDamageable", true);
    public static final Option<Boolean> AVOID_TOOLS = bool("pickBlockAvoidTools", false);

    /** Shows that a key switched an option. Replaced by MaLiLib's message with Litematica. */
    static BiConsumer<Option<Boolean>, Boolean> toggleMessage = (option, value) -> { };
    /** Saves after a change the printer itself made. With Litematica, Litematica saves. */
    static Runnable onChanged = () -> { };

    private Settings() {
    }

    public static List<Option<?>> all() {
        return ALL;
    }

    /** Switches an option from a key. */
    static void toggle(Option<Boolean> option) {
        option.set(!option.get());
        toggleMessage.accept(option, option.get());
        onChanged.run();
    }

    private static Option<Boolean> bool(String name, boolean def) {
        return add(new Option<>(name, def, 0, 0));
    }

    private static <T> Option<T> add(Option<T> option) {
        ALL.add(option);
        return option;
    }
}
