package me.aleksilassila.litematica.printer.guides.placement;

import java.util.Collections;
import java.util.List;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import me.aleksilassila.litematica.printer.Printer;
import me.aleksilassila.litematica.printer.SchematicBlockState;
import me.aleksilassila.litematica.printer.config.Configs;
import me.aleksilassila.litematica.printer.guides.Guide;
import me.aleksilassila.litematica.printer.legit.PlayerSimulation;
import me.aleksilassila.litematica.printer.legit.PrinterPlan;
import me.aleksilassila.litematica.printer.mixin.BlockItemInvoker;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import fi.dy.masa.litematica.util.ItemUtils;

/**
 * Guide that clicks its neighbors to create a placement in target position.
 */
abstract public class PlacementGuide extends Guide
{
	public PlacementGuide(SchematicBlockState state)
	{
		super(state);
	}

	protected ItemStack getBlockItem(BlockState state)
	{
		// Let's use the Litematica Pick Block Cache for this.
		return ItemUtils.getItemForBlock(this.state.world, this.state.blockPos, state, true);
	}

	@Override
	protected @Nonnull List<ItemStack> getRequiredItems()
	{
		return Collections.singletonList(getBlockItem(state.targetState));
	}

	@Override
	public boolean canExecute(LocalPlayer player)
	{
        if (!super.canExecute(player))
        {
            return false;
        }

		List<ItemStack> requiredItems = getRequiredItems();
        if (requiredItems.isEmpty() || requiredItems.stream().allMatch(i -> i.is(Items.AIR)))
        {
            return false;
        }
//        if (!state.currentState.getMaterial().isReplaceable()) return false;
        return Configs.REPLACE_FLUIDS_SOURCE_BLOCKS.getBooleanValue()
                || getProperty(state.currentState, LiquidBlock.LEVEL).orElse(1) != 0;
	}

	/**
	 * Whether the block this click produces is what we want. By default it must be the target state;
	 * guides that build in several steps (log to strip later, dirt to till later, empty pot to fill later)
	 * accept their intermediate block.
	 */
	protected boolean isAcceptable(BlockState result)
	{
		return statesEqual(result, targetState);
	}

	/**
	 * What placing {@code stack} with this crosshair result would produce, computed by the same code the
	 * game uses (BlockItem.updatePlacementContext, getPlacementState, canPlace), with the planned rotation
	 * and sneak state on the player. {@code rotation == null} uses the player's real state.
	 * Null if nothing would be placed or it would end up somewhere else than the target position.
	 */
	protected @Nullable BlockState simulate(LocalPlayer player, ItemStack stack, BlockHitResult hit,
											@Nullable float[] rotation, boolean sneak)
	{
		if (rotation == null)
		{
			return simulate(player, stack, hit);
		}
		try (PlayerSimulation ignored = PlayerSimulation.of(player, rotation[0], rotation[1], sneak))
		{
			return simulate(player, stack, hit);
		}
	}

	private @Nullable BlockState simulate(LocalPlayer player, ItemStack stack, BlockHitResult hit)
	{
		BlockPlaceContext ctx = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit);
		if (!ctx.canPlace())
		{
			return null;
		}

		BlockState result;
		if (stack.getItem() instanceof BlockItem blockItem)
		{
			BlockPlaceContext updated = blockItem.updatePlacementContext(ctx);
			if (updated == null || !updated.getClickedPos().equals(state.blockPos))
			{
				return null;
			}
			result = ((BlockItemInvoker) blockItem).printer$getPlacementState(updated);
			if (result == null || !((BlockItemInvoker) blockItem).printer$canPlace(updated, result))
			{
				return null;
			}
		}
		else
		{
			// Items that place a block without being a BlockItem: fall back to the block's own rule
			if (!ctx.getClickedPos().equals(state.blockPos))
			{
				return null;
			}
			result = targetState.getBlock().getStateForPlacement(ctx);
			if (result == null || !result.canSurvive(state.world, state.blockPos))
			{
				return null;
			}
		}

		if (currentState.getBlock() instanceof LiquidBlock && !canPlaceInWater(result))
		{
			return null;
		}
		return result;
	}

	@Override
	public boolean confirm(LocalPlayer player, BlockHitResult hit, PrinterPlan plan)
	{
		ItemStack hand = player.getMainHandItem();
		if (!ItemStack.isSameItem(hand, plan.item()))
		{
			return false;
		}
		BlockState result = simulate(player, hand, hit, null, false);
		if (result == null || !isAcceptable(result))
		{
			Printer.printDebug("confirm: Ergebnis {} statt {} bei {} {} (Rotation {}/{}, Schleichen {})", result, targetState,
					hit.getLocation(), hit.getDirection(), player.getYRot(), player.getXRot(), player.isShiftKeyDown());
			return false;
		}
		return true;
	}

	@Override
	public boolean sameWithView(LocalPlayer player, BlockHitResult hit, PrinterPlan plan, float yaw, float pitch)
	{
		BlockState result = simulate(player, player.getMainHandItem(), hit, new float[]{yaw, pitch}, player.isShiftKeyDown());
		return result != null && isAcceptable(result);
	}

	protected static boolean canBeClicked(Level world, BlockPos pos)
	{
		return getOutlineShape(world, pos) != Shapes.empty()
				&& !(world.getBlockState(pos).getBlock() instanceof SignBlock); // FIXME signs
	}

	private static VoxelShape getOutlineShape(Level world, BlockPos pos)
	{
		return world.getBlockState(pos).getShape(world, pos);
	}

	public boolean isInteractive(Block block)
	{
		return reactsToClicks(block);
	}

	@SuppressWarnings("deprecation")
	private boolean canPlaceInWater(BlockState blockState)
	{
		Block block = blockState.getBlock();

		if (block instanceof LiquidBlockContainer)
		{
			return true;
		}
		else if (!(block instanceof DoorBlock) && !(blockState.getBlock() instanceof SignBlock)
				&& !blockState.is(Blocks.LADDER) && !blockState.is(Blocks.SUGAR_CANE)
				&& !blockState.is(Blocks.BUBBLE_COLUMN))
		{
            return block != Blocks.COBWEB && block != Blocks.BAMBOO_SAPLING && blockState.isSolid();
		}

		return true;
	}
}
