package cc.thonly.reverie_dreams.world.dream;

import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.dream.scene.DreamEndlessGallery;
import cc.thonly.reverie_dreams.world.dream.scene.DreamInvertedShrine;
import cc.thonly.reverie_dreams.world.dream.scene.DreamScene;
import cc.thonly.reverie_dreams.world.dream.scene.DreamTrainStation;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** Exercise the production plans without generating distant islands or moving a live player. */
public final class DreamRuinGameTest {
    @GameTest(maxTicks = 200)
    public void ruinRoutesInAllRotations(GameTestHelper h) {
        DreamScene temple = DreamInvertedShrine.create(1);
        DreamScene station = DreamTrainStation.create(1);
        DreamScene north = DreamEndlessGallery.create(0);
        DreamScene south = DreamEndlessGallery.create(1);
        for (Rotation rotation : Rotation.values()) {
            plan(h, temple, rotation).shrine();
            plan(h, station, rotation).train();
            plan(h, north, rotation).gallery(-1);
            plan(h, south, rotation).gallery(1);
        }
        var tables = h.getLevel().getServer().reloadableRegistries();
        var params = new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.CHEST);
        for (long seed = 1; seed <= 4; seed++) {
            h.assertTrue(tables.getLootTable(DreamChestLoot.INVERTED_SHRINE).getRandomItems(params, seed)
                    .stream().anyMatch(s -> s.is(RDItems.DREAM_MIRROR.asItem())), "missing shrine mirror");
            h.assertTrue(tables.getLootTable(DreamChestLoot.ENDLESS_GALLERY).getRandomItems(params, seed)
                    .stream().anyMatch(s -> s.is(RDItems.DREAM_SPOOL.asItem())), "missing gallery shuttle");
        }
        h.succeed();
    }

    private static Route plan(GameTestHelper h, DreamScene original, Rotation rotation) {
        var rotated = DreamArchipelagoLayout.rotate(original, rotation);
        var route = new Route(h, rotated, rotation.rotate(Direction.EAST));
        h.assertTrue(original.id().equals(rotated.id()), "rotation lost scene id");
        h.assertTrue(route.at(-34, 0, 0).equals(rotated.exits().get(route.forward().getOpposite())),
                original.id() + " missing exit after " + rotation);
        h.assertTrue(rotated.landing().equals(route.at(-30, 1, 0)), original.id() + " landing after " + rotation);
        for (int x = -34; x <= -29; x++) route.floor(x, 0, 0);
        return route;
    }

    private record Route(GameTestHelper h, DreamScene scene, Direction forward) {
        BlockPos at(int x, int y, int z) {
            return BlockPos.ZERO.relative(forward, x).relative(forward.getClockWise(), z).above(y);
        }

        BlockState state(BlockPos pos) {
            return scene.blocks().getOrDefault(pos, Blocks.AIR.defaultBlockState());
        }

        String location(BlockPos pos) {
            return scene.id() + " facing " + forward + " at " + pos;
        }

        void floor(int x, int y, int z) {
            BlockPos p = at(x, y, z);
            h.assertTrue(!state(p).isAir() && state(p.above()).isAir() && state(p.above(2)).isAir(),
                    "missing floor or blocked headroom " + location(p));
        }

        void stair(int x, int y, int z, Direction uphill) {
            floor(x, y, z);
            BlockPos p = at(x, y, z);
            var step = state(p);
            h.assertTrue(step.getBlock() instanceof StairBlock && step.getValue(StairBlock.FACING) == uphill,
                    "incorrect stair " + location(p));
        }

        void marker(BlockPos pos, Block block) {
            h.assertTrue(state(pos).is(block), "expected " + block + " in " + location(pos));
        }

        void chest(int x, int y, int z, ResourceKey<LootTable> key) {
            BlockPos p = at(x, y, z);
            marker(p, Blocks.CHEST);
            h.assertTrue(key.equals(scene.lootChests().get(p)) && state(p).getValue(ChestBlock.FACING) == forward.getOpposite()
                    && state(p.above()).isAir(), "incorrect treasure " + location(p));
            floor(x - 1, y - 1, z);
        }

        void shrine() {
            for (int x = -28; x <= -17; x++) floor(x, 0, 0);
            marker(at(-27, 0, 0), Blocks.RED_GLAZED_TERRACOTTA);
            for (int z = -10; z <= 10; z++) floor(-22, 0, z);
            for (int z : new int[]{-10, 10}) {
                for (int x = -22; x <= -17; x++) floor(x, 0, z);
                for (int i = 0; i < 9; i++) stair(-16 + i, i + 1, z, forward);
                for (int x = -7; x <= -5; x++) floor(x, 9, z);
            }
            for (int z = -10; z <= 10; z++) floor(-5, 9, z);
            for (int x = -5; x <= 11; x++) floor(x, 9, 0);
            stair(12, 10, 0, forward);
            chest(14, 11, 0, DreamChestLoot.INVERTED_SHRINE);
            for (int i = 0; i < 12; i++) stair(-16 + i, -i, 0, forward.getOpposite());
            for (int x = -4; x <= 7; x++) floor(x, -12, 0);
            marker(at(7, -12, 0), Blocks.YELLOW_GLAZED_TERRACOTTA);
            marker(at(7, -7, 0), Blocks.OCHRE_FROGLIGHT);
        }

        void gallery(int closedSide) {
            for (int x = -28; x <= -17; x++) floor(x, 0, 0);
            marker(at(-27, 0, 0), Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA);
            for (int z = -16; z <= 16; z++) {
                floor(-17, 0, z);
                floor(17, 8, z);
            }
            for (int sign : new int[]{-1, 1}) {
                int z = sign * DreamEndlessGallery.AISLE;
                marker(at(DreamEndlessGallery.RETURN_X, 0, z), Blocks.SPRUCE_PLANKS);
                for (int x = -17; x <= 3; x++) floor(x, 0, z);
                for (int x = 0; x <= 3; x++) marker(at(x, 0, z), Blocks.CYAN_GLAZED_TERRACOTTA);
                marker(at(DreamEndlessGallery.LOOP_X, DreamEndlessGallery.MOON_HEIGHT, z),
                        sign == closedSide ? Blocks.OCHRE_FROGLIGHT : Blocks.AIR);
                for (int i = 0; i < 8; i++) stair(4 + i, i + 1, z, forward);
                for (int x = 12; x <= 17; x++) floor(x, 8, z);
            }
            for (int x = 17; x <= 20; x++) floor(x, 8, 0);
            chest(21, 9, 0, DreamChestLoot.ENDLESS_GALLERY);
        }

        void train() {
            for (int z = -2; z <= 0; z++) floor(-29, 0, z);
            for (int x = -29; x <= -24; x++) floor(x, 0, -2);
            for (int z = -4; z <= -2; z++) floor(-24, 0, z);
            for (int x = -24; x <= -12; x++) floor(x, 0, -4);
            for (int z = -4; z <= 4; z++) floor(-12, 0, z);
            for (int x = -12; x <= 3; x++) floor(x, 0, 4);
            marker(at(-12, 0, -4), Blocks.BLUE_GLAZED_TERRACOTTA);
            marker(at(-12, 0, 4), Blocks.ORANGE_GLAZED_TERRACOTTA);
            marker(at(-12, 4, 4), Blocks.OCHRE_FROGLIGHT);
            chest(-18, 1, -9, DreamChestLoot.SUPPLY);
        }
    }
}
