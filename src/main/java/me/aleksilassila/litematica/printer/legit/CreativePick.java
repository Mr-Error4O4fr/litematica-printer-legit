package me.aleksilassila.litematica.printer.legit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Creative mode: put the item into the hand like MinecraftClient#doItemPick did (unchanged from upstream). */
final class CreativePick {
    private CreativePick() {
    }

    static void pick(Minecraft mc, LocalPlayer player, ItemStack stack) {
        Inventory inventory = player.getInventory();
        int slot = inventory.findSlotMatchingItem(stack);

        if (Inventory.isHotbarSlot(slot)) {
            inventory.setSelectedSlot(slot);
        } else if (slot == -1) {
            inventory.setSelectedSlot(inventory.getSuitableHotbarSlot());
            if (!inventory.getNonEquipmentItems().get(inventory.getSelectedSlot()).isEmpty()) {
                int empty = inventory.getFreeSlot();
                if (empty != -1) {
                    inventory.getNonEquipmentItems().set(empty, inventory.getNonEquipmentItems().get(inventory.getSelectedSlot()));
                }
            }
            inventory.getNonEquipmentItems().set(inventory.getSelectedSlot(), stack);
        } else {
            inventory.pickSlot(slot);
        }
        if (mc.gameMode != null) {
            mc.gameMode.handleCreativeModeItemAdd(player.getItemInHand(InteractionHand.MAIN_HAND), 36 + inventory.getSelectedSlot());
        }
    }
}
