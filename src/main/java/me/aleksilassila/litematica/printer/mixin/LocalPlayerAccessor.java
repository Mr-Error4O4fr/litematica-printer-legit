package me.aleksilassila.litematica.printer.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LocalPlayer.class)
public interface LocalPlayerAccessor {
    /** The input last sent in a PlayerInput packet, i.e. the sneak state the server knows. */
    @Accessor("lastSentInput")
    Input printer$getLastSentInput();
}
