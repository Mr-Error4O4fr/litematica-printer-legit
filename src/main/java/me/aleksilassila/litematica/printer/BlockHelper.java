package me.aleksilassila.litematica.printer;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.google.common.collect.ImmutableMap;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;

abstract public class BlockHelper
{
	public static List<Class<?>> interactiveBlocks = new ArrayList<>(Arrays.asList(
			AbstractChestBlock.class, AbstractFurnaceBlock.class, CraftingTableBlock.class,
			LeverBlock.class,
			DoorBlock.class, TrapDoorBlock.class, BedBlock.class, RedstoneWireBlock.class,
			ScaffoldingBlock.class,
			HopperBlock.class, EnchantingTableBlock.class, NoteBlock.class, JukeboxBlock.class,
			CakeBlock.class,
			FenceGateBlock.class, BrewingStandBlock.class, DragonEggBlock.class, CommandBlock.class,
			BeaconBlock.class, AnvilBlock.class, ComparatorBlock.class, RepeaterBlock.class,
			DropperBlock.class, DispenserBlock.class, ShulkerBoxBlock.class, LecternBlock.class,
			FlowerPotBlock.class, BarrelBlock.class, BellBlock.class, SmithingTableBlock.class,
			LoomBlock.class, CartographyTableBlock.class, GrindstoneBlock.class,
			StonecutterBlock.class, SignBlock.class, AbstractCandleBlock.class));

	private static final Map<Class<?>, Boolean> OWN_CLICK_HANDLER = new HashMap<>();

	/**
	 * Whether a right click on this block can do something other than placing against it (then the click
	 * needs sneaking): it is in the list above, or it has its own use method. Minecraft 26.x is unobfuscated,
	 * so the method names are the same in the dev client and in the game. Sneaking where it would not have
	 * been needed changes nothing about the placement.
	 */
	public static boolean reactsToClicks(Block block) {
		for (Class<?> clazz : interactiveBlocks) {
			if (clazz.isInstance(block)) {
				return true;
			}
		}
		return OWN_CLICK_HANDLER.computeIfAbsent(block.getClass(), BlockHelper::hasOwnClickHandler);
	}

	/**
	 * These only react to special items or a leashed animal, not to a block in the hand. Sneaking there would
	 * only lower the eye, and a top face seen flat (a torch on a fence) then needs a closer standpoint.
	 */
	private static final List<Class<?>> IGNORE_A_HELD_BLOCK = List.of(
			FenceBlock.class, PumpkinBlock.class, RedStoneOreBlock.class, TntBlock.class);

	private static boolean hasOwnClickHandler(Class<?> type) {
		for (Class<?> ignored : IGNORE_A_HELD_BLOCK) {
			if (ignored.isAssignableFrom(type)) {
				return false;
			}
		}
		for (Class<?> c = type; c != null && c != Block.class; c = c.getSuperclass()) {
			for (Method method : c.getDeclaredMethods()) {
				if (method.getName().equals("useWithoutItem") || method.getName().equals("useItemOn")) {
					return true;
				}
			}
		}
		return false;
	}

	/** The concrete powder that water turns into this concrete, or null. */
	public static Block concretePowder(Block concrete)
	{
		Identifier id = BuiltInRegistries.BLOCK.getKey(concrete);
		if (!id.getPath().endsWith("_concrete"))
		{
			return null;
		}
		Block powder = BuiltInRegistries.BLOCK.getValue(id.withSuffix("_powder"));
		return powder instanceof ConcretePowderBlock ? powder : null;
	}

	/** The concrete item this concrete powder stands in for, or null. */
	public static Item concreteFor(Item powder)
	{
		if (!(powder instanceof BlockItem item && item.getBlock() instanceof ConcretePowderBlock))
		{
			return null;
		}
		Identifier id = BuiltInRegistries.ITEM.getKey(powder);
		return BuiltInRegistries.ITEM.getValue(id.withPath(path -> path.substring(0, path.length() - "_powder".length())));
	}

	/** Blocks that placing their own item on them changes: second slab, more layers, eggs, petals, another face. */
	public static boolean takesMoreOfItsItem(Block block) {
		return block instanceof SlabBlock || block instanceof SnowLayerBlock || block instanceof CandleBlock
				|| block instanceof SeaPickleBlock || block instanceof TurtleEggBlock
				|| block instanceof SegmentableBlock || block instanceof VineBlock || block instanceof MultifaceBlock;
	}

	/** Coral plants and fans that turn into dead coral out of water. */
	public static boolean isLiveCoralPlant(Block block) {
		return block instanceof CoralPlantBlock || block instanceof CoralFanBlock || block instanceof CoralWallFanBlock;
	}

