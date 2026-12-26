package me.aleksilassila.litematica.printer.legit;

import me.aleksilassila.litematica.printer.config.Settings;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/**
 * Which hotbar slots an item from the main inventory may take: the pick block settings (pickBlockableSlots,
 * pickBlockAvoidDamageable, pickBlockAvoidTools; with Litematica its own, the same rules as its private
 * InventoryUtils.canPickToSlot), and food stays too.
 */
public final class SwapSlots {
    /** MaLiLib's notion of a tool when it is there. */
    public static Predicate<ItemStack> regularTool = stack -> stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.AXES)
            || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES);

    private SwapSlots() {
    }

    public static boolean[] usable(Inventory inventory) {
        boolean[] usable = new boolean[9];
        for (String part : Settings.PICKABLE_SLOTS.get().split(",")) {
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
                && !(Settings.AVOID_DAMAGEABLE.get() && stack.isDamageableItem())
                && !(Settings.AVOID_TOOLS.get() && regularTool.test(stack));
    }
}
