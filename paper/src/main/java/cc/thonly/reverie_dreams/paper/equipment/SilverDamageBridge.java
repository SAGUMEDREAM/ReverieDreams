package cc.thonly.reverie_dreams.paper.equipment;

import org.bukkit.Tag;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/** LivingEntityMixin adds silver damage to the melee hit before mitigation, never to a projectile. */
final class SilverDamageBridge implements Listener {
    private final EquipmentModule module;
    SilverDamageBridge(EquipmentModule module) { this.module = module; }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        DamageType type = event.getDamageSource().getDamageType();
        if (type != DamageType.PLAYER_ATTACK && type != DamageType.MOB_ATTACK && type != DamageType.MOB_ATTACK_NO_AGGRO) return;
        if (event.getDamage() > 0 && event.getDamager() instanceof LivingEntity attacker
                && event.getEntity() instanceof LivingEntity target && Tag.ENTITY_TYPES_UNDEAD.isTagged(target.getType())
                && attacker.getEquipment() != null && module.hasSilverMarker(attacker.getEquipment().getItemInMainHand())) {
            event.setDamage(event.getDamage() + 2);
        }
    }
}
