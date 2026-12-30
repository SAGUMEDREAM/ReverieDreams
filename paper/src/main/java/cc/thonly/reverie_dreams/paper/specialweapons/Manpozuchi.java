package cc.thonly.reverie_dreams.paper.specialweapons;

import cc.thonly.reverie_dreams.paper.util.Ids;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.damage.DamageType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;

import static cc.thonly.reverie_dreams.paper.specialweapons.GunsService.Status;
import static cc.thonly.reverie_dreams.paper.specialweapons.GunsService.UseResult;

/** Wooden pickaxe components on a mace retain the vanilla ground impact, knockback and fall reset. */
final class Manpozuchi implements Listener {
    static final String ID = Ids.MOD_ID + ":manpozuchi";
    private static final NamespacedKey NEXT = Ids.namespacedKey("manpozuchi_using_state");

    static UseResult use(Player player, EquipmentSlot hand, LivingEntity target) {
        var held = player.getInventory().getItem(hand);
        if (!player.isOnline() || player.isDead() || player.getGameMode() == GameMode.SPECTATOR
                || held.getAmount() != 1 || player.hasCooldown(held) || !ID.equals(SpecialWeaponsModule.id(held)))
            return new UseResult(Status.REFUSED, 0, true);
        if (!player.isSneaking()) return new UseResult(target == null ? Status.PASS : Status.CAST, 0, false);
        if (target == null) target = player;
        var scale = target.getAttribute(Attribute.SCALE);
        if (scale == null || target.isDead() || !target.isValid()
                || held.getDataOrDefault(DataComponentTypes.DAMAGE, 0) >= held.getDataOrDefault(DataComponentTypes.MAX_DAMAGE, 0))
            return new UseResult(Status.PASS, 0, false);

        // LivingEntityMixin saves the value for the NEXT use independently of the current size.
        var state = target.getPersistentDataContainer();
        double next = state.getOrDefault(NEXT, PersistentDataType.DOUBLE, 1.0);
        boolean shrink = next >= .2 && next <= 1.0;
        scale.setBaseValue(shrink ? next : 1.0);
        state.set(NEXT, PersistentDataType.DOUBLE, shrink ? next - .1 : 1.0);
        WeaponMaintenance.hurt(player, hand, 1);
        player.swingHand(hand);
        return new UseResult(Status.CAST, 0, false);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void limitSmash(EntityDamageByEntityEvent event) {
        if (event.getDamageSource().getDamageType() != DamageType.MACE_SMASH
                || !(event.getDamager() instanceof LivingEntity attacker) || attacker.getEquipment() == null
                || attacker.getFallDistance() <= 12) return;
        var item = attacker.getEquipment().getItemInMainHand();
        if (!ID.equals(SpecialWeaponsModule.id(item))) return;
        // Only the part above 12 blocks differs from MaceItem. In 26.1 the last segment
        // adds 1 + 0.5 per Density level per block, before the player's critical multiplier.
        double excess = (attacker.getFallDistance() - 12) * (1 + .5 * item.getEnchantmentLevel(Enchantment.DENSITY));
        event.setDamage(Math.max(0, event.getDamage() - excess * (event.isCritical() ? 1.5 : 1)));
    }
}
