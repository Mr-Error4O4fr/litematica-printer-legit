package me.aleksilassila.litematica.printer.schematic;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import me.aleksilassila.litematica.printer.buildprint.BuildprintApi;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The text of a sign in a BuildPrint build. BuildPrint only gives the block entities of the blueprint as it
 * was before turning. How it was turned and mirrored into the world is checked against many blocks of the
 * build; unless all fitting ways give the same text, there is none (never a wrong one).
 * <p>
 * A sign the build has no text for gets four empty lines, like with Litematica: otherwise the sign editor
 * would open and stop the printer.
 */
final class BuildprintSigns {
    /** Blocks compared per orientation. */
    private static final int SAMPLES = 400;
    /** Swapped materials make single blocks differ from the blueprint. */
    private static final double NEEDED = 0.95;
    private static final List<String> EMPTY = List.of("", "", "", "");

    private BuildprintSigns() {
    }

    /** One way the blueprint may lie in the world. */
    private record Orientation(Mirror mirror, Rotation rotation, int width, int length, int[] bounds) {
        BlockPos toWorld(int x, int y, int z) {
            if (mirror == Mirror.FRONT_BACK) {
                x = width - 1 - x;
            } else if (mirror == Mirror.LEFT_RIGHT) {
                z = length - 1 - z;
            }
            return switch (rotation) {
                case NONE -> new BlockPos(bounds[0] + x, bounds[1] + y, bounds[2] + z);
                case CLOCKWISE_90 -> new BlockPos(bounds[0] + length - 1 - z, bounds[1] + y, bounds[2] + x);
                case CLOCKWISE_180 -> new BlockPos(bounds[0] + width - 1 - x, bounds[1] + y, bounds[2] + length - 1 - z);
                case COUNTERCLOCKWISE_90 -> new BlockPos(bounds[0] + z, bounds[1] + y, bounds[2] + width - 1 - x);
            };
        }

        BlockState turned(BlockState state) {
            return state.mirror(mirror).rotate(rotation);
        }
    }

    static @Nullable List<String> read(int id, int[] bounds, BlockPos pos, SignTextSlot slot,
                                       Function<String, BlockState> parse) {
        Map<?, ?> snapshot = BuildprintApi.snapshot(id);
        if (snapshot == null || !(snapshot.get("size") instanceof int[] size) || !(snapshot.get("palette") instanceof String[] palette)
                || !(snapshot.get("blocks") instanceof int[] blocks) || !(snapshot.get("blockEntities") instanceof Map<?, ?> entities)
                || size.length != 3 || blocks.length != size[0] * size[1] * size[2]) {
            return null;
        }
        if (entities.values().stream().noneMatch(BuildprintSigns::hasText)) {
            return EMPTY; // no sign of this build has a text: nothing to map
        }
        int width = size[0];
        int length = size[2];
        BlockState[] states = new BlockState[palette.length];
        for (int i = 0; i < palette.length; i++) {
            states[i] = parse.apply(palette[i]);
        }

        List<Integer> filled = new ArrayList<>();
        for (int i = 0; i < blocks.length; i++) {
            if (!states[blocks[i]].isAir()) {
                filled.add(i);
            }
        }
        int step = Math.max(1, filled.size() / SAMPLES);

        List<String> found = null;
        for (Rotation rotation : Rotation.values()) {
            // The box in the world has to have the turned size
            boolean sideways = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
            if (bounds[3] - bounds[0] + 1 != (sideways ? length : width) || bounds[5] - bounds[2] + 1 != (sideways ? width : length)) {
                continue;
            }
            for (Mirror mirror : Mirror.values()) {
                Orientation way = new Orientation(mirror, rotation, width, length, bounds);
                if (!fits(id, way, filled, step, blocks, states, parse)) {
                    continue;
                }
                List<String> lines = lines(id, way, pos, slot, entities, blocks, states, parse);
                if (lines == null) {
                    continue;
                }
                if (found != null && !found.equals(lines)) {
                    return null; // two ways fit and disagree
                }
                found = lines;
            }
        }
        return found;
    }

    private static boolean fits(int id, Orientation way, List<Integer> filled, int step, int[] blocks, BlockState[] states,
                                Function<String, BlockState> parse) {
        int checked = 0;
        int right = 0;
        for (int i = 0; i < filled.size(); i += step) {
            int index = filled.get(i);
            BlockPos world = way.toWorld(index % way.width(), index / way.width() / way.length(), index / way.width() % way.length());
            checked++;
            if (way.turned(states[blocks[index]]).equals(
                    parse.apply(BuildprintApi.expectedIn(id, world.getX(), world.getY(), world.getZ())))) {
                right++;
            }
        }
        return checked > 0 && right >= checked * NEEDED;
    }

    private static @Nullable List<String> lines(int id, Orientation way, BlockPos pos, SignTextSlot slot, Map<?, ?> entities,
                                                int[] blocks, BlockState[] states, Function<String, BlockState> parse) {
        for (var entry : entities.entrySet()) {
            if (!(entry.getKey() instanceof Integer index) || index < 0 || index >= blocks.length
                    || !(entry.getValue() instanceof String snbt)) {
                continue;
            }
            BlockPos world = way.toWorld(index % way.width(), index / way.width() / way.length(), index / way.width() % way.length());
            if (!world.equals(pos)) {
                continue;
            }
            BlockState state = way.turned(states[blocks[index]]);
            if (!state.equals(parse.apply(BuildprintApi.expectedIn(id, pos.getX(), pos.getY(), pos.getZ())))) {
                return null;
            }
            return load(pos, state, snbt) instanceof SignBlockEntity sign ? SignLines.of(sign, slot) : null;
        }
        return EMPTY; // laid out this way, the build has no text for this sign
    }

    /** Whether this block entity data is a sign with something written on either side. */
    private static boolean hasText(Object snbt) {
        if (!(snbt instanceof String text)) {
            return false;
        }
        try {
            CompoundTag tag = TagParser.parseCompoundFully(text);
            for (String side : new String[]{"front_text", "back_text"}) {
                if (tag.get(side) instanceof CompoundTag written && written.get("messages") instanceof ListTag lines) {
                    for (Tag line : lines) {
                        String raw = line.toString();
                        if (!raw.equals("\"\"") && !raw.equals("''")) {
                            return true;
                        }
                    }
                }
            }
        } catch (CommandSyntaxException ignored) {
        }
        return false;
    }

    private static @Nullable BlockEntity load(BlockPos pos, BlockState state, String snbt) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(state.getBlock() instanceof EntityBlock block)) {
            return null;
        }
        try {
            CompoundTag tag = TagParser.parseCompoundFully(snbt);
            BlockEntity empty = block.newBlockEntity(pos, state);
            if (empty == null) {
                return null;
            }
            tag.putString("id", String.valueOf(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(empty.getType())));
            return BlockEntity.loadStatic(pos, state, tag, level.registryAccess());
        } catch (CommandSyntaxException e) {
            return null;
        }
    }
}
