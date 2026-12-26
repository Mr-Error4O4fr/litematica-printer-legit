package me.aleksilassila.litematica.printer.legit;

import me.aleksilassila.litematica.printer.Printer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * The printer waits while a Tweakeroo tweak is on that was measured to spoil printing: those that
 * hold or press the use or attack key, and those that change the held item, the hand or the clicks behind the
 * printer's back. Tweakeroo has no API, so its switches are read by reflection; a tweak this version does not
 * know is left out. Only load with Tweakeroo installed.
 */
public class TweakerooGate {
    private static final String[] BLOCKING = {
            // Keep the use or attack key down (or keep pressing use): the printer would stand still without a word,
            // or Tweakeroo's clicks would place blocks where the printer happens to look
            "TWEAK_HOLD_USE", "TWEAK_HOLD_ATTACK", "TWEAK_PERIODIC_USE", "TWEAK_PERIODIC_HOLD_USE",
            // Change the held item or click the inventory around the printer's clicks (Grim: BadPacketsA,
            // BadPacketsJ, MultiActionsC)
            "TWEAK_PICK_BEFORE_PLACE", "TWEAK_HAND_RESTOCK", "TWEAK_SWAP_ALMOST_BROKEN_TOOLS",
            // Only without Tweakeroo's accurate placement protocol: extra clicks on the placed block
            "TWEAK_AFTER_CLICKER",
    };
    private static final long MESSAGE_EVERY_MILLIS = 5000;

    private final List<Object> toggles = new ArrayList<>();
    private Method isOn;
    private Method prettyName;
    private Object placementProtocol;
    private long toldAt;

    public TweakerooGate() {
        try {
            Class<?> type = Class.forName("fi.dy.masa.tweakeroo.config.FeatureToggle");
            isOn = type.getMethod("getBooleanValue");
            prettyName = type.getMethod("getPrettyName");
            Method valueOf = type.getMethod("valueOf", String.class);
            for (String name : BLOCKING) {
                try {
                    toggles.add(valueOf.invoke(null, name));
                } catch (ReflectiveOperationException e) {
                    Printer.LOGGER.warn("This Tweakeroo version has no {}, the printer does not look for it", name);
                }
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            Printer.LOGGER.warn("Can't read Tweakeroo's switches, the printer does not wait for them: {}", e.toString());
        }
        try {
            placementProtocol = Class.forName("fi.dy.masa.tweakeroo.config.Configs$Generic")
                    .getField("ACCURATE_PLACEMENT_PROTOCOL").get(null);
        } catch (ReflectiveOperationException | LinkageError e) {
            Printer.LOGGER.warn("Can't read Tweakeroo's placement protocol option: {}", e.toString());
        }
    }

    /** Whether the printer may run, given that the player wants it to. Says why not. */
    public boolean allows(LocalPlayer player) {
        try {
            for (Object toggle : toggles) {
                if (!(Boolean) isOn.invoke(toggle) || isHarmless(toggle)) {
                    continue;
                }
                if (System.currentTimeMillis() - toldAt >= MESSAGE_EVERY_MILLIS) {
                    toldAt = System.currentTimeMillis();
                    Component reason = Component.translatable("litematica-printer.message.tweakeroo_busy",
                            (String) prettyName.invoke(toggle));
                    player.sendOverlayMessage(reason);
                    Printer.printDebug("Status: {}", reason.getString());
                }
                return false;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            toggles.clear();
            Printer.LOGGER.warn("A call into Tweakeroo failed, the printer does not wait for it any more", e);
        }
        toldAt = 0;
        return true;
    }

    private boolean isHarmless(Object toggle) throws ReflectiveOperationException {
        return placementProtocol != null && ((Enum<?>) toggle).name().equals("TWEAK_AFTER_CLICKER")
                && (Boolean) placementProtocol.getClass().getMethod("getBooleanValue").invoke(placementProtocol);
    }
}
