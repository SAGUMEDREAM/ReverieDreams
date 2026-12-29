package cc.thonly.reverie_dreams.block.dream;

import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.DreamNightmareRegions;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import java.util.TreeMap;
import java.util.WeakHashMap;

public final class DreamResonanceBlock extends Block {
    public static final IntegerProperty NOTE=IntegerProperty.create("note",1,3);
    public static final BooleanProperty LIT=BooleanProperty.create("lit");
    private record Encore(BlockPos low, int next, long deadline) {}
    private static final WeakHashMap<Player, Encore> ENCORES = new WeakHashMap<>();
    public DreamResonanceBlock(Properties properties) {
        super(properties.lightLevel(s->s.getValue(LIT)?10:2));
        registerDefaultState(stateDefinition.any().setValue(NOTE,1).setValue(LIT,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(NOTE,LIT);}
    @Override public InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit) {
        if(!(level instanceof ServerLevel server))return InteractionResult.SUCCESS;
        if(!level.dimension().equals(RDBuiltinLevels.DREAM_WORLD) || player.isSpectator() || !player.mayInteract(server,pos))return InteractionResult.FAIL;
        var nodes=new TreeMap<Integer,BlockPos>();
        for(BlockPos p:BlockPos.betweenClosed(pos.offset(-8,-3,-8),pos.offset(8,3,8))) {
            if(!level.isLoaded(p))continue;
            var s=level.getBlockState(p);
            if(s.is(this) && nodes.putIfAbsent(s.getValue(NOTE),p.immutable())!=null)return InteractionResult.FAIL;
        }
        if(nodes.size()!=3)return InteractionResult.FAIL;
        if(nodes.values().stream().allMatch(p->level.getBlockState(p).getValue(LIT))) {
            if (player.isShiftKeyDown()) encore(server, player, nodes.get(1), pos, state.getValue(NOTE));
            else hint(server,player,pos);
            return InteractionResult.SUCCESS_SERVER;
        }
        int note=state.getValue(NOTE);
        boolean correct=note==1 || nodes.entrySet().stream().allMatch(e->level.getBlockState(e.getValue()).getValue(LIT)==(e.getKey()<note));
        if(note==1 || !correct)nodes.values().forEach(p->level.setBlock(p,level.getBlockState(p).setValue(LIT,false),Block.UPDATE_CLIENTS));
        if(!correct) {
            server.playSound(null,pos,SoundEvents.AMETHYST_BLOCK_BREAK,SoundSource.BLOCKS,.5F,.6F);
            player.sendOverlayMessage(Component.translatable("message.reverie_dreams.resonance.order"));
            return InteractionResult.SUCCESS_SERVER;
        }
        server.setBlock(pos,server.getBlockState(pos).setValue(LIT,true),Block.UPDATE_CLIENTS);
        server.playSound(null,pos,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,1F,.65F+note*.3F);
        if(note==3) {
            reward(player,RDItems.DREAM_CRYSTAL_FRAGMENT.toStack(3));
            reward(player,new ItemStack(Items.AMETHYST_SHARD,2));
            hint(server,player,pos);
        } else player.sendOverlayMessage(Component.translatable("message.reverie_dreams.resonance.note",note));
        return InteractionResult.SUCCESS_SERVER;
    }
    private static void hint(ServerLevel level,Player player,BlockPos pos) {
        BlockPos target=DreamNightmareRegions.nearest(level.getSeed(),pos);
        player.sendSystemMessage(Component.translatable("message.reverie_dreams.dream.court",target.getX(),target.getY(),target.getZ()));
    }

    /** The original shared chord stays lit. The reverse phrase is private and never refills loot. */
    private static void encore(ServerLevel level, Player player, BlockPos low, BlockPos pos, int note) {
        var previous = ENCORES.remove(player);
        if (note != 3 && (previous == null || !low.equals(previous.low()) || note != previous.next()
                || previous.deadline() < level.getGameTime())) {
            player.sendOverlayMessage(Component.translatable("message.reverie_dreams.dream.encore_order"));
            return;
        }
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, .8f, .65f + note * .3f);
        if (note > 1) {
            ENCORES.put(player, new Encore(low, note - 1, level.getGameTime() + 20 * 15));
            player.sendOverlayMessage(Component.translatable("message.reverie_dreams.dream.encore_note", 4 - note));
        } else {
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 45 * 20));
            player.sendOverlayMessage(Component.translatable("message.reverie_dreams.dream.encore_done"));
        }
    }
    private static void reward(Player player,ItemStack stack){if(!player.addItem(stack))player.drop(stack,false);}
}
