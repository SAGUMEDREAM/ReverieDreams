package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltInDimensions;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldBiomeSource;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.LevelStem;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

/** Runtime-only worlds. Their terrain is generated normally, never pasted over an existing world. */
public final class ArenaProtection {
    private static final List<ResourceKey<Level>> FIELDS = IntStream.range(0, ArenaPool.SIZE)
            .mapToObj(i -> RDBuiltinLevels.getOrCreateRegistryKey("boss_instance_" + i)).toList();
    private static final List<ResourceKey<Level>> GARDENS = IntStream.range(0, ArenaPool.SIZE)
            .mapToObj(i -> RDBuiltinLevels.getOrCreateRegistryKey("boss_netherworld_" + i)).toList();
    private static final ThreadLocal<BlockPos> WRITING = new ThreadLocal<>();

    private ArenaProtection() {}

    public static Set<Map.Entry<ResourceKey<LevelStem>, LevelStem>> instances(
            Set<Map.Entry<ResourceKey<LevelStem>, LevelStem>> entries) {
        var base = entries.stream().map(Map.Entry::getValue)
                .filter(stem -> stem.generator() instanceof GensokyoChunkGenerator gen
                        && GensokyoChunkGenerator.DEFAULT_MAP.equals(gen.mapId()))
                .findFirst().orElse(null);
        var result = new LinkedHashSet<>(entries);
        if (base != null) {
            for (var key : FIELDS) {
                addInstance(result, key, new LevelStem(base.type(), new GensokyoChunkGenerator(
                        base.generator().getBiomeSource(), GensokyoChunkGenerator.DEFAULT_MAP)));
            }
        }
        for (var entry : entries) {
            var stem = entry.getValue();
            if (!entry.getKey().equals(RDBuiltInDimensions.NETHERWORLD)
                    || !(stem.generator() instanceof NetherworldChunkGenerator generator)
                    || !(generator.getBiomeSource() instanceof NetherworldBiomeSource biomes)) continue;
            for (var key : GARDENS) {
                addInstance(result, key, new LevelStem(stem.type(), new NetherworldChunkGenerator(biomes.copy())));
            }
        }
        return result;
    }

    private static void addInstance(Set<Map.Entry<ResourceKey<LevelStem>, LevelStem>> entries,
                                    ResourceKey<Level> key, LevelStem value) {
        var stem = ResourceKey.create(Registries.LEVEL_STEM, key.identifier());
        if (entries.stream().anyMatch(e -> e.getKey().equals(stem)))
            throw new IllegalStateException("Reserved boss dimension " + stem.identifier());
        entries.add(Map.entry(stem, value));
    }

    static ResourceKey<Level> field(int slot) { return FIELDS.get(slot); }

    static ResourceKey<Level> field(int slot, BossSite.Terrain terrain) {
        return switch (terrain) {
            case GENSOKYO -> field(slot);
            case NETHERWORLD -> GARDENS.get(slot);
        };
    }

    public static boolean isField(Level level) {
        return FIELDS.contains(level.dimension()) || GARDENS.contains(level.dimension());
    }

    public static boolean isArena(Level level) {
        return level.dimension().equals(RDBuiltinLevels.NPC_PROTOTYPE_ARENA) || isField(level);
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
        if (stack.getItem() instanceof BlockItem || stack.getItem() instanceof BucketItem)
            return true;
        var state = level.getBlockState(clicked);
        return container(state) || state.getMenuProvider(level, clicked) != null;
    }

    public static boolean protectedBlock(ServerLevel level, BlockPos pos, BlockState next) {
        // Only arena construction and restoration may change the field.
        return isArena(level) && !pos.equals(WRITING.get());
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
