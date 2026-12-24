package me.aleksilassila.litematica.printer.legit;

import me.aleksilassila.litematica.printer.config.Configs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Blocks the printer never places or changes (option excludeBlocks). An entry is a block id ("minecraft:glass",
 * "glass") and also matches the blocks that use the same item ("torch" includes the wall torch).
 */
public final class ExcludeList {
    private ExcludeList() {
    }

    private static List<String> entries = List.of();
    private static final Set<Identifier> IDS = new HashSet<>();

    public static boolean contains(Block block) {
        List<String> current = Configs.EXCLUDE_BLOCKS.getStrings();
        if (!current.equals(entries)) {
            entries = List.copyOf(current);
            IDS.clear();
            for (String entry : entries) {
                Identifier id = Identifier.tryParse(entry.trim().toLowerCase(java.util.Locale.ROOT));
                if (id != null) {
                    IDS.add(id);
                }
            }
        }
        return !IDS.isEmpty() && (IDS.contains(BuiltInRegistries.BLOCK.getKey(block))
                || IDS.contains(BuiltInRegistries.ITEM.getKey(block.asItem())));
    }

    /** The wanted block is excluded, or the one standing there (it would be clicked). */
    public static boolean excludes(BlockState target, BlockState current) {
        return contains(target.getBlock()) || !current.canBeReplaced() && contains(current.getBlock());
    }

    /** Intermediate blocks count too (the unstripped log, the dirt for farmland, the empty flower pot). */
    public static boolean places(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item && contains(item.getBlock());
    }
}
