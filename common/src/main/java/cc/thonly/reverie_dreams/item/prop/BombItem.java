package cc.thonly.reverie_dreams.item.prop;

import cc.thonly.reverie_dreams.entity.misc.BaseDanmakuEntity;
import cc.thonly.reverie_dreams.registry.content.advancement.RDCriteriaTriggers;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.sound.RDSoundEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;


public class BombItem extends Item {
    public BombItem(Properties settings) {
        super(settings);
    }

    static boolean friendly(Player user, Entity target) {
        if (target == user || user.isAlliedTo(target) || target instanceof Player other && !user.canHarmPlayer(other)) return true;
        Entity owner = target instanceof net.minecraft.world.entity.TamableAnimal pet ? pet.getOwner()
                : target instanceof cc.thonly.reverie_dreams.entity.npc.AbstractNPCEntity npc ? npc.getOwner() : null;
        return owner != null && (owner == user || user.isAlliedTo(owner));
    }

    static boolean hostile(Player user, BaseDanmakuEntity bullet) {
        Entity owner = bullet.getOwner();
        return owner != null && !friendly(user, owner);
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        if (!world.isClientSide() && world instanceof ServerLevel serverWorld) {
            ItemStack itemStack = user.getItemInHand(hand);
            world.playSound(null, user.getX(), user.getEyeY(), user.getZ(), RDSoundEvents.SPELL_CARD, user.getSoundSource(), 1.0f, 1.0f);
            var bullets = serverWorld.getEntitiesOfClass(BaseDanmakuEntity.class, user.getBoundingBox().inflate(20),
                    bullet -> hostile(user, bullet));
            for (var bullet : bullets) {
                bullet.cancelParticle(serverWorld);
                bullet.discard();
            }
            if (!bullets.isEmpty()) {
                serverWorld.addFreshEntity(new ItemEntity(serverWorld, user.getX(), user.getY(), user.getZ(),
                        new ItemStack(RDItems.POINT.asItem(), Math.min(24, bullets.size()))));
            }
            user.awardStat(Stats.ITEM_USED.get(this));
            RDCriteriaTriggers.USE_ITEM.value().trigger((ServerPlayer) user, itemStack);
            itemStack.consume(1, user);
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.SUCCESS;
    }
}
