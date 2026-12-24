package me.aleksilassila.litematica.printer.legit;

import me.aleksilassila.litematica.printer.Printer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/**
 * A server can switch the printer off with a scoreboard team of this name ({@code /team add
 * no_litematica_printer}, empty is enough). Vanilla sends every team to every player, so this only reads
 * what the client already has and sends nothing. Our own convention, not a standard.
 */
public class ServerSwitch {
    public static final String TEAM = "no_litematica_printer";

    private boolean told;

    /** Whether the printer may run, given that the player {@code wanted} it to. Tells the player once if not. */
    public boolean allows(LocalPlayer player, boolean wanted) {
        if (!wanted || player.level().getScoreboard().getPlayerTeam(TEAM) == null) {
            told = false;
            return wanted;
        }
        if (!told) {
            told = true;
            Printer.LOGGER.info("Printer off: the server has the team {}", TEAM);
            player.sendSystemMessage(Component.translatable("litematica-printer.message.server_disabled", TEAM));
        }
        return false;
    }
}
