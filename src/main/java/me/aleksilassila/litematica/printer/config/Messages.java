package me.aleksilassila.litematica.printer.config;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Action bar messages without MaLiLib. */
final class Messages {
    private Messages() {
    }

    static void toggled(String option, boolean on) {
        var player = Minecraft.getInstance().player;
        if (player != null) {
            player.sendOverlayMessage(Component.translatable("litematica-printer.message.toggled",
                    Component.translatable("litematica-printer.config.generic.prettyName." + option),
                    on ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF));
        }
    }
}
