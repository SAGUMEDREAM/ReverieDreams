package cc.thonly.reverie_dreams.world.heaven;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.base.FruitLeavesBlock;
import cc.thonly.reverie_dreams.block.entity.BoardGameBlockEntity;
import cc.thonly.reverie_dreams.fabric.gametest.EffectConnection;
import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.heaven.HeavenDweller.Activity;
import cc.thonly.reverie_dreams.world.heaven.HeavenDweller.Site;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class HeavenDwellerGameTest {
    private static final int TIMEOUT = 3000;
    private static final Set<Activity> MIDDAY = Set.of(Activity.GO, Activity.CHAT, Activity.FLOWERS, Activity.FISH);

    @GameTest(maxTicks = TIMEOUT)
    public void distinctWalkersOnActualGround(GameTestHelper test) {
        var level = test.getLevel().getServer().getLevel(RDBuiltinLevels.HEAVEN);
        test.assertTrue(level != null, "Heaven must be in the GameTest dimension registry");
        var originals = new EnumMap<Site, HeavenDweller>(Site.class);
        var walking = EnumSet.noneOf(Site.class);
        var arrived = EnumSet.noneOf(Site.class);
        var textures = new HashSet<Identifier>();
        var identities = new HashSet<UUID>();
        var chunks = new HashSet<ChunkPos>();
        for (var site : Site.values()) {
            test.assertTrue(textures.add(site.texture) && identities.add(site.id), "duplicate skin or identity at " + site);
            if (!chunks.add(site.chunk)) continue;
            level.getChunkSource().addTicketWithRadius(TicketType.FORCED, site.chunk, 3);
            level.getChunkAt(site.stops.getFirst());
        }
        test.assertTrue(textures.size() >= 10, "expected at least ten distinct appearances");
        test.startSequence().thenWaitUntil(() -> {
            for (var site : Site.values()) {
                test.assertTrue(level.isPositionEntityTicking(site.stops.getFirst()), "waiting for " + site.chunk);
            }
        }).thenExecute(() -> {
            visit(test, level);
            var plateau = new AABB(-48, 145, 96, 48, 149, 144);
            test.assertTrue(level.getEntitiesOfClass(HeavenDweller.class, plateau).size() == Site.values().length,
                    "one unique walker per site");
            for (var site : Site.values()) {
                var walker = only(test, level, site);
                originals.put(site, walker);
                HeavenDweller.ensure(level, site);
                test.assertTrue(only(test, level, site) == walker, "duplicate population at " + site);
                checkResident(test, level, walker, site);
            }
        }).thenWaitUntil(() -> {
            // The walks have independent pauses. Record each actual arrival, even on different ticks.
            for (var site : Site.values()) {
                var walker = only(test, level, site);
                test.assertTrue(walker == originals.get(site) && walker.getTarget() == null,
                        site + " replaced or entered combat at " + walker.position());
                var nav = walker.getNavigation();
                var goal = site.stops.get(1);
                if (nav.isInProgress() && goal.equals(nav.getTargetPos()) && nav.getPath().canReach()
                        && walker.distanceToSqr(site.stops.getFirst().getBottomCenter()) > 1) walking.add(site);
                if (!walking.contains(site) || !walker.onGround() || !nav.isDone()
                        || walker.distanceToSqr(goal.getBottomCenter()) >= .81) continue;
                var look = walker.getLookControl();
                boolean facingView = look.getWantedX() == site.focus.x && look.getWantedY() == site.focus.y
                        && look.getWantedZ() == site.focus.z;
                if (look.isLookingAtTarget() && facingView) arrived.add(site);
            }
            for (var site : Site.values()) {
                var walker = originals.get(site);
                var look = walker.getLookControl();
                test.assertTrue(arrived.contains(site), site + " has not stopped for the view at " + site.stops.get(1)
                        + " at tick " + test.getTick() + ", position=" + walker.position()
                        + ", target=" + walker.getNavigation().getTargetPos() + ", walking=" + walking
                        + ", stuck=" + walker.getNavigation().isStuck() + ", looking=" + look.isLookingAtTarget()
                        + ", view=(" + look.getWantedX() + ", " + look.getWantedY() + ", " + look.getWantedZ() + ")");
            }
        }).thenExecute(() -> {
            for (var walker : originals.values()) checkNoRewards(test, level, walker);
        }).thenExecuteAfter(1, () -> {
            var rebuilt = new EnumMap<Site, HeavenDweller>(Site.class);
            for (var site : Site.values()) {
                HeavenDweller.ensure(level, site);
                HeavenDweller.ensure(level, site);
                var fresh = only(test, level, site);
                test.assertTrue(fresh != originals.get(site) && fresh.getUUID().equals(site.id)
                        && fresh.site() == site && fresh.site().texture.equals(originals.get(site).site().texture)
                        && fresh.blockPosition().equals(site.stops.getFirst()), "single rebuild at " + site);
                rebuilt.put(site, fresh);
            }
            observeOutings(test, level, rebuilt, chunks);
        });
    }

    private static void observeOutings(GameTestHelper test, ServerLevel level,
                                       EnumMap<Site, HeavenDweller> residents, Set<ChunkPos> chunks) {
        var board = new BlockPos(-40, 147, 112);
        var pavilion = new BlockPos(40, 146, 136);
        var shore = new BlockPos(57, 142, 138);
        var water = new BlockPos(61, 141, 138);
        test.assertTrue(level.getBlockEntity(board) instanceof BoardGameBlockEntity, "missing cloud court board");
        var host = (BoardGameBlockEntity) level.getBlockEntity(board);
        var initialGame = host.game().encode();
        var preview = new HeavenGo.Preview();
        var lakeArea = AABB.encapsulatingFullBlocks(shore, water).inflate(4);
        var items = level.getEntitiesOfClass(ItemEntity.class, lakeArea);
        var orbs = level.getEntitiesOfClass(ExperienceOrb.class, lakeArea);
        var clocks = level.getServer().clockManager();
        var clock = level.dimensionType().defaultClock().orElseThrow();
        long previous = clocks.getTotalTicks(clock);

        // Independent pauses make the visits overlap only briefly. A bad sample must fail immediately.
        test.onEachTick(new Runnable() {
            private final EnumSet<Activity> seen = EnumSet.noneOf(Activity.class);
            private final HeavenDweller black = residents.get(Site.PLUM);
            private final HeavenDweller white = residents.get(Site.WISTERIA);
            private ServerPlayer visitor;
            private boolean started;
            private boolean blackFirst;
            private long entered;
            private long night = -1;

            @Override public void run() {
                boolean keepWatching = false;
                try {
                    keepWatching = sample();
                } finally {
                    if (!keepWatching) {
                        clocks.setTotalTicks(clock, previous);
                        if (visitor != null) level.getServer().getPlayerList().remove(visitor);
                        for (var resident : residents.values()) resident.discard();
                        for (var chunk : chunks) level.getChunkSource().removeTicketWithRadius(TicketType.FORCED, chunk, 3);
                    }
                }
                if (!keepWatching) test.succeed();
            }

            private boolean sample() {
                if (!started) {
                    checkPickingRule(test, level, black);
                    clocks.setTotalTicks(clock, 6000);
                    started = true;
                }
                for (var entry : residents.entrySet()) {
                    var actor = entry.getValue();
                    test.assertTrue(level.getEntity(entry.getKey().id) == actor && actor.isAlive(),
                            "lost or replaced " + entry.getKey() + " at " + actor.position());
                    if (actor.activity() == Activity.FLOWERS) {
                        test.assertTrue(level.getBlockState(actor.focusBlock()).is(BlockTags.SMALL_FLOWERS)
                                        && actor.blockPosition().distSqr(actor.focusBlock()) <= 10,
                                "expected a nearby bloom at " + actor.focusBlock());
                        seen.add(Activity.FLOWERS);
                    }
                }
                checkCourt();
                if (at(residents.get(Site.CRANE), Activity.CHAT, pavilion.west(), pavilion)
                        && at(residents.get(Site.DUSK), Activity.CHAT, pavilion.east(), pavilion)) seen.add(Activity.CHAT);

                var lake = residents.get(Site.LAKE);
                if (lake.activity() == Activity.FISH) {
                    test.assertTrue(at(lake, Activity.FISH, shore, water) && level.getFluidState(water).isSource()
                            && lake.getMainHandItem().is(Items.FISHING_ROD), "invalid cast at " + lake.position());
                    if (lake.activityTicks() >= HeavenDweller.FISH_PERIOD) seen.add(Activity.FISH);
                } else test.assertTrue(lake.getMainHandItem().isEmpty(), "rod retained away from the shore");
                if (night >= 0 && test.getTick() - night >= 20) {
                    test.assertTrue(lake.activity() == Activity.WALK && lake.getMainHandItem().isEmpty(),
                            "fisher did not put the rod away at night");
                    for (var actor : residents.values()) {
                        test.assertTrue(actor.activity() == Activity.WALK, actor.site() + " continued " + actor.activity() + " at night");
                    }
                    test.assertTrue(items.containsAll(level.getEntitiesOfClass(ItemEntity.class, lakeArea))
                            && orbs.containsAll(level.getEntitiesOfClass(ExperienceOrb.class, lakeArea)),
                            "fishing produced drops or experience");
                    return false;
                }
                if (night < 0 && seen.containsAll(MIDDAY) && lake.activity() == Activity.FISH
                        && lake.activityTicks() < 3 * HeavenDweller.FISH_PERIOD) {
                    night = test.getTick();
                    clocks.setTotalTicks(clock, 18000);
                }
                if (test.getTick() >= TIMEOUT - 1) test.fail("incomplete outings, seen=" + seen + ", night=" + night
                        + ", lake=" + lake.position() + ", court=" + black.position() + "/" + white.position()
                        + ", pavilion=" + residents.get(Site.CRANE).position() + "/" + residents.get(Site.DUSK).position());
                return true;
            }

            private void checkCourt() {
                test.assertTrue(level.getBlockEntity(board) == host && initialGame.equals(host.game().encode()),
                        "practice game changed the persistent board");
                if (visitor != null) {
                    if (black.activity() != Activity.GO && white.activity() != Activity.GO) {
                        test.assertTrue(preview.parts(host).isEmpty(), "practice stones left behind for visitor");
                        level.getServer().getPlayerList().remove(visitor);
                        visitor = null;
                        seen.add(Activity.GO);
                    } else test.assertTrue(test.getTick() - entered < 20, "residents did not yield the board");
                } else if (!seen.contains(Activity.GO) && preview.parts(host).size() == 1) {
                    var model = preview.parts(host).getFirst().stack().get(DataComponents.ITEM_MODEL);
                    test.assertTrue(ReverieDreams.id("board/piece/go_second_1").equals(model),
                            "expected black first, got " + model);
                    blackFirst = true;
                } else if (!seen.contains(Activity.GO) && preview.parts(host).size() >= 2) {
                    test.assertTrue(blackFirst, "missed opening stone");
                    test.assertTrue(at(black, Activity.GO, board.below().north(), board)
                                    && at(white, Activity.GO, board.below().south(), board),
                            "both residents must stand at the board");
                    visitor = new EffectConnection().join(test.getLevel(), "CourtVisitor");
                    enterHeaven(test, level, visitor, board.below().west().getBottomCenter());
                    entered = test.getTick();
                }
            }
        });
    }

    private static void checkPickingRule(GameTestHelper test, ServerLevel level, HeavenDweller plum) {
        // One ripe leaf in the tree-free strip of grove beside the court, restored before the next tick.
        var stand = new BlockPos(-47, 146, 116);
        var leaf = stand.above(4);
        var before = level.getBlockState(leaf);
        var rules = level.getGameRules();
        boolean griefing = rules.get(GameRules.MOB_GRIEFING);
        try {
            level.setBlock(leaf, RDWoodBlocks.PEACH_FRUIT_LEAVES.defaultBlockState()
                    .setValue(FruitLeavesBlock.AGE_PROPERTY, FruitLeavesBlock.MAX_AGE)
                    .setValue(LeavesBlock.PERSISTENT, false), Block.UPDATE_CLIENTS);
            rules.set(GameRules.MOB_GRIEFING, true, level.getServer());
            var picking = new HeavenOuting(Activity.PICK, stand, leaf, null);
            var morning = HeavenOuting.preference(Site.PLUM, 1000);
            test.assertTrue(picking.available(level) && HeavenOuting.choices(level, plum, morning).contains(picking),
                    "expected ripe peach at " + leaf + " in " + level.getBiome(leaf));
            rules.set(GameRules.MOB_GRIEFING, false, level.getServer());
            test.assertTrue(!picking.available(level) && HeavenOuting.choices(level, plum, morning).isEmpty(),
                    "mobGriefing=false must veto pending and new picking targets");
        } finally {
            rules.set(GameRules.MOB_GRIEFING, griefing, level.getServer());
            level.setBlock(leaf, before, Block.UPDATE_CLIENTS);
        }
    }

    private static boolean at(HeavenDweller actor, Activity activity, BlockPos stand, BlockPos focus) {
        return actor.activity() == activity && actor.focusBlock().equals(focus) && actor.onGround()
                && actor.distanceToSqr(stand.getBottomCenter()) < 1;
    }

    private static void enterHeaven(GameTestHelper test, ServerLevel level, ServerPlayer player, Vec3 near) {
        player.setGameMode(GameType.SURVIVAL);
        test.assertTrue(player.teleportTo(level, near.x, near.y, near.z, EnumSet.noneOf(Relative.class),
                0, 0, true), "teleport visitor to Heaven");
        player.hasChangedDimension();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        test.assertTrue(level.players().contains(player) && player.isAlive() && !player.isSpectator(),
                "live survival visitor in Heaven");
    }

    private static void visit(GameTestHelper test, ServerLevel level) {
        // GameTestHelper's mock overrides gameMode() to always report CREATIVE.
        var player = new EffectConnection().join(test.getLevel(), "HeavenVisitor");
        var meadow = Site.MEADOW.stops.getFirst();
        var lake = Site.LAKE.stops.getFirst();
        var near = meadow.east(8).getBottomCenter();
        try {
            enterHeaven(test, level, player, near);
            test.assertTrue(player.distanceToSqr(lake.getBottomCenter()) < 64 * 64, "live visitor near the original pair");
            player.setGameMode(GameType.SPECTATOR);
            test.assertTrue(player.isSpectator(), "spectator setup");
            HeavenDweller.populate(level);
            empty(test, level, "spectators");

            player.setGameMode(GameType.SURVIVAL);
            player.noPhysics = false;
            test.assertTrue(!player.isSpectator() && level.players().contains(player), "survival visitor setup");
            // Hold x and z constant to detect accidental use of horizontal distance.
            player.setPos(meadow.above(65).getBottomCenter());
            HeavenDweller.populate(level);
            empty(test, level, "visitor 65 blocks above the meadow");

            player.setPos(near);
            obstructedHomes(test, level);
            player.setPos(meadow.getBottomCenter());
            HeavenDweller.ensure(level, Site.MEADOW);
            test.assertTrue(level.getEntity(Site.MEADOW.id) == null, "occupied home");

            player.setPos(meadow.above(64).getBottomCenter());
            HeavenDweller.populate(level);
            var first = only(test, level, Site.MEADOW);
            test.assertTrue(level.getEntity(Site.LAKE.id) == null, "distant lake must stay empty");
            player.setPos(near);
            HeavenDweller.populate(level);
            test.assertTrue(only(test, level, Site.MEADOW) == first, "visitor must not replace an existing walker");
            only(test, level, Site.LAKE);
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
    }

    private static void obstructedHomes(GameTestHelper test, ServerLevel level) {
        var roof = Site.MEADOW.stops.getFirst().above();
        var footing = Site.LAKE.stops.getFirst().below();
        var oldRoof = level.getBlockState(roof);
        var oldTurf = level.getBlockState(footing);
        try {
            level.setBlock(roof, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(footing, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            HeavenDweller.populate(level);
            test.assertTrue(level.getEntity(Site.MEADOW.id) == null && level.getEntity(Site.LAKE.id) == null,
                    "low ceiling or missing support");
            for (var site : Site.values()) {
                if (site != Site.MEADOW && site != Site.LAKE) only(test, level, site);
            }
        } finally {
            level.setBlock(roof, oldRoof, Block.UPDATE_CLIENTS);
            level.setBlock(footing, oldTurf, Block.UPDATE_CLIENTS);
        }
    }

    private static void empty(GameTestHelper test, ServerLevel level, String reason) {
        for (var site : Site.values()) {
            test.assertTrue(level.getEntity(site.id) == null, "unexpected " + site + " for " + reason);
        }
    }

    private static HeavenDweller only(GameTestHelper test, ServerLevel level, Site site) {
        var home = site.stops.getFirst();
        var nearby = level.getEntitiesOfClass(HeavenDweller.class, new AABB(home).inflate(16),
                walker -> walker.site() == site);
        test.assertTrue(nearby.size() == 1 && nearby.getFirst() == level.getEntity(site.id),
                "expected one " + site + " at " + home + ", found=" + nearby.size()
                        + ", ground=" + level.getBlockState(home.below()) + ", feet=" + level.getBlockState(home)
                        + ", head=" + level.getBlockState(home.above()) + ", ticking=" + level.isPositionEntityTicking(home));
        return nearby.getFirst();
    }

    private static void checkResident(GameTestHelper test, ServerLevel level, HeavenDweller walker, Site site) {
        test.assertTrue(walker.blockPosition().equals(site.stops.getFirst()) && walker.site() == site
                        && walker.watchesLake() == (site == Site.LAKE || site == Site.CRANE),
                "home and appearance for " + site);
        for (var stop : site.stops) {
            var box = walker.getBoundingBox().move(stop.getBottomCenter().subtract(walker.position()));
            test.assertTrue(site.chunk.contains(stop) && stop.getY() == HeavenTerrain.MEADOW + 1
                    && level.getBlockState(stop.below()).is(Blocks.GRASS_BLOCK)
                    && level.noCollision(walker, box) && !level.containsAnyLiquid(box), "unsafe " + site + " stop " + stop);
        }
        test.assertTrue(!walker.getType().canSerialize() && !walker.getType().canSummon()
                && !walker.save(TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess())),
                "no saved copy or summon for " + site);
        test.assertTrue(!walker.canPickUpLoot() && !walker.canUseSlot(EquipmentSlot.HEAD)
                && !walker.isPickable() && !walker.isAttackable() && !walker.canBeLeashed()
                && !walker.canUsePortal(false) && !walker.hurtServer(level, level.damageSources().generic(), 2F),
                "no combat, pickup, equipment or portal travel for " + site);
    }

    private static void checkNoRewards(GameTestHelper test, ServerLevel level, HeavenDweller walker) {
        test.assertTrue(walker.getLootTable().isEmpty() && !walker.shouldDropExperience(), "no loot table or XP");
        var area = walker.getBoundingBox().inflate(4);
        var items = level.getEntitiesOfClass(ItemEntity.class, area);
        var orbs = level.getEntitiesOfClass(ExperienceOrb.class, area);
        // Normal damage is refused. Exercise the death hooks directly, then simulate unloading.
        walker.setHealth(0);
        walker.die(level.damageSources().generic());
        test.assertTrue(items.containsAll(level.getEntitiesOfClass(ItemEntity.class, area))
                && orbs.containsAll(level.getEntitiesOfClass(ExperienceOrb.class, area)),
                "unexpected drops or experience at " + walker.position());
        walker.discard();
    }
}
