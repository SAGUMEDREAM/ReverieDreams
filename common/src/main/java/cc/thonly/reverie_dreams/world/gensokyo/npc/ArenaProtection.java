package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.BoundaryActionContext;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.LevelStem;

import java.util.*;

/** Runtime-only worlds. Their terrain is generated normally, never pasted over an existing world. */
public final class ArenaProtection {
    private static final List<ResourceKey<Level>> FIELDS = java.util.stream.IntStream.range(0, ArenaPool.SIZE)
            .mapToObj(i -> RDBuiltinLevels.getOrCreateRegistryKey("boss_instance_" + i)).toList();
    private static final ThreadLocal<BlockPos> WRITING = new ThreadLocal<>();
    private static final Map<ServerLevel, Map<BlockPos, BlockState>> placements = new WeakHashMap<>();

    private ArenaProtection() {}

    public static Set<Map.Entry<ResourceKey<LevelStem>, LevelStem>> instances(
            Set<Map.Entry<ResourceKey<LevelStem>, LevelStem>> entries) {
        var base = entries.stream().map(Map.Entry::getValue)
                .filter(stem -> stem.generator() instanceof GensokyoChunkGenerator gen
                        && GensokyoChunkGenerator.DEFAULT_MAP.equals(gen.mapId()))
                .findFirst().orElse(null);
        if (base == null) return entries;
        var result = new LinkedHashSet<>(entries);
        for (var key : FIELDS) {
            var stem = ResourceKey.create(Registries.LEVEL_STEM, key.identifier());
            if (entries.stream().anyMatch(e -> e.getKey().equals(stem)))
                throw new IllegalStateException("Reserved boss dimension " + stem.identifier());
            // Each generator owns its own per-level structures and generation state.
            result.add(Map.entry(stem, new LevelStem(base.type(), new GensokyoChunkGenerator(
                    base.generator().getBiomeSource(), GensokyoChunkGenerator.DEFAULT_MAP))));
        }
        return result;
    }

    static ResourceKey<Level> field(int slot) { return FIELDS.get(slot); }

    public static boolean isField(Level level) { return FIELDS.contains(level.dimension()); }

    public static boolean isArena(Level level) {
        return level.dimension().equals(RDBuiltinLevels.NPC_PROTOTYPE_ARENA) || isField(level);
    }

    static void begin(ServerLevel level) {
        if (placements.putIfAbsent(level, new LinkedHashMap<>()) != null)
            throw new IllegalStateException("Concurrent boss field lease");
    }

    static void restore(ServerLevel level) {
        var changes = placements.remove(level);
        if (changes == null) return;
        for (var entry : changes.entrySet())
            place(level, entry.getKey(), entry.getValue(), ArenaConstruction.FLAGS);
    }

    static void supportCloudGap(ServerLevel level, BlockPos pos) {
        var before = level.getBlockState(pos);
        if (!before.getCollisionShape(level, pos).isEmpty()) return;
        var changes = placements.get(level);
        if (changes == null || before.hasBlockEntity())
            throw new IllegalStateException("Cannot support cloud floor at " + pos);
        changes.putIfAbsent(pos.immutable(), before);
        place(level, pos, Blocks.BARRIER.defaultBlockState(), ArenaConstruction.FLAGS);
    }

    public static boolean container(BlockState state) {
        if (state.is(Blocks.ENDER_CHEST)) return true;
        if (!(state.getBlock() instanceof EntityBlock block)) return false;
        var entity = block.newBlockEntity(BlockPos.ZERO, state);
        return entity instanceof Container || entity instanceof MenuProvider;
    }

    public static boolean blockedInteraction(ServerLevel level, BlockPos clicked, ItemStack stack) {
        if (!isArena(level)) return false;
        if (!isField(level)) return true;
        if (stack.getItem() instanceof BlockItem item && container(item.getBlock().defaultBlockState()))
            return true;
        var state = level.getBlockState(clicked);
        return container(state) || state.getMenuProvider(level, clicked) != null;
    }

    public static boolean protectedBlock(ServerLevel level, BlockPos pos, BlockState next) {
        if (!isArena(level) || pos.equals(WRITING.get())) return false;
        if (!isField(level) || !BoundaryActionContext.placing() || next.isAir()
                || container(next) || !level.getWorldBorder().isWithinBounds(pos)) return true;
        var changes = placements.get(level);
        if (changes == null) return true;
        var before = level.getBlockState(pos);
        // Only fill empty/replaceable space. Never break terrain or replace existing storage.
        if (!before.isAir() && (!before.canBeReplaced() || before.hasBlockEntity())) return true;
        changes.putIfAbsent(pos.immutable(), before);
        return false;
    }

    static void place(ServerLevel level, BlockPos pos, BlockState state, int flags) {
        WRITING.set(pos);
        try {
            if (!level.setBlock(pos, state, flags) && level.getBlockState(pos) != state)
                throw new IllegalStateException("Arena block write failed at " + pos);
        } finally {
            WRITING.remove();
        }
    }
}
