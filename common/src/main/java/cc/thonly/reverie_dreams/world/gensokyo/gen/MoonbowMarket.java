package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.gensokyo.BoundaryActionContext;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.gensokyo.update.StructureBlueprint;
import cc.thonly.reverie_dreams.world.gensokyo.update.StructureRevision;
import cc.thonly.reverie_dreams.world.settlement.MoonbowShop.Stall;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.nio.charset.StandardCharsets;
import java.util.*;

/** Local coordinates in the authored template. No claim on the air or the land below the cloud. */
public final class MoonbowMarket {
    private static final Identifier ID = ReverieDreams.id("lunar_rainbow_market");
    private static final Map<ServerLevel, Optional<Site>> SITES = new WeakHashMap<>();

    private MoonbowMarket() {}

    private record Counter(Stall stall, BlockPos post, Direction facing, boolean bookseller) {
        // Reserve only the single block-wide flight lane through each gap in the curtains.
        boolean inLane(BlockPos pos) {
            int dy = pos.getY() - post.getY();
            if (dy < 0 || dy >= 4) return false;
            int dx = pos.getX() - post.getX(), dz = pos.getZ() - post.getZ();
            int along = dx * facing.getStepX() + dz * facing.getStepZ();
            return along >= 0 && along <= 5 && dx * facing.getStepZ() == dz * facing.getStepX();
        }

        void spawn(ServerLevel level, Population population) {
            // Preserve the original four slot keys and UUIDs in worlds that already have the market.
            String key = stall.name().toLowerCase(Locale.ROOT) + (bookseller ? "/books" : "");
            if (population.filled.contains(key) || !level.isPositionEntityTicking(post)
                    || !level.getBlockState(post.below()).is(Blocks.BAMBOO_MOSAIC)) return;
            UUID id = UUID.nameUUIDFromBytes((ID + "/" + key).getBytes(StandardCharsets.UTF_8));
            if (level.getEntity(id) == null) {
                var merchant = RDEntityTypes.MOONBOW_MERCHANT.get().create(level, EntitySpawnReason.STRUCTURE);
                if (merchant == null) return;
                merchant.setUUID(id);
                merchant.bind(stall, post, facing, bookseller);
                if (!level.noCollision(merchant) || !level.addFreshEntity(merchant)) return;
            }
            population.filled.add(key);
            population.setDirty();
        }
    }

    // A successful arrival consumes its slot permanently, including after a kill or an unloading tick.
    private static final class Population extends SavedData {
        static final SavedDataType<Population> TYPE = new SavedDataType<>(ReverieDreams.id("moonbow_merchants"),
                Population::new, Codec.STRING.listOf().fieldOf("filled").codec().xmap(Population::new,
                population -> List.copyOf(population.filled)), DataFixTypes.LEVEL);
        final Set<String> filled = new LinkedHashSet<>();

        Population() {}
        Population(List<String> saved) { filled.addAll(saved); }
    }

    private record Site(BoundingBox bounds, List<Counter> counters, Long2ObjectOpenHashMap<Block> fixtures) {
        boolean fixture(ServerLevel level, BlockPos pos) {
            if (!bounds.isInside(pos)) return false;
            if (fixtures.isEmpty()) {
                var gen = (GensokyoChunkGenerator) level.getChunkSource().getGenerator();
                var blueprint = gen.authoredStructures(level).blueprint(ID).join();
                blueprint.chunks().forEach((chunk, slice) -> {
                    for (int i = 0; i < slice.states().length; i++) {
                        var state = slice.states()[i];
                        if (state.isAir() || state.is(Blocks.STRUCTURE_VOID)) continue;
                        fixtures.put(StructureBlueprint.position(chunk, slice.positions()[i]).asLong(), state.getBlock());
                    }
                });
            }
            Block original = fixtures.get(pos.asLong());
            return original != null && level.hasChunkAt(pos) && level.getBlockState(pos).is(original);
        }

