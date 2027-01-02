package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoResidentSites;
import cc.thonly.reverie_dreams.world.gensokyo.gen.ResidentSiteTerrainFixture;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

public final class ResidentWaterGameTest {
    private static final Identifier ID = Identifier.parse("reverie_dreams:character/wakasagihime");

    @GameTest(padding = 32, maxTicks = 400)
    public void actualLakeColumnAndWaterlineRejections(GameTestHelper h) {
        var level = h.getLevel();
        var home = h.absolutePos(new BlockPos(5, 6, 5));
        force(level, home);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(ResidentCharacters.loaded(level, home, 4), "scenery fixture loaded"))
                .thenExecute(() -> {
                    for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) for (int y = -3; y <= 5; y++)
                        level.setBlock(home.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                    ResidentSiteTerrainFixture.surfaceAround(GensokyoResidentSites.MISTY_LAKE_BAY, level.getBiome(home))
                            .forEach((at, state) -> level.setBlock(home.offset(at), state, 2));
                    h.assertTrue(ResidentWaterSites.safe(level, home, null), "real lake water and two-block-away stone bank");
                    h.assertFalse(ResidentCharacters.safe(level, home), "land-only residents still reject water");
                    var water = level.getBlockState(home);
                    var below = level.getBlockState(home.below());
                    level.setBlock(home, Blocks.WATER.defaultBlockState().setValue(BlockStateProperties.LEVEL, 1), 2);
                    h.assertFalse(ResidentWaterSites.safe(level, home, null), "flowing water rejected");
                    level.setBlock(home, Blocks.BUBBLE_COLUMN.defaultBlockState(), 2);
                    h.assertFalse(ResidentWaterSites.safe(level, home, null), "bubble columns rejected");
                    level.setBlock(home, water, 2);
                    level.setBlock(home.below(), Blocks.LAVA.defaultBlockState(), 2);
                    h.assertFalse(ResidentWaterSites.safe(level, home, null), "lava below rejected");
                    level.setBlock(home.below(), below, 2);
                    level.setBlock(home.above(), Blocks.WATER.defaultBlockState(), 2);
                    h.assertFalse(ResidentWaterSites.safe(level, home, null), "submerged head rejected");
                    level.setBlock(home.above(), Blocks.AIR.defaultBlockState(), 2);
                    level.setBlock(home.above(2), Blocks.STONE.defaultBlockState(), 2);
                    h.assertFalse(ResidentWaterSites.safe(level, home, null), "half-block raised body still needs headroom");
                    level.setBlock(home.above(2), Blocks.AIR.defaultBlockState(), 2);
                    h.assertTrue(ResidentWaterSites.safe(level, home, null), "queries leave usable restored water untouched");
                    for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
                        level.setBlock(home.offset(x, 0, z), water, 2);
                        level.setBlock(home.offset(x, -1, z), water, 2);
                        level.setBlock(home.offset(x, 1, z), Blocks.AIR.defaultBlockState(), 2);
                        level.setBlock(home.offset(x, 2, z), Blocks.AIR.defaultBlockState(), 2);
                    }
                    h.assertFalse(ResidentWaterSites.safe(level, home, null), "open water without a dry conversation bank is rejected");
                    h.succeed();
                });
    }

    @GameTest(padding = 32, maxTicks = 400)
    public void boundedSearchKeepsSafeSavedWaterAndDoesNotLoadRemoteChunks(GameTestHelper h) {
        var level = h.getLevel();
        var declared = GensokyoResidentSites.waterline(GensokyoResidentSites.MISTY_LAKE_BAY).orElseThrow();
        var home = new BlockPos(declared.x(), 5, declared.z());
        force(level, home);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(ResidentCharacters.loaded(level, home, 4), "search fixture loaded"))
                .thenExecute(() -> {
                    pool(level, home);
                    int width = 20050, depth = 25;
                    var heights = new short[width * depth]; Arrays.fill(heights, (short) home.getY());
                    var map = new GensokyoMapData(1, 75, GensokyoChunkGenerator.DEFAULT_MAP, width, depth,
                            home.getX() - 12, home.getZ() - 12, -64, 384, -63, 3, 0,
                            new GensokyoMapData.Spawn(home, 0, 0), List.of(), List.of(Blocks.WATER.defaultBlockState()),
                            heights, new byte[heights.length], new short[heights.length], List.of(), Map.of());
                    var character = ResidentCharacters.get(ID);
                    h.assertTrue(ResidentWaterSites.resolve(level, map, character, ID).orElseThrow().equals(home), "preferred safe source water");
                    var alternative = home.east();
                    ResidentStation.installCharacter(level, ID, alternative);
                    h.assertTrue(ResidentWaterSites.resolve(level, map, character, ID).orElseThrow().equals(alternative), "safe saved water remains stable");
                    var remote = new ResidentCharacter(character.character(), character.anchor(), new BlockPos(20000, 0, 0),
                            0, 0, character.walkExtents(), character.ysmModel(), character.dimension());
                    int remoteX = (home.getX() + 20000) >> 4, remoteZ = home.getZ() >> 4;
                    h.assertTrue(level.getChunkSource().getChunkNow(remoteX, remoteZ) == null, "remote starts unloaded");
                    h.assertTrue(ResidentWaterSites.resolve(level, map, remote, ID).isEmpty(), "unloaded water remains pending");
                    h.assertTrue(level.getChunkSource().getChunkNow(remoteX, remoteZ) == null, "water search does not load remote chunks");
                    var elevated = new ResidentCharacter(character.character(), character.anchor(), new BlockPos(0, 4, 0),
                            0, 0, character.walkExtents(), character.ysmModel(), character.dimension());
                    h.assertTrue(ResidentWaterSites.resolve(level, map, elevated, ID).isEmpty(), "vertical offset is not silently discarded");
                    h.succeed();
                });
    }

    @GameTest(maxTicks = 400)
    public void waterResidentStaysAfloatAndRebuildsTheSameIdentity(GameTestHelper h) {
        var world = h.getLevel().getServer().getLevel(RDBuiltinLevels.GENSOKYO);
        h.assertTrue(world != null, "real Gensokyo dimension");
        var home = new BlockPos(144, world.getMaxY() - 16, 128);
        force(world, home);
        var original = new AtomicReference<ResidentEntity>();
        var uuid = ResidentStation.instanceId(world, ID);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(ResidentCharacters.loaded(world, home, 4)
                        && world.isPositionEntityTicking(home), "physics fixture entities ready"))
                .thenExecute(() -> {
                    pool(world, home);
                    ResidentStation.installCharacter(world, ID, home);
                    ResidentStation.ensureResident(world);
                }).thenWaitUntil(() -> h.assertTrue(world.getEntity(uuid) instanceof ResidentEntity, "water resident spawned"))
                .thenExecute(() -> {
                    var npc = (ResidentEntity) world.getEntity(uuid); original.set(npc);
                    h.assertTrue(npc.isCharacter() && npc.isNoGravity() && !npc.isPushedByFluid(), "world water resident physics");
                    var wet = ResidentCharacters.get(ID);
                    var dry = new ResidentCharacter(wet.character(), GensokyoResidentSites.surfaceAnchor("imaizumi_kagerou"),
                            BlockPos.ZERO, 0, 0, wet.walkExtents(), wet.ysmModel(), wet.dimension());
                    npc.bindCharacter(uuid, ID, dry);
                    h.assertFalse(npc.isNoGravity(), "changing a water station back to land restores gravity");
                    npc.bindCharacter(uuid, ID, wet);
                    npc.setDeltaMovement(new Vec3(.2, -.2, .2));
                }).thenExecuteAfter(40, () -> {
                    var npc = original.get();
                    h.assertTrue(!npc.isRemoved() && npc.position().distanceToSqr(ResidentWaterSites.position(home)) < .0001,
                            "resident remains at her waterline for forty real ticks");
                    world.setBlock(home, Blocks.AIR.defaultBlockState(), 2);
                }).thenWaitUntil(() -> h.assertTrue(world.getEntity(uuid) == null, "unsafe water resident leaves safely"))
                .thenExecute(() -> {
                    h.assertTrue(ResidentStation.site(world, ID).equals(home), "station identity survives drained water");
                    world.setBlock(home, Blocks.WATER.defaultBlockState(), 2);
                    ResidentStation.ensureResident(world);
                }).thenWaitUntil(() -> h.assertTrue(world.getEntity(uuid) instanceof ResidentEntity, "same UUID rebuilds"))
                .thenExecute(() -> {
                    var npc = (ResidentEntity) world.getEntity(uuid);
                    h.assertTrue(npc != original.get() && npc.getUUID().equals(uuid), "new actor retains the station UUID");
                    ResidentStation.ensureResident(world); ResidentStation.ensureResident(world);
                    h.assertTrue(world.getEntitiesOfClass(ResidentEntity.class, new AABB(home).inflate(4), n -> ID.equals(n.stationId())).size() == 1,
                            "one resident after repeated ensuring");
                    var player = h.makeMockServerPlayerInLevel();
                    try {
                        player.setGameMode(GameType.SURVIVAL);
                        h.assertTrue(player.teleportTo(world, home.getX() + 2.5, home.getY() + 1, home.getZ() + .5,
                                EnumSet.noneOf(Relative.class), 0, 0, true), "stand on dry bank");
                        player.hasChangedDimension();
                        h.assertTrue(ResidentPrototype.canInteract(player, npc) && player.hasLineOfSight(npc), "dry-bank conversation in reach");
                        h.assertTrue(ResidentWaterSites.safe(world, home, npc), "visitor standing on bank does not evict resident");
                    } finally { world.getServer().getPlayerList().remove(player); }
                    ResidentStation.remove(world, ID);
                    h.succeed();
                });
    }

    @GameTest(padding = 96, maxTicks = 400)
    public void existingThirtyNineDryPlacementsRemainValid(GameTestHelper h) {
        new ResidentStationExpansionGameTest().actualScenerySupportsWorldResidentsWithoutCompanionStateOrDuplicateIdentity(h);
    }

    private static void force(ServerLevel level, BlockPos at) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            int cx = (at.getX() >> 4) + x, cz = (at.getZ() >> 4) + z;
            level.getChunk(cx, cz); level.setChunkForced(cx, cz, true);
        }
    }

    private static void pool(ServerLevel level, BlockPos at) {
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            for (int y = -2; y <= 4; y++) level.setBlock(at.offset(x, y, z), y <= 0
                    ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            if (Math.abs(x) <= 1 && Math.abs(z) <= 1) {
                level.setBlock(at.offset(x, -1, z), Blocks.WATER.defaultBlockState(), 2);
                level.setBlock(at.offset(x, 0, z), Blocks.WATER.defaultBlockState(), 2);
            }
        }
    }
}
