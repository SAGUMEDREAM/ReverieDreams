package cc.thonly.reverie_dreams.item.prop;

import cc.thonly.reverie_dreams.entity.misc.GapPortalEntity;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.world.dream.DreamRewards;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.DreamRouteTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class DreamSpoolItem extends Item {
    public DreamSpoolItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (!(user instanceof ServerPlayer player) || !(level instanceof ServerLevel server)) {
            if(user.isShiftKeyDown() && level.dimension().equals(RDBuiltinLevels.DREAM_WORLD)
                    && DreamRouteTravel.anchor(user.getItemInHand(hand))!=null) {
                user.startUsingItem(hand);
                return InteractionResult.CONSUME;
            }
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack))
            return InteractionResult.FAIL;
        if (!server.dimension().equals(RDBuiltinLevels.DREAM_WORLD)) {
            player.sendSystemMessage(Component.translatable("message.reverie_dreams.dream_spool.only_in_dream"), true);
            return InteractionResult.FAIL;
        }
        if(player.isShiftKeyDown()) {
            if(DreamRouteTravel.anchor(stack)==null || !player.onGround() || player.isPassenger()) {
                player.sendSystemMessage(Component.translatable("message.reverie_dreams.dream_spool.no_route"),true);
                return InteractionResult.FAIL;
            }
            player.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }
        BlockPos entrance = player.blockPosition().relative(player.getDirection(), 2);
        GapPortalEntity portal = GapPortalEntity.dreamReturn(server);
        portal.setPos(entrance.getX() + 0.5, entrance.getY(), entrance.getZ() + 0.5);
        portal.setYRot(player.getYRot());
        if (!server.isLoaded(entrance) || !player.mayInteract(server, entrance)
                || !server.noBlockCollision(portal, portal.getBoundingBox()) || !server.addFreshEntity(portal)) {
            player.sendSystemMessage(Component.translatable("dialog.gap.no_space"), true);
            return InteractionResult.FAIL;
        }
        player.getCooldowns().addCooldown(stack, 10 * 20);
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if(player!=null && player.isShiftKeyDown()) {
            if(context.getLevel().isClientSide())return InteractionResult.SUCCESS;
            if (player instanceof ServerPlayer server && DreamRewards.enhanced(context.getItemInHand())
                    && context.getLevel().getBlockState(context.getClickedPos()).is(RDBlocks.DREAM_STONE.block().asBlock())) {
                DreamRouteTravel.selectOtherCamp(server, context.getItemInHand());
                return InteractionResult.SUCCESS_SERVER;
            }
            if(player instanceof ServerPlayer server && DreamRouteTravel.bind(server,context.getItemInHand(),context.getClickedPos()))return InteractionResult.SUCCESS_SERVER;
            player.sendOverlayMessage(Component.translatable("message.reverie_dreams.dream_spool.bind_floor"));
            return InteractionResult.FAIL;
        }
        return player == null ? InteractionResult.PASS : use(context.getLevel(), player, context.getHand());
    }

    @Override public int getUseDuration(ItemStack stack,LivingEntity user){return 40;}
    @Override public ItemUseAnimation getUseAnimation(ItemStack stack){return ItemUseAnimation.BOW;}
    @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity user) {
        if(user instanceof ServerPlayer player && !DreamRouteTravel.revisit(player,stack))
            player.sendSystemMessage(Component.translatable("message.reverie_dreams.dream_spool.route_blocked"),true);
        return stack;
    }
}
