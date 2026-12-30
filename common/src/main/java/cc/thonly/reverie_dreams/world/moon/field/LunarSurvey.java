package cc.thonly.reverie_dreams.world.moon.field;

import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.moon.MoonChunkGenerator;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarCapital;
import cc.thonly.reverie_dreams.world.moon.signal.MoonSignalScan;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;

import java.util.List;

/** The harbor dispatches independent surveyors. The evidence belongs to the visitor, never to a loot chest. */
public final class LunarSurvey {
    private LunarSurvey() {}
    private static final String PREFIX = "reverie_dreams.lunar_survey.";
    private static final String ACTIVE = PREFIX + "active";
    private static final String COMPLETE = PREFIX + "complete";
    private static final String REWARD = PREFIX + "reward.";
    private static final int REQUIRED = 4;

    public record Station(LunarSite site, BlockPos position, Block terminal) {
        String stamp() { return PREFIX + site.signal; }
    }
    public static final List<Station> STATIONS = List.of(
            new Station(LunarSite.ENGINEERING, new BlockPos(12, 25, 17), Blocks.CHEST),
            new Station(LunarSite.INSTITUTE, new BlockPos(32, 1, 59), Blocks.CHEST),
            new Station(LunarSite.ISOLATION, new BlockPos(21, 1, 39), Blocks.CHEST),
            new Station(LunarSite.MINE, new BlockPos(15, 2, 34), Blocks.BARREL),
            new Station(LunarSite.WRECK, new BlockPos(14, 1, 24), Blocks.BARREL),
            new Station(LunarSite.GARRISON, new BlockPos(24, 1, 51), Blocks.BARREL),
            new Station(LunarSite.LOST, new BlockPos(24, 1, 51), Blocks.BARREL),
            new Station(LunarSite.ICE, new BlockPos(19, 2, 41), Blocks.LODESTONE),
            new Station(LunarSite.SEA, new BlockPos(21, 2, 38), Blocks.LODESTONE),
            new Station(LunarSite.GARDEN, new BlockPos(22, 2, 30), Blocks.LODESTONE));

    public static void initialize() {
        InteractionEvent.RIGHT_CLICK_BLOCK.register((player, hand, pos, face) -> {
            if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer visitor) || player.isSpectator()
                    || !visitor.level().dimension().equals(RDBuiltinLevels.THE_MOON)) return InteractionResult.PASS;
            ServerLevel level = (ServerLevel)visitor.level();
            if (!level.hasChunkAt(pos) || !pos.closerToCenterThan(player.position(), 8)
                    || !level.mayInteract(player, pos)) return InteractionResult.PASS;
            var state = level.getBlockState(pos);
            if (state.is(Blocks.LECTERN) && player.getMainHandItem().isEmpty() &&
                    level.getChunkSource().getGenerator() instanceof MoonChunkGenerator moon &&
                    LunarCapital.landmark(moon.lunarCoast(), LunarSite.HARBOR)
                            .filter(site -> site.origin().offset(new BlockPos(6, 1, 5).rotate(site.rotation())).equals(pos)).isPresent()) {
                report(visitor, level, pos);
                return InteractionResult.SUCCESS_SERVER;
            }
            if (!player.entityTags().contains(ACTIVE) || player.entityTags().contains(COMPLETE)) return InteractionResult.PASS;
            var registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
            for (var mark : STATIONS) {
                if (!state.is(mark.terminal) || player.entityTags().contains(mark.stamp())) continue;
                var start = level.structureManager().getStructureAt(pos, registry.getOrThrow(mark.site.key).value());
                if (!start.isValid() || !(start.getPieces().getFirst() instanceof PoolElementStructurePiece piece)) continue;
                if (!piece.getPosition().offset(mark.position.rotate(piece.getRotation())).equals(pos)) continue;
                if (player.addTag(mark.stamp())) tell(visitor, "recorded", Component.translatable("moon_signal.target." + mark.site.signal),
                        count(visitor), STATIONS.size());
                break;
            }
            return InteractionResult.PASS; // Do not consume the click needed to open a chest or barrel.
        });
        LifecycleEvent.SERVER_STOPPED.register(server -> clear());
        TickEvent.SERVER_POST.register(LunarSurvey::tick);
    }

    private static int count(Player player) {
        return (int)STATIONS.stream().filter(station -> player.entityTags().contains(station.stamp())).count();
    }

    private static void report(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (player.entityTags().contains(COMPLETE)) {
            tell(player, "complete");
            return;
        }
        if (!player.entityTags().contains(ACTIVE)) {
            if (!player.addTag(ACTIVE)) return;
            give(player, new ItemStack(Items.COMPASS));
            tell(player, "start", REQUIRED);
        }
        int n = count(player);
        if (n >= REQUIRED && player.addTag(REWARD + REQUIRED)) {
            give(player, RDItems.LUNAR_TYPE_2_PISTOL.toStack());
            give(player, RDItems.LUNAR_TYPE_2_MAGAZINE.toStack());
            tell(player, "paid");
        }
        if (n == STATIONS.size() && player.addTag(COMPLETE)) {
            give(player, RDItems.LUNAR_TYPE_5_SNIPER.toStack());
            give(player, RDItems.LUNAR_TYPE_5_MAGAZINE.toStack());
            tell(player, "complete");
            return;
        }
        tell(player, "progress", n, STATIONS.size());
        // All visitors use the same quay. Share one bounded search instead of starting a job per click.
        if (tower != null) {
            tell(player, "bearing", tower.getX(), tower.getZ());
        } else if (scan == null && level.getGameTime() >= retryAt) {
            scan = new MoonSignalScan(level, pos, true);
            tell(player, "search");
        } else tell(player, scan == null ? "missing" : "search");
    }

    private static MoonSignalScan scan;
    private static BlockPos tower;
    private static long retryAt;

    private static void tick(MinecraftServer server) {
        if (scan == null) return;
        var level = server.getLevel(RDBuiltinLevels.THE_MOON);
        if (level == null) { clear(); return; }
        if (!scan.step(level)) return;
        var hits = scan.targets();
        if (!hits.isEmpty()) tower = hits.getFirst().pos();
        retryAt = level.getGameTime() + 1200;
        scan = null;
    }

    private static void clear() {
        tower = null;
        scan = null;
        retryAt = 0;
    }

    private static void tell(ServerPlayer player, String key, Object... args) {
        player.sendSystemMessage(Component.translatable("lunar_survey." + key, args), false);
    }

    private static void give(Player player, ItemStack stack) {
        if (!player.addItem(stack)) player.drop(stack, false);
    }
}
