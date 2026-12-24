package me.aleksilassila.litematica.printer.guides.placement;

import java.util.Collections;
import java.util.List;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import me.aleksilassila.litematica.printer.BlockHelper;
import me.aleksilassila.litematica.printer.Printer;
import me.aleksilassila.litematica.printer.SchematicBlockState;
import me.aleksilassila.litematica.printer.config.Configs;
import me.aleksilassila.litematica.printer.guides.Guide;
import me.aleksilassila.litematica.printer.legit.PlayerSimulation;
import me.aleksilassila.litematica.printer.legit.PrinterPlan;
import me.aleksilassila.litematica.printer.mixin.BlockItemInvoker;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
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

	/** A block that is already there can only be added to by its own item (slab, candle, snow, eggs, vines). */
	public boolean canAddHere()
	{
		return currentState.canBeReplaced() || currentState.getBlock() == targetState.getBlock()
				&& BlockHelper.takesMoreOfItsItem(currentState.getBlock());
	}

	@Override
	public @Nullable Item missingItem(LocalPlayer player)
	{
		return canAddHere() ? super.missingItem(player) : null;
	}

	@Override
	protected @Nonnull List<ItemStack> getRequiredItems()
	{
		return Collections.singletonList(getBlockItem(state.targetState));
	}

	@Override
	public boolean canExecute(LocalPlayer player)
	{
		// A block is already there and its own item can't add to it: no placement would help, so don't
		// simulate it again and again (e.g. a placed furnace that the schematic has lit)
		if (!canAddHere())
		{
			return false;
		}

        if (!super.canExecute(player))
        {
            return false;
        }

		// Live coral without water next to it dies right away: wait until there is water
		if (BlockHelper.isLiveCoralPlant(targetState.getBlock()) && !hasWater(state.world, state.blockPos))
		{
			return false;
		}

		// No buckets: they pour along their own ray, into slabs and stairs too, and lava starts fires
		if (targetState.getBlock() instanceof LiquidBlock || targetState.getBlock() instanceof BubbleColumnBlock)
		{
			return false;
		}

		List<ItemStack> requiredItems = getRequiredItems();
        if (requiredItems.isEmpty() || requiredItems.stream().allMatch(i -> i.is(Items.AIR)))
        {
            return false;
        }
		// Lily pads and frogspawn go on water by their own ray: a click on a block would be repeated forever
		if (requiredItems.stream().anyMatch(i -> i.is(Items.LILY_PAD) || i.is(Items.FROGSPAWN)))
		{
			return false;
		}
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

	/** Water at this position or next to it, the same places vanilla coral looks at. */
	private static boolean hasWater(Level world, BlockPos pos)
	{
		if (world.getFluidState(pos).is(FluidTags.WATER))
		{
			return true;
		}
		for (Direction direction : Direction.values())
		{
			if (world.getFluidState(pos.relative(direction)).is(FluidTags.WATER))
			{
				return true;
			}
		}
		return false;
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
