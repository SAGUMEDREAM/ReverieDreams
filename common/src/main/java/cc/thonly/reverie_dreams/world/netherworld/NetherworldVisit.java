package cc.thonly.reverie_dreams.world.netherworld;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.block.decor.ChabudaiBlock;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseShrineBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldJournal.Visit;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import static cc.thonly.reverie_dreams.world.netherworld.NetherworldGate.tell;

/** The garden lights, the guests' supper and the sealed tree. No ticking block entities or forced chunks. */
public final class NetherworldVisit {
    static final List<BlockPos> LIGHTS = List.of(new BlockPos(6, 144, 123),
            new BlockPos(-9, 144, 63), new BlockPos(29, 144, 40));
    static final BlockPos SUPPER = new BlockPos(22, 146, -18);
    static final BlockPos SEAL = new BlockPos(3, 144, -105);
    static final List<BlockPos> TARGETS = List.of(new BlockPos(-58, 147, -26), new BlockPos(-68, 147, -34),
            new BlockPos(-78, 147, -26), new BlockPos(-68, 147, -18));
    private record Run(int next, long start) {}
    private record Guide(BlockPos start, BlockPos end, long tick) {}
    private static final Map<ServerPlayer, Run> RUNS = new WeakHashMap<>();
    private static final Map<ServerPlayer, Guide> GUIDES = new WeakHashMap<>();

    private NetherworldVisit() {}

    public static void initialize() {
        InteractionEvent.RIGHT_CLICK_BLOCK.register(NetherworldVisit::use);
        TickEvent.SERVER_POST.register(NetherworldVisit::tick);
        LifecycleEvent.SERVER_STOPPED.register(server -> {
            RUNS.clear();
            GUIDES.clear();
            NetherworldSpirits.clear();
        });
    }

