package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.entity.Kappa;
import cc.thonly.reverie_dreams.entity.KappaProfession;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuWorkplaces;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.gensokyo.update.StructureRevision;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static cc.thonly.reverie_dreams.entity.KappaProfession.*;

/** Genbu's river crews. A slot survives unloading and is released only by its own occupant dying. */
public final class KappaSettlement extends SavedData {
    record Post(String name, KappaProfession job, BlockPos anchor, boolean needsFloorPlate) {
        Post(String name, KappaProfession job, int x, int y, int z) {
            this(name, job, new BlockPos(x, y, z), false);
        }
    }

    // Workers follow the stepped courts on map 63. Only the salvagers have stations in the two streams.
    private static final List<Post> RIVER_POSTS = List.of(
            new Post("repair", ENGINEER, 10106, 694, 2223),
            new Post("winding", ENGINEER, 10103, 694, 2213),
            new Post("canteen", COOK, 10113, 694, 2223),
            new Post("freight", MERCHANT, 10147, 699, 2217),
            new Post("store", MERCHANT, 10113, 694, 2220),
            new Post("east_watch", GUARD, 10173, 698, 2209),
            new Post("lenses", OPTICAL, 10139, 704, 2202),
            new Post("survey", OPTICAL, 10149, 704, 2196),
            new Post("fork_watch", GUARD, 10122, 694, 2225),
            new Post("landing", MERCHANT, 10118, 694, 2223),
            new Post("nets", ENGINEER, 10142, 699, 2220),
            new Post("pickling", COOK, 10168, 695, 2217),
            new Post("eddy", SALVAGER, 10062, 687, 2228),
            new Post("shallows", SALVAGER, 10070, 687, 2237),
            new Post("upstream", SALVAGER, 10224, 683, 2214),
            new Post("downstream", SALVAGER, 10218, 683, 2239));

    private @Nullable List<Post> roster;
    private @Nullable GenbuWaterworks mill;
    private final GenbuWorks works = new GenbuWorks();

    // Retain legacy slot names and ordering. Port locations come from the same NBT as the floor plates.
    static List<Post> posts(ServerLevel level, boolean hasPort) {
        if (!hasPort) return RIVER_POSTS;
        var posts = new ArrayList<>(RIVER_POSTS);
        for (var site : GenbuWorkplaces.PORT) {
            for (var point : StructureRevision.load(level, site.template()).metadata().functionPoints()) {
                if (!point.id().startsWith("post/")) continue;
                String name = point.id().substring("post/".length());
                var job = switch (name) {
                    case "rotor", "boiler", "press", "winder", "fitter", "antenna", "irrigation", "hoist" -> ENGINEER;
                    case "inspector", "prism", "polisher", "cartographer", "rangefinder", "fieldwork" -> OPTICAL;
                    case "stew", "pantry", "cucumber", "chef" -> COOK;
                    case "mill_gate", "night_watch", "cargo_watch", "pier_watch", "bridge_watch", "north_watch" -> GUARD;
                    case "spares", "instrument_trade", "purser", "pickle_trade", "sorting", "porter", "shipper", "sundries" -> MERCHANT;
                    default -> null;
                };
                if (job != null) posts.add(new Post(name, job, site.pos().offset(point.pos()), true));
            }
        }
        return List.copyOf(posts);
    }

