package cc.thonly.reverie_dreams.paper.specialweapons;

import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.bukkit.craftbukkit.entity.CraftLivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;

/** Jump bonus precedes the player's critical multiplier, as in MagicBroom.getAttackDamageBonus. */
final class BroomAttack implements Listener {
    private static final float JUMP_ATTACK_BASE_BONUS = 2.0f;
    private static final float JUMP_ATTACK_BONUS_PER_BLOCK = 0.5f;
    private static final float JUMP_ATTACK_MAX_FALL_DISTANCE = 6.0f;
    private static final DustColorTransitionOptions NORMAL_MAGIC =
            new DustColorTransitionOptions(0x8A2BE2, 0x55FFFF, 1.1f);
    private static final DustColorTransitionOptions JUMP_SLASH_MAGIC =
            new DustColorTransitionOptions(0xFFD166, 0xFF4FD8, 1.25f);

    private static boolean melee(EntityDamageByEntityEvent event) {
        return event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK
                && event.getEntity() instanceof CraftLivingEntity
                && event.getDamager() instanceof CraftLivingEntity attacker && attacker.getEquipment() != null
                && MagicBrooms.ID.equals(SpecialWeaponsModule.id(attacker.getEquipment().getItemInMainHand()));
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void bonus(EntityDamageByEntityEvent event) {
        if (!melee(event)) return;
        var attacker = ((CraftLivingEntity) event.getDamager()).getHandle();
        if (!isJumpAttack(attacker)) return;
        float fall = (float) Math.min(attacker.fallDistance, JUMP_ATTACK_MAX_FALL_DISTANCE);
        double extra = JUMP_ATTACK_BASE_BONUS + fall * JUMP_ATTACK_BONUS_PER_BLOCK;
        event.setDamage(event.getDamage() + extra * (event.isCritical() ? 1.5 : 1));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void magic(EntityDamageByEntityEvent event) {
        if (!melee(event)) return;
        var attacker = ((CraftLivingEntity) event.getDamager()).getHandle();
        var target = ((CraftLivingEntity) event.getEntity()).getHandle();
        if (!(attacker.level() instanceof ServerLevel level)) return;
        if (isJumpAttack(attacker)) spawnJumpSlashMagic(level, attacker, target);
        else spawnNormalAttackMagic(level, target);
    }

    private static boolean isJumpAttack(LivingEntity attacker) {
        return !attacker.onGround()
                && !attacker.isInWater()
                && !attacker.onClimbable()
                && !attacker.isFallFlying()
                && attacker.fallDistance > 0.0;
    }

    /**
     * 普通攻击：目标脚下的双层紫青魔法环，以及沿目标身体上升的螺旋魔法尘。
     */
    private static void spawnNormalAttackMagic(ServerLevel level, LivingEntity target) {
        Vec3 center = target.position();
        double feetY = target.getY() + 0.12;

        for (int ring = 0; ring < 2; ring++) {
            double radius = 0.55 + ring * 0.38;
            int count = 8 + ring * 4;
            for (int i = 0; i < count; i++) {
                double angle = Math.PI * 2.0 * i / count + ring * 0.18;
                level.sendParticles(NORMAL_MAGIC,
                        center.x + Math.cos(angle) * radius,
                        feetY + ring * 0.05,
                        center.z + Math.sin(angle) * radius,
                        1, 0.0, 0.0, 0.0, 0.0);
            }
        }

        for (int i = 0; i < 6; i++) {
            double t = i / 5.0;
            double angle = t * Math.PI * 2.6;
            double radius = 0.55 * (1.0 - t * 0.25);
            level.sendParticles(NORMAL_MAGIC,
                    center.x + Math.cos(angle) * radius,
                    target.getY() + 0.15 + t * target.getBbHeight() * 0.85,
                    center.z + Math.sin(angle) * radius,
                    1, 0.0, 0.0, 0.0, 0.0);
        }

        level.sendParticles(ParticleTypes.ENCHANT,
                center.x, target.getY() + target.getBbHeight() * 0.55, center.z,
                18, 0.55, 0.65, 0.55, 0.02);
        level.sendParticles(ParticleTypes.END_ROD,
                center.x, target.getY() + target.getBbHeight() * 0.9, center.z,
                6, 0.25, 0.25, 0.25, 0.01);
        level.playSound(null, target.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE,
                SoundSource.PLAYERS, 0.75f, 1.35f);
    }

    /**
     * 跳劈：从攻击者眼睛到目标的斜线斩击轨迹，以及落点处的金粉色冲击环。
     */
    private static void spawnJumpSlashMagic(ServerLevel level, LivingEntity attacker, LivingEntity target) {
        Vec3 start = attacker.getEyePosition();
        Vec3 end = target.position().add(0.0, target.getBbHeight() * 0.55, 0.0);
        Vec3 delta = end.subtract(start);

        for (int i = 0; i <= 7; i++) {
            Vec3 point = start.add(delta.scale(i / 7.0));
            level.sendParticles(JUMP_SLASH_MAGIC, point.x, point.y, point.z, 1, 0.02, 0.02, 0.02, 0.0);
        }

        double impactY = target.getY() + 0.1;
        for (int ring = 0; ring < 2; ring++) {
            double radius = 0.75 + ring * 0.55;
            int count = 10 + ring * 4;
            for (int i = 0; i < count; i++) {
                double angle = Math.PI * 2.0 * i / count + ring * 0.24;
                level.sendParticles(JUMP_SLASH_MAGIC,
                        target.getX() + Math.cos(angle) * radius,
                        impactY,
                        target.getZ() + Math.sin(angle) * radius,
                        1, 0.0, 0.0, 0.0, 0.0);
            }
        }

        level.sendParticles(ParticleTypes.END_ROD,
                target.getX(), target.getY() + 0.45, target.getZ(),
                10, 0.6, 0.35, 0.6, 0.015);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                target.getX(), target.getY() + 0.3, target.getZ(),
                8, 0.35, 0.25, 0.35, 0.02);
        level.playSound(null, target.blockPosition(), SoundEvents.MACE_SMASH_GROUND_HEAVY,
                SoundSource.PLAYERS, 1.0f, 0.75f);
    }
}
