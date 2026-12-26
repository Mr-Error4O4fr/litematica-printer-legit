package me.aleksilassila.litematica.printer.schematic;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;

import java.util.ArrayList;
import java.util.List;

/** The four lines of one side of a sign, as the sign packet wants them. */
final class SignLines {
    private SignLines() {
    }

    static List<String> of(SignBlockEntity sign, SignTextSlot slot) {
        List<Component> text = sign.getText(slot).getMessages(false);
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            lines.add(i < text.size() ? text.get(i).getString() : "");
        }
        return lines;
    }
}
