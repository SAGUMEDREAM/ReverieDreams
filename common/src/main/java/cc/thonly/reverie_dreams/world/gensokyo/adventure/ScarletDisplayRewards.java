package cc.thonly.reverie_dreams.world.gensokyo.adventure;

import cc.thonly.reverie_dreams.item.AncientIronEquipment;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;

import java.util.Map;

public final class ScarletDisplayRewards {
    // Stable template actor IDs spread the removable pieces across both display floors.
    private static final Map<String, EquipmentSlot> REWARDS = Map.ofEntries(
            Map.entry("decoration_0018", EquipmentSlot.HEAD),
            Map.entry("decoration_0049", EquipmentSlot.FEET),
            Map.entry("decoration_0074", EquipmentSlot.CHEST),
            Map.entry("decoration_0154", EquipmentSlot.LEGS),
            Map.entry("decoration_0208", EquipmentSlot.HEAD),
            Map.entry("decoration_0234", EquipmentSlot.FEET),
            Map.entry("decoration_0296", EquipmentSlot.CHEST),
            Map.entry("decoration_0323", EquipmentSlot.LEGS),
            Map.entry("decoration_0019", EquipmentSlot.FEET),
            Map.entry("decoration_0076", EquipmentSlot.LEGS),
            Map.entry("decoration_0077", EquipmentSlot.HEAD),
            Map.entry("decoration_0156", EquipmentSlot.CHEST),
            Map.entry("decoration_0235", EquipmentSlot.HEAD),
            Map.entry("decoration_0297", EquipmentSlot.CHEST),
            Map.entry("decoration_0325", EquipmentSlot.FEET)
    );
    private static final String ANCIENT_IRON = "reverie_dreams:ancient_iron_";

    private ScarletDisplayRewards() {}

    public static void configure(CompoundTag armorStand, String actorId, long salt) {
        if (!armorStand.getStringOr("id", "").equals("minecraft:armor_stand")) {
            return;
        }
        CompoundTag equipment = armorStand.getCompoundOrEmpty("equipment");
        int disabledSlots = armorStand.getIntOr("DisabledSlots", 0);
        EquipmentSlot reward = REWARDS.get(actorId);
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            CompoundTag stack = equipment.getCompoundOrEmpty(slot.getSerializedName());
            String itemId = stack.getStringOr("id", "");
            if (!itemId.startsWith(ANCIENT_IRON)) {
                continue;
            }
            var item = AncientIronEquipment.ITEMS.get(itemId.substring(ANCIENT_IRON.length()));
            if (item == null) {
                continue;
            }
            CompoundTag components = stack.getCompoundOrEmpty("components");
            int maximum = item.toStack().getMaxDamage();
            components.putInt("minecraft:damage", AncientIronEquipment.displayDamage(maximum, salt ^ slot.ordinal()));
            if (slot != reward) {
                // Vanilla blocks taking occupied slots separately from discarding cursed equipment on break.
                disabledSlots |= 1 << slot.getFilterBit(8);
                CompoundTag enchantments = components.getCompoundOrEmpty("minecraft:enchantments");
                enchantments.putInt("minecraft:vanishing_curse", 1);
                components.put("minecraft:enchantments", enchantments);
                components.putBoolean("minecraft:enchantment_glint_override", false);
            }
            stack.put("components", components);
        }
        armorStand.putInt("DisabledSlots", disabledSlots);
    }
}
