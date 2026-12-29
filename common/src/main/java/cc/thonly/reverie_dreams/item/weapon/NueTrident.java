package cc.thonly.reverie_dreams.item.weapon;

import cc.thonly.reverie_dreams.entity.projectile.ThrownTouhouTrident;
import cc.thonly.reverie_dreams.item.base.MiningToolItem;
import cc.thonly.reverie_dreams.registry.tag.RDBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Position;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class NueTrident extends MiningToolItem implements ProjectileItem {
    public static final ToolMaterial NUE_TRIDENT = new ToolMaterial(RDBlockTags.MIN_TOOL, 450, 4.5f, 5.5f, 1, ItemTags.NETHERITE_TOOL_MATERIALS);

    public NueTrident(float attackDamage, float attackSpeed, Properties settings) {
        super(NUE_TRIDENT, attackDamage, attackSpeed, settings.attributes(createAttributeModifiers()).component(DataComponents.TOOL, createToolComponent()).enchantable(1).component(DataComponents.WEAPON, new Weapon(1)).enchantable(1));
    }

    /**
     * 手持时浸在水中，持续给予海豚的恩惠。
     * <p>
     * 只续 1 秒并在剩余不足半秒时补一次，避免每刻都发效果包；
     * 出水后最多再撑 1 秒就会自然消失。
     */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        if (slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND) {
            return;
        }
        if (!(entity instanceof LivingEntity living) || !living.isInWater()) {
            return;
        }
        MobEffectInstance current = living.getEffect(MobEffects.DOLPHINS_GRACE);
        if (current == null || current.getDuration() <= 10) {
            living.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 20, 0, false, false, true));
        }
    }

    /**
     * 对守卫者与远古守卫者额外造成 4 点近战伤害。
     * <p>
     * {@code ElderGuardian} 继承自 {@link Guardian}，这里一并覆盖。
     * 该加成只走玩家/生物的近战结算，投掷出去的三叉戟伤害不受影响。
     */
    @Override
    public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        if (target instanceof Guardian) {
            return 4.0F;
        }
        return super.getAttackDamageBonus(target, damage, source);
    }

    @Override
    public boolean canDestroyBlock(ItemStack stack, BlockState state, Level world, BlockPos pos, LivingEntity user) {
        if (!world.isClientSide() && user instanceof ServerPlayer player) {
            boolean b = super.canDestroyBlock(stack, state, world, pos, user);
            return b && !player.hasInfiniteMaterials();
        }
        return super.canDestroyBlock(stack, state, world, pos, user);
    }

    public static ItemAttributeModifiers createAttributeModifiers() {
        return ItemAttributeModifiers.builder().add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, 8.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND).add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, -2.9f, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND).build();
    }

    public static Tool createToolComponent() {
        return new Tool(List.of(), 1.0f, 2, false);
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.SPEAR;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks) {
        if (!(user instanceof Player playerEntity)) {
            return false;
        }
        int i = this.getUseDuration(stack, user) - remainingUseTicks;
        if (i < 10) {
            return false;
        }
        float f = EnchantmentHelper.getTridentSpinAttackStrength(stack, playerEntity);
        if (f > 0.0f && !playerEntity.isInWaterOrRain()) {
            return false;
        }
        if (stack.isBroken()) {
            return false;
        }
        Holder<SoundEvent> registryEntry = EnchantmentHelper.pickHighestLevel(stack, EnchantmentEffectComponents.TRIDENT_SOUND).orElse(SoundEvents.TRIDENT_THROW);
        playerEntity.awardStat(Stats.ITEM_USED.get(this));
        if (world instanceof ServerLevel serverWorld) {
            stack.hurtAndBreak(1, playerEntity, playerEntity.getUsedItemHand());
            if (f == 0.0f) {
                ItemStack itemStack = stack.consumeAndReturn(1, playerEntity);
                ThrownTouhouTrident tridentEntity = Projectile.spawnProjectileFromRotation(ThrownTouhouTrident::new, serverWorld, itemStack, playerEntity, 0.0f, 2.5f, 1.0f);
                if (playerEntity.hasInfiniteMaterials()) {
                    tridentEntity.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
                }
                world.playSound(null, tridentEntity, registryEntry.value(), SoundSource.PLAYERS, 1.0f, 1.0f);
                return true;
            }
        }
        if (f > 0.0f) {
            float g = playerEntity.getYRot();
            float h = playerEntity.getXRot();
            float j = -Mth.sin(g * ((float) Math.PI / 180)) * Mth.cos(h * ((float) Math.PI / 180));
            float k = -Mth.sin(h * ((float) Math.PI / 180));
            float l = Mth.cos(g * ((float) Math.PI / 180)) * Mth.cos(h * ((float) Math.PI / 180));
            float m = Mth.sqrt(j * j + k * k + l * l);
            playerEntity.push(j *= f / m, k *= f / m, l *= f / m);
            playerEntity.startAutoSpinAttack(20, 8.0f, stack);
            if (playerEntity.onGround()) {
                float n = 1.1999999f;
                playerEntity.move(MoverType.SELF, new Vec3(0.0, 1.1999999284744263, 0.0));
            }
            world.playSound(null, playerEntity, registryEntry.value(), SoundSource.PLAYERS, 1.0f, 1.0f);
            return true;
        }
        return false;
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack itemStack = user.getItemInHand(hand);
        if (itemStack.isBroken()) {
            return InteractionResult.FAIL;
        }
        if (EnchantmentHelper.getTridentSpinAttackStrength(itemStack, user) > 0.0f && !user.isInWaterOrRain()) {
            return InteractionResult.FAIL;
        }
        user.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public Projectile asProjectile(Level world, Position pos, ItemStack stack, Direction direction) {
        ThrownTouhouTrident tridentEntity = new ThrownTouhouTrident(world, pos.x(), pos.y(), pos.z(), stack.copyWithCount(1));
        tridentEntity.pickup = AbstractArrow.Pickup.ALLOWED;
        return tridentEntity;
    }
}
