package me.aleksilassila.litematica.printer.buildprint;

import me.aleksilassila.litematica.printer.Printer;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.Map;

/**
 * BuildPrint's public API for other mods (package {@code com.buildprint.api}), called by reflection: nothing to
 * compile against, and only BuildPrint's own documented calls are used. Only load this class with BuildPrint
 * installed. If a call is missing or fails, the whole connection switches off with one log line.
 */
public final class BuildprintApi {
    private static final Method PLACEMENTS_AVAILABLE;
    private static final Method IDS;
    private static final Method VISIBLE;
    private static final Method DIMENSION;
    private static final Method BOUNDS;
    private static final Method VERSION;
    private static final Method LAYERS;
    private static final Method EXPECTED_IN;
    private static final Method SNAPSHOT;
    private static final Method ORIGIN;
    private static final Method ALLOWS;
    private static final Method IS_ON;
    private static boolean working;

    static {
        Method[] found = new Method[12];
        try {
            Class<?> placements = Class.forName("com.buildprint.api.BuildprintPlacements");
            Class<?> rules = Class.forName("com.buildprint.api.BuildprintRules");
            Class<?> actions = Class.forName("com.buildprint.api.BuildprintActions");
            found[0] = placements.getMethod("isAvailable");
            found[1] = placements.getMethod("ids");
            found[2] = placements.getMethod("visible", int.class);
            found[3] = placements.getMethod("dimension", int.class);
            found[4] = placements.getMethod("bounds", int.class);
            found[5] = placements.getMethod("version", int.class);
            found[6] = placements.getMethod("layers", int.class);
            found[7] = placements.getMethod("expectedIn", int.class, int.class, int.class, int.class);
            found[8] = placements.getMethod("snapshot", int.class);
            found[9] = placements.getMethod("origin", int.class);
            found[10] = rules.getMethod("allows", String.class);
            found[11] = actions.getMethod("isOn", String.class);
            working = true;
        } catch (ReflectiveOperationException | LinkageError e) {
            Printer.LOGGER.warn("This BuildPrint version lacks part of the API the printer needs, not using it: {}", e.toString());
        }
        PLACEMENTS_AVAILABLE = found[0];
        IDS = found[1];
        VISIBLE = found[2];
        DIMENSION = found[3];
        BOUNDS = found[4];
        VERSION = found[5];
        LAYERS = found[6];
        EXPECTED_IN = found[7];
        SNAPSHOT = found[8];
        ORIGIN = found[9];
        ALLOWS = found[10];
        IS_ON = found[11];
    }

    private BuildprintApi() {
    }

    private static @Nullable Object call(Method method, Object... args) {
        if (!working) {
            return null;
        }
        try {
            return method.invoke(null, args);
        } catch (ReflectiveOperationException | RuntimeException e) {
            working = false;
            Printer.LOGGER.warn("A call into BuildPrint failed, not using it any more", e);
            return null;
        }
    }

    public static boolean isAvailable() {
        return Boolean.TRUE.equals(call(PLACEMENTS_AVAILABLE));
    }

    public static int[] ids() {
        return call(IDS) instanceof int[] ids ? ids : new int[0];
    }

    public static boolean visible(int id) {
        return Boolean.TRUE.equals(call(VISIBLE, id));
    }

    public static @Nullable String dimension(int id) {
        return (String) call(DIMENSION, id);
    }

    /** {minX, minY, minZ, maxX, maxY, maxZ} in the world, inclusive, or null. */
    public static @Nullable int[] bounds(int id) {
        return call(BOUNDS, id) instanceof int[] bounds && bounds.length == 6 ? bounds : null;
    }

    public static int version(int id) {
        return call(VERSION, id) instanceof Integer version ? version : -1;
    }

    /** The layer view: on, axis, from, to. */
    public static @Nullable Map<?, ?> layers(int id) {
        return call(LAYERS, id) instanceof Map<?, ?> layers ? layers : null;
    }

    /** The wanted block state of one build as text, turned like the build, or null. */
    public static @Nullable String expectedIn(int id, int x, int y, int z) {
        return (String) call(EXPECTED_IN, id, x, y, z);
    }

    /** The whole blueprint as plain data, before turning. */
    public static @Nullable Map<?, ?> snapshot(int id) {
        return call(SNAPSHOT, id) instanceof Map<?, ?> snapshot ? snapshot : null;
    }

    public static @Nullable int[] origin(int id) {
        return call(ORIGIN, id) instanceof int[] origin ? origin : null;
    }

    /** Whether the server (VoxelSprout Policy) allows a feature; true when unknown. */
    public static boolean allows(String feature) {
        return !Boolean.FALSE.equals(call(ALLOWS, feature));
    }

    /** Whether one of BuildPrint's switches is on. */
    public static boolean isOn(String action) {
        return Boolean.TRUE.equals(call(IS_ON, action));
    }
}
