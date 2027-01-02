package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.DreamArchipelagoLayout;
import cc.thonly.reverie_dreams.world.dream.DreamResidentSites;
import cc.thonly.reverie_dreams.world.dream.DreamTravel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.concurrent.atomic.AtomicReference;

public final class ResidentDreamGameTest {
    private static final Identifier ID = Identifier.parse("reverie_dreams:character/doremy_sweet");

    @GameTest(maxTicks = 500)
    public void naturalStationHostsOneResidentAcrossNormalDreamRoundTrip(GameTestHelper h) {
        var world = h.getLevel().getServer().getLevel(RDBuiltinLevels.DREAM_WORLD);
        h.assertTrue(world != null, "existing dream dimension");
        var character = ResidentCharacters.get(ID);
        var home = DreamResidentSites.origin(character.anchor()).orElseThrow().offset(character.offset());
        var before = world.getChunkSource().getChunkNow(home.getX() >> 4, home.getZ() >> 4);
        ResidentCharacters.install(world);
        h.assertTrue(world.getChunkSource().getChunkNow(home.getX() >> 4, home.getZ() >> 4) == before,
                "registering a dream host does not load her distant station");
        h.assertTrue(ResidentCharacters.belongsTo(world, character) && !ResidentCharacters.belongsTo(h.getLevel(), character),
                "dream host belongs only to the actual dream generator and dimension");
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            world.getChunk(x, z); world.setChunkForced(x, z, true);
        }
        var uuid = ResidentStation.instanceId(world, ID);
        var original = new AtomicReference<ResidentEntity>();
        h.startSequence().thenWaitUntil(() -> h.assertTrue(ResidentCharacters.loaded(world, home, 2)
                        && world.isPositionEntityTicking(home), "natural station entity chunks ready"))
                .thenExecute(() -> {
                    var authored = DreamArchipelagoLayout.clusterBlocks();
                    h.assertTrue(world.getBlockState(home.below()).equals(authored.get(home.below()))
                                    && world.getBlockState(home).isAir() && world.getBlockState(home.above()).isAir(),
                            "actual generated station reception floor and headroom, without fixture edits");
                    h.assertTrue(ResidentCharacters.safe(world, character, home, world.getEntity(uuid)), "station reception is safe for a world resident");
                    ResidentStation.ensureResident(world);
                }).thenWaitUntil(() -> h.assertTrue(world.getEntity(uuid) instanceof ResidentEntity, "dream host spawned"))
                .thenExecute(() -> {
                    var npc = (ResidentEntity) world.getEntity(uuid); original.set(npc);
                    h.assertTrue(npc.isCharacter() && !npc.isNoGravity() && npc.position().distanceToSqr(Vec3.atBottomCenterOf(home)) < .01,
                            "normal world NPC stands in the reception, without water physics");
                    npc.discard();
                }).thenWaitUntil(() -> h.assertTrue(world.getEntity(uuid) == null, "old actor removed"))
                .thenExecute(() -> ResidentStation.ensureResident(world))
                .thenWaitUntil(() -> h.assertTrue(world.getEntity(uuid) instanceof ResidentEntity, "station recreates its same identity"))
                .thenExecute(() -> {
                    var npc = (ResidentEntity) world.getEntity(uuid);
                    h.assertTrue(npc != original.get() && npc.getUUID().equals(uuid), "same UUID after reconstruction");
                    ResidentStation.ensureResident(world);
                    h.assertTrue(world.getEntitiesOfClass(ResidentEntity.class, new AABB(home).inflate(4), n -> ID.equals(n.stationId())).size() == 1,
                            "one dream actor after repeated ensuring");
                    var source = h.getLevel();
                    var entry = h.absolutePos(new BlockPos(4, 4, 4));
                    for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                        source.setBlock(entry.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
                        source.setBlock(entry.offset(x, 0, z), Blocks.AIR.defaultBlockState(), 2);
                        source.setBlock(entry.offset(x, 1, z), Blocks.AIR.defaultBlockState(), 2);
                    }
                    var player = h.makeMockServerPlayerInLevel();
                    try {
                        player.setGameMode(GameType.SURVIVAL);
                        player.setPos(Vec3.atBottomCenterOf(entry));
                        h.assertTrue(DreamTravel.enterFromCushion(player), "normal portable dream entry remains available");
                        player.hasChangedDimension();
                        h.assertTrue(player.level() == world, "normal entry reaches the dream, not a new teleport mode");
                        h.assertTrue(player.teleportTo(world, home.getX() + .5, home.getY(), home.getZ() + 2.5,
                                EnumSet.noneOf(Relative.class), 180, 0, true), "approach reception across existing floor");
                        h.assertTrue(ResidentPrototype.canInteract(player, npc) && player.hasLineOfSight(npc), "reception within interaction range and sight");
                        h.assertTrue(npc.mobInteract(player, InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS
                                && BossMenu.openNpc(player, npc, null), "normal world-NPC right click and menu work in dreams");
                        h.assertTrue(DreamTravel.wake(player), "existing wake exit succeeds after meeting Doremy");
                        player.hasChangedDimension();
                        h.assertTrue(player.level() == source && player.blockPosition().distSqr(entry) < 16, "return to remembered normal entry");
                        h.assertTrue(npc.level() == world && world.getEntity(uuid) == npc && source.getEntity(uuid) == null,
                                "waking does not transfer or duplicate the dream host");
                    } finally {
                        ResidentPrototype.disconnect(player);
                        world.getServer().getPlayerList().remove(player);
                    }
                    ResidentStation.remove(world, ID);
                    h.succeed();
                });
    }

    @GameTest(padding = 96, maxTicks = 400)
    public void earlierLandPlacementsRemainValid(GameTestHelper h) {
        new ResidentStationExpansionGameTest().actualScenerySupportsWorldResidentsWithoutCompanionStateOrDuplicateIdentity(h);
    }
}
