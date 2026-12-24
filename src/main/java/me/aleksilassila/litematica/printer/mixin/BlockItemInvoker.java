package me.aleksilassila.litematica.printer.mixin;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

// Placement is simulated through the item, like BlockItem.place does, so wall/standing variants
// (torches, signs, banners, skulls) and special items come out exactly as they would in game.
@Mixin(BlockItem.class)
public interface BlockItemInvoker {
    @Invoker("getPlacementState")
    BlockState printer$getPlacementState(BlockPlaceContext context);

    @Invoker("canPlace")
    boolean printer$canPlace(BlockPlaceContext context, BlockState state);
}
