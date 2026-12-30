package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.DreamArchipelagoLayout;
import cc.thonly.reverie_dreams.world.dream.DreamChestLoot;
import cc.thonly.reverie_dreams.world.dream.DreamRewards;
import cc.thonly.reverie_dreams.world.dream.scene.DreamSanctuaryScene;
import cc.thonly.reverie_dreams.world.dream.scene.DreamScene;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public final class DreamSanctuaryGameTest {
    @GameTest(maxTicks=600)
    public void mainRouteAndGuaranteedPersistentReward(GameTestHelper h) {
        for(long seed:new long[]{0,1,2,3,4,5,6,7,8,9,10,42,-1,Long.MIN_VALUE,Long.MAX_VALUE}) {
            DreamScene scene=DreamSanctuaryScene.create(seed);
            h.assertTrue(scene.lootChests().size()==3 && scene.lootChests().containsValue(DreamChestLoot.SANCTUARY), "three distinct supply/main/hidden chests");
            for(int x=-24;x<=5;x++)clearFloor(h,scene,new BlockPos(x,0,0));
            for(int z=0;z<=8;z++)clearFloor(h,scene,new BlockPos(5,0,z));
            for(int x=5;x<=8;x++)clearFloor(h,scene,new BlockPos(x,0,8));
            for(int step=0;step<6;step++)clearFloor(h,scene,new BlockPos(8,step+1,7-step));
            for(int z=1;z>=-7;z--)clearFloor(h,scene,new BlockPos(8,6,z));
            for(int x=8;x>=0;x--)clearFloor(h,scene,new BlockPos(x,6,-7));
            clearFloor(h,scene,new BlockPos(-8,0,8));
            clearFloor(h,scene,new BlockPos(-4,8,-7));
            for(int step=0;step<9;step++)clearFloor(h,scene,new BlockPos(-15+step,step,-9));
            for(int x=-6;x<=-4;x++)for(int z=-9;z<=-6;z++)clearFloor(h,scene,new BlockPos(x,8,z));
            h.assertTrue(!scene.blocks().get(new BlockPos(0,7,-5)).isAir(),"reward gallery has a continuous guard rail");
            for(int z=-9;z<=0;z++)clearFloor(h,scene,new BlockPos(-16,0,z));
            long principal=DreamArchipelagoLayout.modules(seed,0,0).stream()
                    .filter(m->m.id().startsWith("wild_0_")&&m.scene().id().equals("suspended_sanctuary")).count();
            h.assertTrue(principal==1,"the starter northwest landmark is a sanctuary for every seed");
        }
        var dream=h.getLevel().getServer().getLevel(RDBuiltinLevels.DREAM_WORLD);
        h.assertTrue(dream!=null,"actual dream dimension exists");
        var table=dream.getServer().reloadableRegistries().getLootTable(DreamChestLoot.SANCTUARY);
        var params=new LootParams.Builder(dream).withParameter(LootContextParams.ORIGIN,Vec3.ZERO).create(LootContextParamSets.CHEST);
        for(long seed=0;seed<100;seed++) {
            int steps=table.getRandomItems(params,seed).stream().filter(s->s.is(RDItems.DREAM_STEP.asItem())).mapToInt(s->s.getCount()).sum();
            h.assertTrue(steps==1,"every main loot roll gives exactly one usable step item");
        }
        var module=DreamArchipelagoLayout.modules(dream.getSeed(),0,0).stream().filter(m->m.id().startsWith("wild_0_")).findFirst().orElseThrow();
        BlockPos pos=module.scene().lootChests().entrySet().stream().filter(e->e.getValue().equals(DreamChestLoot.SANCTUARY))
                .map(e->module.origin().offset(e.getKey())).findFirst().orElseThrow();
        dream.getChunk(pos.getX()>>4,pos.getZ()>>4);
        h.assertTrue(dream.getBlockEntity(pos) instanceof ChestBlockEntity,"generated main chest has its actual block entity");
        var chest=(ChestBlockEntity)dream.getBlockEntity(pos);
        h.assertTrue(DreamChestLoot.SANCTUARY.equals(chest.getLootTable()),"generated main chest carries the correct table marker");
        var first = h.makeMockServerPlayerInLevel();
        var later = h.makeMockServerPlayerInLevel();
        var quick = h.makeMockServerPlayerInLevel();
        try {
            for (var player : new ServerPlayer[]{first, later, quick}) {
                var stand = pos.relative(dream.getBlockState(pos).getValue(net.minecraft.world.level.block.ChestBlock.FACING));
                player.teleportTo(dream, stand.getX() + .5, stand.getY(), stand.getZ() + .5,
                        EnumSet.noneOf(Relative.class), 0, 0, true);
                player.setGameMode(GameType.SURVIVAL);
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
            chest.unpackLootTable(first);
            h.assertTrue(count(chest)==1 && chest.getLootTable()==null,"first opening generates one reward and clears its pending table");
            chest.unpackLootTable(later);
            h.assertTrue(count(chest)==1,"a second player opening cannot create another reward");
            var saved=chest.saveWithFullMetadata(dream.registryAccess());
            var restored=(ChestBlockEntity)BlockEntity.loadStatic(pos,dream.getBlockState(pos),saved,dream.registryAccess());
            h.assertTrue(restored!=null && restored.getLootTable()==null && count(restored)==1,"real container serialization preserves contents and spent loot marker");
            later.setShiftKeyDown(true);
            h.assertTrue(!claim(later, pos), "no personal copy while the shared knot is still there");
            later.setShiftKeyDown(false);
            int slot = 0;
            while (slot < chest.getContainerSize() && !chest.getItem(slot).is(RDItems.DREAM_STEP.asItem())) slot++;
            var normal = ChestMenu.threeRows(1, later.getInventory(), chest);
            try {
                normal.clicked(slot, 0, ContainerInput.PICKUP, later);
                h.assertTrue(normal.getCarried().is(RDItems.DREAM_STEP.asItem()) && count(chest) == 0,
                        "a different visitor takes the first knot with a normal click");
                normal.clicked(slot, 0, ContainerInput.PICKUP, later);
                h.assertTrue(normal.getCarried().isEmpty() && count(chest) == 1, "the visitor leaves it for a friend");
            } finally {
                normal.removed(later);
            }
            var fast = ChestMenu.threeRows(2, quick.getInventory(), chest);
            try {
                fast.clicked(slot, 0, ContainerInput.QUICK_MOVE, quick);
                h.assertTrue(count(chest) == 0 && quick.getInventory().contains(s -> s.is(RDItems.DREAM_STEP.asItem())),
                        "shift-click moves the actual shared item into the friend's inventory");
            } finally {
                fast.removed(quick);
            }
            quick.getInventory().clearContent();
            quick.setShiftKeyDown(true);
            later.setShiftKeyDown(true);
            h.assertTrue(!claim(later, pos) && !claim(quick, pos), "neither actual taker gets a replacement after giving it away");
            h.assertTrue(!claim(first, pos), "ordinary interaction leaves the shared chest accessible");
            first.setShiftKeyDown(true);
            h.assertTrue(claim(first, pos) && first.getInventory().contains(s -> s.is(RDItems.DREAM_STEP.asItem()))
                    && count(chest) == 0, "merely opening the chest never spends the personal claim");
            first.getInventory().clearContent();
            h.assertTrue(!claim(first, pos), "discarding a personal knot cannot reset the claim");
        } finally {
            dream.getServer().getPlayerList().remove(first);
            dream.getServer().getPlayerList().remove(later);
            dream.getServer().getPlayerList().remove(quick);
        }
        h.succeed();
    }

    private static boolean claim(ServerPlayer player, BlockPos pos) {
        return DreamRewards.interact(player, InteractionHand.MAIN_HAND, pos, Direction.UP) == InteractionResult.SUCCESS_SERVER;
    }
    private static int count(ChestBlockEntity chest){int n=0;for(int slot=0;slot<chest.getContainerSize();slot++)if(chest.getItem(slot).is(RDItems.DREAM_STEP.asItem()))n+=chest.getItem(slot).getCount();return n;}
    private static void clearFloor(GameTestHelper h,DreamScene scene,BlockPos floor) {
        var state=scene.blocks().get(floor);
        h.assertTrue(state!=null&&!state.isAir(),"supported route floor "+floor);
        for(int y=1;y<=2;y++) {
            var above=scene.blocks().get(floor.above(y));
            h.assertTrue(above==null||above.isAir(),"route body clearance "+floor.above(y));
        }
    }
}
