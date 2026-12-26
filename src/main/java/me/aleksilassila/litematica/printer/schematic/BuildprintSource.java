package me.aleksilassila.litematica.printer.schematic;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import me.aleksilassila.litematica.printer.Printer;
import me.aleksilassila.litematica.printer.buildprint.BuildprintApi;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The builds loaded and shown in BuildPrint. The printer looks at a few thousand positions per tick, so the
 * answers are remembered until a build changes, and only positions inside a build's box are asked for.
 */
public class BuildprintSource implements SchematicSource {
    /** Also forget now and then: swapped materials change no version. */
    private static final int REFRESH_TICKS = 20;

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private record Cell(BlockState state, boolean shown) {
    }

    private static final Cell NOTHING = new Cell(AIR, false);

    /** A shown build in this dimension. {@code axis} -1: no layer view. */
    private record Build(int id, int version, int[] bounds, int axis, int from, int to) {
        boolean contains(BlockPos pos) {
            return pos.getX() >= bounds[0] && pos.getX() <= bounds[3] && pos.getY() >= bounds[1]
                    && pos.getY() <= bounds[4] && pos.getZ() >= bounds[2] && pos.getZ() <= bounds[5];
        }

        boolean inLayer(BlockPos pos) {
            if (axis < 0) {
                return true;
            }
            int layer = (axis == 0 ? pos.getX() : axis == 1 ? pos.getY() : pos.getZ()) - bounds[axis];
            return layer >= from && layer <= to;
        }

        boolean same(Build other) {
            return id == other.id && version == other.version && axis == other.axis && from == other.from
                    && to == other.to && java.util.Arrays.equals(bounds, other.bounds);
        }
    }

    private final Map<Long, Cell> cells = new HashMap<>();
    private final Map<String, BlockState> parsed = new HashMap<>();
    private List<Build> builds = List.of();
    private String dimension;
    private int refreshedAt;

    @Override
    public boolean isAvailable() {
        return !builds.isEmpty();
    }

    @Override
    public void tick(LocalPlayer player, int tick) {
        String here = player.level().dimension().identifier().toString();
        List<Build> now = new ArrayList<>();
        if (BuildprintApi.isAvailable()) {
            for (int id : BuildprintApi.ids()) {
                if (!BuildprintApi.visible(id) || !here.equals(BuildprintApi.dimension(id))) {
                    continue;
                }
                int[] bounds = BuildprintApi.bounds(id);
                if (bounds != null) {
                    now.add(build(id, bounds));
                }
            }
        }
        boolean changed = !Objects.equals(here, dimension) || !sameBuilds(now);
        if (changed) {
            Printer.printDebug("BuildPrint: {} Bauten in {} (API bereit: {}): {}", now.size(), here, BuildprintApi.isAvailable(), now);
        }
        if (changed || tick - refreshedAt >= REFRESH_TICKS) {
            cells.clear();
            refreshedAt = tick;
        }
        dimension = here;
        builds = now;
    }

    private static Build build(int id, int[] bounds) {
        int axis = -1;
        int from = 0;
        int to = 0;
        Map<?, ?> layers = BuildprintApi.layers(id);
        if (layers != null && Boolean.TRUE.equals(layers.get("on")) && layers.get("from") instanceof Number first
                && layers.get("to") instanceof Number last) {
            axis = "x".equals(layers.get("axis")) ? 0 : "z".equals(layers.get("axis")) ? 2 : 1;
            from = first.intValue();
            to = last.intValue();
        }
        return new Build(id, BuildprintApi.version(id), bounds, axis, from, to);
    }

    private boolean sameBuilds(List<Build> now) {
        if (now.size() != builds.size()) {
            return false;
        }
        for (int i = 0; i < now.size(); i++) {
            if (!now.get(i).same(builds.get(i))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        return cell(pos).state();
    }

    @Override
    public boolean isShown(BlockPos pos) {
        return cell(pos).shown();
    }

    private Cell cell(BlockPos pos) {
        boolean inside = false;
        for (Build build : builds) {
            if (build.contains(pos)) {
                inside = true;
                break;
            }
        }
        if (!inside) {
            return NOTHING;
        }
        return cells.computeIfAbsent(pos.asLong(), key -> lookUp(pos));
    }

    /** Where builds overlap, one that wants a block in a shown layer wins. */
    private Cell lookUp(BlockPos pos) {
        Cell hidden = NOTHING;
        for (Build build : builds) {
            if (!build.contains(pos)) {
                continue;
            }
            BlockState state = parse(BuildprintApi.expectedIn(build.id(), pos.getX(), pos.getY(), pos.getZ()));
            if (state.isAir()) {
                continue;
            }
            if (build.inLayer(pos)) {
                return new Cell(state, true);
            }
            hidden = new Cell(state, false);
        }
        return hidden;
    }

    private BlockState parse(@Nullable String text) {
        if (text == null) {
            return AIR;
        }
        return parsed.computeIfAbsent(text, value -> {
            try {
                return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, value, false).blockState();
            } catch (CommandSyntaxException e) {
                Printer.LOGGER.warn("Unknown block state from BuildPrint: {}", value);
                return AIR;
            }
        });
    }

    @Override
    public @Nullable List<String> signText(BlockPos pos, SignTextSlot slot) {
        for (Build build : builds) {
            if (build.contains(pos)) {
                List<String> lines = BuildprintSigns.read(build.id(), build.bounds(), pos, slot, this::parse);
                if (lines != null) {
                    return lines;
                }
            }
        }
        return null;
    }
}
