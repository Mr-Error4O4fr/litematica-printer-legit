package me.aleksilassila.litematica.printer.implementation.mixin;

import java.util.List;
import me.aleksilassila.litematica.printer.LitematicaMixinMod;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public class MixinClientPlayerEntity extends AbstractClientPlayer
{
	@Final
	@Shadow
	protected Minecraft minecraft;
	@Final
	@Shadow
	public ClientPacketListener connection;

	public MixinClientPlayerEntity(ClientLevel world, GameProfile profile)
	{
		super(world, profile);
	}

	// The printer no longer ticks here: it runs in Minecraft.handleKeybinds (see mixin.MinecraftMixin),
	// before the movement packet of the tick, like a player's own clicks.

	@Inject(method = "openTextEdit", at = @At("HEAD"), cancellable = true)
	public void openEditSignScreen(SignBlockEntity sign, SignTextSlot slot, CallbackInfo ci)
	{
		// Only while printing: otherwise the player would send somebody else's sign text without seeing it
		if (LitematicaMixinMod.printer == null || !LitematicaMixinMod.printer.isPrintingEnabled())
		{
			return;
		}

		List<String> lines = LitematicaMixinMod.printer.schematic.signText(sign.getBlockPos(), slot);
		if (lines != null)
		{
			this.connection.send(new ServerboundSignUpdatePacket(sign.getBlockPos(), lines, slot));
			ci.cancel();
		}
	}
}
