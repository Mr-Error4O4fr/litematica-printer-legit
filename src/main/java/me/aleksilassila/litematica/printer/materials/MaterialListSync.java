package me.aleksilassila.litematica.printer.materials;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.materials.MaterialCache;
import fi.dy.masa.litematica.materials.MaterialListBase;
import fi.dy.masa.litematica.materials.MaterialListEntry;
import fi.dy.masa.litematica.materials.MaterialListPlacement;
import fi.dy.masa.litematica.materials.MaterialListSchematic;
import fi.dy.masa.litematica.materials.MaterialListUtils;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import fi.dy.masa.malilib.util.data.ItemType;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import me.aleksilassila.litematica.printer.Printer;
import me.aleksilassila.litematica.printer.mixin.BlockStatePredictionHandlerAccessor;
import me.aleksilassila.litematica.printer.mixin.ClientLevelAccessor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CoralPlantBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Keeps Litematica's material list counting down while printing: the list is a snapshot that Litematica
 * only recomputes on request. The idea and the state-to-item mapping come from MaterialListSync by
 * CNGM222 (pull request #49 of sakura-ryoko/litematica-printer, AGPL-3.0). Here a block is only counted
 * once the server has confirmed it, not on the client's prediction.
 */
public class MaterialListSync {
    /** A click the server never answers with the wanted block (refused, dropped, more clicks missing). */
    private static final int TIMEOUT_TICKS = 200;

    /** Set by the world (neighbours, redstone, growth), not by a click: the item is used up either way. */
    private static final Set<Property<?>> SET_BY_THE_WORLD = Set.of(
            BlockStateProperties.POWER, BlockStateProperties.POWERED, BlockStateProperties.LIT,
            BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH,
            BlockStateProperties.WEST, BlockStateProperties.UP, BlockStateProperties.NORTH_WALL,
            BlockStateProperties.EAST_WALL, BlockStateProperties.SOUTH_WALL, BlockStateProperties.WEST_WALL,
            BlockStateProperties.NORTH_REDSTONE, BlockStateProperties.EAST_REDSTONE,
            BlockStateProperties.SOUTH_REDSTONE, BlockStateProperties.WEST_REDSTONE,
            BlockStateProperties.STAIRS_SHAPE, BlockStateProperties.CHEST_TYPE, BlockStateProperties.ATTACHED,
            BlockStateProperties.DISTANCE, BlockStateProperties.STABILITY_DISTANCE, BlockStateProperties.BOTTOM,
            BlockStateProperties.PERSISTENT, BlockStateProperties.NOTEBLOCK_INSTRUMENT, BlockStateProperties.SNOWY,
            PointedDripstoneBlock.THICKNESS, BlockStateProperties.STAGE, BlockStateProperties.AGE_15,
            BlockStateProperties.AGE_1, BlockStateProperties.BAMBOO_LEAVES);

    private record Pending(BlockState target, boolean wasMismatched, int tick) {
    }

    private final Map<BlockPos, Pending> pending = new HashMap<>();
    /** Positions already taken off the list, so a block broken and placed again isn't taken off twice. */
    private final Set<BlockPos> counted = new HashSet<>();
    /** The entries this class wrote last; other ones mean the list was counted anew. */
    private List<MaterialListEntry> written;

    /** A click of the printer for this position; {@code before} is what stood there. */
    public void onClicked(BlockPos pos, BlockState before, int tick) {
        WorldSchematic schematic = SchematicWorldHandler.getSchematicWorld();
        if (schematic == null) {
            return;
        }
        Pending earlier = pending.get(pos);
        // Several clicks (dirt, then shovel): mismatched is what stood there before the first one
        boolean wasMismatched = earlier != null ? earlier.wasMismatched() : !before.isAir();
        pending.put(pos.immutable(), new Pending(schematic.getBlockState(pos), wasMismatched, tick));
    }

    public void tick(LocalPlayer player, int tick) {
        if (pending.isEmpty() || !(player.level() instanceof ClientLevel level)) {
            return;
        }
        var unanswered = ((BlockStatePredictionHandlerAccessor) ((ClientLevelAccessor) level)
                .printer$getPredictionHandler()).printer$getServerVerifiedStates();
        for (var it = pending.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            BlockPos pos = entry.getKey();
            Pending click = entry.getValue();
            if (tick - click.tick() > TIMEOUT_TICKS) {
                it.remove();
            } else if (!unanswered.containsKey(pos.asLong()) && isBuilt(level.getBlockState(pos), click.target())) {
                // No open prediction: what the client shows here is what the server sent
                it.remove();
                count(player, pos, click);
            }
        }
    }

    /** The printer's notion of a finished block: waterlogging and what the world sets don't count. */
    private static boolean isBuilt(BlockState state, BlockState target) {
        if (state.getBlock() != target.getBlock()) {
            return false;
        }
        // Vines and lichen: every face is its own click and its own item
        boolean faces = target.getBlock() instanceof MultifaceBlock || target.getBlock() instanceof VineBlock;
        for (Property<?> property : target.getProperties()) {
            if (property == BlockStateProperties.WATERLOGGED && !(target.getBlock() instanceof CoralPlantBlock)) {
                continue;
            }
            // Except where a click sets them: candles and campfires are lit, levers are pulled
            boolean clicked = property == BlockStateProperties.LIT
                    ? target.getBlock() instanceof AbstractCandleBlock || target.getBlock() instanceof CampfireBlock
                    : property == BlockStateProperties.POWERED && target.getBlock() instanceof LeverBlock;
            if (!clicked && !faces && SET_BY_THE_WORLD.contains(property)) {
                continue;
            }
            if (!state.getValue(property).equals(target.getValue(property))) {
                return false;
            }
        }
        return true;
    }

    private void count(LocalPlayer player, BlockPos pos, Pending click) {
        MaterialListBase list = DataManager.getMaterialList();
        // The other kinds (area analyzer) count what is in the world, not what is still to build
        if (!(list instanceof MaterialListPlacement || list instanceof MaterialListSchematic)) {
            return;
        }
        List<MaterialListEntry> entries = list.getMaterialsAll();
        if (entries != written) {
            counted.clear();
        }
        if (!counted.add(pos)) {
            return;
        }

        Object2IntOpenHashMap<ItemType> items = itemsFor(click.target());
        List<MaterialListEntry> updated = new ArrayList<>(entries.size());
        boolean changed = false;
        for (MaterialListEntry entry : entries) {
            int amount = items.getInt(new ItemType(entry.getStack(), true, false));
            if (amount <= 0) {
                updated.add(entry);
                continue;
            }
            int missing = Math.max(0, entry.getCountMissing() - amount);
            int mismatched = click.wasMismatched()
                    ? Math.max(0, entry.getCountMismatched() - amount) : entry.getCountMismatched();
            updated.add(new MaterialListEntry(entry.getStack(), entry.getCountTotal(), missing, mismatched,
                    entry.getCountAvailable()));
            changed = true;
            Printer.printDebug("Materialliste: {} bei {} bestaetigt, {} fehlen noch", entry.getStack().getItem(),
                    pos.toShortString(), missing);
        }
        if (changed) {
            MaterialListUtils.updateAvailableCounts(updated, player);
            list.setMaterialListEntries(updated);
        }
        written = list.getMaterialsAll();
    }

    /** Like MaterialListUtils.convertStatesToStacks(), so that exactly what was counted is taken off. */
    private static Object2IntOpenHashMap<ItemType> itemsFor(BlockState state) {
        Object2IntOpenHashMap<ItemType> items = new Object2IntOpenHashMap<>();
        MaterialCache cache = MaterialCache.getInstance();
        if (state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED)) {
            items.addTo(new ItemType(new ItemStack(Items.WATER_BUCKET), true, false), 1);
            state = state.setValue(BlockStateProperties.WATERLOGGED, false);
        }
        List<ItemStack> stacks = cache.requiresMultipleItems(state)
                ? cache.getItems(state) : List.of(cache.getRequiredBuildItemForState(state));
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) {
                items.addTo(new ItemType(stack, true, false), stack.getCount());
            }
        }
        return items;
    }
}
