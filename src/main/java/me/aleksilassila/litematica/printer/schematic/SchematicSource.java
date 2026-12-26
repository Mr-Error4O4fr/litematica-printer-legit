package me.aleksilassila.litematica.printer.schematic;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Where the printer gets the wanted blocks from. The printer core only knows this interface, so that it does
 * not load classes of a schematic mod that is not installed. One instance per printer (per player).
 */
public interface SchematicSource {
    /** Whether there is anything to build from right now. */
    boolean isAvailable();

    /** The wanted block; air where nothing is wanted. */
    BlockState getBlockState(BlockPos pos);

    /** Whether the player's layer view of the schematic mod shows this position. */
    boolean isShown(BlockPos pos);

    /** Lines of the wanted sign at this position, or null. */
    @Nullable List<String> signText(BlockPos pos, SignTextSlot slot);

    /** The printer clicked for this position; {@code before} is what stood there. */
    default void onClicked(BlockPos pos, BlockState before, int tick) {
    }

    /** Once per tick, also while printing is off. */
    default void tick(LocalPlayer player, int tick) {
    }
}
