package me.aleksilassila.litematica.printer.guides;

import me.aleksilassila.litematica.printer.SchematicBlockState;
import me.aleksilassila.litematica.printer.implementation.BlockHelperImpl;
import me.aleksilassila.litematica.printer.legit.PlanRequest;
import me.aleksilassila.litematica.printer.legit.PrinterPlan;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CoralPlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

abstract public class Guide extends BlockHelperImpl {
    protected final SchematicBlockState state;
    protected final BlockState currentState;
    protected final BlockState targetState;

    public Guide(SchematicBlockState state) {
        this.state = state;
        this.currentState = state.currentState;
        this.targetState = state.targetState;
    }

    /** Set while {@link #missingItem} asks whether this guide would fit if the item were there. */
    private boolean assumeItem;

    protected boolean playerHasRightItem(LocalPlayer player) {
        return assumeItem || getRequiredItemStackSlot(player) != -1;
    }

    /** The item that alone keeps {@link #canExecute} from passing, or null. */
    public @Nullable Item missingItem(LocalPlayer player) {
        if (playerHasRightItem(player)) {
            return null;
        }
        assumeItem = true;
        try {
            if (!canExecute(player)) {
                return null;
            }
        } finally {
            assumeItem = false;
        }
        Item missing = null; // tool lists go from best to worst: name the simplest one
        for (ItemStack stack : getRequiredItems()) {
            if (!stack.isEmpty()) {
                missing = stack.getItem();
            }
        }
        return missing;
    }

    protected int getSlotWithItem(LocalPlayer player, ItemStack itemStack) {
        Inventory inventory = player.getInventory();

        for (int i = 0; i < inventory.getNonEquipmentItems().size(); ++i) {
            if (itemStack.isEmpty() && inventory.getNonEquipmentItems().get(i).is(itemStack.getItem())) {
                return i;
            }
            if (!inventory.getNonEquipmentItems().get(i).isEmpty() && ItemStack.isSameItem(inventory.getNonEquipmentItems().get(i), itemStack)) {
                return i;
            }
        }

        return -1;
    }

    protected int getRequiredItemStackSlot(LocalPlayer player) {
        if (player.getAbilities().instabuild) {
            return player.getInventory().getSelectedSlot();
        }

        Optional<ItemStack> requiredItem = getRequiredItem(player);
        return requiredItem.map(itemStack -> getSlotWithItem(player, itemStack)).orElse(-1);
    }

    public boolean canExecute(LocalPlayer player) {
        if (!playerHasRightItem(player)) {
            return false;
        }

        BlockState targetState = state.targetState;
        BlockState currentState = state.currentState;

        return !statesEqual(targetState, currentState);
    }

    /**
     * Plans the click from where the player is now, or returns null (the reason goes into {@code request}).
     * Only called when {@link #canExecute} passed.
     */
    public @Nullable PrinterPlan plan(LocalPlayer player, PlanRequest request) {
        return null;
    }

    /** Last check right before the click, with the real crosshair result and the player's real state. */
    public boolean confirm(LocalPlayer player, BlockHitResult hit, PrinterPlan plan) {
        return true;
    }

    /** Whether this click still gives the wanted block with another view (yaw, pitch). */
    public boolean sameWithView(LocalPlayer player, BlockHitResult hit, PrinterPlan plan, float yaw, float pitch) {
        return true;
    }

    abstract protected @Nonnull List<ItemStack> getRequiredItems();

    /**
     * Returns the first required item that the player has access to,
     * or empty if the items are inaccessible.
     */
    protected Optional<ItemStack> getRequiredItem(LocalPlayer player) {
        List<ItemStack> requiredItems = getRequiredItems();

        for (ItemStack requiredItem : requiredItems) {
            if (player.getAbilities().instabuild) {
                return Optional.of(requiredItem);
            }

            int slot = getSlotWithItem(player, requiredItem);
            if (slot > -1) {
                return Optional.of(requiredItem);
            }
        }

        return Optional.empty();
    }

    protected boolean statesEqualIgnoreProperties(BlockState state1, BlockState state2,
                                                  Property<?>... propertiesToIgnore) {
        if (state1.getBlock() != state2.getBlock()) {
            return false;
        }

        loop:
        for (Property<?> property : state1.getProperties()) {
            if (property == BlockStateProperties.WATERLOGGED && !(state1.getBlock() instanceof CoralPlantBlock)) {
                continue;
            }
            // Signal strength is set by the world (daylight, redstone), never by the player
            if (property == BlockStateProperties.POWER) {
                continue;
            }

            for (Property<?> ignoredProperty : propertiesToIgnore) {
                if (property == ignoredProperty) {
                    continue loop;
                }
            }

            try {
                if (!state1.getValue(property).equals(state2.getValue(property))) {
                    return false;
                }
            } catch (Exception e) {
                return false;
            }
        }

        return true;
    }

    protected static <T extends Comparable<T>> Optional<T> getProperty(BlockState blockState, Property<T> property) {
        if (blockState.hasProperty(property)) {
            return Optional.of(blockState.getValue(property));
        }
        return Optional.empty();
    }

    /**
     * Returns true if
     */
    protected boolean statesEqual(BlockState state1, BlockState state2) {
        return statesEqualIgnoreProperties(state1, state2);
    }

    public boolean skipOtherGuides() {
        return false;
    }
}
