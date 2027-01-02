package cc.thonly.reverie_dreams.world.netherworld;

import cc.thonly.reverie_dreams.registry.content.GensokyoLandmarkKeys;
import cc.thonly.reverie_dreams.registry.content.GensokyoLandmarks;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinBiomes;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.gensokyo.landmark.MuenzukaFindFeature;
import cc.thonly.reverie_dreams.world.netherworld.NetherSpirit.Kind;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.Region;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import static cc.thonly.reverie_dreams.world.netherworld.NetherworldVisit.LIGHTS;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldVisit.SEAL;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldVisit.SUPPER;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldVisit.night;

/** Personal garden routes and bounded encounters in already loaded wilderness. */
final class NetherworldSpirits {
    private static final Map<ServerPlayer, NetherSpirit> GUIDES = new WeakHashMap<>();
    private static final List<BlockPos> STOPS = List.of(NetherworldGate.GATE, LIGHTS.get(0), LIGHTS.get(1),
            LIGHTS.get(2), SUPPER, SEAL);

    private NetherworldSpirits() {}

    static void clear() { GUIDES.clear(); }

    static boolean guide(ServerLevel level, ServerPlayer player, BlockPos start, BlockPos end) {
        var old = GUIDES.remove(player);
        if (old != null) old.discard();
        var path = route(start, end);
        var spirit = create(level, RDEntityTypes.GARDEN_WISP.value(), Kind.GARDEN_WISP, path.getFirst());
        spirit.guide(player, path);
        if (!level.addFreshEntity(spirit)) return false;
        GUIDES.put(player, spirit);
        return true;
    }

    // Each link is reversible, including visits where the lanterns were lit out of order.
    static List<Vec3> route(BlockPos start, BlockPos end) {
        int a = STOPS.indexOf(start);
        int b = STOPS.indexOf(end);
        var path = new ArrayList<Vec3>();
        for (int i = Math.min(a, b); i < Math.max(a, b); i++) {
            switch (i) {
                case 0 -> {
                    path.add(point(0, 81, 264));
                    for (int z = 249; z >= 155; z--) {
                        path.add(point(0, NetherworldTerrain.sample(0, 0, z).floor() + 2.2, z));
                    }
                    path.add(point(0, 145, 123));
                    path.add(point(5, 145, 123));
                }
                case 1 -> path.addAll(List.of(point(5, 145, 123), point(0, 145, 123),
                        point(0, 145, 91), point(0, 148, 82), point(0, 148, 74), point(0, 145, 65),
                        point(0, 145, 63), point(-8, 145, 63)));
                case 2 -> path.addAll(List.of(point(-8, 145, 63), point(0, 145, 63), point(0, 145, 44),
                        point(28, 145, 44), point(28, 145, 40)));
                case 3 -> path.addAll(List.of(point(28, 145, 40), point(28, 145, 39), point(34, 145, 39),
                        point(34, 147, 36), point(34, 147, 34), point(23, 147, 34),
                        point(23, 147, -10), point(22, 147, -10), point(22, 147, -15)));
                case 4 -> path.addAll(List.of(point(22, 147, -15), point(22, 147, -10),
                        point(0, 147, -10), point(0, 147, -40), point(0, 145, -43),
                        point(0, 145, -102), point(3, 145, -102)));
            }
        }
        return a < b ? path : path.reversed();
    }

    private static Vec3 point(int x, double y, int z) { return new Vec3(x + .5, y, z + .5); }

    private static NetherSpirit create(ServerLevel level, EntityType<NetherSpirit> type, Kind kind, Vec3 pos) {
        var spirit = new NetherSpirit(type, level, kind);
        spirit.setPos(pos);
        return spirit;
    }

    static void butterflies(ServerLevel level) {
        var center = Vec3.atCenterOf(SEAL).add(0, 1.35, 2.8);
        if (!level.getEntitiesOfClass(NetherSpirit.class, new AABB(SEAL).inflate(7),
                s -> s.kind() == Kind.RETURNING_BUTTERFLY).isEmpty()) return;
        for (int i = 0; i < 3; i++) {
            double angle = i * Math.PI * 2 / 3;
            Vec3 pos = center.add(Math.cos(angle) * 2, 0, Math.sin(angle) * 2);
            var spirit = create(level, RDEntityTypes.RETURNING_BUTTERFLY.value(), Kind.RETURNING_BUTTERFLY, pos);
            spirit.drift(center, angle, true);
            level.addFreshEntity(spirit);
        }
    }

