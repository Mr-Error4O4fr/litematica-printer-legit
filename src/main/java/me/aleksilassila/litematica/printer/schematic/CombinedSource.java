package me.aleksilassila.litematica.printer.schematic;

import me.aleksilassila.litematica.printer.config.Settings;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Litematica and BuildPrint installed: where Litematica wants a block it counts, everywhere else BuildPrint.
 * Either can be switched off (useLitematica, useBuildPrint).
 */
class CombinedSource implements SchematicSource {
    private final SchematicSource litematica;
    private final SchematicSource buildprint;

    CombinedSource(SchematicSource litematica, SchematicSource buildprint) {
        this.litematica = litematica;
        this.buildprint = buildprint;
    }

    @Override
    public boolean isAvailable() {
        return Settings.USE_LITEMATICA.get() && litematica.isAvailable()
                || Settings.USE_BUILDPRINT.get() && buildprint.isAvailable();
    }

    /** Whose block counts at this position. */
    private SchematicSource at(BlockPos pos) {
        boolean useLitematica = Settings.USE_LITEMATICA.get() && litematica.isAvailable();
        if (useLitematica && !litematica.getBlockState(pos).isAir()) {
            return litematica;
        }
        return Settings.USE_BUILDPRINT.get() ? buildprint : litematica;
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        SchematicSource source = at(pos);
        return source == litematica && !Settings.USE_LITEMATICA.get()
                ? Blocks.AIR.defaultBlockState() : source.getBlockState(pos);
    }

    @Override
    public boolean isShown(BlockPos pos) {
        return at(pos).isShown(pos);
    }

    @Override
    public @Nullable List<String> signText(BlockPos pos, SignTextSlot slot) {
        return at(pos).signText(pos, slot);
    }

    @Override
    public void onClicked(BlockPos pos, BlockState before, int tick) {
        litematica.onClicked(pos, before, tick);
        buildprint.onClicked(pos, before, tick);
    }

    @Override
    public void tick(LocalPlayer player, int tick) {
        litematica.tick(player, tick);
        buildprint.tick(player, tick);
    }
}
