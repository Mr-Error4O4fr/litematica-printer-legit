package me.aleksilassila.litematica.printer.legit;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import me.aleksilassila.litematica.printer.Printer;
import me.aleksilassila.litematica.printer.buildprint.BuildprintApi;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;

/**
 * With BuildPrint installed our printer stays out of its way: off where the server's BuildPrint rules forbid
 * printers, and waiting while BuildPrint itself places or breaks blocks or edits (two at once would fight over
 * the view and the clicks, its easy place would take over our clicks, and its excavator can't finish a block
 * while we turn the head). Only load with BuildPrint installed.
 * <p>
 * The excavator has no switch in BuildPrint's API, so its state is read from BuildPrint's config file, which it
 * writes as soon as the excavator is switched. The file's format is not part of the API.
 */
public class BuildprintGate {
    // Not easy break: it is on by default and only acts while the attack key is held, where the printer pauses anyway
    private static final String[] BUSY = {"printer", "assist", "editor"};
    private static final long MESSAGE_EVERY_MILLIS = 5000;
    private static final long READ_EVERY_MILLIS = 250;

    private final Path config = FabricLoader.getInstance().getConfigDir().resolve("buildprint/config.json");
    private long toldAt;
    private long lookedAt;
    private FileTime readVersion;
    private boolean excavator;
    private boolean toldUnreadable;

    /** Whether the printer may run, given that the player wants it to. Says why not. */
    public boolean allows(LocalPlayer player) {
        Component reason = null;
        if (!BuildprintApi.allows("PRINTER")) {
            reason = Component.translatable("litematica-printer.message.buildprint_forbidden");
        } else {
            for (String action : BUSY) {
                if (BuildprintApi.isOn("buildprint:" + action)) {
                    reason = Component.translatable("litematica-printer.message.buildprint_busy",
                            Component.translatable("litematica-printer.buildprint." + action));
                    break;
                }
            }
            if (reason == null && excavatorOn() && BuildprintApi.allows("EXCAVATOR")) {
                reason = Component.translatable("litematica-printer.message.buildprint_busy",
                        Component.translatable("litematica-printer.buildprint.excavator"));
            }
        }
        if (reason == null) {
            toldAt = 0;
            return true;
        }
        if (System.currentTimeMillis() - toldAt >= MESSAGE_EVERY_MILLIS) {
            toldAt = System.currentTimeMillis();
            player.sendOverlayMessage(reason);
            Printer.printDebug("Status: {}", reason.getString());
        }
        return false;
    }

    /** "excavatorMode" of BuildPrint's config, read again only after the file changed. */
    private boolean excavatorOn() {
        long now = System.currentTimeMillis();
        if (now - lookedAt < READ_EVERY_MILLIS) {
            return excavator;
        }
        lookedAt = now;
        try {
            FileTime version = Files.getLastModifiedTime(config);
            if (!version.equals(readVersion)) {
                JsonElement value = JsonParser.parseString(Files.readString(config)).getAsJsonObject().get("excavatorMode");
                excavator = value != null && value.getAsBoolean();
                readVersion = version;
                toldUnreadable = false;
            }
        } catch (NoSuchFileException e) {
            excavator = false;
            readVersion = null;
        } catch (IOException | RuntimeException e) {
            // Half written: keep the last value and read it again next time
            if (!toldUnreadable) {
                toldUnreadable = true;
                Printer.LOGGER.warn("Can't read BuildPrint's config, keeping the excavator as {}: {}", excavator ? "on" : "off", e.toString());
            }
        }
        return excavator;
    }
}