    // The Gensokyo preset can occupy the Overworld slot. Classify the actual world first.
    private enum Realm {
        NETHERWORLD(NetherworldBiomes.key(Region.GRAVES), 1),
        GENSOKYO(RDBuiltinBiomes.GENSOKYO_MUENZUKA, 3),
        OVERWORLD(Biomes.PALE_GARDEN, 6);

        final ResourceKey<Biome> graves;
        final int interval;

        Realm(ResourceKey<Biome> graves, int interval) {
            this.graves = graves;
            this.interval = interval;
        }
    }

    private static @Nullable Realm realm(ServerLevel level) {
        if (level.dimension().equals(RDBuiltinLevels.NETHERWORLD)) return Realm.NETHERWORLD;
        if (GensokyoWorlds.isGensokyo(level)) return Realm.GENSOKYO;
        return level.dimension().equals(Level.OVERWORLD) ? Realm.OVERWORLD : null;
    }

    static void ambientTick(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.isRemoved()) return;
        ServerLevel level = player.level();
        Realm realm = realm(level);
        if (realm == null) return;
        // Five-second checks. Outside the Netherworld these are occasional encounters.
        if (realm.interval > 1 && level.getRandom().nextInt(realm.interval) != 0) return;
        populate(level, player, realm);
    }

    static boolean graveAt(ServerLevel level, BlockPos pos) {
        Realm realm = realm(level);
        return realm != null && graveAt(realm, level.getBiome(pos), pos);
    }

    private static boolean graveAt(Realm realm, Holder<Biome> biome, BlockPos pos) {
        if (biome.is(realm.graves)) return true;
        // Some Muenzuka columns resolve to the vanilla pale garden in the running map.
        return realm == Realm.GENSOKYO && biome.is(Biomes.PALE_GARDEN)
                && GensokyoLandmarks.get(GensokyoLandmarkKeys.MUENZUKA.identifier())
                .filter(site -> site.horizontalDistance(pos.getX() + .5, pos.getZ() + .5) <= 256).isPresent();
    }

    private static @Nullable Kind habitat(ServerLevel level, Realm realm, BlockPos pos, long time) {
        if (realm == Realm.NETHERWORLD && NetherworldTerrain.distance(pos.getX(), pos.getZ()) <= NetherworldTerrain.CORE_RADIUS) return null;
        var biome = level.getBiome(pos);
        boolean dusk = time >= 11500 && time < 15500;
        if (night(time) && graveAt(realm, biome, pos)) return Kind.GRAVE_LANTERN;
        if (realm == Realm.NETHERWORLD) {
            if (dusk && biome.is(NetherworldBiomes.key(Region.LAKE))) return Kind.FERRY_SPIRIT;
            if (biome.is(NetherworldBiomes.key(Region.BUTTERFLY))) return Kind.RETURNING_BUTTERFLY;
        } else if (realm == Realm.GENSOKYO) {
            if ((dusk || night(time)) && biome.is(RDBuiltinBiomes.GENSOKYO_PHANTOM_MEADOW)) return Kind.RETURNING_BUTTERFLY;
            if (dusk && biome.is(Biomes.RIVER) && GensokyoLandmarks.get(GensokyoLandmarkKeys.SANZU_RIVER.identifier())
                    .filter(site -> site.horizontalDistance(pos.getX() + .5, pos.getZ() + .5) <= 512).isPresent()) {
                return Kind.FERRY_SPIRIT;
            }
        } else {
            if ((dusk || night(time)) && biome.is(Biomes.CHERRY_GROVE)) return Kind.RETURNING_BUTTERFLY;
            if (dusk && biome.is(Biomes.RIVER)) return Kind.FERRY_SPIRIT;
        }
        return null;
    }

    private static void populate(ServerLevel level, ServerPlayer player, Realm realm) {
        if (!level.getGameRules().get(GameRules.SPAWN_MOBS)) return;
        var origin = player.blockPosition();
        long time = Math.floorMod(level.getOverworldClockTime(), 24000L);
        Kind kind = habitat(level, realm, origin, time);
        if (kind == null) return;
        if (!level.getEntitiesOfClass(NetherSpirit.class, player.getBoundingBox().inflate(36)).isEmpty()) return;
        var random = level.getRandom();
        var height = realm == Realm.NETHERWORLD || kind == Kind.FERRY_SPIRIT
                ? Heightmap.Types.MOTION_BLOCKING : Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
        for (int attempt = 0; attempt < 8; attempt++) {
            int x = origin.getX() + random.nextInt(33) - 16;
            int z = origin.getZ() + random.nextInt(33) - 16;
            if (!level.hasChunkAt(new BlockPos(x, origin.getY(), z))) continue;
            int y = level.getHeight(height, x, z);
            BlockPos base = new BlockPos(x, y, z);
            if (base.distSqr(origin) < 36 || Math.abs(origin.getY() - y) > 10
                    || !level.getWorldBorder().isWithinBounds(base) || habitat(level, realm, base, time) != kind) continue;
            if (kind == Kind.FERRY_SPIRIT) {
                if (ferry(level, base, realm, time)) return;
            } else if (level.getFluidState(base.below()).isEmpty()) {
                if (realm != Realm.NETHERWORLD) {
                    var ground = level.getBlockState(base.below());
                    if (!(ground.is(BlockTags.DIRT) || ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.PODZOL)
                            || ground.is(Blocks.MOSS_BLOCK) || ground.is(Blocks.PALE_MOSS_BLOCK))
                            || level.getBrightness(LightLayer.BLOCK, base) > 7) continue;
                }
                boolean butterfly = kind == Kind.RETURNING_BUTTERFLY;
                var type = butterfly ? RDEntityTypes.RETURNING_BUTTERFLY : RDEntityTypes.GRAVE_LANTERN;
                var pos = point(x, y + (butterfly ? .28 : .82), z);
                var spirit = create(level, type.value(), kind, pos);
                if (!level.noBlockCollision(spirit, spirit.getBoundingBox())) continue;
                spirit.drift(pos, random.nextDouble() * 2 * Math.PI, false);
                if (!butterfly && realm == Realm.GENSOKYO && random.nextInt(3) == 0) spirit.bringMist();
                if (level.addFreshEntity(spirit)) return;
            }
        }
    }

    // One shared roll per natural lantern. No extra spawn loop or rewards per observer.
    static boolean mist(ServerLevel level, NetherSpirit spirit) {
        if (!night(level.getOverworldClockTime()) || !GensokyoWorlds.isGensokyo(level)
                || !level.getGameRules().get(GameRules.SPAWN_MOBS) || !graveAt(level, spirit.blockPosition()))
            return false;
        Vec3 pos = spirit.position();
        level.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y - .4, pos.z, 10, 1.45, .14, 1.45, .006);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.x, pos.y, pos.z, 5, .35, .6, .35, .015);
        if (spirit.tickCount < 100) return true;
        if (level.getGameRules().get(GameRules.MOB_DROPS) && level.getGameRules().get(GameRules.ENTITY_DROPS)
                && level.getNearestPlayer(pos.x, pos.y, pos.z, 24, false) != null) {
            var table = level.getServer().reloadableRegistries().getLootTable(MuenzukaFindFeature.LOOT);
            var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, pos)
                    .withParameter(LootContextParams.THIS_ENTITY, spirit)
                    .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
                    .create(LootContextParamSets.ARCHAEOLOGY);
            var items = table.getRandomItems(params);
            if (!items.isEmpty()) {
                var item = new ItemEntity(level, pos.x, pos.y, pos.z, items.getFirst());
                item.setDefaultPickUpDelay();
                level.addFreshEntity(item);
            }
        }
        return false;
    }

    // Sound out a few nearby columns. A school drifts towards the shallowest one.
    private static boolean ferry(ServerLevel level, BlockPos base, Realm realm, long time) {
        var water = new ArrayList<BlockPos>();
        int minDepth = Integer.MAX_VALUE;
        BlockPos bank = base;
        for (int i = -4; i <= 4; i++) {
            BlockPos pos = base.offset(i, 0, 0);
            if (!level.hasChunkAt(pos) || !level.isEmptyBlock(pos)
                    || !level.getWorldBorder().isWithinBounds(pos) || habitat(level, realm, pos, time) != Kind.FERRY_SPIRIT
                    || !level.getFluidState(pos.below()).is(FluidTags.WATER)) continue;
            int depth = pos.getY() - level.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ());
            if (depth < minDepth) {
                minDepth = depth;
                bank = pos;
            }
            water.add(pos);
        }
        if (water.size() < 2) return false;
        int count = Math.min(water.size(), 2 + level.getRandom().nextInt(3));
        for (int i = 0; i < count; i++) {
            Vec3 pos = Vec3.atCenterOf(water.get(i * water.size() / count));
            var spirit = create(level, RDEntityTypes.FERRY_SPIRIT.value(), Kind.FERRY_SPIRIT, pos);
            spirit.drift(Vec3.atCenterOf(bank), 2 * Math.PI * i / count, false);
            level.addFreshEntity(spirit);
        }
        return true;
    }
}