        boolean lane(BlockPos pos) {
            if (!bounds.isInside(pos)) return false;
            for (var counter : counters) if (counter.inLane(pos)) return true;
            return false;
        }
    }

    private static Site site(ServerLevel level) {
        if (!GensokyoWorlds.isGensokyo(level)) return null;
        return SITES.computeIfAbsent(level, MoonbowMarket::locate).orElse(null);
    }

    private static Optional<Site> locate(ServerLevel level) {
        if (!(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator gen)) return Optional.empty();
        for (var anchor : gen.mapData().anchors()) {
            if (!anchor.id().equals(ID) || anchor.template() == null || anchor.scale() != 1) continue;
            var mirror = Mirror.valueOf(anchor.mirror().toUpperCase(Locale.ROOT));
            var rotation = Rotation.valueOf(anchor.rotation().toUpperCase(Locale.ROOT));
            var last = new BlockPos(StructureRevision.load(level, anchor.template()).metadata().size()).offset(-1, -1, -1);
            var end = anchor.pos().offset(StructureTemplate.transform(last, mirror, rotation, BlockPos.ZERO));
            var counters = new ArrayList<Counter>();
            for (var stall : Stall.values()) {
                boolean west = stall == Stall.RED || stall == Stall.PURPLE;
                // Vanilla flower pot collision misses the tall plant model. Use the low lamps
                // for an unobstructed eye line, and the short amethyst bud at the bookshop.
                int z = switch (stall) {
                    case RED -> 55;
                    case BLUE -> 53;
                    case GREEN, PURPLE -> 43;
                };
                int booksZ = switch (stall) {
                    case RED -> 57;
                    case BLUE -> 59;
                    case GREEN, PURPLE -> 37;
                };
                var facing = rotation.rotate(mirror.mirror(west ? Direction.EAST : Direction.WEST));
                for (int window : new int[]{z, booksZ}) {
                    var local = new BlockPos(west ? 37 : 59, 14, window);
                    var pos = anchor.pos().offset(StructureTemplate.transform(local, mirror, rotation, BlockPos.ZERO));
                    counters.add(new Counter(stall, pos, facing, window == booksZ));
                }
            }
            return Optional.of(new Site(BoundingBox.fromCorners(anchor.pos(), end), counters, new Long2ObjectOpenHashMap<>()));
        }
        return Optional.empty();
    }

    static void tick(ServerLevel level) {
        if (level.getGameTime() % 20 != 0) return;
        var site = site(level);
        if (site == null) return;
        var population = level.getDataStorage().computeIfAbsent(Population.TYPE);
        for (var counter : site.counters()) counter.spawn(level, population);
    }

    public static boolean protectedBlock(ServerLevel level, BlockPos pos) {
        var site = site(level);
        return site != null && site.fixture(level, pos);
    }

    public static boolean blockedPlacement(ServerLevel level, BlockPos pos) {
        var site = site(level);
        return site != null && (site.lane(pos) || site.fixture(level, pos));
    }

    public static boolean blockedWrite(ServerLevel level, BlockPos pos, BlockState state) {
        if (!BoundaryActionContext.active()) return false;
        return state.isAir() ? protectedBlock(level, pos) : blockedPlacement(level, pos);
    }

    public static boolean blockedUse(ServerLevel level, BlockPos pos, Direction side, ItemStack stack) {
        var site = site(level);
        if (site == null) return false;
        boolean placing = stack.getItem() instanceof BlockItem;
        if (placing && site.lane(pos.relative(side))) return true;
        if (!site.fixture(level, pos)) return false;
        var state = level.getBlockState(pos);
        // Permit a bridge or ladder against the cloud edge. Protect pots, books, lanterns and other fittings.
        if (placing && state.isCollisionShapeFullBlock(level, pos) && !state.hasBlockEntity()) return false;
        return state.getMenuProvider(level, pos) == null;
    }
}
