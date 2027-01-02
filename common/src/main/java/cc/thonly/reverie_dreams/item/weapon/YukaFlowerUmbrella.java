package cc.thonly.reverie_dreams.item.weapon;

import cc.thonly.reverie_dreams.component.DanmakuProperties;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.DanmakuMotion;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.MotionSegment;
import cc.thonly.reverie_dreams.entity.misc.BaseDanmakuEntity;
import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import cc.thonly.reverie_dreams.item.base.SwordItem;
import cc.thonly.reverie_dreams.registry.content.ItemColor;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import cc.thonly.reverie_dreams.registry.tag.RDBlockTags;
import cc.thonly.reverie_dreams.registry.tag.RDItemTags;
import cc.thonly.reverie_dreams.server.DelayedTask;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.UUID;

public class YukaFlowerUmbrella extends SwordItem {
    public static final ToolMaterial INSTANCE = new ToolMaterial(RDBlockTags.EMPTY, 800, 7.0f, 5.5f, 10, RDItemTags.SILVER_TOOL_MATERIALS);
    private static final int MAX_CHARGE = 6;
    private static final int PERFECT_TICKS = 5;
    private static final int MAX_BLOCKS_PER_TICK = 8;
    private static final String CHARGE_MESSAGE = "item.reverie_dreams.yuka_flower_umbrella.charge";
    private static final String SPELL_NAME = "item.reverie_dreams.yuka_flower_umbrella.spell";

