package cc.thonly.reverie_dreams.item.danmaku;

import cc.thonly.reverie_dreams.component.DanmakuProperties;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuVolleyBudget;
import cc.thonly.reverie_dreams.item.base.IDanmakuItem;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.content.sound.RDSoundEvents;
import cc.thonly.reverie_dreams.world.gensokyo.npc.DuelSound;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

@Setter
@Getter
@ToString
public abstract class AbstractDanmakuItem extends Item implements IDanmakuItem {
    public AbstractDanmakuItem(Properties settings) {
        super(settings.stacksTo(1));
    }

    @SuppressWarnings("RedundantCast")
    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!context.getLevel().isClientSide()) {
            use((ServerLevel) context.getLevel(),
                    (Player) context.getPlayer(),
                    context.getHand());
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player user, LivingEntity entity, InteractionHand hand) {
        Level world = user.level();
        if (!world.isClientSide()) {
            use((ServerLevel) world,
                    user,
                    hand);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        return useDanmaku(world, user, hand, user.getItemInHand(hand));
    }

    final InteractionResult useDanmaku(Level world, Player user, InteractionHand hand, ItemStack itemStack) {
        DanmakuProperties properties = itemStack.getOrDefault(RDDataComponentTypes.DANMAKU_PROPERTIES.value(), DanmakuProperties.ofDefault());
        if (itemStack.isEmpty() || (!properties.infinite() && itemStack.isBroken())) {
            return InteractionResult.FAIL;
        }
        if (!world.isClientSide() && world instanceof ServerLevel serverWorld) {
            var cooldownManager = user.getCooldowns();
            if (cooldownManager.isOnCooldown(itemStack)) {
                return InteractionResult.FAIL;
            }
            int cooldownTicks = this instanceof DanmakuItem danmakuItem && danmakuItem.type() != null
                    ? Math.max(1, danmakuItem.type().getCooldownTicks())
                    : 10;
            cooldownManager.addCooldown(itemStack, cooldownTicks);
            DanmakuVolleyBudget.begin(DanmakuVolleyBudget.MAX_BULLETS_PER_USE);
            try {
                this.shootVolley(serverWorld, user, hand, itemStack, properties);
            } finally {
                DanmakuVolleyBudget.end();
            }
            if (!properties.infinite()) {
                boolean embedded = itemStack != user.getItemInHand(hand);
                if (itemStack.nextDamageWillBreak() && (embedded
                        || this instanceof DanmakuItem ammo && ammo.hasUpgrades(itemStack, properties))) {
                    // Resolve Unbreaking and creative immunity on a copy. Keep the original at zero uses.
                    ItemStack lastShot = itemStack.copy();
                    lastShot.hurtAndBreak(1, serverWorld, user instanceof ServerPlayer player ? player : null, ignored -> {});
                    itemStack.setDamageValue(lastShot.isEmpty() ? itemStack.getMaxDamage() : lastShot.getDamageValue());
                } else if (embedded) {
                    itemStack.hurtAndBreak(1, serverWorld, user instanceof ServerPlayer player ? player : null, ignored -> {});
                } else {
                    itemStack.hurtAndBreak(1, user, hand);
                }
            }

            if (!DuelSound.playPlayerShot(user, SoundSource.NEUTRAL)) {
                world.playSound(null, user.getX(), user.getY(), user.getZ(), RDSoundEvents.FIRE, SoundSource.NEUTRAL, 1f, 1.0f);
            }
            user.swing(hand);
            return InteractionResult.SUCCESS_SERVER;
        }
        user.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResult.SUCCESS;
    }

    protected void shootVolley(ServerLevel level, LivingEntity owner, InteractionHand hand,
                               ItemStack stack, DanmakuProperties properties) {
        for (int i = 0; i < properties.count(); i++) {
            this.shoot(level, owner, hand);
        }
    }

    public abstract void shoot(ServerLevel serverWorld, LivingEntity user, InteractionHand hand);
}
