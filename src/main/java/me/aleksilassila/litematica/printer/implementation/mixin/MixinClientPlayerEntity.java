package me.aleksilassila.litematica.printer.implementation.mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import me.aleksilassila.litematica.printer.LitematicaMixinMod;
import me.aleksilassila.litematica.printer.Printer;
import me.aleksilassila.litematica.printer.SchematicBlockState;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;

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

		getTargetSignEntity(sign).ifPresent(signBlockEntity ->
		                                    {
												List<Component> text = signBlockEntity.getText(slot).getMessages(false);
												List<String> lines = new ArrayList<>();

												for (int i = 0; i < 4; i++)
												{
													String entry = i < text.size() ? text.get(i).getString() : "";
													lines.add(entry);
												}

			                                    ServerboundSignUpdatePacket packet = new ServerboundSignUpdatePacket(sign.getBlockPos(), lines, slot);
			                                    this.connection.send(packet);
			                                    ci.cancel();
		                                    });
	}

	@Unique
	private Optional<SignBlockEntity> getTargetSignEntity(SignBlockEntity sign)
	{
		WorldSchematic worldSchematic = SchematicWorldHandler.getSchematicWorld();
		if (sign.getLevel() == null || worldSchematic == null)
		{
			return Optional.empty();
		}

		SchematicBlockState state = new SchematicBlockState(sign.getLevel(), worldSchematic, sign.getBlockPos());
		BlockEntity targetBlockEntity = worldSchematic.getBlockEntity(state.blockPos);

		if (targetBlockEntity instanceof SignBlockEntity targetSignEntity)
		{
			return Optional.of(targetSignEntity);
		}

		return Optional.empty();
	}
}
