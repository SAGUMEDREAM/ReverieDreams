package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Arrivals on the loaded street perimeter; no resurrection or chunk loading. */
public final class HumanStreetArrivals {
    static final long ARRIVAL_DELAY = 2400;

    public static final class State extends SavedData {
        public static final Codec<State> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.optionalFieldOf("point").forGetter(s -> Optional.ofNullable(s.point)),
                Codec.LONG.optionalFieldOf("due", 0L).forGetter(s -> s.due),
                UUIDUtil.STRING_CODEC.optionalFieldOf("newcomer").forGetter(s -> Optional.ofNullable(s.newcomer)),
                UUIDUtil.STRING_CODEC.optionalFieldOf("predecessor").forGetter(s -> Optional.ofNullable(s.predecessor)),
                HumanVillageStreet.Resident.CODEC.listOf().optionalFieldOf("departed", List.of()).forGetter(s -> s.departed),
                Codec.BOOL.optionalFieldOf("automatic", true).forGetter(s -> s.automatic)
        ).apply(i, State::new));
        public static final SavedDataType<State> TYPE = new SavedDataType<>(Identifier.parse("reverie_dreams:human_street_arrivals"),
                () -> new State(Optional.empty(), 0, Optional.empty(), Optional.empty(), List.of(), true), CODEC, DataFixTypes.LEVEL);
        private BlockPos point;
        private long due;
        private UUID newcomer;
        private UUID predecessor;
        private final List<HumanVillageStreet.Resident> departed = new ArrayList<>();
        private boolean automatic;
        private int perimeterCandidate;
        private int pathStep;
        private long nextCheck;
        private String status = "等待死亡空位；自动寻找街区外围到访点";

        private State(Optional<BlockPos> point, long due, Optional<UUID> newcomer, Optional<UUID> predecessor,
                      List<HumanVillageStreet.Resident> departed, boolean automatic) {
            this.point = point.orElse(null); this.due = due; this.newcomer = newcomer.orElse(null);
            this.predecessor = predecessor.orElse(null); this.departed.addAll(departed);
            this.automatic = automatic;
        }
        public @Nullable BlockPos point() { return this.point; }
        public long due() { return this.due; }
        public String status() { return this.point == null && !this.automatic ? "已关闭到访；不会自动补人" : this.status; }
        public boolean automatic() { return this.automatic; }
        public List<HumanVillageStreet.Resident> departed() { return List.copyOf(this.departed); }
    }

    private HumanStreetArrivals() {}
    public static @Nullable State existing(ServerLevel level) { return level.getDataStorage().get(State.TYPE); }

    static void noteDeath(ServerLevel level) {
        var state = level.getDataStorage().computeIfAbsent(State.TYPE);
        // A later death must not continually postpone an already waiting arrival.
        var street = HumanVillageStreet.existing(level);
        if (state.due == 0 || street != null && state.predecessor == null
                && street.residents().stream().filter(HumanVillageStreet.Resident::deceased).count() == 1)
            state.due = level.getGameTime() + ARRIVAL_DELAY;
        state.setDirty();
    }

    public static boolean bind(ServerLevel level, BlockPos point) {
        var shop = level.getDataStorage().get(HumanVillageShop.State.TYPE);
        if (!level.getServer().isSameThread() || shop == null || shop.binding() == null
                || point.distSqr(shop.binding().locations().post()) > 40 * 40
                || !safeArrival(level, point)) return false;
        var state = level.getDataStorage().computeIfAbsent(State.TYPE);
        state.point = point.immutable(); state.automatic = false; state.pathStep = 0; state.nextCheck = 0;
        state.status = "已指定到访点；等待确认死亡空位及到访时间";
        state.setDirty();
        return true;
    }

    public static void disable(ServerLevel level) {
        var state = level.getDataStorage().computeIfAbsent(State.TYPE);
        state.point = null; state.automatic = false; state.pathStep = 0; state.setDirty();
    }

    public static void automatic(ServerLevel level) {
        var state = level.getDataStorage().computeIfAbsent(State.TYPE);
        state.point = null; state.automatic = true; state.pathStep = 0; state.nextCheck = 0; state.setDirty();
    }

    /** Remains active even when every original resident has died. Only existing street data is inspected. */
    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 60 != 0) return;
        for (var level : server.getAllLevels()) tick(level);
    }

    static void tick(ServerLevel level) {
        var street = HumanVillageStreet.existing(level);
        if (street == null) return;
        var state = existing(level);
        if (state == null) {
            // Upgrade streets which already had a death recorded before arrivals were installed.
            if (street.residents().stream().anyMatch(HumanVillageStreet.Resident::deceased)) noteDeath(level);
            return;
        }
        if (state.point == null && !state.automatic || level.getGameTime() < state.nextCheck) return;
        state.nextCheck = level.getGameTime() + 60;
        var vacancy = street.residents().stream().filter(HumanVillageStreet.Resident::deceased)
                .filter(r -> state.predecessor == null || state.predecessor.equals(r.id()))
                .min(Comparator.comparingInt(HumanVillageStreet.Resident::slot)).orElse(null);
        if (vacancy == null) {
            state.status = "六个槽位无已确认死亡空位；卸载不会补人";
            if (state.predecessor != null) { state.predecessor = null; state.newcomer = null; state.pathStep = 0; state.setDirty(); }
            return;
        }
        if (level.getGameTime() < state.due) { state.status = "有死亡空位，等待流浪汉到访冷却"; return; }
        if (state.point == null) {
            choosePerimeter(level, state, vacancy.home());
            if (state.point == null) return;
        }
        if (!level.areEntitiesLoaded(ChunkPos.containing(state.point).pack())
                || !level.areEntitiesLoaded(ChunkPos.containing(vacancy.home()).pack())
                || !safeArrival(level, state.point)) {
            state.status = "到访点/住处未加载或到访点不可站立，等待";
            state.pathStep = 0;
            if (state.automatic) { state.point = null; state.setDirty(); }
            return;
        }
        if (!HumanResidenceGoal.allowedActivitySite(level, vacancy.home())) { state.status = "住处位于固定建筑，拒绝入住"; return; }
        if (level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator) {
            var structures = generator.prepareAuthoredStructures(level);
            if (!structures.isDone() || structures.isCompletedExceptionally() || !structures.join().humanResidenceAt(vacancy.home())) {
                state.status = "原生成住宅资格已失效，等待检查"; return;
            }
        }
        var data = SettlementPilotData.getOrCreate(level);
        if (data.haul(vacancy.id()) != null && !SettlementPilotData.cancelHaul(level, vacancy.id())) {
            state.status = "前任货物待退回原供货箱；源箱未加载/空间不足，暂缓接任"; return;
        }
        if (state.newcomer == null) {
            state.predecessor = vacancy.id(); state.newcomer = UUID.randomUUID(); state.setDirty();
        }
        // No normal save can interleave this server-thread transaction. Retain the pending UUID on a retry.
        if (level.getEntity(state.newcomer) != null) { state.status = "到访身份已存在，停止生成并等待检查"; return; }
        var human = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.EVENT);
        if (human == null) { state.status = "无法创建到访居民"; return; }
        human.setUUID(state.newcomer);
        human.setResidenceBed(vacancy.home());
        human.snapTo(Vec3.atBottomCenterOf(state.point));
        if (!level.noCollision(human) || SettlementBed.status(human, level, vacancy.home()) != SettlementBed.Status.AVAILABLE
                || !level.getEntitiesOfClass(HumanEntity.class, new AABB(vacancy.home()).inflate(48),
                other -> other.isAlive() && vacancy.home().equals(other.residenceBed())).isEmpty()) {
            state.status = "到访点碰撞、床不可用或已有居民认领，等待"; state.pathStep = 0; return;
        }
        var homes = SettlementBed.humanApproaches(level, vacancy.home());
        if (homes.isEmpty()) { state.status = "床边没有可站位置"; state.pathStep = 0; return; }
        BlockPos post = vacancy.post();
        if (vacancy.slot() == 0) {
            var shop = level.getDataStorage().get(HumanVillageShop.State.TYPE);
            if (shop == null || shop.binding() == null) return;
            post = shop.binding().locations().post();
        }
        if (post != null && !HumanResidenceGoal.loadedStand(level, post)) {
            state.status = "前任日间去处不可用，等待检查"; state.pathStep = 0; return;
        }
        BlockPos from = state.pathStep == 0 ? state.point : state.pathStep == 3 ? post : homes.getFirst();
        List<BlockPos> targets = state.pathStep == 0 || state.pathStep == 3 ? homes
                : state.pathStep == 1 ? List.of(state.point) : List.of(post);
        var search = ((SettlementGroundNavigation) human.getNavigation()).findResidencePath(level, targets, from);
        if (search.result() == SettlementGroundNavigation.StartResult.BUDGET_EXHAUSTED) return;
        if (search.result() != SettlementGroundNavigation.StartResult.STARTED) {
            state.status = "到访点/住处/日间去处往返不通，等待调整";
            state.pathStep = 0; state.nextCheck = level.getGameTime() + 600;
            if (state.automatic) { state.point = null; state.setDirty(); }
            return;
        }
        if (++state.pathStep < (post == null ? 2 : 4)) { state.status = "接任前核对往返路线 " + state.pathStep; return; }
        human.finalizeSpawn(level, level.getCurrentDifficultyAt(state.point), EntitySpawnReason.EVENT, null);
        if (post != null) human.setResidencePost(post, vacancy.slot() < 2);
        if (!level.addFreshEntity(human)) { state.pathStep = 0; state.status = "到访实体未加入世界，保留身份待重试"; return; }
        if (vacancy.slot() == 0 && !HumanVillageShop.replaceOwner(level, human, vacancy.id())) {
            human.discard(); state.pathStep = 0; state.status = "店铺布局/箱子/报价不可接任，等待检查"; return;
        }
        HumanVillageStreet.replace(street, vacancy, human);
        state.departed.add(vacancy);
        // Cargo is settled before replacement, so the bounded history never hides unreturned goods.
        if (state.departed.size() > 64) state.departed.removeFirst();
        state.predecessor = null; state.newcomer = null; state.pathStep = 0;
        state.due = level.getGameTime() + ARRIVAL_DELAY;
        state.status = "新到访居民已入住槽位 " + vacancy.slot() + "；前任保持死亡，未继承私人财产/关系";
        state.setDirty();
    }

    /** One of thirty-two perimeter columns per check; never loads a chunk for an arrival. */
    private static void choosePerimeter(ServerLevel level, State state, BlockPos home) {
        var shop = level.getDataStorage().get(HumanVillageShop.State.TYPE);
        if (shop == null || shop.binding() == null) return;
        var center = shop.binding().locations().post();
        int candidate = Math.floorMod(state.perimeterCandidate++, 32);
        int radius = candidate < 16 ? 24 : 32;
        int[][] directions = {{2, 0}, {2, 1}, {2, 2}, {1, 2}, {0, 2}, {-1, 2}, {-2, 2}, {-2, 1},
                {-2, 0}, {-2, -1}, {-2, -2}, {-1, -2}, {0, -2}, {1, -2}, {2, -2}, {2, -1}};
        int[] direction = directions[candidate % 16];
        BlockPos column = center.offset(radius * direction[0] / 2, 0, radius * direction[1] / 2);
        state.status = "分批寻找已加载的街区外围安全位置 " + (candidate + 1) + "/32";
        if (column.distSqr(home) > 48 * 48) return;
        var chunk = level.getChunkSource().getChunkNow(column.getX() >> 4, column.getZ() >> 4);
        if (chunk == null || !level.areEntitiesLoaded(chunk.getPos().pack())) return;
        for (int dy = 8; dy >= -8; dy--) {
            BlockPos position = column.above(dy);
            if (!safeArrival(level, position) || !level.canSeeSky(position)) continue;
            if (level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator) {
                var structures = generator.prepareAuthoredStructures(level);
                if (!structures.isDone() || structures.isCompletedExceptionally() || structures.join().humanResidenceAt(position)) continue;
            }
            state.point = position; state.pathStep = 0; state.setDirty(); return;
        }
    }

    /** Read only loaded columns; nearby fire, damaging floors and fluids are not arrival sites. */
    static boolean safeArrival(ServerLevel level, BlockPos point) {
        if (!HumanResidenceGoal.loadedStand(level, point)) return false;
        for (BlockPos pos : BlockPos.betweenClosed(point.offset(-1, -1, -1), point.offset(1, 1, 1))) {
            var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null) return false;
            var block = chunk.getBlockState(pos);
            if (!block.getFluidState().isEmpty() || block.is(net.minecraft.tags.BlockTags.FIRE)
                    || block.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK)
                    || block.is(net.minecraft.world.level.block.Blocks.CACTUS)
                    || block.is(net.minecraft.world.level.block.Blocks.SWEET_BERRY_BUSH)
                    || block.is(net.minecraft.world.level.block.Blocks.WITHER_ROSE)
                    || block.is(net.minecraft.world.level.block.Blocks.POWDER_SNOW)
                    || block.getBlock() instanceof net.minecraft.world.level.block.CampfireBlock
                    && block.getValue(net.minecraft.world.level.block.CampfireBlock.LIT)) return false;
        }
        return true;
    }
}