	public static final Item[] SHOVEL_ITEMS = new Item[]{
			Items.NETHERITE_SHOVEL,
			Items.DIAMOND_SHOVEL,
			Items.GOLDEN_SHOVEL,
			Items.IRON_SHOVEL,
			Items.COPPER_SHOVEL,
			Items.STONE_SHOVEL,
			Items.WOODEN_SHOVEL
	};

	public static final Item[] AXE_ITEMS = new Item[]{
			Items.NETHERITE_AXE,
			Items.DIAMOND_AXE,
			Items.GOLDEN_AXE,
			Items.IRON_AXE,
			Items.COPPER_AXE,
			Items.STONE_AXE,
			Items.WOODEN_AXE
	};

	public static final Item[] HOE_ITEMS = new Item[]{
			Items.NETHERITE_HOE,
			Items.DIAMOND_HOE,
			Items.GOLDEN_HOE,
			Items.IRON_HOE,
			Items.COPPER_HOE,
			Items.STONE_HOE,
			Items.WOODEN_HOE
	};

	public static final ImmutableMap<Block, Block> STRIPPED_BLOCKS = buildStrippedBlocks();

	// See BlockTransformer.BlockTransformData axeStrippables()
	private static ImmutableMap<Block, Block> buildStrippedBlocks()
	{
		ImmutableMap.Builder<Block, Block> builder = new ImmutableMap.Builder<>();

		builder.put(Blocks.OAK_WOOD, Blocks.STRIPPED_OAK_WOOD);
		builder.put(Blocks.OAK_LOG, Blocks.STRIPPED_OAK_LOG);
		builder.put(Blocks.DARK_OAK_WOOD, Blocks.STRIPPED_DARK_OAK_WOOD);
		builder.put(Blocks.DARK_OAK_LOG, Blocks.STRIPPED_DARK_OAK_LOG);
		builder.put(Blocks.PALE_OAK_WOOD, Blocks.STRIPPED_PALE_OAK_WOOD);
		builder.put(Blocks.PALE_OAK_LOG, Blocks.STRIPPED_PALE_OAK_LOG);
		builder.put(Blocks.POPLAR_WOOD, Blocks.STRIPPED_POPLAR_WOOD);
		builder.put(Blocks.POPLAR_LOG, Blocks.STRIPPED_POPLAR_LOG);
		builder.put(Blocks.ACACIA_WOOD, Blocks.STRIPPED_ACACIA_WOOD);
		builder.put(Blocks.ACACIA_LOG, Blocks.STRIPPED_ACACIA_LOG);
		builder.put(Blocks.CHERRY_WOOD, Blocks.STRIPPED_CHERRY_WOOD);
		builder.put(Blocks.CHERRY_LOG, Blocks.STRIPPED_CHERRY_LOG);
		builder.put(Blocks.BIRCH_WOOD, Blocks.STRIPPED_BIRCH_WOOD);
		builder.put(Blocks.BIRCH_LOG, Blocks.STRIPPED_BIRCH_LOG);
		builder.put(Blocks.JUNGLE_WOOD, Blocks.STRIPPED_JUNGLE_WOOD);
		builder.put(Blocks.JUNGLE_LOG, Blocks.STRIPPED_JUNGLE_LOG);
		builder.put(Blocks.SPRUCE_WOOD, Blocks.STRIPPED_SPRUCE_WOOD);
		builder.put(Blocks.SPRUCE_LOG, Blocks.STRIPPED_SPRUCE_LOG);
		builder.put(Blocks.WARPED_STEM, Blocks.STRIPPED_WARPED_STEM);
		builder.put(Blocks.WARPED_HYPHAE, Blocks.STRIPPED_WARPED_HYPHAE);
		builder.put(Blocks.CRIMSON_STEM, Blocks.STRIPPED_CRIMSON_STEM);
		builder.put(Blocks.CRIMSON_HYPHAE, Blocks.STRIPPED_CRIMSON_HYPHAE);
		builder.put(Blocks.MANGROVE_WOOD, Blocks.STRIPPED_MANGROVE_WOOD);
		builder.put(Blocks.MANGROVE_LOG, Blocks.STRIPPED_MANGROVE_LOG);
		builder.put(Blocks.BAMBOO_BLOCK, Blocks.STRIPPED_BAMBOO_BLOCK);

		return builder.build();
	}

	public static final Block[] TILLABLE_BLOCKS = new Block[]{
			Blocks.DIRT,
			Blocks.GRASS_BLOCK,
			Blocks.COARSE_DIRT,
			Blocks.ROOTED_DIRT,
			Blocks.DIRT_PATH,
			};
}
