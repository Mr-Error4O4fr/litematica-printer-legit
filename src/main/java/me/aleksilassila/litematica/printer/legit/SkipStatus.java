package me.aleksilassila.litematica.printer.legit;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

/** Why blocks are still waiting, for the message in the action bar. */
public class SkipStatus {
    private record Why(PlanRequest.SkipReason reason, @Nullable Item missing) {
    }

    private final Map<BlockPos, Why> reasons = new HashMap<>();

    public void note(BlockPos pos, PlanRequest.SkipReason reason, @Nullable Item missing) {
        if (reason != PlanRequest.SkipReason.NONE) {
            reasons.put(pos.immutable(), new Why(reason, reason == PlanRequest.SkipReason.NO_ITEM ? missing : null));
        }
    }

    public void forget(BlockPos pos) {
        reasons.remove(pos);
    }

    /** The most frequent reason among the positions that still wait, or null if there is none. */
    public @Nullable Component message(List<BlockPos> positions, Predicate<BlockPos> stillPending) {
        Map<Why, Integer> counts = new HashMap<>();
        Why most = null;
        for (BlockPos pos : positions) {
            Why why = reasons.get(pos);
            if (why == null || !stillPending.test(pos)) {
                continue;
            }
            int count = counts.merge(why, 1, Integer::sum);
            if (most == null || count > counts.get(most)) {
                most = why;
            }
        }
        if (most == null) {
            return null;
        }
        String key = "litematica-printer.status." + most.reason().name().toLowerCase(Locale.ROOT);
        if (most.missing() != null) {
            return Component.translatable(key, counts.get(most), new ItemStack(most.missing()).getHoverName());
        }
        return Component.translatable(key, counts.get(most));
    }
}
