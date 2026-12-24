package me.aleksilassila.litematica.printer.legit;

import me.aleksilassila.litematica.printer.guides.Guide;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * One planned click.
 *
 * @param target       the schematic position that changes
 * @param hit          the crosshair result the click needs (clicked block + face)
 * @param aimPoint     where on that face to look
 * @param sneak        sneak while clicking (clicked block is interactive, or the guide asks for it)
 * @param mustNotSneak clicking only works without sneaking
 * @param slot         inventory index of the item (0-8 hotbar, 9-35 main inventory)
 * @param item         the item to hold
 */
public record PrinterPlan(Guide guide, BlockPos target, BlockHitResult hit, Vec3 aimPoint, boolean sneak,
                          boolean mustNotSneak, int slot, ItemStack item) {
    @Override
    public String toString() {
        return guide.getClass().getSimpleName() + "{target=" + target.toShortString() + ", clicked="
                + hit.getBlockPos().toShortString() + " " + hit.getDirection() + ", sneak=" + sneak
                + ", slot=" + slot + ", item=" + item.getItem() + "}";
    }
}
