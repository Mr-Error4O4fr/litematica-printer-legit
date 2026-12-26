package me.aleksilassila.litematica.printer.config;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;

/**
 * Without Litematica: {@code /printerlegit} opens the printer's settings. A client command, nothing is sent
 * to the server. Only load with Fabric's command API (BuildPrint needs the whole Fabric API anyway).
 */
public final class SettingsCommand {
    private SettingsCommand() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) ->
                dispatcher.register(ClientCommands.literal("printerlegit").executes(command -> {
                    Keys.openSettings = true;
                    return 1;
                })));
    }
}
