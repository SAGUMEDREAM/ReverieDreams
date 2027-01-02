package cc.thonly.reverie_dreams.world.heaven;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.base.FruitLeavesBlock;
import cc.thonly.reverie_dreams.fabric.gametest.EffectConnection;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.Region;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

import static cc.thonly.reverie_dreams.block.base.FruitLeavesBlock.AGE_PROPERTY;
import static cc.thonly.reverie_dreams.block.base.FruitLeavesBlock.MAX_AGE;

public final class HeavenResourceGameTest {
    private static final int HARVEST_RADIUS = 3;

    @GameTest(maxTicks = 3600)
    public void groveHarvestAndRegrowth(GameTestHelper test) {
        var heaven = heaven(test);
        var grove = findRipePeach(test, heaven);
        var meadow = new BlockPos(4, 160, 126);
        var sites = List.of(grove, meadow);
        for (var site : sites) {
            var chunk = ChunkPos.containing(site);
            heaven.getChunkSource().addTicketWithRadius(TicketType.FORCED, chunk, HARVEST_RADIUS);
            // The accelerated test clock can outrun the 5x5 full-chunk area needed for entity ticks.
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    heaven.getChunk(chunk.x() + x, chunk.z() + z);
                }
            }
        }
        test.startSequence().thenWaitUntil(() -> {
            for (var site : sites) {
                test.assertTrue(heaven.isPositionEntityTicking(site), "waiting for item tracking at " + site);
            }
        }).thenExecute(() -> {
            try {
                checkFruit(test, heaven, grove, meadow);
            } finally {
                for (var site : sites) {
                    heaven.getChunkSource().removeTicketWithRadius(TicketType.FORCED, ChunkPos.containing(site), HARVEST_RADIUS);
                }
            }
        }).thenSucceed();
    }

    private static ServerLevel heaven(GameTestHelper test) {
        var level = test.getLevel().getServer().getLevel(RDBuiltinLevels.HEAVEN);
        test.assertTrue(level != null, "Heaven must be loaded");
        return level;
    }

    private static BlockPos findRipePeach(GameTestHelper test, ServerLevel heaven) {
        var grove = HeavenBiomes.key(Region.PEACH_GROVE);
        for (var pos : BlockPos.betweenClosed(new BlockPos(-80, 144, 112), new BlockPos(-49, 162, 143))) {
            var state = heaven.getBlockState(pos);
            if (state.is(RDWoodBlocks.PEACH_FRUIT_LEAVES.asBlock()) && state.getValue(AGE_PROPERTY) == MAX_AGE
                    && heaven.getBiome(pos).is(grove)) return pos.immutable();
        }
        throw test.assertionException("no naturally ripe fruit leaves in the peach grove");
    }

    private static void checkFruit(GameTestHelper test, ServerLevel heaven, BlockPos grove, BlockPos meadow) {
        var player = new EffectConnection().join(test.getLevel(), "HeavenHarvester");
        var control = test.absolutePos(new BlockPos(1, 2, 1));
        var oldControl = test.getLevel().getBlockState(control);
        var peach = heaven.getBlockState(grove);
        var oldMeadow = heaven.getBlockState(meadow);
        try {
            player.setGameMode(GameType.SURVIVAL);
            player.setPos(control.south().below().getBottomCenter());
            test.getLevel().setBlock(control, peach, Block.UPDATE_CLIENTS);
            harvest(test, player, control, RDIngredientItems.PEACH.asItem());

            var near = grove.above().getBottomCenter();
            test.assertTrue(player.teleportTo(heaven, near.x, near.y, near.z, EnumSet.noneOf(Relative.class),
                    0, 0, true), "travel to grove");
            player.hasChangedDimension();
            player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            var fruit = harvest(test, player, grove, RDItems.CELESTIAL_PEACH.asItem());
            var food = player.getFoodData();
            food.setFoodLevel(10);
            food.setSaturation(0);
            var rest = fruit.finishUsingItem(heaven, player);
            var resistance = player.getEffect(MobEffects.RESISTANCE);
            test.assertTrue(rest.isEmpty() && food.getFoodLevel() == 14 && Math.abs(food.getSaturationLevel() - 4.8F) < .001F,
                    "one peach consumed for 4 hunger and 4.8 saturation");
            test.assertTrue(resistance != null && resistance.getAmplifier() == 0 && resistance.getDuration() == 400,
                    "celestial peach must grant 20 seconds of Resistance I");

            heaven.setBlock(grove, RDWoodBlocks.LEMON_FRUIT_LEAVES.defaultBlockState(), Block.UPDATE_CLIENTS);
            harvest(test, player, grove, RDIngredientItems.LEMON.asItem());

            test.assertTrue(heaven.getBiome(meadow).is(HeavenBiomes.key(Region.FLOWER_MEADOW)), "flower meadow control");
            player.setPos(meadow.south().below().getBottomCenter());
            var persistent = peach.setValue(LeavesBlock.PERSISTENT, true).setValue(LeavesBlock.DISTANCE, 2);
            heaven.setBlock(meadow, persistent, Block.UPDATE_CLIENTS);
            harvest(test, player, meadow, RDIngredientItems.PEACH.asItem());
            regrow(test, heaven, meadow, persistent);
        } finally {
            test.getLevel().setBlock(control, oldControl, Block.UPDATE_CLIENTS);
            heaven.setBlock(grove, peach, Block.UPDATE_CLIENTS);
            heaven.setBlock(meadow, oldMeadow, Block.UPDATE_CLIENTS);
            heaven.getServer().getPlayerList().remove(player);
        }
    }

    private static ItemStack harvest(GameTestHelper test, ServerPlayer player, BlockPos pos, Item expected) {
        var level = player.level();
        var area = new AABB(pos).expandTowards(0, -16, 0);
        var existing = level.getEntitiesOfClass(ItemEntity.class, area);
        var ripe = level.getBlockState(pos);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        try {
            test.assertTrue(ripe.useWithoutItem(level, player, hit) == InteractionResult.SUCCESS_SERVER,
                    "ripe fruit interaction at " + pos);
            var picked = level.getBlockState(pos);
            test.assertTrue(picked == ripe.setValue(AGE_PROPERTY, 1), "only age should change at " + pos);
            test.assertTrue(picked.useWithoutItem(level, player, hit) == InteractionResult.PASS
                    && level.getBlockState(pos) == picked, "no immediate second harvest at " + pos);
            var drops = level.getEntitiesOfClass(ItemEntity.class, area, entity -> !existing.contains(entity));
            test.assertTrue(drops.size() == 1, "expected one fruit stack at " + pos + ", found " + drops.size());
            var fruit = drops.getFirst().getItem().copy();
            int limit = expected == RDItems.CELESTIAL_PEACH.asItem() ? 1 : 3;
            test.assertTrue(fruit.getItem() == expected && fruit.getCount() >= 1 && fruit.getCount() <= limit,
                    "wrong fruit at " + pos + ", expected " + expected + ", got " + fruit);
            return fruit;
        } finally {
            level.getEntitiesOfClass(ItemEntity.class, area, entity -> !existing.contains(entity)).forEach(ItemEntity::discard);
        }
    }

    private static void regrow(GameTestHelper test, ServerLevel level, BlockPos pos, BlockState ripe) {
        var leaves = (FruitLeavesBlock) ripe.getBlock();
        var random = RandomSource.create(875L);
        var picked = level.getBlockState(pos);
        leaves.performBonemeal(level, random, pos, picked);
        var growing = level.getBlockState(pos);
        test.assertTrue(growing == ripe.setValue(AGE_PROPERTY, 2), "bonemeal must preserve leaf properties");
        test.assertTrue(level.getRawBrightness(pos, 0) >= 9, "sunlit canopy for random growth");
        for (int i = 0; i < 256 && level.getBlockState(pos) == growing; i++) {
            leaves.randomTick(growing, level, pos, random);
        }
        test.assertTrue(level.getBlockState(pos) == ripe, "natural ripening must preserve distance and persistence");
    }

    @GameTest(maxTicks = 400)
    public void cloudstoneVeinsAndDrops(GameTestHelper test) {
        var heaven = heaven(test);
        var stone = RDBlocks.CLOUDSTONE.asBlock();
        for (var top : List.of(new BlockPos(4, 138, 126), new BlockPos(-45, 139, 114))) {
            var grass = new BlockPos(top.getX(), HeavenTerrain.MEADOW, top.getZ());
            test.assertTrue(heaven.getBlockState(grass).is(Blocks.GRASS_BLOCK)
                    && heaven.getBlockState(grass.below()).is(Blocks.DIRT), "undisturbed topsoil at " + grass);
            test.assertTrue(heaven.getBlockState(top).is(stone) && heaven.getBlockState(top.below()).is(stone)
                    && !heaven.getBlockState(top.above()).is(stone) && !heaven.getBlockState(top.below(2)).is(stone),
                    "two-block cloudstone vein at " + top);
        }

        var player = new EffectConnection().join(test.getLevel(), "HeavenMiner");
        var pos = test.absolutePos(new BlockPos(1, 2, 1));
        var old = test.getLevel().getBlockState(pos);
        try {
            player.setGameMode(GameType.SURVIVAL);
            player.setPos(pos.south().below().getBottomCenter());
            for (var block : List.of(stone, RDBlocks.CLOUDSTONE_BRICKS.asBlock())) {
                mine(test, player, pos, block, ItemStack.EMPTY);
                mine(test, player, pos, block, new ItemStack(Items.WOODEN_PICKAXE));
            }
        } finally {
            test.getLevel().setBlock(pos, old, Block.UPDATE_CLIENTS);
            test.getLevel().getServer().getPlayerList().remove(player);
        }
        test.succeed();
    }

    private static void mine(GameTestHelper test, ServerPlayer player, BlockPos pos, Block block, ItemStack tool) {
        var level = player.level();
        var area = new AABB(pos).inflate(.5);
        var existing = level.getEntitiesOfClass(ItemEntity.class, area);
        var state = block.defaultBlockState();
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        boolean pickaxe = !tool.isEmpty();
        try {
            test.assertTrue(state.requiresCorrectToolForDrops() && player.hasCorrectToolForDrops(state) == pickaxe,
                    "wrong tool requirement for " + block + " with " + tool);
            test.assertTrue(player.gameMode.destroyBlock(pos) && level.getBlockState(pos).isAir(),
                    "survival player must break " + block);
            var drops = level.getEntitiesOfClass(ItemEntity.class, area, entity -> !existing.contains(entity));
            test.assertTrue(pickaxe ? drops.size() == 1 && ItemStack.matches(drops.getFirst().getItem(), new ItemStack(block))
                    : drops.isEmpty(), "expected self-drop only with a pickaxe for " + block + ", got " + drops);
        } finally {
            level.getEntitiesOfClass(ItemEntity.class, area, entity -> !existing.contains(entity)).forEach(ItemEntity::discard);
        }
    }

    @GameTest
    public void resourceRecipes(GameTestHelper test) {
        recipe(test, "peach_from_celestial_peach", RecipeType.CRAFTING,
                CraftingInput.of(1, 1, List.of(RDItems.CELESTIAL_PEACH.toStack())), RDIngredientItems.PEACH.toStack());
        var stone = RDBlocks.CLOUDSTONE;
        recipe(test, "cloudstone_bricks", RecipeType.CRAFTING,
                CraftingInput.of(2, 2, List.of(stone.toStack(), stone.toStack(), stone.toStack(), stone.toStack())),
                RDBlocks.CLOUDSTONE_BRICKS.toStack(4));
        recipe(test, "cloudstone_bricks_from_cloudstone_stonecutting", RecipeType.STONECUTTING,
                new SingleRecipeInput(stone.toStack()), RDBlocks.CLOUDSTONE_BRICKS.toStack());
        test.succeed();
    }

    private static <I extends RecipeInput, R extends Recipe<I>> void recipe(
            GameTestHelper test, String name, RecipeType<R> type, I input, ItemStack expected) {
        var level = test.getLevel();
        var key = ResourceKey.create(Registries.RECIPE, ReverieDreams.id(name));
        var match = level.getServer().getRecipeManager().getRecipeFor(type, input, level, key)
                .orElseThrow(() -> test.assertionException("no matching recipe for " + name));
        test.assertTrue(match.id().equals(key), "expected " + key + ", got " + match.id());
        var result = match.value().assemble(input);
        test.assertTrue(ItemStack.matches(result, expected), name + " yielded " + result + ", expected " + expected);
    }
}
