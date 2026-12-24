package me.aleksilassila.litematica.printer.legit;

import me.aleksilassila.litematica.printer.config.Configs;
import net.minecraft.client.player.LocalPlayer;

/**
 * Effective settings. Legit mode is the default; switching it off ("fast mode") only drops the human
 * limits (smooth rotation, reach margin, line of sight, air placement). The packet order stays vanilla.
 */
public final class PrintSettings {
    private PrintSettings() {
    }

    public static boolean legit() {
        return Configs.LEGIT_MODE.getBooleanValue();
    }

    /** Margin kept while standing still: Grim measures to the nearest point of the clicked block, never further than the click. */
    private static final double STANDING_MARGIN = 0.05;

    /**
     * Reach measured from the eye to the clicked point. Never more than the player's interaction range.
     * The full reachMargin is only needed while moving (the position Grim checks is the one after the tick).
     */
    public static double reach(LocalPlayer player) {
        double reach = Math.min(Configs.PRINTING_RANGE.getDoubleValue(), player.blockInteractionRange());
        if (!legit()) {
            return reach;
        }
        boolean moving = player.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4 || !player.onGround();
        double margin = Configs.REACH_MARGIN.getDoubleValue();
        return reach - (moving ? margin : Math.min(margin, STANDING_MARGIN));
    }

    public static boolean lineOfSight() {
        return legit() || Configs.REQUIRE_LINE_OF_SIGHT.getBooleanValue();
    }

    /** Clicking the air block itself. Grim's AirLiquidPlace always rejects that, so never in legit mode. */
    public static boolean airPlace() {
        return !legit() && Configs.PRINT_IN_AIR.getBooleanValue();
    }

    /** Off: the printer never turns the camera and only uses what the crosshair already points at. */
    public static boolean autoRotate() {
        return Configs.ROTATE.getBooleanValue();
    }

    /** Only the head turns for the server and others; the camera on screen follows only the mouse. */
    public static boolean silentRotation() {
        return Configs.SILENT_ROTATION.getBooleanValue();
    }

    /** As fast as Grim allows (one click per tick): the head jumps to the next aim point, no click delay. */
    public static boolean turbo() {
        return Configs.TURBO.getBooleanValue();
    }

    public static boolean smoothRotation() {
        return legit() && !turbo();
    }

    public static boolean hotbarOnly() {
        return Configs.HOTBAR_ONLY.getBooleanValue();
    }

    public static int placeDelayTicks() {
        return turbo() ? 1 : Math.max(1, Configs.PLACE_DELAY_TICKS.getIntegerValue());
    }
}
