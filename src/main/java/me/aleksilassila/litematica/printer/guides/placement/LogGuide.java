package me.aleksilassila.litematica.printer.guides.placement;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nonnull;
import me.aleksilassila.litematica.printer.BlockHelper;
import me.aleksilassila.litematica.printer.SchematicBlockState;
import me.aleksilassila.litematica.printer.config.Configs;
import me.aleksilassila.litematica.printer.legit.PrintSettings;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;

public class LogGuide extends GeneralPlacementGuide
{
	public LogGuide(SchematicBlockState state)
	{
		super(state);
	}

	@Override
	protected List<Direction> getPossibleSides()
	{
		if (targetState.hasProperty(RotatedPillarBlock.AXIS))
		{
			Direction.Axis axis = targetState.getValue(RotatedPillarBlock.AXIS);
			return Arrays.stream(Direction.values()).filter(d -> d.getAxis() == axis).toList();
		}

		return new ArrayList<>();
	}

	@Override
	protected @Nonnull List<ItemStack> getRequiredItems()
	{
		for (Block log : BlockHelper.STRIPPED_BLOCKS.keySet())
		{
			if (targetState.getBlock() == BlockHelper.STRIPPED_BLOCKS.get(log))
			{
				return Collections.singletonList(new ItemStack(log));
			}
		}

		return super.getRequiredItems();
	}

	/** First step: the unstripped log with the right axis, LogStrippingGuide strips it afterwards. */
	@Override
	protected boolean isAcceptable(BlockState result)
	{
		for (Block log : BlockHelper.STRIPPED_BLOCKS.keySet())
		{
			if (targetState.getBlock() == BlockHelper.STRIPPED_BLOCKS.get(log) && result.is(log))
			{
				return getProperty(result, RotatedPillarBlock.AXIS).equals(getProperty(targetState, RotatedPillarBlock.AXIS));
			}
		}
		return super.isAcceptable(result);
	}

	@Override
	public boolean canExecute(LocalPlayer player)
	{
        // Only a fallback: needs someone to strip it afterwards, and creative has the stripped block anyway
        if (!Configs.STRIP_LOGS.getBooleanValue() || !Configs.INTERACT_BLOCKS.getBooleanValue()
                || player.getAbilities().instabuild)
        {
            return false;
        }

		if (BlockHelper.STRIPPED_BLOCKS.containsValue(targetState.getBlock())
				&& !carries(player, getBlockItem(targetState).getItem())
				&& Arrays.stream(BlockHelper.AXE_ITEMS).anyMatch(axe -> carries(player, axe)))
		{
			return super.canExecute(player);
		}

		return false;
	}

	/** In the inventory, or in the hotbar when only that may be used. */
	private boolean carries(LocalPlayer player, Item item)
	{
		int slot = getSlotWithItem(player, new ItemStack(item));
		return slot != -1 && (slot < 9 || !PrintSettings.hotbarOnly());
	}
}
