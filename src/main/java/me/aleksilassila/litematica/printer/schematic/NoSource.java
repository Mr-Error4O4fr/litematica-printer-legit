package me.aleksilassila.litematica.printer.schematic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;

/** No schematic mod installed: nothing to build. */
final class NoSource implements SchematicSource {
    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        return Blocks.AIR.defaultBlockState();
    }

    @Override
    public boolean isShown(BlockPos pos) {
        return false;
    }

    @Override
    public @Nullable List<String> signText(BlockPos pos, SignTextSlot slot) {
        return null;
    }
}
