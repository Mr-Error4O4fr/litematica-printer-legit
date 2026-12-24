package me.aleksilassila.litematica.printer.guides.interaction;

import java.util.Arrays;
import java.util.List;
import javax.annotation.Nonnull;
import me.aleksilassila.litematica.printer.BlockHelper;
import me.aleksilassila.litematica.printer.SchematicBlockState;
import me.aleksilassila.litematica.printer.guides.placement.FarmlandGuide;
import me.aleksilassila.litematica.printer.legit.PrinterPlan;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;

public class TillingGuide extends InteractionGuide
{
	public TillingGuide(SchematicBlockState state)
	{
		super(state);
	}

	/** The effect comes from the item, so sneaking doesn't matter. */
	@Override
	protected boolean mustNotSneak()
	{
		return false;
	}

	/** HoeItem.useOn does nothing on the bottom face. */
	@Override
	protected boolean faceAllowed(Direction face)
	{
		return face != Direction.DOWN;
	}

	@Override
	public boolean canExecute(LocalPlayer player)
	{
        if (standsOn(player) || !super.canExecute(player))
        {
            return false;
        }

		return Arrays.stream(FarmlandGuide.TILLABLE_BLOCKS).anyMatch(b -> b == currentState.getBlock());
	}

	@Override
	public boolean confirm(LocalPlayer player, BlockHitResult hit, PrinterPlan plan)
	{
		return !standsOn(player) && super.confirm(player, hit, plan);
	}

	@Override
	protected @Nonnull List<ItemStack> getRequiredItems()
	{
		return Arrays.stream(BlockHelper.HOE_ITEMS).map(ItemStack::new).toList();
	}
}
