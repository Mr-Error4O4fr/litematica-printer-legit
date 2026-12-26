package me.aleksilassila.litematica.printer.schematic;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import me.aleksilassila.litematica.printer.materials.MaterialListSync;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;

/** Litematica's schematic world, render layers and material list. */
public class LitematicaSource implements SchematicSource {
    private final MaterialListSync materialList = new MaterialListSync();

    @Override
    public boolean isAvailable() {
        return SchematicWorldHandler.getSchematicWorld() != null;
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        WorldSchematic schematic = SchematicWorldHandler.getSchematicWorld();
        return schematic == null ? Blocks.AIR.defaultBlockState() : schematic.getBlockState(pos);
    }

    @Override
    public boolean isShown(BlockPos pos) {
        return DataManager.getRenderLayerRange().isPositionWithinRange(pos);
    }

    @Override
    public @Nullable List<String> signText(BlockPos pos, SignTextSlot slot) {
        WorldSchematic schematic = SchematicWorldHandler.getSchematicWorld();
        if (schematic == null || !(schematic.getBlockEntity(pos) instanceof SignBlockEntity sign)) {
            return null;
        }
        return SignLines.of(sign, slot);
    }

    @Override
    public void onClicked(BlockPos pos, BlockState before, int tick) {
        materialList.onClicked(pos, before, tick);
    }

    @Override
    public void tick(LocalPlayer player, int tick) {
        materialList.tick(player, tick);
    }
}
