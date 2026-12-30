package cc.thonly.reverie_dreams.world.moon.lunarcity;

import cc.thonly.reverie_dreams.entity.LunarRabbit;
import cc.thonly.reverie_dreams.world.moon.field.LunarSite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * The hand-surveyed Lunar Capital: finished ground, loose masonry and building lots, all in the
 * coast's local frame (u runs from the sea to the palace, v across the avenue).
 */
final class LunarPlan {
    /** Ground the plan leaves to the natural terrain or to the sea. */
    static final int OPEN = -128;

    private static final String RESOURCE = "/data/reverie_dreams/lunar_capital/plan.nbt";

    /** Origin is the template's zero corner after its own rotation about that corner. */
    record Lot(Identifier template, int width, int height, int depth, int u, int y, int v, int turns) {}

    /** A rabbit's post: her feet stand in this cell, and she faces the way a building of these turns would. */
    record Resident(LunarRabbit.Duty duty, int u, int y, int v, int turns) {}

    private final int minU, minV, width, depth;
    private final BlockState[] palette;
    private final byte[] heights;
    private final int[] surface, loose, piles;
    private final List<Lot> lots;
    private final Map<Identifier, List<Lot>> byTemplate;
    private final List<Resident> residents;

    private static final class Holder {
        private static final LunarPlan INSTANCE = read();
    }

    static LunarPlan get() {
        return Holder.INSTANCE;
    }

    private static LunarPlan read() {
        try (var stream = LunarPlan.class.getResourceAsStream(RESOURCE)) {
            if (stream == null) throw new IllegalStateException("Missing lunar plan " + RESOURCE);
            return new LunarPlan(NbtIo.readCompressed(stream, NbtAccounter.unlimitedHeap()));
        } catch (IOException failure) {
            throw new IllegalStateException("Could not read lunar plan " + RESOURCE, failure);
        }
    }

    private LunarPlan(CompoundTag tag) {
        minU = tag.getIntOr("min_u", 0);
        minV = tag.getIntOr("min_v", 0);
        width = tag.getIntOr("width", 0);
        depth = tag.getIntOr("depth", 0);
        palette = tag.getListOrEmpty("palette").compoundStream().map(LunarPlan::state).toArray(BlockState[]::new);
        heights = tag.getByteArray("heights").orElseThrow();
        surface = tag.getIntArray("surface").orElseThrow();
        loose = tag.getIntArray("loose").orElseThrow();
        piles = tag.getIntArray("piles").orElseThrow();
        if (heights.length != width * depth || surface.length != heights.length)
            throw new IllegalStateException("Lunar plan ground does not cover " + width + "x" + depth);
        var templates = tag.getListOrEmpty("templates").compoundStream().toList();
        int[] placements = tag.getIntArray("placements").orElseThrow();
        var placed = new ArrayList<Lot>(placements.length / 5);
        for (int i = 0; i < placements.length; i += 5) {
            var template = templates.get(placements[i]);
            placed.add(new Lot(
                    Identifier.parse(template.getStringOr("id", "")),
                    template.getIntOr("width", 0),
                    template.getIntOr("height", 0),
                    template.getIntOr("depth", 0),
                    placements[i + 1], placements[i + 2], placements[i + 3], placements[i + 4]));
        }
        // The survey office occupies the clear strip south of the sea road on the V5 quay.
        placed.add(new Lot(LunarSite.HARBOR, 11, 12, 19, -198, -10, 9, 0));
        lots = List.copyOf(placed);
        byTemplate = lots.stream().collect(Collectors.groupingBy(Lot::template));
        var posts = new ArrayList<>(tag.getListOrEmpty("residents").compoundStream().map(post -> new Resident(
                LunarRabbit.Duty.of(post.getStringOr("duty", "")),
                post.getIntOr("u", 0), post.getIntOr("y", 0), post.getIntOr("v", 0), post.getIntOr("turns", 0))).toList());
        posts.add(new Resident(LunarRabbit.Duty.STROLLER, -193, -9, 15, 2));
        residents = List.copyOf(posts);
    }

    private static BlockState state(CompoundTag tag) {
        // The vanilla reader turns unknown blocks into air, which would silently open holes in the city.
        var id = Identifier.parse(tag.getStringOr("Name", ""));
        if (!BuiltInRegistries.BLOCK.containsKey(id)) throw new IllegalStateException("Unknown block in lunar plan: " + id);
        return NbtUtils.readBlockState(BuiltInRegistries.BLOCK, tag);
    }

    /** Finished ground level, or {@link #OPEN}. */
    int height(int u, int v) {
        int a = u - minU, b = v - minV;
        return a < 0 || b < 0 || a >= width || b >= depth ? OPEN : heights[a * depth + b];
    }

    /** Palette index of the finished ground at a column whose height is not {@link #OPEN}. */
    int surface(int u, int v) {
        return surface[(u - minU) * depth + v - minV];
    }

    BlockState[] palette() {
        return palette;
    }

    /** Alternating packed local positions and palette indices. */
    int[] loose() {
        return loose;
    }

    /** Like {@link #loose()}, but each post continues down to solid ground. */
    int[] piles() {
        return piles;
    }

    List<Lot> lots() {
        return lots;
    }

    /** A repeated template (e.g. a market stall) cannot identify a particular building. */
    Optional<Lot> landmark(Identifier template) {
        var matches = byTemplate.getOrDefault(template, List.of());
        return matches.size() == 1 ? Optional.of(matches.getFirst()) : Optional.empty();
    }

    List<Resident> residents() {
        return residents;
    }

    int unpackU(int packed) {
        return (packed >>> 18) + minU;
    }

    int unpackV(int packed) {
        return (packed >> 8 & 0x3FF) + minV;
    }

    static int unpackY(int packed) {
        return (packed & 0xFF) - 64;
    }
}
