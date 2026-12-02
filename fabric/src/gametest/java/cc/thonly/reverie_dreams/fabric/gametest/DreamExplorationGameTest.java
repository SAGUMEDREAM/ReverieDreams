package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.block.dream.DreamResonanceBlock;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.DreamRouteTravel;
import cc.thonly.reverie_dreams.world.dream.DreamSleepAnchor;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import java.util.EnumSet;
import java.util.ArrayList;

public final class DreamExplorationGameTest {
    @GameTest(maxTicks=400)
    public void revisitAndOneShotResonance(GameTestHelper h) {
        ServerLevel dream=h.getLevel().getServer().getLevel(RDBuiltinLevels.DREAM_WORLD);
        var a=h.makeMockServerPlayerInLevel();var b=h.makeMockServerPlayerInLevel();
        BlockPos first=new BlockPos(96,89,-48),second=first.east(16),far=first.east(128);
        try {
            for(BlockPos pos:new BlockPos[]{first,second,far}) {
                dream.getChunkAt(pos);
                for(BlockPos p:BlockPos.betweenClosed(pos.offset(-2,0,-2),pos.offset(2,3,2)))dream.setBlock(p,p.getY()==pos.getY()?RDBlocks.DREAM_STONE_BRICK.block().defaultBlockState():Blocks.AIR.defaultBlockState(),3);
            }
            travel(a,dream,first.above());travel(b,dream,second.above());
            a.setGameMode(GameType.SURVIVAL);a.noPhysics=false;b.setGameMode(GameType.SURVIVAL);b.noPhysics=false;
            a.setOnGround(true);b.setOnGround(true);
            var sa=RDItems.DREAM_SPOOL.toStack();var sb=RDItems.DREAM_SPOOL.toStack();
            for(var player:new ServerPlayer[]{a,b}) {
                BlockPos floor=player==a?first:second;
                h.assertTrue(player.level()==dream,"fixture player entered actual dream dimension");
                h.assertTrue(player.mayInteract(dream,floor),"fixture may interact at "+floor+"; border="+dream.getWorldBorder().getCenterX()+","+dream.getWorldBorder().getCenterZ()+" size="+dream.getWorldBorder().getSize());
                h.assertTrue(player.mayUseItemAt(floor,Direction.UP,sa),"fixture can build at the bookmark");
                h.assertTrue(dream.getBlockState(floor).is(RDBlocks.DREAM_STONE_BRICK.block().asBlock()),"fixture bookmark floor remains dream brick: "+dream.getBlockState(floor));
                h.assertTrue(dream.noBlockCollision(player,player.getBoundingBox()),"fixture player body has clearance at "+player.position());
            }
            h.assertTrue(DreamRouteTravel.bind(a,sa,first)&&DreamRouteTravel.bind(b,sb,second),"nearby visited brick floors can be bookmarked");
            h.assertTrue(!DreamRouteTravel.bind(a,sa,far),"remote coordinates cannot be bound");
            var bed=first.north(10);((DreamSleepAnchor)a).reverie_dreams$setDreamSleepAnchor(bed);
            var ops=dream.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            var restored=ItemStack.CODEC.parse(ops,ItemStack.CODEC.encodeStart(ops,sa).getOrThrow()).getOrThrow();
            h.assertTrue(DreamRouteTravel.anchor(restored).equals(first.above())&&DreamRouteTravel.anchor(sb).equals(second.above()),"real item serialization keeps independent route bookmarks");
            travel(a,dream,far.above());a.setOnGround(true);
            h.assertTrue(DreamRouteTravel.revisit(a,restored)&&a.blockPosition().equals(first.above()),"revisit skips 128 blocks of established route");
            h.assertTrue(((DreamSleepAnchor)a).reverie_dreams$getDreamSleepAnchor().equals(bed),"revisit leaves the original dream bed anchor intact");
            h.assertTrue(!DreamRouteTravel.revisit(a,restored),"repeat revisit is subject to cooldown");
            a.getCooldowns().removeCooldown(a.getCooldowns().getCooldownGroup(restored));
            travel(a,dream,far.above());a.setOnGround(true);dream.setBlock(first.above(),Blocks.STONE.defaultBlockState(),3);
            h.assertTrue(!DreamRouteTravel.revisit(a,restored)&&a.blockPosition().equals(far.above()),"blocked destination refuses movement");
            dream.setBlock(first.above(),Blocks.WATER.defaultBlockState(),3);
            h.assertTrue(!DreamRouteTravel.revisit(a,restored),"wet destination is refused");
            dream.setBlock(first.above(),Blocks.AIR.defaultBlockState(),3);dream.setBlock(first,Blocks.AIR.defaultBlockState(),3);
            h.assertTrue(!DreamRouteTravel.revisit(a,restored),"missing floor is refused");
            travel(a,h.getLevel(),h.absolutePos(BlockPos.ZERO).above(3));a.setOnGround(true);
            h.assertTrue(!DreamRouteTravel.revisit(a,restored),"revisit never works across dimensions");

            BlockPos low=new BlockPos(64,91,-64);BlockPos[] notes={low,low.offset(4,1,0),low.offset(8,2,0)};
            travel(a,dream,low.south(3));travel(b,dream,low.south(4));
            for(int i=0;i<3;i++)dream.setBlock(notes[i],RDBlocks.DREAM_RESONANCE.defaultBlockState().setValue(DreamResonanceBlock.NOTE,i+1),3);
            var area=new AABB(low).inflate(12);
            dream.getEntitiesOfClass(ItemEntity.class,area).forEach(ItemEntity::discard);
            touch(dream,a,notes[1]);h.assertTrue(!dream.getBlockState(notes[1]).getValue(DreamResonanceBlock.LIT),"middle note cannot begin the chord");
            touch(dream,a,notes[0]);touch(dream,a,notes[2]);
            h.assertTrue(!dream.getBlockState(notes[0]).getValue(DreamResonanceBlock.LIT),"skipped note resets the chord");
            touch(dream,a,notes[0]);touch(dream,b,notes[1]);touch(dream,a,notes[2]);
            for(BlockPos note:notes)h.assertTrue(dream.getBlockState(note).getValue(DreamResonanceBlock.LIT),"the complete chord lights all three nodes");
            h.assertTrue(rewards(dream,area,a,b)==5,"one cooperative completion gives exactly three dream crystals and two amethyst shards");
            touch(dream,b,notes[0]);touch(dream,a,notes[2]);h.assertTrue(rewards(dream,area,a,b)==5,"two players rereading the hint cannot duplicate materials");
            var saved=new ArrayList<BlockState>();
            for(BlockPos pos:notes)saved.add(BlockState.CODEC.parse(ops,BlockState.CODEC.encodeStart(ops,dream.getBlockState(pos)).getOrThrow()).getOrThrow());
            for(int i=0;i<3;i++){dream.setBlock(notes[i],Blocks.AIR.defaultBlockState(),3);dream.setBlock(notes[i],saved.get(i),3);}
            touch(dream,b,notes[2]);h.assertTrue(rewards(dream,area,a,b)==5,"persisted completed node states remain spent");
            h.succeed();
        } finally {for(var player:new ServerPlayer[]{a,b})h.getLevel().getServer().getPlayerList().remove(player);}
    }
    private static int drops(ServerLevel level,AABB box){return level.getEntitiesOfClass(ItemEntity.class,box).stream().map(ItemEntity::getItem).filter(s->s.is(RDItems.DREAM_CRYSTAL_FRAGMENT.asItem())||s.is(Items.AMETHYST_SHARD)).mapToInt(ItemStack::getCount).sum();}
    private static int rewards(ServerLevel level,AABB box,ServerPlayer... players){int n=drops(level,box);for(var player:players)for(int i=0;i<player.getInventory().getContainerSize();i++){var s=player.getInventory().getItem(i);if(s.is(RDItems.DREAM_CRYSTAL_FRAGMENT.asItem())||s.is(Items.AMETHYST_SHARD))n+=s.getCount();}return n;}
    private static void touch(ServerLevel level,ServerPlayer player,BlockPos pos){level.getBlockState(pos).useWithoutItem(level,player,new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false));}
    private static void travel(ServerPlayer player,ServerLevel level,BlockPos pos){player.teleportTo(level,pos.getX()+.5,pos.getY(),pos.getZ()+.5,EnumSet.noneOf(Relative.class),0,0,true);}
}
