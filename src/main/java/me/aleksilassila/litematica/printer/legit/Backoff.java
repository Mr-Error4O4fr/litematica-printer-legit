package me.aleksilassila.litematica.printer.legit;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;

/**
 * Waits longer and longer before clicking a position again whose block keeps coming back as it was
 * (protected area, plugin, a falling block without support). Times are game ticks.
 */
public class Backoff {
    private static final int FIRST_DELAY = 20;
    private static final int MAX_DELAY = 600;
    /** A position that looks different this long after the click has accepted it. */
    private static final int CONFIRMED_AFTER = 40;

    private record Attempt(BlockState before, int count, int tick) {
    }

    private final Map<BlockPos, Attempt> attempts = new HashMap<>();
    private int nextPurge;

    public void clicked(BlockPos pos, BlockState before, int tick) {
        Attempt last = attempts.get(pos);
        int count = last != null && last.before().equals(before) ? last.count() + 1 : 1;
        attempts.put(pos.immutable(), new Attempt(before, count, tick));
    }

    /** One retry is free (lag, a lost click), then 1, 2, 4, ... up to 30 seconds. */
    public boolean blocks(BlockPos pos, BlockState current, int tick) {
        Attempt last = attempts.get(pos);
        if (last == null || last.count() < 2 || !last.before().equals(current)) {
            return false;
        }
        int delay = Math.min(FIRST_DELAY << Math.min(last.count() - 2, 8), MAX_DELAY);
        return tick - last.tick() < delay;
    }

    /** Forgets positions where the click worked. */
    public void purge(Level level, int tick) {
        if (tick < nextPurge) {
            return;
        }
        nextPurge = tick + 20;
        attempts.entrySet().removeIf(e -> tick - e.getValue().tick() >= CONFIRMED_AFTER
                && !level.getBlockState(e.getKey()).equals(e.getValue().before()));
    }
}
