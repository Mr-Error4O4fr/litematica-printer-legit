package me.aleksilassila.litematica.printer.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface MinecraftInvoker {
    /** The vanilla right click: uses {@code hitResult}, swings, falls back to useItem only on PASS. */
    @Invoker("startUseItem")
    void printer$startUseItem();
}
