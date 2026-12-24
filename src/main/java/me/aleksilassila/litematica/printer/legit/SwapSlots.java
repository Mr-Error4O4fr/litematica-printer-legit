package me.aleksilassila.litematica.printer.legit;

import fi.dy.masa.litematica.config.Configs;
import fi.dy.masa.malilib.util.EquipmentUtils;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Which hotbar slots an item from the main inventory may take: Litematica's pick block settings
 * (pickBlockableSlots, pickBlockAvoidDamageable, pickBlockAvoidTools, the same rules as its private
 * InventoryUtils.canPickToSlot), and food stays too.
 */
public final class SwapSlots {
    private SwapSlots() {
    }

    public static boolean[] usable(Inventory inventory) {
        boolean[] usable = new boolean[9];
        for (String part : Configs.Generic.PICK_BLOCKABLE_SLOTS.getStringValue().split(",")) {
            try {
                int slot = Integer.parseInt(part.trim()) - 1;
                if (Inventory.isHotbarSlot(slot)) {
                    usable[slot] = mayReplace(inventory.getItem(slot));
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return usable;
    }

    private static boolean mayReplace(ItemStack stack) {
        return stack.isEmpty() || !stack.has(DataComponents.FOOD)
                && !(Configs.Generic.PICK_BLOCK_AVOID_DAMAGEABLE.getBooleanValue() && stack.isDamageableItem())
                && !(Configs.Generic.PICK_BLOCK_AVOID_TOOLS.getBooleanValue() && EquipmentUtils.isRegularTool(stack));
    }
}
