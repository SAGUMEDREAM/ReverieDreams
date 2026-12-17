package cc.thonly.reverie_dreams.item.armor;

import cc.thonly.reverie_dreams.armor.KoishiHatArmorMaterial;
import cc.thonly.reverie_dreams.item.base.ArmorItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

public class KoishiHatItem extends ArmorItem {
    private static final int SNEAK_TICKS = 20;
    private static final double MAX_SNEAK_SPEED_SQUARED = 0.20D * 0.20D;
    private final Map<LivingEntity, Sneak> sneaking = new WeakHashMap<>();

    private record Sneak(long firstTick, long lastTick) {}

    public KoishiHatItem(Properties settings) {
        super(KoishiHatArmorMaterial.INSTANCE, ArmorType.HELMET, settings);
    }

    @Override
    public void inventoryTick(ItemStack itemStack, ServerLevel serverLevel, Entity entity, @Nullable EquipmentSlot slot) {
        super.inventoryTick(itemStack, serverLevel, entity, slot);
        if (slot != EquipmentSlot.HEAD || !(entity instanceof LivingEntity wearer)) {
            return;
        }
        if (!wearer.isShiftKeyDown() || !wearer.onGround()
                || wearer.getKnownMovement().horizontalDistanceSqr() > MAX_SNEAK_SPEED_SQUARED) {
            sneaking.remove(wearer);
            return;
        }
        long now = serverLevel.getGameTime();
        Sneak previous = sneaking.get(wearer);
        long first = previous != null && now - previous.lastTick() <= 1 ? previous.firstTick() : now;
        sneaking.put(wearer, new Sneak(first, now));
        if (now - first >= SNEAK_TICKS - 1) {
            wearer.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 10, 0, false, false, false));
        }
    }

}
