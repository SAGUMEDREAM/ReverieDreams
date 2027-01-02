package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.data.danmaku.SpellScore;
import cc.thonly.reverie_dreams.networking.payload.DanmakuCombatPacket;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.sound.RDSoundEvents;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.impl.networking.RegistrationPayload;
import net.fabricmc.fabric.impl.networking.server.ServerNetworkingImpl;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetBorderCenterPacket;
import net.minecraft.network.protocol.game.ClientboundSetBorderSizePacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Optional;
import java.util.UUID;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

public final class BossArenaGameTest {
    @GameTest(maxTicks = 180)
    public void meleeLockContinuity(GameTestHelper test) {
        var player = ChallengeCombatGameTest.connect(test, "MeleeLock", 0);
        var pool = ResidentPrototype.get(test.getLevel().getServer()).arena();
        var gun = RDItems.TRUMPET_GUN.createStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, gun);
        test.assertTrue(pool.startDuel(player, BossRoster.entries().get("cirno"),
                BossPlan.Difficulty.NORMAL, Optional.empty()), "training duel");
        player.hasChangedDimension();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        ServerNetworkingImpl.getAddon(player.connection).handle(new RegistrationPayload(
                RegistrationPayload.REGISTER, List.of(DanmakuCombatPacket.SYNC.id())));
        test.runAfterDelay(20, () -> {
            var target = player.level().getEntitiesOfClass(ArenaOpponent.class, player.getBoundingBox().inflate(16),
                    e -> pool.ownsTarget(player, e)).getFirst();
            player.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
            player.setYRot(player.getYRot() + 12);
            DanmakuCombat.handle(player, new DanmakuCombatPacket(DanmakuCombatPacket.Action.TOGGLE_LOCK, 0, 0));
            test.assertTrue(DanmakuCombat.target(player) == target, "off-axis boss acquired");
            var score = DanmakuCombat.score(player);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            test.runAfterDelay(25, () -> {
                test.assertTrue(!DanmakuCombat.armed(player) && DanmakuCombat.maintainsLock(player, target),
                        "sword retains selection without shooter permissions");
                player.setItemInHand(InteractionHand.MAIN_HAND, gun);
                test.assertTrue(DanmakuCombat.target(player) == target && DanmakuCombat.score(player) == score,
                        "same target and attempt after returning to gun");
                test.assertTrue(pool.leave(player), "release lease");
                test.succeed();
            });
        });
    }

    @GameTest(padding = 16)
    public void coverResponse(GameTestHelper test) {
        var player = ChallengeCombatGameTest.connect(test, "CoverProbe", 0);
        var level = player.level();
        // Keep the entire lane above the GameTest structure's barrier shell.
        var base = test.absolutePos(new BlockPos(1, 24, 1));
        var start = Vec3.atBottomCenterOf(base);
        player.setPos(start.add(8, 0, 0));
        player.invulnerableTime = 0;
        var boss = new ArenaOpponent(RDEntityTypes.NPC_PROTOTYPE_TARGET.get(), level);
        boss.setPos(start);
        var flight = new BossFlight(boss, boss.getBoundingBox().inflate(12), player.position());
        var plan = BossTuning.field(BossRoster.entries().values().iterator().next(), BossPlan.Difficulty.NORMAL);
        var field = new BossSkillField(plan, boss, flight, player.position());
        var wall = base.east(4);
        var old = level.getBlockState(wall.above());
        try {
            test.assertTrue(!BossCover.obscured(field, player), "open lane");
            level.setBlock(wall.above(), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            test.assertTrue(BossCover.obscured(field, player), "stone blocks all four rays");
            flight.seekSight(field, player.getBoundingBox().getCenter());
            for (int i = 0; i < 40; i++) flight.tick(player.position(), true);
            test.assertTrue(!BossCover.obscured(field, player), "glide recovers sight");
            boss.setPos(start);
            var cover = new BossCover();
            float before = player.getHealth();
            for (int i = 4; i <= 104; i += 4) {
                cover.sample(field, player, false, i);
                cover.cast(field, player, List.of(player), null, i);
                if (i < 104) test.assertTrue(player.getHealth() == before, "no early damage");
            }
            test.assertTrue(player.getHealth() < before, "stationary player hit after warning");
        } finally {
            level.setBlock(wall.above(), old, Block.UPDATE_CLIENTS);
        }
        test.succeed();
    }

    @GameTest
    public void phaseSoundsUseSpellCardForDeclarationsAndBreaksOnly(GameTestHelper test) {
        var client = ChallengeCombatGameTest.connectClient(test, new GameProfile(UUID.randomUUID(), "PhaseSounds"), 0);
        var player = client.player();
        var boss = new ArenaOpponent(RDEntityTypes.NPC_PROTOTYPE_TARGET.get(), player.level());
        boss.setPos(player.position().add(2, 0, 0));
        var packets = client.channel().outboundMessages();
        int before = packets.size();
        BossEffects.declare(boss);
        BossEffects.release(player, boss, true, true, false);
        BossEffects.release(player, boss, true, false, false);
        BossEffects.release(player, boss, true, true, true);
        BossEffects.release(player, boss, true, false, true);
        BossEffects.release(player, boss, false, true, false);
        BossEffects.release(player, boss, false, true, true);
        var sounds = packets.stream().skip(before).filter(ClientboundSoundPacket.class::isInstance)
                .map(ClientboundSoundPacket.class::cast).toList();
        var events = sounds.stream().map(packet -> packet.getSound().value()).toList();
        var card = RDSoundEvents.SPELL_CARD.value();
        test.assertTrue(events.equals(List.of(card, card, card, card, card, DuelSound.EXPIRE.event,
                DuelSound.EXPIRE.event)), "phase sounds " + events);
        var volumes = sounds.stream().map(ClientboundSoundPacket::getVolume).toList();
        test.assertTrue(volumes.equals(List.of(.42f, .40f, .40f, .46f, .46f, .36f, .36f)), "phase volumes " + volumes);
        test.assertTrue(sounds.stream().allMatch(sound -> sound.getPitch() == 1f
                && sound.getSource() == boss.getSoundSource()), "phase pitch and source");
        test.succeed();
    }

    @GameTest(padding = 18, maxTicks = 550)
    public void everyArenaArrangementActuallyFiresAndClears(GameTestHelper test) {
        var player = ChallengeCombatGameTest.connect(test, "PatternProbe", 0);
        player.setNoGravity(true);
        // All emitter positions must be in an entity-ticking chunk, even at the edge of the test grid.
        var chunk = player.chunkPosition();
        var origin = new Vec3(chunk.getMinBlockX() + 8, player.getY() + 3,
                chunk.getMinBlockZ() + 5);
        player.snapTo(origin.add(0, 0, 6));
        var entries = List.copyOf(BossRoster.entries().values());
        int delay = 25;
        for (var entry : entries) {
            var plan = BossPlan.build(entry, BossPlan.Difficulty.NORMAL);
            test.runAfterDelay(delay++, () -> {
                test.assertTrue(player.level().isPositionEntityTicking(BlockPos.containing(origin)),
                        "inactive probe chunk for " + entry.id());
                var boss = RDEntityTypes
                        .NPC_PROTOTYPE_TARGET.get().create(player.level(), EntitySpawnReason.MOB_SUMMONED);
                boss.prepare(player, entry);
                var source = player.damageSources().playerAttack(player);
                test.assertTrue(boss.getHurtSound(source) == null, "no armor stand hit " + entry.id());
                var seen = new HashSet<Identifier>();
                for (var tier : List.of(BossPlan.Difficulty.NORMAL, BossPlan.Difficulty.HARD)) {
                    var current = tier == BossPlan.Difficulty.NORMAL ? plan : BossPlan.build(entry, tier);
                    for (int i = 0; i < current.bars().size(); i++) {
                        var bar = current.bars().get(i);
                        if (bar.spell() ? bar.card().patternFactory() != null || !seen.add(bar.card().id())
                                : i != 0 || tier != BossPlan.Difficulty.NORMAL) continue;
                        boss.setPos(origin);
                        boss.openBar(entry.skin(i), bar.hp());
                        var flight = new BossFlight(boss, boss.getBoundingBox().inflate(11), player.position());
                        var stats = new ChallengeStats(20, 0, 0, 1);
                        stats.startPhase(0, bar.ticks(), bar.hp(), bar.spell());
                        var attacks = new BossAttacks(current, boss, player, flight, i, entry.newBrain(),
                                new SpellScore(), stats);
                        try {
                            for (int age = 0; age < 96; age++) attacks.tick(age);
                            test.assertTrue(attacks.emitted() > 0 && attacks.live() <= 96,
                                    "emitted=" + attacks.emitted() + ", live=" + attacks.live() + " " + bar.card().id());
                        } finally {
                            attacks.clear();
                        }
                        test.assertTrue(attacks.live() == 0, "uncleared shots " + bar.card().id());
                    }
                }
                boss.discard();
            });
        }
        test.runAfterDelay(delay, test::succeed);
    }

    @GameTest
    public void everyBossHasADistinctSourceOnTheInstalledMap(GameTestHelper test) {
        var source = GensokyoWorlds.getLevel(test.getLevel().getServer());
        test.assertTrue(source != null && source.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator,
                "GameTest must load Gensokyo as a dimension or overworld");
        var data = ((GensokyoChunkGenerator) source.getChunkSource().getGenerator()).mapData();
        var positions = new HashSet<BlockPos>();
        for (var id : BossRoster.entries().keySet()) {
            var site = BossSite.of(id);
            var pos = site.resolve(test.getLevel().getServer().getLevel(ArenaProtection.field(0, site.terrain())));
            test.assertTrue(positions.add(pos), "duplicate source position " + id);
            test.assertTrue(pos.getY() - 25 >= data.minY()
                    && pos.getY() + 42 < data.minY() + data.worldHeight(), "source height " + id);
        }
        test.assertTrue(positions.size() == 98, "missing boss sites");
        test.succeed();
    }

    @GameTest
    public void sameShrineUsesDifferentNativeWorlds(GameTestHelper test) {
        var server = test.getLevel().getServer();
        var source = GensokyoWorlds.getLevel(server);
        var pool = new ArenaPool();
        var site = BossSite.of("reimu");
        var scene = new ArenaPool.Scene(site.map(), null, site);
        var worlds = new HashSet<ServerLevel>();
        var borders = new HashSet<WorldBorder>();
        borders.add(source.getWorldBorder());
        borders.add(test.getLevel().getWorldBorder());
        for (int i = 0; i < ArenaPool.SIZE; i++) {
            var lease = pool.acquire(UUID.randomUUID(), scene);
            var world = server.getLevel(lease.dimension());
            test.assertTrue(world != null && world != source && worlds.add(world), "private instance " + i);
            test.assertTrue(borders.add(world.getWorldBorder()), "private border " + i);
            test.assertTrue(world.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator gen
                    && gen != source.getChunkSource().getGenerator() && site.resolve(gen.mapData()).equals(
                        site.resolve(((GensokyoChunkGenerator) source.getChunkSource().getGenerator()).mapData())),
                    "same coordinates on actual Gensokyo map");
        }
        test.succeed();
    }

    @GameTest(maxTicks = 4200)
    public void netherworldCourtsAreFlatAndPrivate(GameTestHelper test) throws IOException {
        var server = test.getLevel().getServer();
        var source = server.getLevel(RDBuiltinLevels.NETHERWORLD);
        test.assertTrue(source != null, "real Netherworld must exist");
        var pool = new ArenaPool();
        for (int i = 0; i < ArenaPool.SIZE - 3; i++) pool.acquire(UUID.randomUUID(), null);
        var leases = new ArrayList<ArenaPool.Lease>();
        var worlds = new HashSet<ServerLevel>();
        try {
            for (String id : List.of("youmu", "yuyuko", "yakumo_yukai")) {
                var site = BossSite.of(id);
                var lease = pool.acquire(UUID.randomUUID(), new ArenaPool.Scene(site.map(), null, site));
                leases.add(lease);
                var field = server.getLevel(lease.dimension());
                test.assertTrue(field != null && worlds.add(field) && field != source && ArenaProtection.isField(field)
                        && field.getWorldBorder() != source.getWorldBorder() && field.getChunkSource().getGenerator()
                        != source.getChunkSource().getGenerator(), "independent garden " + id);
                var build = pool.prepare(field, lease);
                loadFieldChunks(field, BossRoster.require(id));
                for (int tick = 0; !build.step(field, 16384, 4_000_000L); tick++)
                    test.assertTrue(tick < 3600 && build.progress() <= 100, "court preparation " + id);
                pool.ready(lease);
                var center = lease.center();
                int half = site.radius();
                test.assertTrue(center.equals(site.resolve(source)) && field.getWorldBorder().getSize() == site.width()
                        && lease.bounds().getXsize() == site.width() && lease.bounds().getZsize() == site.width()
                        && lease.spawn().equals(center.relative(site.facing().getOpposite(), 6))
                        && lease.target().equals(center.relative(site.facing(), 6)), "court geometry " + id);
                test.assertTrue(field.getBlockState(center.below()).equals(source.getBlockState(center.below())),
                        "native ground " + id);
                for (var pos : BlockPos.betweenClosed(center.offset(-half, 0, -half), center.offset(half - 1, 0, half - 1))) {
                    var feet = Vec3.atBottomCenterOf(pos);
                    var box = EntityType.PLAYER.getDimensions().makeBoundingBox(feet);
                    test.assertTrue(lease.bounds().contains(feet) && field.getWorldBorder().isWithinBounds(feet)
                            && field.noCollision(box) && !field.noCollision(box.move(0, -.01, 0))
                            && !field.getBlockState(pos.below()).is(Blocks.BARRIER), id + " walkable at " + pos);
                }
                test.assertTrue(!lease.bounds().contains(center.below().getCenter()), "fall recovery " + id);
            }
        } finally {
            for (var lease : leases) pool.release(server.getLevel(lease.dimension()), lease);
        }
        var client = ChallengeCombatGameTest.connectClient(test, new GameProfile(UUID.randomUUID(), "GardenEntry"), 0);
        var arena = ResidentPrototype.get(server).arena();
        var role = BossRoster.require("youmu");
        test.assertTrue(arena.challenge(client.player(), role), "start Youmu through NPC challenge");
        loadFieldChunks(server.getLevel(ArenaProtection.field(0, role.site().terrain())), role);
        awaitGardenEntry(test, client, arena, role);
    }

    private static void awaitGardenEntry(GameTestHelper test, ChallengeCombatGameTest.Client client,
                                         ResidentArena arena, BossRoster.Entry role) {
        var player = client.player();
        if (!ArenaProtection.isField(player.level())) {
            test.assertTrue(arena.busy(player), "garden reservation");
            test.runAfterDelay(1, () -> awaitGardenEntry(test, client, arena, role));
            return;
        }
        checkBorder(test, client, role);
        var center = role.site().resolve(player.level());
        test.assertTrue(player.blockPosition().equals(center.relative(role.site().facing().getOpposite(), 6)),
                "Youmu player spawn");
        player.hasChangedDimension();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        test.assertTrue(arena.leave(player) && player.level() == test.getLevel(), "return from garden");
        test.succeed();
    }

    @GameTest
    public void identicalSceneLeasesAreIndependent(GameTestHelper test) {
        var pool = new ArenaPool();
        var map = new ChallengeArenaMap(ReverieDreams.id("fixture"), new BlockPos(16, 1, 16),
                new BlockPos(3, 0, 0), new BlockPos(-3, 0, 0), 16, 8, ChallengeArenaMap.Access.RELEASED,
                List.of(), Optional.empty(), Optional.empty());
        var scene = new ArenaPool.Scene(map, new StructureTemplate());
        var slots = new ArenaPool.Lease[ArenaPool.SIZE];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = pool.acquire(UUID.randomUUID(), scene);
            test.assertTrue(slots[i] != null && slots[i].bounds().contains(slots[i].spawn().getCenter()), "spawn in room");
            for (int j = 0; j < i; j++)
                test.assertTrue(!slots[i].bounds().intersects(slots[j].bounds()), "rooms overlap");
            pool.ready(slots[i]);
        }
        test.assertTrue(pool.acquire(UUID.randomUUID(), scene) == null, "full pool");
        pool.release(null, slots[2]);
        var next = pool.acquire(UUID.randomUUID(), scene);
        test.assertTrue(next.slot() == slots[2].slot(), "reuse idle scene");
        pool.release(null, slots[2]);
        test.assertTrue(pool.occupied() == slots.length, "old receipt cannot remove new tenant");
        test.succeed();
    }

    @GameTest(padding = 12)
    public void npcChallengeIsPublicButFieldToolsRequireGameMasterAccess(GameTestHelper test) {
        // The combat fixtures may already hold all eight leases on tick zero.
        test.runAfterDelay(12, () -> checkFieldAccess(test));
    }

    private static void checkFieldAccess(GameTestHelper test) {
        var server = test.getLevel().getServer();
        var pool = ResidentPrototype.get(server).arena();
        var player = ChallengeCombatGameTest.connect(test, "FieldGate", 0);
        var entry = BossRoster.entries().get("reimu");
        player.setItemInHand(InteractionHand.MAIN_HAND, RDItems.TRUMPET_GUN.createStack());
        test.assertTrue(!BossMenu.canManage(player) && !pool.warmup(player, entry)
                && !pool.stage(player, entry, BossPlan.Difficulty.NORMAL, true)
                && !pool.stage(player, entry, BossPlan.Difficulty.NORMAL, false), "operator-only field tools");
        var stage = ResidentPrototype.challengeCommand().build().getChild("stage");
        var source = player.createCommandSourceStack();
        test.assertTrue(stage.canUse(source) && stage.getChild("party").canUse(source)
                && stage.getChild("report").canUse(source) && !stage.getChild("menu").canUse(source)
                && !stage.getChild("inspect").canUse(source) && !stage.getChild("character").canUse(source),
                "players can answer invitations and read reports without bypassing NPCs");
        test.assertTrue(pool.challenge(player, entry) && pool.leave(player), "public solo reservation and cancel");
        server.getPlayerList().op(player.nameAndId(),
                Optional.of(LevelBasedPermissionSet.GAMEMASTER), Optional.empty());
        try {
            test.assertTrue(BossMenu.canManage(player), "fixture has the GM permission");
            test.assertTrue(pool.warmup(player, entry), "warmup accepted");
            test.assertTrue(!pool.stage(player, entry, BossPlan.Difficulty.HARD, true), "one pending per user");
        } finally {
            server.getPlayerList().deop(player.nameAndId());
        }
        test.runAfterDelay(4, () -> {
            test.assertTrue(!pool.leave(player) && player.level() == test.getLevel(), "revoked in queue");
            try {
                test.assertTrue(BossCollection.read(server, player.getUUID()).recent().isEmpty(), "no preview receipt");
            } catch (IOException failure) {
                throw new IllegalStateException(failure);
            }
            test.succeed();
        });
    }

    @GameTest(padding = 12, maxTicks = 4200)
    public void warmupStaysHomeAndPreviewReturnsWithoutAResult(GameTestHelper test) {
        // Let the concurrent combat fixtures finish with the first field.
        test.runAfterDelay(300, () -> {
            var server = test.getLevel().getServer();
            var arena = ResidentPrototype.get(server).arena();
            var player = ChallengeCombatGameTest.connect(test, "FieldPreview", 0);
            var role = BossRoster.require("reimu");
            server.getPlayerList().op(player.nameAndId(),
                    Optional.of(LevelBasedPermissionSet.GAMEMASTER), Optional.empty());
            var home = player.blockPosition();
            test.assertTrue(arena.warmup(player, role), "warmup accepted");
            loadFieldChunks(server.getLevel(ArenaProtection.field(0)), role);
            awaitWarmup(test, arena, player, home, role);
        });
    }

    private static void awaitWarmup(GameTestHelper test, ResidentArena arena, ServerPlayer player,
                                    BlockPos home, BossRoster.Entry role) {
        test.assertTrue(player.level() == test.getLevel() && home.equals(player.blockPosition()), "warmup never teleports");
        if (arena.busy(player)) {
            test.runAfterDelay(1, () -> awaitWarmup(test, arena, player, home, role));
            return;
        }
        test.assertTrue(!arena.leave(player), "warmup has no return ticket");
        test.assertTrue(arena.stage(player, role, BossPlan.Difficulty.HARD, true), "preview accepted");
        awaitPreview(test, arena, player);
    }

    private static void awaitPreview(GameTestHelper test, ResidentArena arena, ServerPlayer player) {
        if (!ArenaProtection.isField(player.level())) {
            test.assertTrue(arena.busy(player), "preview lost its reservation");
            test.runAfterDelay(1, () -> awaitPreview(test, arena, player));
            return;
        }
        var server = test.getLevel().getServer();
        try {
            test.assertTrue(arena.duelScore(player) == null, "preview has no fight");
            test.assertTrue(arena.leave(player) && player.level() == test.getLevel() && !arena.busy(player),
                    "preview returns once");
            test.assertTrue(BossCollection.read(server, player.getUUID()).recent().isEmpty()
                    && ChallengeHistory.read(server, player.getUUID()).isEmpty(), "preview creates no results");
        } catch (IOException failure) {
            throw new IllegalStateException(failure);
        } finally {
            server.getPlayerList().deop(player.nameAndId());
        }
        test.succeed();
    }

    @GameTest(padding = 12, maxTicks = 240)
    public void worldLoadStartsTheFullCountdownOnce(GameTestHelper test) {
        var server = test.getLevel().getServer();
        var arena = ResidentPrototype.get(server).arena();
        var client = ChallengeCombatGameTest.connectClient(test, new GameProfile(UUID.randomUUID(), "SlowEntry"), 0);
        var player = client.player();
        test.runAfterDelay(30, () -> {
            test.assertTrue(arena.startDuel(player, BossRoster.require("cirno")), "enter practice");
            // The previous world's acknowledgement can still arrive before the new position is accepted.
            player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            int entry = lastPositionId(client);
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
            player.connection.handleAcceptTeleportPacket(new ServerboundAcceptTeleportationPacket(entry));
            test.assertTrue(lastPositionId(client) != entry, "distinct position ids after resend");
            test.assertTrue(player.isChangingDimension(), "first acknowledgement cannot complete a newer teleport");
        });
        test.runAfterDelay(130, () -> {
            var boss = player.level().getEntitiesOfClass(ArenaOpponent.class, player.getBoundingBox().inflate(16),
                    e -> arena.ownsTarget(player, e)).getFirst();
            test.assertTrue(boss.isInvulnerable() && arena.blocksDamage(player, player.damageSources().generic()),
                    "position alone cannot start combat even after the old countdown expires");
            // One load notification between the two position acknowledgements must suffice.
            player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            player.connection.handleAcceptTeleportPacket(new ServerboundAcceptTeleportationPacket(lastPositionId(client)));
            test.runAfterDelay(58, () -> {
                test.assertTrue(boss.isInvulnerable(), "slow client still gets the full preparation time");
                player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            });
            test.runAfterDelay(64, () -> {
                test.assertTrue(!boss.isInvulnerable(), "duplicate receipt does not restart the countdown");
                test.assertTrue(arena.leave(player) && player.level() == test.getLevel(), "practice returns");
                try {
                    var result = ChallengeHistory.read(server, player.getUUID()).getFirst();
                    double duration = BossJournal.metric(result, "duration");
                    test.assertTrue(duration >= 60 && duration <= 65, "exclude loading from duration: " + duration);
                } catch (IOException ex) {
                    throw new IllegalStateException(ex);
                }
                test.succeed();
            });
        });
    }

    private static int lastPositionId(ChallengeCombatGameTest.Client client) {
        // The server batches writes until the end of the tick. Expose this teleport before the next one.
        client.channel().flushOutbound();
        return client.channel().outboundMessages().stream().filter(ClientboundPlayerPositionPacket.class::isInstance)
                .map(ClientboundPlayerPositionPacket.class::cast).toList().getLast().id();
    }

    @GameTest(padding = 12, maxTicks = 150)
    public void unarmedDuelStartsAndRetainsScoreAcrossWeapons(GameTestHelper test) {
        var player = ChallengeCombatGameTest.connect(test, "FreeWeapons", 0);
        var pool = ResidentPrototype.get(test.getLevel().getServer()).arena();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        // Avoid competing with the other tests for the eight temporary slots.
        test.runAfterDelay(20, () -> {
            test.assertTrue(pool.startDuel(player, BossRoster.entries().get("cirno")), "empty hands enter");
            player.hasChangedDimension();
            player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        });
        test.runAfterDelay(48, () -> {
            var target = player.level().getEntitiesOfClass(ArenaOpponent.class, player.getBoundingBox().inflate(16),
                    e -> pool.ownsTarget(player, e)).getFirst();
            test.assertTrue(target.isInvulnerable(), "no free damage during countdown");
        });
        test.runAfterDelay(84, () -> {
            var target = player.level().getEntitiesOfClass(ArenaOpponent.class, player.getBoundingBox().inflate(16),
                    e -> pool.ownsTarget(player, e)).getFirst();
            var score = DanmakuCombat.score(player);
            test.assertTrue(!target.isInvulnerable() && DanmakuCombat.target(player) == null && score != null,
                    "duel starts without a lock");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
            float before = target.getHealth();
            test.assertTrue(target.hurtServer(player.level(), player.damageSources().playerAttack(player), 6)
                    && target.getHealth() < before, "non-danmaku hit");
            DanmakuCombat.usedBomb(player);
            player.setItemInHand(InteractionHand.MAIN_HAND, RDItems.TRUMPET_GUN.createStack());
            lock(test, pool, player);
            test.assertTrue(score == DanmakuCombat.score(player) && score.bombs() == 1, "lock cannot reset the attempt");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
            test.runAfterDelay(5, () -> {
                test.assertTrue(pool.ownsTarget(player, target) && DanmakuCombat.target(player) == null
                        && score == DanmakuCombat.score(player) && !score.captured(true), "swap keeps score");
                test.assertTrue(pool.leave(player) && DanmakuCombat.score(player) == null, "no score leak");
                test.succeed();
            });
        });
    }

    @GameTest(padding = 12, maxTicks = 1700)
    public void concurrentDuelsReturnWithIndependentReceipts(GameTestHelper test) {
        var level = test.getLevel();
        var server = level.getServer();
        var pool = ResidentPrototype.get(server).arena();
        var a = ChallengeCombatGameTest.connect(test, "DuelA", 0);
        var b = ChallengeCombatGameTest.connect(test, "DuelB", 5);
        var first = BossRoster.entries().get("kawasiro_nitori");
        var second = BossRoster.entries().get("cirno");
        for (var player : new ServerPlayer[]{a, b}) {
            player.setItemInHand(InteractionHand.MAIN_HAND, RDItems.TRUMPET_GUN.createStack());
            player.getInventory().add(new ItemStack(RDItems.POWER.asItem(), 32));
        }
        test.assertTrue(!pool.startDuel(a, first, BossPlan.Difficulty.HARD, Optional.of(ReverieDreams.id("missing_arena"))),
                "unknown arena cannot fall back to public training");
        test.assertTrue(pool.startDuel(a, first, BossPlan.Difficulty.HARD, Optional.empty()), "duel A");
        test.assertTrue(pool.start(b, second.trial()), "NPC trial uses duel B");
        test.assertTrue(a.level() == b.level() && a.distanceToSqr(b) > 32 * 32, "independent leases");
        for (var player : new ServerPlayer[]{a, b}) {
            player.hasChangedDimension();
            player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        }
        // A freshly ticketed arena becomes visible to entity queries after chunk tracking starts.
        test.runAfterDelay(5, () -> play(test, pool, a, b));
    }

    private static void play(GameTestHelper test, ResidentArena pool, ServerPlayer a, ServerPlayer b) {
        // Visibility can lag the ticket by more than five ticks on a cold server.
        // Wait for both targets before locking either, still inside the opening countdown.
        for (var player : List.of(a, b)) {
            if (player.level().getEntitiesOfClass(ArenaOpponent.class, player.getBoundingBox().inflate(16),
                    e -> pool.ownsTarget(player, e)).isEmpty()) {
                test.assertTrue(test.getTick() < 50, "untracked opponent for " + player.getScoreboardName());
                test.runAfterDelay(1, () -> play(test, pool, a, b));
                return;
            }
        }
        var level = test.getLevel();
        var server = level.getServer();
        var x = lock(test, pool, a);
        var y = lock(test, pool, b);
        var start = y.position();
        var wall = y.blockPosition().east();
        ArenaProtection.place(b.level(), wall, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        var flight = new BossFlight(y, y.getBoundingBox().inflate(4), start.add(3, 0, 0));
        flight.approach(flight.at(0, 0, 2), 2);
        test.assertTrue(y.position().equals(start), "no tunnelling through wall");
        ArenaProtection.place(b.level(), wall, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        flight.approach(flight.at(0, 0, 7), 7);
        test.assertTrue(y.position().equals(start), "no escape through boundary");
        flight.approach(flight.at(0, 0, 1), 1);
        test.assertTrue(y.position().equals(start.add(1, 0, 0)), "rotated stage");
        y.setPos(start);
        test.runAfterDelay(6, () -> {
            test.assertTrue(!x.isInvulnerable() && !y.isInvulnerable(), "two open bars");
            var summon = RDEntityTypes
                    .NPC_PROTOTYPE_TARGET.get().create(a.level(), EntitySpawnReason.MOB_SUMMONED);
            summon.setPos(x.position().add(1, 0, 1));
            summon.summon(x, BossRoster.entries().get("alice"), 0);
            test.assertTrue(a.level().addFreshEntity(summon), "decoy spawned");
            try {
                test.assertTrue(!pool.ownsTarget(a, summon) && pool.canDamageTarget(a, summon)
                        && !pool.canDamageTarget(b, summon), "decoy is local and excluded from boss damage totals");
                var score = DanmakuCombat.score(a);
                test.assertTrue(score != null, "active score before decoy hit");
                int points = score.points(false);
                test.assertTrue(summon.hurtServer(a.level(), a.damageSources().playerAttack(a), 2)
                        && summon.broken() && DanmakuCombat.target(a) == x, "breaking decoy keeps main lock");
                test.assertTrue(DanmakuCombat.score(a) == score && score.points(false) == points,
                        "breaking decoy cannot award points");
            } finally {
                summon.discard();
            }
            test.assertTrue(!x.hurtServer(a.level(), b.damageSources().playerAttack(b), 1000), "reject foreign attacker");
            test.assertTrue(x.hurtServer(a.level(), a.damageSources().playerAttack(a), 1000)
                    && !x.broken() && x.barHealth() == 1, "one burst cannot skip the opener");
            a.addEffect(new MobEffectInstance(
                    MobEffects.RESISTANCE, 1650, 4));
        });
        test.runAfterDelay(38, () -> test.assertTrue(
                x.hurtServer(a.level(), a.damageSources().playerAttack(a), 1000) && x.broken(), "A first break"));
        test.runAfterDelay(43, () -> {
            test.assertTrue(x.isInvulnerable() && !y.isInvulnerable(), "A intermission independent of B");
            test.assertTrue(pool.leave(b) && b.level() == level && y.isRemoved(), "B returns");
            test.assertTrue(pool.ownsTarget(a, x) && !x.isRemoved(), "A lease retained");
        });
        var plan = BossPlan.build(BossRoster.require("kawasiro_nitori"), BossPlan.Difficulty.HARD);
        int last = 38;
        for (int i = 1; i < plan.bars().size(); i++) {
            last += plan.difficulty().pause + (plan.bars().get(i).spell() ? 54 : 38);
            int number = i + 1;
            test.runAfterDelay(last, () -> {
                test.assertTrue(!x.isInvulnerable() && DanmakuCombat.target(a) == x, "keeps lock " + number);
                test.assertTrue(x.hurtServer(a.level(), a.damageSources().playerAttack(a), 1000)
                        && x.broken(), "break bar " + number);
            });
        }
        test.runAfterDelay(last + 7, () -> {
            test.assertTrue(x.isRemoved() && a.level() == level, "A returns");
            try {
                var r = ChallengeHistory.read(server, a.getUUID()).getFirst();
                test.assertTrue(r.outcome() == ResidentChallengeResult.Outcome.WIN && r.difficulty().equals("hard"), "A outcome");
                test.assertTrue(BossJournal.metric(r, "transition_ticks") == (plan.bars().size() - 1) * plan.difficulty().pause, "exclude intermission");
                var page = BossJournal.read(server, a.getUUID()).get("kawasiro_nitori/hard");
                test.assertTrue(page != null && page.wins() == 1 && page.cards().size() == plan.entry().cards().size(), "all spells collected");
                int points = a.getInventory().countItem(RDItems.POINT.asItem());
                BossJournal.record(server, a.getUUID(), r);
                test.assertTrue(points == 4 && a.getInventory().countItem(RDItems.POINT.asItem()) == points,
                        "only one first clear and one flawless reward");
                test.assertTrue(ChallengeHistory.read(server, b.getUUID()).getFirst().outcome()
                        == ResidentChallengeResult.Outcome.EXIT && BossJournal.read(server, b.getUUID()).isEmpty(), "B private exit");
            } catch (IOException ex) {
                throw new IllegalStateException(ex);
            }
            test.succeed();
        });
    }

    @GameTest(padding = 16, maxTicks = 6500)
    public void rumiaHardKeepsTheSameOpponentAfterTheFirstDeadline(GameTestHelper test) {
        // Let the earlier field fixtures release their slots before forcing the beast path chunks.
        test.runAfterDelay(600, () -> enterBeastPath(test));
    }

    private static void enterBeastPath(GameTestHelper test) {
        var server = test.getLevel().getServer();
        var arena = ResidentPrototype.get(server).arena();
        if (arena.occupied() > 0) {
            test.runAfterDelay(10, () -> enterBeastPath(test));
            return;
        }
        var player = ChallengeCombatGameTest.connect(test, "BeastPath", 0);
        var role = BossRoster.require("rumia");
        var tier = BossPlan.Difficulty.HARD;
        if (BossPlan.Difficulty.fromWorld(player.level().getDifficulty()) == tier) {
            test.assertTrue(arena.challenge(player, role), "NPC starts beast path");
        } else {
            server.getPlayerList().op(player.nameAndId(),
                    Optional.of(LevelBasedPermissionSet.GAMEMASTER), Optional.empty());
            test.assertTrue(arena.stage(player, role, tier, false), "start beast path on Hard");
        }
        loadFieldChunks(server.getLevel(ArenaProtection.field(0)), role);
        awaitBeastPath(test, arena, player, BossTuning.field(role, tier));
    }

    private static void awaitBeastPath(GameTestHelper test, ResidentArena arena, ServerPlayer player, BossPlan plan) {
        if (!ArenaProtection.isField(player.level())) {
            test.assertTrue(arena.busy(player), "beast path reservation");
            test.runAfterDelay(2, () -> awaitBeastPath(test, arena, player, plan));
            return;
        }
        player.hasChangedDimension();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        player.addEffect(new MobEffectInstance(
                MobEffects.RESISTANCE, 1800, 4));
        var field = player.level();
        var targets = field.getEntitiesOfClass(ArenaOpponent.class, player.getBoundingBox().inflate(32),
                e -> arena.ownsTarget(player, e));
        test.assertTrue(targets.size() == 1, "one live beast path boss");
        var boss = targets.getFirst();
        var first = plan.bars().getFirst();
        test.assertTrue(plan.bars().size() == 6 && first.ticks() == 987 && first.hp() == 127, "Hard opening " + first);
        var pick = boss.getPickResult();
        test.assertTrue(boss.isPickable() && !boss.isPushable() && boss.getName().equals(plan.entry().name())
                && (pick == null || pick.isEmpty()), "targetable by name without an equipment item");
        test.runAfterDelay(110, () -> {
            test.assertTrue(boss.hurtServer(field, player.damageSources().playerAttack(player), 71.73f)
                    && Math.abs(boss.barHealth() - (first.hp() - 71.73f)) < .01f, "partial first bar");
        });
        // The field starts after a 60 tick countdown. Inspect the intermission before the next bar opens.
        test.runAfterDelay(60 + first.ticks() + 5, () -> {
            var score = arena.duelScore(player);
            test.assertTrue(player.level() == field && arena.ownsTarget(player, boss) && boss.isInvulnerable()
                    && !boss.broken() && score != null && score.expiredNormals() == 1 && score.expiredSpells() == 0
                    && score.phases() == 0, "first timeout must stay in the field without a break or capture");
        });
        int next = 60 + first.ticks();
        for (int i = 1; i < plan.bars().size(); i++) {
            int index = i;
            var phase = plan.bars().get(i);
            next += plan.difficulty().pause + phase.openingTicks() + 10;
            test.runAfterDelay(next, () -> {
                test.assertTrue(arena.ownsTarget(player, boss) && !boss.isInvulnerable()
                        && arena.duelScore(player).phases() == index - 1 && boss.barHealth() == phase.hp(),
                        "fresh health on bar " + (index + 1));
                if (index == plan.bars().size() - 1) {
                    player.setHealth(6);
                    player.getFoodData().setFoodLevel(5);
                    player.getFoodData().setSaturation(0);
                }
                test.assertTrue(boss.hurtServer(field, player.damageSources().playerAttack(player), 10000)
                        && boss.broken(), "break bar " + (index + 1));
            });
        }
        test.runAfterDelay(next + 8, () -> {
            try {
                var book = BossCollection.read(field.getServer(), player.getUUID());
                test.assertTrue(book.recent().size() == 1, "one entry in the field report");
                var r = book.recent().getFirst();
                test.assertTrue(player.getHealth() == player.getMaxHealth() && player.getFoodData().getFoodLevel() == 20
                        && player.getFoodData().getSaturationLevel() > 0 && BossJournal.metric(r, "health") == 6,
                        "recover on victory before leaving, retaining the actual finishing health");
                test.assertTrue(r.outcome() == ResidentChallengeResult.Outcome.WIN
                        && BossJournal.metric(r, "phase/1/combat_ticks") == first.ticks()
                        && BossJournal.metric(r, "phase/1/cleared") == 0
                        && BossJournal.metric(r, "expired_normals") == 1 && BossJournal.metric(r, "expired_spells") == 0
                        && BossJournal.metric(r, "phases_started") == 6 && BossJournal.metric(r, "phases") == 5
                        && BossJournal.metric(r, "transition_ticks") == 5 * plan.difficulty().pause,
                        "one six-bar result with five breaks");
                var page = book.page(plan.entry().id(), plan.difficulty());
                test.assertTrue(page.wins() == 1 && page.flawless() == 0, "win without full capture");
                test.assertTrue(boss.isRemoved() && player.level() == field && arena.leave(player)
                        && player.level() == test.getLevel(), "only leave the cleared field on request");
            } catch (IOException ex) {
                throw new IllegalStateException(ex);
            }
            test.succeed();
        });
    }

    @GameTest(padding = 20, maxTicks = 10000)
    public void worldLoadWaitsForThePartyAndReleasesMissingMembers(GameTestHelper test) {
        test.runAfterDelay(800, () -> startLoadingParty(test));
    }

    private static void startLoadingParty(GameTestHelper test) {
        var server = test.getLevel().getServer();
        var arena = ResidentPrototype.get(server).arena();
        if (arena.occupied() > 0) {
            test.runAfterDelay(10, () -> startLoadingParty(test));
            return;
        }
        var client = ChallengeCombatGameTest.connectClient(test, new GameProfile(UUID.randomUUID(), "Ready"), 0);
        var leader = client.player();
        var missing = ChallengeCombatGameTest.connect(test, "MissingLoad", 2);
        var offline = ChallengeCombatGameTest.connect(test, "Offline", 4);
        var role = BossRoster.require("marisa");
        var tier = BossPlan.Difficulty.NORMAL;
        test.assertTrue(arena.startParty(List.of(leader, missing, offline), role, tier), "party queued");
        loadFieldChunks(server.getLevel(ArenaProtection.field(0)), role);
        // Only the leader acknowledges loading. One other member disconnects and one never replies.
        awaitField(test, arena, List.of(client), role, boss -> {
            // This belongs to the previous world and must not satisfy the new transfer.
            missing.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            missing.hasChangedDimension();
            server.getPlayerList().remove(offline);
            test.runAfterDelay(SpellChallenge.LOAD_TIMEOUT - 10, () -> {
                test.assertTrue(boss.isInvulnerable() && arena.ownsTarget(missing, boss)
                        && arena.blocksDamage(leader, leader.damageSources().generic()), "wait for the slow member");
            });
            test.runAfterDelay(SpellChallenge.LOAD_TIMEOUT + 10, () -> {
                test.assertTrue(missing.level() == test.getLevel() && !arena.busy(missing)
                        && boss.isInvulnerable(), "only the missing member returns, then countdown");
                try {
                    var result = BossCollection.read(server, missing.getUUID()).recent().getFirst();
                    test.assertTrue(result.outcome() == ResidentChallengeResult.Outcome.INTERRUPTED,
                            "loading timeout is not a combat loss");
                } catch (IOException ex) {
                    throw new IllegalStateException(ex);
                }
            });
            test.runAfterDelay(SpellChallenge.LOAD_TIMEOUT + 70, () -> {
                test.assertTrue(!boss.isInvulnerable() && arena.ownsTarget(leader, boss)
                        && boss.barMaximum() == BossTuning.field(role, tier).bars().getFirst().hp(),
                        "remaining member opens with solo health");
                test.assertTrue(arena.leave(leader) && arena.occupied() == 0, "last return releases the arena");
                test.succeed();
            });
        });
    }

    @GameTest(padding = 20, maxTicks = 8500)
    public void simultaneousPartiesReceiveOnlyTheirOwnBorders(GameTestHelper test) {
        test.runAfterDelay(700, () -> startParallelFields(test));
    }

    private static void startParallelFields(GameTestHelper test) {
        var server = test.getLevel().getServer();
        var arena = ResidentPrototype.get(server).arena();
        if (arena.occupied() > 0) {
            test.runAfterDelay(10, () -> startParallelFields(test));
            return;
        }
        var home = test.getLevel().getWorldBorder();
        double x = home.getCenterX(), z = home.getCenterZ(), width = home.getSize();
        var first = List.of(fieldClient(test, 0), fieldClient(test, 1));
        var second = List.of(fieldClient(test, 2), fieldClient(test, 3));
        var captain = first.getFirst().player();
        var partner = first.getLast().player();
        var other = second.getFirst().player();
        var role = BossRoster.require("marisa");
        var rival = BossRoster.require("cirno");
        var tier = BossPlan.Difficulty.HARD;
        test.assertTrue(arena.startParty(List.of(captain, partner), role, tier), "first party queued");
        loadFieldChunks(server.getLevel(ArenaProtection.field(0)), role);
        awaitField(test, arena, first, role, boss -> {
            var field = captain.level();
            test.assertTrue(arena.startParty(List.of(other, second.getLast().player()), rival, tier), "second party queued");
            loadFieldChunks(server.getLevel(ArenaProtection.field(1)), rival);
            awaitField(test, arena, second, rival, rivalBoss -> test.runAfterDelay(100, () -> {
                var away = other.level();
                test.assertTrue(field != away && arena.occupied() == 2 && boss != rivalBoss, "two simultaneous fights");
                test.assertTrue(home.getCenterX() == x && home.getCenterZ() == z && home.getSize() == width,
                        "home border unchanged");
                test.assertTrue(!arena.ownsTarget(other, boss) && !boss.isInvulnerable()
                        && !boss.hurtServer(field, other.damageSources().playerAttack(other), 10), "no cross-party damage");
                captain.getFoodData().setFoodLevel(5);
                captain.getFoodData().setSaturation(0);
                captain.invulnerableTime = 0;
                captain.hurtServer(field, captain.damageSources().generic(), 1000);
                test.runAfterDelay(5, () -> {
                    test.assertTrue(captain.level() == test.getLevel() && captain.getHealth() == captain.getMaxHealth()
                            && captain.getFoodData().getFoodLevel() == 20, "fallen captain returned and recovered");
                    test.assertTrue(arena.ownsTarget(partner, boss)
                            && boss.barMaximum() == BossTuning.field(role, tier).bars().getFirst().hp()
                            && boss.hurtServer(field, partner.damageSources().playerAttack(partner), 5),
                            "partner can keep fighting with solo health");
                    checkBorder(test, first.getLast(), role);
                    partner.setHealth(7);
                    partner.getFoodData().setFoodLevel(6);
                    test.assertTrue(arena.leave(partner) && partner.getHealth() == 7 && partner.getFoodData().getFoodLevel() == 6,
                            "voluntary exit does not restore health or food");
                    test.assertTrue(arena.occupied() == 1 && arena.ownsTarget(other, rivalBoss)
                            && rivalBoss.hurtServer(away, other.damageSources().playerAttack(other), 5),
                            "second fight continues independently");
                    for (var client : second) {
                        checkBorder(test, client, rival);
                        test.assertTrue(arena.leave(client.player()), "second party returns");
                    }
                    test.assertTrue(arena.occupied() == 0, "both slots released");
                    test.succeed();
                });
            }));
        });
    }

    private static ChallengeCombatGameTest.Client fieldClient(GameTestHelper test, int index) {
        var client = ChallengeCombatGameTest.connectClient(test, new GameProfile(UUID.randomUUID(), "Border" + index), index * 2);
        var member = client.player();
        member.getAttribute(Attributes.MAX_HEALTH).setBaseValue(250);
        member.setHealth(250);
        return client;
    }

    private static void awaitField(GameTestHelper test, ResidentArena arena, List<ChallengeCombatGameTest.Client> clients,
                                   BossRoster.Entry role, Consumer<ArenaOpponent> ready) {
        var leader = clients.getFirst().player();
        if (!ArenaProtection.isField(leader.level())) {
            test.assertTrue(arena.busy(leader), "field reservation retained");
            test.runAfterDelay(4, () -> awaitField(test, arena, clients, role, ready));
            return;
        }
        var boss = leader.level().getEntitiesOfClass(ArenaOpponent.class, leader.getBoundingBox().inflate(32),
                e -> arena.ownsTarget(leader, e)).getFirst();
        for (var client : clients) {
            var member = client.player();
            member.hasChangedDimension();
            member.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            test.assertTrue(member.level() == leader.level() && arena.ownsTarget(member, boss), "shared party field");
            checkBorder(test, client, role);
        }
        ready.accept(boss);
    }

    private static void checkBorder(GameTestHelper test, ChallengeCombatGameTest.Client client, BossRoster.Entry role) {
        var level = client.player().level();
        var center = role.site().resolve(level);
        var border = level.getWorldBorder();
        test.assertTrue(border.getCenterX() == center.getX() && border.getCenterZ() == center.getZ()
                && border.getSize() == role.site().width() && border.isWithinBounds(client.player().position()),
                "correct server border for " + role.id());
        ClientboundInitializeBorderPacket last = null;
        for (var packet : client.channel().outboundMessages()) {
            if (packet instanceof ClientboundInitializeBorderPacket init) last = init;
            test.assertTrue(!(packet instanceof ClientboundSetBorderCenterPacket || packet instanceof ClientboundSetBorderSizePacket),
                    "another field must not send border changes to " + role.id());
        }
        test.assertTrue(last != null && last.getNewCenterX() == center.getX() && last.getNewCenterZ() == center.getZ()
                && last.getNewSize() == role.site().width(), "correct client border for " + role.id());
    }

    @GameTest(padding = 20, maxTicks = 4200)
    public void partySharesOneBossAndKeepsSeparateReturns(GameTestHelper test) {
        // Avoid the initial batch of eight simultaneous legacy trials.
        test.runAfterDelay(100, () -> {
            var server = test.getLevel().getServer();
            var arena = ResidentPrototype.get(server).arena();
            var group = new ArrayList<ServerPlayer>();
            for (int i = 0; i < BossParty.LIMIT; i++) {
                var member = ChallengeCombatGameTest.connect(test, "Party" + i, i * 2);
                group.add(member);
                ServerNetworkingImpl.getAddon(member.connection).handle(new RegistrationPayload(
                        RegistrationPayload.REGISTER, List.of(DanmakuCombatPacket.SYNC.id())));
                member.getAttribute(Attributes.MAX_HEALTH).setBaseValue(250);
                member.setHealth(250);
            }
            var role = BossRoster.entries().get("reimu");
            // Also exercise party overflow beyond the natural opener below.
            var tier = BossPlan.Difficulty.LUNATIC;
            test.assertTrue(group.stream().noneMatch(BossMenu::canManage), "ordinary party without GM permissions");
            int before = arena.occupied();
            test.assertTrue(arena.startParty(group, role, tier) && arena.occupied() == before + 1, "one lease");
            test.assertTrue(!arena.challenge(group.getLast(), role), "no double reservation");
            test.assertTrue(arena.leave(group.getLast()) && arena.occupied() == before, "cancel entire pending load");
            test.assertTrue(arena.startParty(group, role, tier), "requeue");
            loadReservedField(test, role);
            awaitParty(test, arena, group, BossTuning.field(role, tier));
        });
    }

    // Concurrent trials can occupy slot zero. prepare() sets the border in the leased dimension.
    static void loadReservedField(GameTestHelper test, BossRoster.Entry role) {
        boolean found = false;
        for (int slot = 0; slot < ArenaPool.SIZE; slot++) {
            var field = test.getLevel().getServer().getLevel(ArenaProtection.field(slot, role.site().terrain()));
            var border = field.getWorldBorder();
            if (border.getSize() != role.site().width()) continue;
            var center = role.site().resolve(field);
            if (border.getCenterX() != center.getX() || border.getCenterZ() != center.getZ()) continue;
            loadFieldChunks(field, role);
            found = true;
        }
        test.assertTrue(found, "field reservation for " + role.id());
    }

    // GameTest runs uncapped. Wait for the ticketed chunks before the entry deadline.
    private static void loadFieldChunks(ServerLevel field, BossRoster.Entry role) {
        var center = role.site().resolve(field);
        for (int dx = -BossSite.CHUNK_RADIUS; dx <= BossSite.CHUNK_RADIUS; dx++)
            for (int dz = -BossSite.CHUNK_RADIUS; dz <= BossSite.CHUNK_RADIUS; dz++)
                field.getChunkAt(center.offset(dx * 16, 0, dz * 16));
    }

    private static void awaitParty(GameTestHelper test, ResidentArena arena, List<ServerPlayer> group, BossPlan plan) {
        var leader = group.getFirst();
        if (!ArenaProtection.isField(leader.level())) {
            test.assertTrue(arena.busy(leader), "lost party reservation");
            test.runAfterDelay(4, () -> awaitParty(test, arena, group, plan));
            return;
        }
        var field = leader.level();
        var boss = field.getEntitiesOfClass(ArenaOpponent.class, leader.getBoundingBox().inflate(32),
                e -> arena.ownsTarget(leader, e)).getFirst();
        var positions = new HashSet<BlockPos>();
        var scores = new HashSet<SpellScore>();
        for (var member : group) {
            member.hasChangedDimension();
            member.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            test.assertTrue(member.level() == field && positions.add(member.blockPosition())
                    && arena.ownsTarget(member, boss), "distinct spawns, shared target");
            test.assertTrue(arena.duelScore(member) != null && scores.add(arena.duelScore(member)), "independent scores");
        }
        test.runAfterDelay(98, () -> {
            var second = group.get(1);
            test.assertTrue(arena.blocksDamage(leader, second.damageSources().playerAttack(second)), "no friendly damage");
            int solo = plan.bars().getFirst().hp();
            test.assertTrue(boss.barMaximum() == 3 * solo && boss.barHealth() == 3 * solo, "four players get triple health");
            boss.resizeBar(1500, 1500);
            test.assertTrue(boss.getAbsorptionAmount() == 476, "overflow above 1024");
            test.assertTrue(boss.hurtServer(field, leader.damageSources().playerAttack(leader), 750)
                    && boss.barFraction() == .5f, "damage across absorption into health");
            int hits = boss.damagingHits();
            test.assertTrue(arena.leave(group.get(2)) && boss.barMaximum() == Math.round(2.6f * solo)
                    && boss.barFraction() == .5f && boss.damagingHits() == hits, "resize without damaging the boss");
            test.assertTrue(boss.hurtServer(field, second.damageSources().playerAttack(second), 10000) && boss.broken(),
                    "member can break a bar, hp=" + boss.barHealth() + ", ticks=" + boss.tickCount);
            test.runAfterDelay(40, () -> {
                test.assertTrue(!boss.isInvulnerable(), "next phase");
                int spell = plan.bars().get(1).hp();
                test.assertTrue(boss.barHealth() == Math.round(2.6f * spell) && boss.getAbsorptionAmount() == 0,
                        "new phase uses remaining party and clears overflow");
                // The second fighter is the current spell target.
                test.assertTrue(arena.leave(second) && second.level() == test.getLevel(), "focus exits independently");
                test.assertTrue(boss.barHealth() == Math.round(1.8f * spell), "two fighters");
                test.assertTrue(arena.leave(leader) && !boss.isRemoved(), "leader may leave");
                test.assertTrue(boss.barHealth() == spell && boss.barMaximum() == spell, "back to solo health");
                var survivor = group.getLast();
                test.assertTrue(arena.ownsTarget(survivor, boss) && arena.duelScore(survivor).phases() == 1,
                        "survivor retains phase progress");
                test.runAfterDelay(20, () -> {
                    test.assertTrue(boss.hurtServer(field, survivor.damageSources().playerAttack(survivor), 10000),
                            "remaining player can fight");
                    for (var member : group) {
                        if (member.level() == field) test.assertTrue(arena.leave(member), "independent return");
                    }
                    test.assertTrue(boss.isRemoved() && field.players().isEmpty(), "last exit cleans field");
                    test.succeed();
                });
            });
        });
    }

    static ArenaOpponent lock(GameTestHelper test, ResidentArena pool, ServerPlayer player) {
        // EmbeddedChannel has no client to send the ordinary Fabric channel announcement.
        ServerNetworkingImpl.getAddon(player.connection).handle(new RegistrationPayload(
                RegistrationPayload.REGISTER, List.of(DanmakuCombatPacket.SYNC.id())));
        var target = player.level().getEntitiesOfClass(ArenaOpponent.class, player.getBoundingBox().inflate(16),
                e -> pool.ownsTarget(player, e)).getFirst();
        player.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
        DanmakuCombat.handle(player, new DanmakuCombatPacket(DanmakuCombatPacket.Action.TOGGLE_LOCK, 0, 0));
        test.assertTrue(DanmakuCombat.target(player) == target, "private lock " + player.getScoreboardName());
        return target;
    }
}