    record Slot(UUID occupant, long replaceAt) {
        static final Codec<Slot> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("occupant").forGetter(Slot::occupant),
                Codec.LONG.fieldOf("replace_at").forGetter(Slot::replaceAt)).apply(i, Slot::new));
    }
    static final Codec<KappaSettlement> CODEC = Codec.unboundedMap(Codec.STRING, Slot.CODEC)
            .xmap(KappaSettlement::new, data -> Map.copyOf(data.slots));
    private static final SavedDataType<KappaSettlement> TYPE = new SavedDataType<>(
            Identifier.parse("reverie_dreams:kappa_settlement"), KappaSettlement::new, CODEC, DataFixTypes.LEVEL);
    private final Map<String, Slot> slots = new HashMap<>();

    public KappaSettlement() {}
    private KappaSettlement(Map<String, Slot> saved) { slots.putAll(saved); }

    boolean due(Post post, long now) {
        var slot = slots.get(post.name);
        return slot == null || now >= slot.replaceAt;
    }

    void fill(Post post, UUID occupant) {
        slots.put(post.name, new Slot(occupant, Long.MAX_VALUE));
        setDirty();
    }

    void release(UUID occupant, long now) {
        for (var entry : slots.entrySet()) {
            if (entry.getValue().occupant.equals(occupant) && entry.getValue().replaceAt == Long.MAX_VALUE) {
                entry.setValue(new Slot(occupant, now + 24000));
                setDirty();
                return;
            }
        }
    }

    public static void vacate(Kappa resident) {
        if (!(resident.level() instanceof ServerLevel level)) return;
        var home = level.getServer().getLevel(RDBuiltinLevels.GENSOKYO);
        if (home == null) return;
        var data = home.getDataStorage().get(TYPE);
        if (data != null) data.release(resident.getUUID(), home.getGameTime());
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 5 != 0) return;
        var level = server.getLevel(RDBuiltinLevels.GENSOKYO);
        if (level == null || !(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator)
                || !GensokyoChunkGenerator.DEFAULT_MAP.equals(generator.mapId())
                || level.players().stream().noneMatch(p -> Math.abs(p.getX() - GenbuWorkplaces.CENTER.getX()) < 112
                && Math.abs(p.getZ() - GenbuWorkplaces.CENTER.getZ()) < 112)) return;
        if (server.getTickCount() % 60 == 0) level.getDataStorage().computeIfAbsent(TYPE).populate(level, generator);
        if (level.players().stream().anyMatch(p -> GenbuWorkplaces.MILL.pos().offset(15, 4, 10)
                .closerToCenterThan(p.position(), 28))) GenbuLaboratory.tick(level);
    }

    private void populate(ServerLevel level, GensokyoChunkGenerator generator) {
        if (roster == null) {
            boolean hasPort = generator.mapData().anchors().contains(GenbuWorkplaces.MILL);
            roster = hasPort ? posts(level, true) : List.of();
            if (hasPort) mill = GenbuWaterworks.resolve(level);
        }
        if (mill != null) {
            mill.tick(level);
            var present = new ArrayList<Kappa>();
            for (var slot : slots.values()) {
                if (slot.replaceAt == Long.MAX_VALUE && level.getEntity(slot.occupant) instanceof Kappa worker) {
                    present.add(worker);
                }
            }
            works.shift(level, present);
        }
        int budget = 4;
        for (int index = 0; index < roster.size(); index++) {
            var post = roster.get(index);
            if (!due(post, level.getGameTime()) || !level.hasChunkAt(post.anchor())
                    || !level.isPositionEntityTicking(post.anchor())) continue;
            if (post.needsFloorPlate && !level.getBlockState(post.anchor.below()).is(Blocks.WAXED_CHISELED_COPPER)) continue;
            var pos = stand(level, post);
            if (pos == null) continue;
            var kappa = RDEntityTypes.KAPPA.value().create(level, EntitySpawnReason.STRUCTURE);
            if (kappa == null) continue;
            kappa.station(post.job, pos, index + (int)level.getSeed());
            kappa.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+.5, post.anchor.getX() < GenbuWorkplaces.CENTER.getX() ? -90 : 90, 0);
            if (level.addFreshEntity(kappa)) fill(post, kappa.getUUID());
            if (--budget == 0) break;
        }
    }

    private static @Nullable BlockPos stand(ServerLevel level, Post post) {
        boolean aquatic = post.job == SALVAGER;
        for (var p : BlockPos.withinManhattan(post.anchor(), 3, 4, 3)) {
            if (!level.hasChunkAt(p) || !level.isPositionEntityTicking(p) || !level.getWorldBorder().isWithinBounds(p)) continue;
            if (aquatic) {
                if (!level.getFluidState(p).is(FluidTags.WATER) || !level.getFluidState(p.above()).is(FluidTags.WATER)) continue;
            } else if (!level.getBlockState(p.below()).isCollisionShapeFullBlock(level, p.below())
                    || !level.getFluidState(p).isEmpty() || !level.getFluidState(p.above()).isEmpty()) continue;
            var box = new AABB(p).deflate(.14, 0, .14).expandTowards(0, .87, 0);
            if (level.noCollision(box) && level.getEntitiesOfClass(LivingEntity.class, box).isEmpty()) return p.immutable();
        }
        return null;
    }
}