    static InteractionResult use(Player user, InteractionHand hand, BlockPos pos, Direction side) {
        if (hand != InteractionHand.MAIN_HAND || user.isSpectator() || !user.isAlive()
                || !user.level().dimension().equals(RDBuiltinLevels.NETHERWORLD)
                || user.blockPosition().distSqr(pos) > 64) {
            return InteractionResult.PASS;
        }
        int lamp = LIGHTS.indexOf(pos);
        int target = TARGETS.indexOf(pos);
        if (lamp < 0 && target < 0 && !pos.equals(SUPPER) && !pos.equals(SEAL)) return InteractionResult.PASS;
        var state = user.level().getBlockState(pos);
        boolean matches = lamp >= 0 && state.is(RDJapaneseShrineBlocks.YUKIMI_LANTERN.asBlock())
                || target >= 0 && state.is(Blocks.TARGET)
                || pos.equals(SUPPER) && state.is(RDBlocks.CHABUDAI.asBlock()) && state.getValue(ChabudaiBlock.HAS_TEA_SET)
                || pos.equals(SEAL) && state.is(RDJapaneseShrineBlocks.GOHEI.asBlock());
        if (!matches) return InteractionResult.PASS;
        // Consume the client interaction too, so offering food does not also start eating it.
        if (user.level().isClientSide()) return InteractionResult.SUCCESS;
        if (!(user instanceof ServerPlayer player)) return InteractionResult.PASS;
        var level = (ServerLevel) player.level();
        if (!level.mayInteract(player, pos)) return InteractionResult.FAIL;
        if (lamp >= 0) {
            if (player.isShiftKeyDown() && player.getMainHandItem().isEmpty()) {
                guide(level, player, pos, NetherworldGate.GATE);
                chime(level, pos);
                tell(player, "guide_back");
                return InteractionResult.SUCCESS_SERVER;
            }
            var journal = NetherworldJournal.get(level);
            var visit = journal.read(player).guide(lamp);
            journal.put(player, visit);
            int next = Integer.numberOfTrailingZeros(~visit.lamps());
            var destination = visit.served() ? SEAL : next < 3 ? LIGHTS.get(next) : SUPPER;
            guide(level, player, pos, destination);
            if (Integer.bitCount(visit.lamps()) == 1) {
                player.sendSystemMessage(Component.translatable("netherworld.reverie_dreams.guide_hint"));
            }
            chime(level, pos);
            tell(player, visit.served() ? "after_supper" : next == 3 ? "invitation" : "lamp_" + next,
                    Integer.bitCount(visit.lamps()));
        } else if (target >= 0) {
            trial(level, player, target);
        } else if (pos.equals(SUPPER)) {
            supper(level, player);
        } else {
            seal(level, player);
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    private static void guide(ServerLevel level, ServerPlayer player, BlockPos from, BlockPos to) {
        GUIDES.remove(player);
        if (!NetherworldSpirits.guide(level, player, from, to)) {
            GUIDES.put(player, new Guide(from.immutable(), to, level.getGameTime()));
        }
    }

    static boolean night(long time) {
        long hour = Math.floorMod(time, 24000L);
        return hour >= 12500 && hour < 23000;
    }

    private static void supper(ServerLevel level, ServerPlayer player) {
        var journal = NetherworldJournal.get(level);
        var visit = journal.read(player);
        if (visit.served()) {
            tell(player, "after_supper");
            return;
        }
        if (visit.lamps() != 7) {
            tell(player, "lamp_" + Integer.numberOfTrailingZeros(~visit.lamps()), Integer.bitCount(visit.lamps()));
            return;
        }
        if (!night(level.getOverworldClockTime())) {
            tell(player, "dusk");
            return;
        }
        var food = player.getMainHandItem();
        if (!player.isShiftKeyDown() || !food.has(DataComponents.FOOD)) {
            tell(player, "offer");
            return;
        }
        var remainder = food.get(DataComponents.USE_REMAINDER);
        int count = food.getCount();
        food.consume(1, player);
        if (remainder != null && !player.hasInfiniteMaterials()) {
            var result = remainder.convertIntoRemainder(food, count, false, player.getInventory()::placeItemBackInInventory);
            player.setItemInHand(InteractionHand.MAIN_HAND, result);
        }
        journal.put(player, visit.serve());
        player.getInventory().placeItemBackInInventory(new ItemStack(RDCuisineItems.SAKURA_PUDDING.asItem()));
        guide(level, player, SUPPER, SEAL);
        chime(level, SUPPER);
        tell(player, "served");
    }

    private static void seal(ServerLevel level, ServerPlayer player) {
        var journal = NetherworldJournal.get(level);
        var visit = journal.read(player);
        int count = Integer.bitCount(visit.spring());
        if (visit.served()) NetherworldSpirits.butterflies(level);
        if (!visit.served()) {
            tell(player, "sleeping");
        } else if (count < 3) {
            tell(player, "spring", count);
        } else if (!visit.blessed()) {
            journal.put(player, visit.bless());
            player.giveExperiencePoints(60);
            chime(level, SEAL);
            tell(player, "blessing");
        } else if (count == 8 && !visit.explored()) {
            journal.put(player, visit.explore());
            player.getInventory().placeItemBackInInventory(new ItemStack(RDJapaneseShrineBlocks.YUKIMI_LANTERN.asBlock()));
            chime(level, SEAL);
            tell(player, "explored");
        } else {
            tell(player, "peace", count);
        }
    }

    private static void trial(ServerLevel level, ServerPlayer player, int target) {
        var run = RUNS.get(player);
        long tick = level.getGameTime();
        if (run == null || tick - run.start > 600) {
            if (target != 0) {
                tell(player, "begin_east");
                return;
            }
            RUNS.put(player, new Run(1, tick));
            tell(player, "trial_start");
            chime(level, TARGETS.get(0));
        } else if (target != run.next) {
            tell(player, "target_" + run.next);
        } else if (target == 0) {
            RUNS.remove(player);
            int elapsed = Math.max(1, (int) (tick - run.start));
            var journal = NetherworldJournal.get(level);
            var visit = journal.read(player);
            var result = visit.finish(elapsed);
            journal.put(player, result);
            if (visit.best() == 0) {
                player.getInventory().placeItemBackInInventory(new ItemStack(RDCuisineItems.MOCHI.asItem(), 3));
            }
            tell(player, "trial_end", elapsed / 20.0, result.best() / 20.0);
            chime(level, TARGETS.get(0));
        } else {
            int next = (target + 1) % TARGETS.size();
            RUNS.put(player, new Run(next, run.start));
            chime(level, TARGETS.get(target));
            tell(player, "target_" + next);
        }
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 4 != 0) return;
        if (server.getTickCount() % 100 == 0) {
            server.getPlayerList().getPlayers().forEach(NetherworldSpirits::ambientTick);
        }
        var level = server.getLevel(RDBuiltinLevels.NETHERWORLD);
        if (level == null) return;
        long tick = level.getGameTime();
        RUNS.entrySet().removeIf(e -> e.getKey().level() != level || !e.getKey().isAlive()
                || e.getKey().isRemoved() || TARGETS.getFirst().distSqr(e.getKey().blockPosition()) > 40 * 40);
        GUIDES.entrySet().removeIf(e -> e.getKey().level() != level || e.getKey().isRemoved() || tick - e.getValue().tick > 100);
        for (var player : level.players()) {
            if (player.isSpectator() || !player.isAlive()) continue;
            var guide = GUIDES.get(player);
            if (guide != null) {
                double t = (tick - guide.tick) / 100.0;
                var p = Vec3.atCenterOf(guide.start).lerp(Vec3.atCenterOf(guide.end), t);
                level.sendParticles(player, ParticleTypes.SOUL, false, false,
                        p.x, p.y + 1.1 + 2 * Math.sin(t * Math.PI), p.z, 2, .1, .12, .1, .005);
            }
            var run = RUNS.get(player);
            if (run != null && tick - run.start > 600) {
                RUNS.remove(player);
                run = null;
                tell(player, "timeout");
            }
            if (server.getTickCount() % 20 != 0) continue;
            var journal = NetherworldJournal.get(level);
            var v = journal.read(player);
            if (v.spring() != 255) explore(level, player, journal, v);
            for (int i = 0; i < LIGHTS.size(); i++) {
                glow(level, player, LIGHTS.get(i), (v.lamps() & 1 << i) == 0);
            }
            glow(level, player, SUPPER, !v.served());
            glow(level, player, SEAL, !v.blessed() || v.spring() == 255 && !v.explored());
            glow(level, player, TARGETS.get(run == null ? 0 : run.next), true);
            if (night(level.getOverworldClockTime()) && v.served()) {
                for (int x : new int[]{16, 22, 28}) {
                    glow(level, player, new BlockPos(x, 146, -20), true);
                }
            }
        }
    }

    private static void explore(ServerLevel level, ServerPlayer player, NetherworldJournal journal, Visit visit) {
        var pos = player.blockPosition();
        if (NetherworldTerrain.distance(pos.getX(), pos.getZ()) <= NetherworldTerrain.CORE_RADIUS) return;
        var biome = level.getBiome(pos);
        for (var region : NetherworldTerrain.Region.values()) {
            var key = NetherworldBiomes.key(region);
            if (!biome.is(key)) continue;
            int flag = switch (region) {
                case CHERRY -> 1;
                case MIST -> 2;
                case MEADOW -> 4;
                case MAPLE -> 8;
                case BUTTERFLY -> 16;
                case LAKE -> 32;
                case GRAVES -> 64;
                case BAMBOO -> 128;
            };
            if ((visit.spring() & flag) != 0) return;
            var updated = visit.discover(flag);
            journal.put(player, updated);
            tell(player, "discover", Component.translatable(Util.makeDescriptionId("biome", key.identifier())),
                    Integer.bitCount(updated.spring()));
            return;
        }
    }

    private static void glow(ServerLevel level, ServerPlayer player, BlockPos pos, boolean active) {
        if (pos.distSqr(player.blockPosition()) > 32 * 32) return;
        level.sendParticles(player, active ? ParticleTypes.SOUL : ParticleTypes.CHERRY_LEAVES, false, false,
                pos.getX() + .5, pos.getY() + 1.2, pos.getZ() + .5, 2, .16, .12, .16, .005);
    }

    private static void chime(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, .8f, .9f);
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, pos.getX() + .5, pos.getY() + 1.3,
                pos.getZ() + .5, 12, .5, .32, .5, .01);
    }
}
