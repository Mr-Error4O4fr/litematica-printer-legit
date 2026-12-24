package me.aleksilassila.litematica.printer.legit;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;

/**
 * Lets vanilla code answer "what would happen with this rotation and sneak state". Placement rules read the
 * look direction, yaw and sneak state straight from the player (orderedByNearest, getHorizontalDirection,
 * getRotation, isSecondaryUseActive), so for the duration of the try-block the real player gets the planned
 * values and gets the old ones back afterwards. Runs on the client thread between two frames.
 */
public final class PlayerSimulation implements AutoCloseable {
    private final LocalPlayer player;
    private final float yRot;
    private final float xRot;
    private final Input input;

    private PlayerSimulation(LocalPlayer player, float yaw, float pitch, boolean sneak) {
        this.player = player;
        this.yRot = player.getYRot();
        this.xRot = player.getXRot();
        this.input = player.input.keyPresses;

        player.setYRot(yaw);
        player.setXRot(pitch);
        Input k = this.input;
        player.input.keyPresses = new Input(k.forward(), k.backward(), k.left(), k.right(), k.jump(), sneak, k.sprint());
    }

    public static PlayerSimulation of(LocalPlayer player, float yaw, float pitch, boolean sneak) {
        return new PlayerSimulation(player, yaw, pitch, sneak);
    }

    @Override
    public void close() {
        player.setYRot(yRot);
        player.setXRot(xRot);
        player.input.keyPresses = input;
    }
}
