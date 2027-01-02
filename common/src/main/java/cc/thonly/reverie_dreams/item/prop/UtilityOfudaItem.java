package cc.thonly.reverie_dreams.item.prop;

import cc.thonly.reverie_dreams.entity.projectile.ThrownSealingOfuda;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class UtilityOfudaItem extends Item {
    public enum Kind { SEALING, PURIFYING, REVEALING }
    private final Kind kind;

    public UtilityOfudaItem(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        boolean success;
        if (kind == Kind.SEALING) {
            var projectile = new ThrownSealingOfuda(server, player, stack.copyWithCount(1));
            projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 1.5F, 0.5F);
            success = server.addFreshEntity(projectile);
        } else if (kind == Kind.PURIFYING) {
            success = OfudaEffects.purify(player);
        } else {
            int count = 0;
            for (var target : server.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(16),
                    entity -> OfudaEffects.hostile(entity, player) && OfudaEffects.supernatural(entity))) {
                if (target.distanceToSqr(player) <= 16 * 16 && target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200))) count++;
            }
            success = count > 0;
            player.sendOverlayMessage(Component.translatable("message.reverie_dreams.ofuda.revealed", count));
        }
        if (!success) return InteractionResult.FAIL;
        finish(server, player, hand, stack);
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (kind == Kind.REVEALING) return InteractionResult.PASS;
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (!(player.level() instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        boolean success = kind == Kind.SEALING ? OfudaEffects.seal(server, target, player)
                : canPurify(player, target) && OfudaEffects.purify(target);
        if (!success) return InteractionResult.PASS;
        finish(server, player, hand, stack);
        return InteractionResult.SUCCESS_SERVER;
    }

    private static boolean canPurify(Player player, LivingEntity target) {
        if (target == player || player.isAlliedTo(target)) return true;
        if (target instanceof TamableAnimal pet && pet.isOwnedBy(player)) return true;
        return target instanceof Player other && !player.canHarmPlayer(other);
    }

    private void finish(ServerLevel level, Player player, InteractionHand hand, ItemStack stack) {
        player.getCooldowns().addCooldown(stack, kind == Kind.REVEALING ? 100 : 40);
        stack.consume(1, player);
        player.swing(hand);
        level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 1.2F);
    }
}
