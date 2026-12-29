package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.entity.monster.NightmareGuardian;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.DreamArchipelagoLayout;
import cc.thonly.reverie_dreams.world.dream.DreamChestLoot;
import cc.thonly.reverie_dreams.world.dream.DreamRewards;
import cc.thonly.reverie_dreams.world.dream.DreamRouteTravel;
import cc.thonly.reverie_dreams.world.dream.DreamStepState;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import java.util.EnumSet;

public final class DreamNightmareGameplayGameTest {
    @GameTest(maxTicks=400)
    public void oneShotResourcesTelegraphAndSpecialization(GameTestHelper h) {
        ServerLevel dream=h.getLevel().getServer().getLevel(RDBuiltinLevels.DREAM_WORLD);
        var a=h.makeMockServerPlayerInLevel();var b=h.makeMockServerPlayerInLevel();
        BlockPos floor=new BlockPos(96,90,96),node=floor.above();
        var area=new AABB(floor).inflate(30);
        Runnable cleanup=()->{
            for(var g:dream.getEntitiesOfClass(NightmareGuardian.class,area))g.discard();
            for(var arrow:dream.getEntitiesOfClass(AbstractArrow.class,area))arrow.discard();
            for(var p:new ServerPlayer[]{a,b})h.getLevel().getServer().getPlayerList().remove(p);
            for(int x=4;x<=8;x++)for(int z=4;z<=8;z++)dream.setChunkForced(x,z,false);
        };
        try {
            h.getLevel().getServer().setDifficulty(Difficulty.NORMAL,true);
            for(int x=4;x<=8;x++)for(int z=4;z<=8;z++)dream.setChunkForced(x,z,true);
            for(BlockPos p:BlockPos.betweenClosed(floor.offset(-20,0,-20),floor.offset(20,4,20)))
                dream.setBlock(p,p.getY()==floor.getY()?Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState():Blocks.AIR.defaultBlockState(),3);
            for(var p:new ServerPlayer[]{a,b}){travel(p,dream,node.south(p==a?6:9));p.setGameMode(GameType.SURVIVAL);p.getAbilities().instabuild=false;p.noPhysics=false;p.setInvulnerable(true);}
            verifyUpgradeAndSharedUse(h,a,dream,node);
            a.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);b.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            travel(a,dream,node.south(6));a.setOnGround(true);
            h.runAfterDelay(5,()->{
                try {
                    dream.setBlock(node,RDBlocks.NIGHTMARE_KNOT.defaultBlockState(),3);
                    a.setShiftKeyDown(false);touch(dream,a,node);
                    h.assertTrue(dream.getBlockState(node).is(RDBlocks.NIGHTMARE_KNOT.asBlock())&&count(a,RDItems.NIGHTMARE_CRYSTAL.asItem())==0,"ordinary touch warns without extracting or waking");
                    a.setShiftKeyDown(true);touch(dream,a,node);touch(dream,b,node);
                    h.assertTrue(dream.getBlockState(node).isAir()&&count(a,RDItems.NIGHTMARE_CRYSTAL.asItem())==1&&count(b,RDItems.NIGHTMARE_CRYSTAL.asItem())==0,"two players cannot harvest a physical node twice");
                    var guards=dream.getEntitiesOfClass(NightmareGuardian.class,area);
                    h.assertTrue(guards.size()==1,"first node wakes one local guardian, actual tracked entities="+guards.size());
                    var guardian=guards.getFirst();guardian.setNoAi(true);
                    BlockPos second=node.east(3);dream.setBlock(second,RDBlocks.NIGHTMARE_KNOT.defaultBlockState(),3);
                    travel(b,dream,second.south(2));
                    b.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_PICKAXE));
                    h.assertTrue(b.hasCorrectToolForDrops(dream.getBlockState(second))
                                    && b.gameMode.destroyBlock(second) && dream.getBlockState(second).isAir(),
                            "a survival iron pickaxe breaks the knot through the real harvest check");
                    h.assertTrue(count(b,RDItems.NIGHTMARE_CRYSTAL.asItem())==1&&dream.getEntitiesOfClass(NightmareGuardian.class,area).size()==1,"mining grants one material and nearby events share the existing sentry");
                    BlockPos chestPos=node.east(8);dream.setBlock(chestPos,Blocks.CHEST.defaultBlockState(),3);
                    var chest=(ChestBlockEntity)dream.getBlockEntity(chestPos);chest.setLootTable(DreamChestLoot.NIGHTMARE,91);
                    dream.setBlock(chestPos.above(),Blocks.STONE.defaultBlockState(),3);a.setShiftKeyDown(false);touch(dream,a,chestPos);
                    h.assertTrue(chest.getLootTable()!=null,"blocked lid does not unpack or wake a seal");
                    dream.setBlock(chestPos.above(),Blocks.AIR.defaultBlockState(),3);touch(dream,a,chestPos);a.closeContainer();
                    h.assertTrue(chest.getLootTable()==null&&contents(chest,RDItems.NIGHTMARE_CRYSTAL.asItem())==2&&contents(chest,Items.AMETHYST_SHARD)==2,"one core seal guarantees a complete specialization cost");
                    chest.unpackLootTable(b);
                    h.assertTrue(contents(chest,RDItems.NIGHTMARE_CRYSTAL.asItem())==2&&dream.getEntitiesOfClass(NightmareGuardian.class,area).size()==1,"reopening cannot duplicate material or guardian");
                    var saved=chest.saveWithFullMetadata(dream.registryAccess());
                    var restored=(ChestBlockEntity)BlockEntity.loadStatic(chestPos,dream.getBlockState(chestPos),saved,dream.registryAccess());
                    h.assertTrue(restored!=null&&restored.getLootTable()==null&&contents(restored,RDItems.NIGHTMARE_CRYSTAL.asItem())==2,"real container reload preserves spent seal and contents");
                    verifyCycle(h,dream,a,b,guardian,area);
                    verifyInfusion(h,dream,a,b,node);
                    cleanup.run();h.succeed();
                } catch(Throwable error){cleanup.run();throw error;}
            });
        } catch(Throwable error){cleanup.run();throw error;}
    }

    private static void verifyInfusion(GameTestHelper h, ServerLevel level, ServerPlayer opener, ServerPlayer visitor, BlockPos start) {
        var bench = start.west(2);
        level.setBlock(bench, Blocks.SMITHING_TABLE.defaultBlockState(), 3);
        for (var player : new ServerPlayer[]{visitor, opener}) {
            travel(player, level, start);
            player.setOnGround(true);
            player.setShiftKeyDown(true);
            player.setItemInHand(InteractionHand.OFF_HAND, RDItems.NIGHTMARE_CRYSTAL.toStack(4));
            player.setItemInHand(InteractionHand.MAIN_HAND, RDItems.DREAM_SPOOL.toStack());
            DreamRewards.interact(player, InteractionHand.MAIN_HAND, bench, Direction.UP);
        }
        h.assertTrue(!DreamRewards.enhanced(visitor.getMainHandItem()) && visitor.getOffhandItem().getCount() == 4,
                "an uninitiated player cannot spend a crystal");
        var spool = opener.getMainHandItem();
        DreamRewards.interact(opener, InteractionHand.MAIN_HAND, bench, Direction.UP);
        h.assertTrue(DreamRewards.enhanced(spool) && opener.getOffhandItem().getCount() == 3,
                "one seal unlocks infusion and repeat use cannot spend a second crystal");
        for (BlockPos p : new BlockPos[]{start, start.south()}) {
            level.setBlock(p.below(), RDBlocks.DREAM_STONE_BRICK.block().defaultBlockState(), 3);
            h.assertTrue(DreamRouteTravel.bind(opener, spool, p.below()) && p.equals(DreamRouteTravel.anchor(spool)),
                    "twin shuttle binds an independent camp");
            DreamRouteTravel.selectOtherCamp(opener, spool);
        }
        h.assertTrue(start.equals(DreamRouteTravel.anchor(spool)),"cycling twice restores the original camp");
        for (var tool : new ItemStack[]{RDItems.DREAM_MIRROR.toStack(), RDItems.DREAM_COCOON.toStack(), RDItems.DREAM_STEP.toStack()}) {
            opener.setItemInHand(InteractionHand.MAIN_HAND, tool);
            DreamRewards.interact(opener, InteractionHand.MAIN_HAND, bench, Direction.UP);
            h.assertTrue(DreamRewards.enhanced(tool), "each tool accepts a seal");
        }
        h.assertTrue(opener.getOffhandItem().isEmpty(), "four distinct infusions cost four crystals");
        var knot = opener.getMainHandItem();
        travel(opener,level,start.above(5));
        opener.setOnGround(false);
        opener.setShiftKeyDown(false);
        opener.fallDistance = 5;
        var origin = opener.position();
        h.assertTrue(knot.getItem().use(level,opener,InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS_SERVER,
                "an infused knot can take its ordinary step");
        opener.setPos(origin.add(1, 0, 0));
        opener.setShiftKeyDown(true);
        opener.getCooldowns().removeCooldown(opener.getCooldowns().getCooldownGroup(knot));
        h.assertTrue(knot.getItem().use(level,opener,InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS_SERVER
                && opener.position().distanceToSqr(origin) < .01 && opener.fallDistance == 5,
                "the echo retraces one step and preserves fall distance");
        opener.getCooldowns().removeCooldown(opener.getCooldowns().getCooldownGroup(knot));
        h.assertTrue(knot.getItem().use(level,opener,InteractionHand.MAIN_HAND) == InteractionResult.FAIL,
                "the retraced step cannot be used again before landing");
        var station = DreamArchipelagoLayout.stationLanding(0, 0);
        level.getChunkAt(station);
        for (var player : new ServerPlayer[]{visitor, opener}) {
            travel(player, level, station);
            player.setShiftKeyDown(true);
            player.setItemInHand(InteractionHand.MAIN_HAND, RDItems.DREAM_COCOON.toStack());
            var result = DreamRewards.interact(player, InteractionHand.MAIN_HAND, station.below(), Direction.UP);
            h.assertTrue(result == (player == opener ? InteractionResult.SUCCESS_SERVER : InteractionResult.FAIL)
                            && player.level() == level && player.getMainHandItem().getCount() == 1,
                    "only an initiated traveler receives the duel invitation, without transport or consumption");
        }
    }

    private static void verifyUpgradeAndSharedUse(GameTestHelper h,ServerPlayer player,ServerLevel level,BlockPos air) {
        var recipe=(SmithingTransformRecipe)level.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,Identifier.fromNamespaceAndPath("reverie_dreams","directed_dream_step"))).orElseThrow().value();
        var base=RDItems.DREAM_STEP.toStack();base.setDamageValue(37);base.set(DataComponents.CUSTOM_NAME,Component.literal("我的结"));
        var unbreaking=level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING);base.enchant(unbreaking,2);
        var input=new SmithingRecipeInput(new ItemStack(Items.AMETHYST_SHARD),base,RDItems.NIGHTMARE_CRYSTAL.toStack());
        h.assertTrue(recipe.templateIngredient().orElseThrow().test(input.template())&&recipe.baseIngredient().test(base)&&recipe.additionIngredient().orElseThrow().test(input.addition()),"generated smithing ingredients match the promised three inputs");
        var result=recipe.assemble(input);
        h.assertTrue(result.is(RDItems.DIRECTED_DREAM_STEP.asItem())&&result.getDamageValue()==37&&result.getHoverName().getString().equals("我的结")
                &&result.getEnchantments().getLevel(unbreaking)==2,"real smithing retains damage, custom name and enchantments");
        var state=(DreamStepState)player;state.reverie_dreams$setUsedDreamStep(false);
        travel(player,level,air.above(8));player.setOnGround(false);player.setYRot(0);player.setXRot(0);player.setDeltaMovement(.4,-.1,0);player.fallDistance=11;
        player.setItemInHand(InteractionHand.MAIN_HAND,result);
        h.assertTrue(result.getItem().use(level,player,InteractionHand.MAIN_HAND)==InteractionResult.SUCCESS_SERVER,"specialized impulse works");
        var velocity=player.getDeltaMovement();
        h.assertTrue(Math.abs(velocity.x)<.001&&velocity.z>.64&&velocity.horizontalDistance()<=.700001&&velocity.y==.42&&player.fallDistance==11,"specialization redirects lateral inertia without extra lift or fall reset");
        player.setItemInHand(InteractionHand.OFF_HAND,RDItems.DREAM_STEP.toStack());
        h.assertTrue(player.getOffhandItem().getItem().use(level,player,InteractionHand.OFF_HAND)==InteractionResult.FAIL,"base and specialization share the player airborne use");
        state.reverie_dreams$setUsedDreamStep(false);
    }
    private static void verifyCycle(GameTestHelper h,ServerLevel level,ServerPlayer a,ServerPlayer b,NightmareGuardian g,AABB area) {
        level.getEntitiesOfClass(AbstractArrow.class,area).forEach(AbstractArrow::discard);
        var home=g.home();travel(a,level,home.south(7));travel(b,level,home.south(35));g.setNoAi(false);
        for(int i=0;i<30;i++)g.tick();
        h.assertTrue(g.attackTick()==30&&arrows(level,area)==0&&g.isUsingItem(),"full thirty-tick visible bow charge precedes any projectile");
        for(int i=0;i<13;i++)g.tick();
        h.assertTrue(arrows(level,area)==3,"short volley fires exactly three real arrows");
        for(int i=0;i<65;i++)g.tick();
        h.assertTrue(g.attackTick()==0&&arrows(level,area)==3,"sixty recovery ticks add no arrows before the next windup");
        BlockPos wall=home.south(3);
        for(BlockPos p:BlockPos.betweenClosed(wall.offset(-2,0,0),wall.offset(2,3,0)))level.setBlock(p,Blocks.STONE.defaultBlockState(),3);
        for(int i=0;i<45;i++)g.tick();
        h.assertTrue(g.attackTick()==0&&arrows(level,area)==3,"solid cover cancels and prevents a volley");
        for(BlockPos p:BlockPos.betweenClosed(wall.offset(-2,0,0),wall.offset(2,3,0)))level.setBlock(p,Blocks.AIR.defaultBlockState(),3);
        for(int i=0;i<12;i++)g.tick();
        h.assertTrue(g.attackTick()==12,"exposure begins a fresh complete windup");
        var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,level.registryAccess());g.saveWithoutId(out);
        var loaded=RDEntityTypes.NIGHTMARE_GUARDIAN.get().create(level,EntitySpawnReason.LOAD);
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING,level.registryAccess(),out.buildResult()));
        h.assertTrue(loaded.home().equals(home)&&loaded.attackTick()==0,"guardian reload preserves its post and restarts a fair windup");
        loaded.discard();travel(a,level,home.south(35));g.tick();
        h.assertTrue(g.attackTick()==0&&g.home().equals(home),"leaving eighteen blocks ends engagement without chasing");
    }
    private static int arrows(ServerLevel level,AABB box){return level.getEntitiesOfClass(AbstractArrow.class,box,a->!a.isRemoved()).size();}
    private static int contents(ChestBlockEntity chest,net.minecraft.world.item.Item item){int n=0;for(int i=0;i<chest.getContainerSize();i++)if(chest.getItem(i).is(item))n+=chest.getItem(i).getCount();return n;}
    private static int count(ServerPlayer p,net.minecraft.world.item.Item item){int n=0;for(int i=0;i<p.getInventory().getContainerSize();i++)if(p.getInventory().getItem(i).is(item))n+=p.getInventory().getItem(i).getCount();return n;}
    private static void touch(ServerLevel level,ServerPlayer player,BlockPos pos){level.getBlockState(pos).useWithoutItem(level,player,new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false));}
    private static void travel(ServerPlayer player,ServerLevel level,BlockPos pos){player.teleportTo(level,pos.getX()+.5,pos.getY(),pos.getZ()+.5,EnumSet.noneOf(Relative.class),0,0,true);}
}
