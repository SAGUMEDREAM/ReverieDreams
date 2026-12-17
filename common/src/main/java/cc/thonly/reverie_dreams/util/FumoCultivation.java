package cc.thonly.reverie_dreams.util;

import cc.thonly.reverie_dreams.block.base.AbstractCropBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/** Server-only cultivation pulses shared by all placed Fumos in a level. */
public final class FumoCultivation {
    public static final int RADIUS = 6;
    public static final int VERTICAL_RADIUS = 3;
    private static final int INTERVAL = 20;
    private static final Map<ServerLevel, Pulse> PULSES = new WeakHashMap<>();

    private FumoCultivation() {
    }

    public static void tick(ServerLevel level, BlockPos origin) {
        long time = level.getGameTime();
        if (time % INTERVAL != 0) {
            return;
        }
        Pulse pulse = PULSES.computeIfAbsent(level, ignored -> new Pulse());
        pulse.begin(time);
        int randomTickSpeed = level.getGameRules().get(GameRules.RANDOM_TICK_SPEED);
        if (randomTickSpeed > 0) {
            growCrops(level, origin, pulse, randomTickSpeed);
        }
        AABB area = new AABB(origin).inflate(RADIUS, VERTICAL_RADIUS, RADIUS);
        for (Animal animal : level.getEntitiesOfClass(Animal.class, area, Animal::isBaby)) {
            BlockPos target = animal.blockPosition();
            if (inRange(origin, target) && level.isPositionEntityTicking(target)
                    && pulse.animals.add(animal.getUUID())) {
                animal.setAge(acceleratedAge(animal.getAge()));
            }
        }
    }

    private static void growCrops(ServerLevel level, BlockPos origin, Pulse pulse, int speed) {
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                if (x * x + z * z > RADIUS * RADIUS) {
                    continue;
                }
                for (int y = -VERTICAL_RADIUS; y <= VERTICAL_RADIUS; y++) {
                    target.setWithOffset(origin, x, y, z);
                    // The shared positional roll makes overlapping Fumos select identical candidates.
                    if (!selected(target.asLong(), pulse.time, speed) || !pulse.crops.add(target.asLong())) {
                        continue;
                    }
                    var chunk = level.getChunkSource().getChunkNow(target.getX() >> 4, target.getZ() >> 4);
                    if (chunk == null || !level.isPositionEntityTicking(target)) {
                        continue;
                    }
                    var state = chunk.getBlockState(target);
                    if (canGrow(level, target, state)) {
                        state.randomTick(level, target, level.getRandom());
                    }
                }
            }
        }
    }

    static boolean canGrow(LevelReader level, BlockPos pos, BlockState state) {
        if (!state.isRandomlyTicking() || !isCrop(state)) {
            return false;
        }
        // Query only; randomTick still owns natural growth, light and soil conditions.
        return !(state.getBlock() instanceof BonemealableBlock growable)
                || growable.isValidBonemealTarget(level, pos, state);
    }

    static boolean isCrop(BlockState state) {
        if (state.is(BlockTags.CROPS)
                || state.getBlock().builtInRegistryHolder().tags().anyMatch(tag -> isCommonCropTag(tag.location()))) {
            return true;
        }
        Block block = state.getBlock();
        return block instanceof CropBlock || block instanceof AbstractCropBlock
                || block instanceof StemBlock || block instanceof NetherWartBlock
                || block instanceof CocoaBlock || block instanceof SweetBerryBushBlock
                || block instanceof SugarCaneBlock;
    }

    private static boolean isCommonCropTag(Identifier id) {
        return id.getNamespace().equals("c")
                && (id.getPath().equals("crops") || id.getPath().startsWith("crops/"));
    }

    static boolean inRange(BlockPos origin, BlockPos target) {
        int x = target.getX() - origin.getX();
        int z = target.getZ() - origin.getZ();
        return x * x + z * z <= RADIUS * RADIUS
                && Math.abs(target.getY() - origin.getY()) <= VERTICAL_RADIUS;
    }

    static int acceleratedAge(int age) {
        return age < 0 ? Math.min(0, age + 10) : age;
    }

    static boolean selected(long position, long time, int speed) {
        // SplitMix64 gives each position a stable, well-distributed roll for this pulse.
        long hash = position + time * 0x9E3779B97F4A7C15L;
        hash = (hash ^ (hash >>> 30)) * 0xBF58476D1CE4E5B9L;
        hash = (hash ^ (hash >>> 27)) * 0x94D049BB133111EBL;
        hash ^= hash >>> 31;
        // Twenty ticks * 50% extra * randomTickSpeed / 4096 per block.
        return (hash & 4095) < Math.min(4096L, Math.max(0L, (long) speed * 10));
    }

    static final class Pulse {
        private long time = Long.MIN_VALUE;
        final Set<Long> crops = new HashSet<>();
        final Set<UUID> animals = new HashSet<>();

        void begin(long currentTime) {
            if (time != currentTime) {
                time = currentTime;
                crops.clear();
                animals.clear();
            }
        }
    }
}
