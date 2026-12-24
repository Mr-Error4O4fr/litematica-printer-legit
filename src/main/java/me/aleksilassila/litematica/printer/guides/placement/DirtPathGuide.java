package me.aleksilassila.litematica.printer.guides.placement;

import me.aleksilassila.litematica.printer.SchematicBlockState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import java.util.Arrays;
import java.util.List;

/** First step of a dirt path: any block a shovel flattens, FlattenGuide turns it into the path afterwards. */
public class DirtPathGuide extends GeneralPlacementGuide {
    /** The blocks of the tag turns_into_dirt_path that are placed as they are, dirt first. */
    private static final Block[] FLATTENABLE = {Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT,
            Blocks.ROOTED_DIRT, Blocks.PODZOL, Blocks.MYCELIUM};

    public DirtPathGuide(SchematicBlockState state) {
        super(state);
    }

    @Override
    public boolean canExecute(LocalPlayer player) {
        // A shovel needs air above: with something there the dirt could never become a path
        return targetState.is(Blocks.DIRT_PATH) && state.world.getBlockState(state.blockPos.above()).isAir()
                && super.canExecute(player);
    }

    @Override
    protected @Nonnull List<ItemStack> getRequiredItems() {
        return Arrays.stream(FLATTENABLE).map(b -> getBlockItem(b.defaultBlockState())).toList();
    }

    @Override
    protected boolean isAcceptable(BlockState result) {
        return Arrays.stream(FLATTENABLE).anyMatch(result::is);
    }
}