    public YukaFlowerUmbrella(float attackDamage, float attackSpeed, Properties settings) {
        super(INSTANCE, attackDamage, attackSpeed, settings.spear(INSTANCE, 1.15F, 1.2F, 0.4F, 2.5F, 7.0F, 5.5F, 5.1F, 8.75F, 4.6F).fireResistant());
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isBroken() || player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }
        boolean cast = player.isShiftKeyDown();
        if (cast && charge(stack) < MAX_CHARGE) {
            if (!level.isClientSide()) showCharge(player, stack);
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        if (level instanceof ServerLevel server) {
            player.getCooldowns().addCooldown(stack, cast ? 200 : 100);
            if (cast) {
                stack.remove(RDDataComponentTypes.FLOWER_CHARGE.value());
                player.sendOverlayMessage(Component.translatable(SPELL_NAME));
                bloom(server, player, 0);
                for (int wave = 1; wave < 3; wave++) {
                    int index = wave;
                    DelayedTask.create(server.getServer(), index * 6, () -> {
                        if (player.isAlive() && !player.isRemoved() && player.level() == server) {
                            bloom(server, player, index);
                        }
                    });
                }
            } else {
                showCharge(player, stack);
                level.playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK.value(),
                        SoundSource.PLAYERS, 0.7f, 1.2f);
            }
        }
        return InteractionResult.CONSUME;
    }

    private static int charge(ItemStack stack) {
        return stack.getOrDefault(RDDataComponentTypes.FLOWER_CHARGE.value(), 0);
    }

    private static void showCharge(Player player, ItemStack stack) {
        player.sendOverlayMessage(Component.translatable(CHARGE_MESSAGE, charge(stack), MAX_CHARGE));
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        if (!(entity instanceof Player player) || (slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND)) return;
        if (stack.isDamaged() && player.tickCount % 200 == 0 && level.dimensionType().hasSkyLight()
                && level.isBrightOutside() && !level.isRaining() && level.canSeeSky(player.blockPosition().above())) {
            stack.setDamageValue(stack.getDamageValue() - 1);
        }
        if (charge(stack) > 0 && player.tickCount % 10 == 0) {
            Vec3 center = player.getEyePosition().add(player.getLookAngle().scale(0.8));
            level.sendParticles(ParticleTypes.CHERRY_LEAVES, center.x, center.y, center.z, 1, 0.3, 0.2, 0.3, 0);
        }
    }

    public static void guard(ServerLevel level, Player player, ItemStack stack) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        boolean perfect = player.getTicksUsingItem() <= PERFECT_TICKS;
        int before = charge(stack);
        int blocked = 0;
        for (Projectile shot : level.getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(3),
                p -> p.isAlive() && p.getOwner() != player)) {
            Vec3 offset = shot.position().subtract(eye);
            Vec3 velocity = shot.getDeltaMovement();
            if (offset.lengthSqr() < 1.0E-4 || velocity.lengthSqr() < 1.0E-4
                    || velocity.dot(offset) >= 0 || look.dot(offset.normalize()) < 0.15
                    || !player.hasLineOfSight(shot)) continue;

            if (shot instanceof BaseDanmakuEntity danmaku) {
                if (perfect) reflect(level, player, danmaku, before + blocked >= 3);
                danmaku.discard();
            } else if (!shot.deflect(ProjectileDeflection.REVERSE, player, EntityReference.of(player), false)) {
                continue;
            }
            level.sendParticles(ParticleTypes.CHERRY_LEAVES, shot.getX(), shot.getY(), shot.getZ(),
                    4, 0.2, 0.2, 0.2, 0.01);
            if (++blocked == MAX_BLOCKS_PER_TICK) break;
        }
        if (blocked == 0) return;
        int after = Math.min(MAX_CHARGE, before + blocked);
        if (before != after) {
            stack.set(RDDataComponentTypes.FLOWER_CHARGE.value(), after);
            showCharge(player, stack);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK.value(),
                SoundSource.PLAYERS, 0.5f, perfect ? 1.8f : 1.3f);
    }

    private static void reflect(ServerLevel level, Player player, BaseDanmakuEntity incoming, boolean empowered) {
        // A new straight flight avoids inheriting homing segments and enemy hit callbacks.
        Vec3 velocity = incoming.getDeltaMovement().reverse();
        var properties = incoming.getDanmakuProperties();
        float damage = properties.damage() * (empowered ? 1.75f : 1.25f);
        spawn(level, player, incoming.position(), incoming.getItemStack().copy(), properties.withDamage(damage),
                velocity, List.of());
    }

    private static void bloom(ServerLevel level, Player player, int wave) {
        Vec3 origin = player.position().add(0, player.getBbHeight() * 0.6, 0);
        var hits = new HashSet<UUID>();
        // Eight three-shot petals. The faster tips spread out as each successive ring turns.
        for (int petal = 0; petal < 8; petal++) {
            for (int side = -1; side <= 1; side++) {
                boolean tip = side == 0;
                double angle = Math.toRadians(petal * 45 + wave * 15 + side * 10);
                Vec3 velocity = new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale(tip ? 0.85 : 0.62);
                ItemStack seed = DanmakuTypes.withColor(DanmakuTypes.RICE, tip ? ItemColor.YELLOW : ItemColor.ORANGE).create();
                var properties = seed.getOrDefault(RDDataComponentTypes.DANMAKU_PROPERTIES.value(),
                        DanmakuProperties.ofDefault()).withDamage(4).withScale(1.35f);
                var bullet = spawn(level, player, origin, seed, properties, velocity, List.of(MotionSegment.rotate(0, 3)));
                bullet.setImpactFilter(target -> !hits.contains(target.getUUID()));
                bullet.setHitCallback((self, victim, damage) -> hits.add(victim.getUUID()));
            }
        }
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 1.0f, 1.0f + wave * 0.25f);
    }

    private static DanmakuEntity spawn(ServerLevel level, Player player, Vec3 origin, ItemStack item,
                                       DanmakuProperties properties, Vec3 velocity, List<MotionSegment> segments) {
        var bullet = new DanmakuEntity(player, origin.x, origin.y, origin.z, level, item);
        bullet.setDanmakuProperties(properties);
        bullet.setDanmakuMotion(new DanmakuMotion(velocity, 0, 0, origin, segments));
        bullet.setDeltaMovement(velocity);
        bullet.setDuration(32);
        level.addFreshEntity(bullet);
        return bullet;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 40;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.SPEAR;
    }

}
