package me.aleksilassila.litematica.printer.guides.interaction;

import me.aleksilassila.litematica.printer.BlockHelper;
import me.aleksilassila.litematica.printer.SchematicBlockState;
import me.aleksilassila.litematica.printer.legit.PrinterPlan;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nonnull;
import java.util.Arrays;
import java.util.List;

/** Turns dirt (grass block, ...) into a dirt path with a shovel. */
public class FlattenGuide extends InteractionGuide {
    public FlattenGuide(SchematicBlockState state) {
        super(state);
    }

    /** The effect comes from the item, so sneaking doesn't matter. */
    @Override
    protected boolean mustNotSneak() {
        return false;
    }

    /** The shovel does nothing on the bottom face. */
    @Override
    protected boolean faceAllowed(Direction face) {
        return face != Direction.DOWN;
    }

    @Override
    public boolean canExecute(LocalPlayer player) {
        return targetState.is(Blocks.DIRT_PATH) && currentState.is(BlockTags.TURNS_INTO_DIRT_PATH)
                && state.world.getBlockState(state.blockPos.above()).isAir() && !standsOn(player)
                && super.canExecute(player);
    }

    @Override
    public boolean confirm(LocalPlayer player, BlockHitResult hit, PrinterPlan plan) {
        return !standsOn(player) && super.confirm(player, hit, plan);
    }

    @Override
    protected @Nonnull List<ItemStack> getRequiredItems() {
        return Arrays.stream(BlockHelper.SHOVEL_ITEMS).map(ItemStack::new).toList();
    }
}
