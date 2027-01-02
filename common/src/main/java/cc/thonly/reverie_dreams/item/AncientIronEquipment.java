package cc.thonly.reverie_dreams.item;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.item.base.ArmorItem;
import cc.thonly.reverie_dreams.item.base.PickaxeItem;
import cc.thonly.reverie_dreams.item.base.SwordItem;
import cc.thonly.reverie_dreams.item.base.CustomSpear;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.delegate.ItemDelegate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Independent iron equipment. Its appearance never grants netherite's material properties.
 */
public final class AncientIronEquipment {
    public static final ResourceKey<EquipmentAsset> ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID, ReverieDreams.id("ancient_iron"));
    private static final int EXTRA_DURABILITY = 200;
    private static final ArmorMaterial MATERIAL = new ArmorMaterial(15,
            Map.of(ArmorType.HELMET, 2, ArmorType.CHESTPLATE, 6, ArmorType.LEGGINGS, 5, ArmorType.BOOTS, 2, ArmorType.BODY, 5),
            9, SoundEvents.ARMOR_EQUIP_IRON, 0, 0, ItemTags.REPAIRS_IRON_ARMOR, ASSET);
    private static final ToolMaterial IRON = ToolMaterial.IRON;
    private static final ToolMaterial TOOL_MATERIAL = new ToolMaterial(IRON.incorrectBlocksForDrops(),
            IRON.durability() + EXTRA_DURABILITY, IRON.speed(), IRON.attackDamageBonus(), IRON.enchantmentValue(), IRON.repairItems());
    public static final Map<String, ItemDelegate> ITEMS = new LinkedHashMap<>();
    public static final ItemDelegate HELMET = armor("helmet", ArmorType.HELMET);
    public static final ItemDelegate CHESTPLATE = armor("chestplate", ArmorType.CHESTPLATE);
    public static final ItemDelegate LEGGINGS = armor("leggings", ArmorType.LEGGINGS);
    public static final ItemDelegate BOOTS = armor("boots", ArmorType.BOOTS);
    public static final ItemDelegate SWORD = item("sword", p -> new SwordItem(TOOL_MATERIAL, 3, -2.4F, p));
    public static final ItemDelegate PICKAXE = item("pickaxe", p -> new PickaxeItem(TOOL_MATERIAL, 1, -2.8F, p));
    public static final ItemDelegate AXE = item("axe", p -> new AxeItem(TOOL_MATERIAL, 6, -3.1F, p));
    public static final ItemDelegate SHOVEL = item("shovel", p -> new ShovelItem(TOOL_MATERIAL, 1.5F, -3, p));
    public static final ItemDelegate HOE = item("hoe", p -> new HoeItem(TOOL_MATERIAL, -2, -1, p));
    public static final ItemDelegate SPEAR = item("spear", p -> new CustomSpear(p.spear(TOOL_MATERIAL, .95F, .95F, .6F, 2.5F, 11, 6.75F, 5.1F, 11.25F, 4.6F)));

    private AncientIronEquipment() {
    }

    public static void initialize() {
    }

    private static ItemDelegate armor(String name, ArmorType type) {
        return item(name, p -> new ArmorItem(MATERIAL, type, p, type.getDurability(MATERIAL.durability()) + EXTRA_DURABILITY));
    }

    private static ItemDelegate item(String name, Function<Item.Properties, Item> factory) {
        ItemDelegate value = RDItems.registerItem("ancient_iron_" + name, factory, new Item.Properties());
        ITEMS.put(name, value);
        return value;
    }

    public static Item replacement(Item source) {
        var id = BuiltInRegistries.ITEM.getKey(source);
        var replacement = id.getNamespace().equals("minecraft") && id.getPath().startsWith("netherite_")
                ? ITEMS.get(id.getPath().substring("netherite_".length())) : null;
        return replacement == null ? null : replacement.asItem();
    }

    /**
     * Integer bounds guarantee the actual remaining ratio is inside [70%,88%].
     */
    public static int displayDamage(int maximum, long salt) {
        int low = (int) Math.ceil(maximum * .70), high = (int) Math.floor(maximum * .88);
        long mixed = (salt ^ (salt >>> 33)) * 0xff51afd7ed558ccdL;
        return maximum - (low + Math.floorMod(mixed, high - low + 1));
    }

    public static ItemStack convertDisplay(ItemStack original, long salt) {
        Item target = replacement(original.getItem());
        if (target == null)
            return original;
        ItemStack result = new ItemStack(target, original.getCount());
        // Source display stacks are decorative: do not carry over material overrides or enchantments.
        result.setDamageValue(displayDamage(result.getMaxDamage(), salt));
        return result;
    }

    /**
     * Called only for the mansion's authored armor stands, including both hand slots.
     */
    public static void convertTemplateEquipment(CompoundTag entity, long salt) {
        if (!entity.getStringOr("id", "").equals("minecraft:armor_stand"))
            return;
        entity.putBoolean("ShowArms", true);
        convertTags(entity.getCompoundOrEmpty("equipment"), salt);
        for (String key : new String[]{"ArmorItems", "HandItems"})
            for (Tag tag : entity.getListOrEmpty(key))
                if (tag instanceof CompoundTag stack)
                    convertStackTag(stack, salt++);
    }

    private static void convertTags(CompoundTag equipment, long salt) {
        for (String slot : equipment.keySet())
            if (equipment.get(slot) instanceof CompoundTag stack)
                convertStackTag(stack, salt ^ slot.hashCode());
    }

    private static void convertStackTag(CompoundTag stack, long salt) {
        String id = stack.getStringOr("id", "");
        if (!id.startsWith("minecraft:netherite_"))
            return;
        ItemDelegate target = ITEMS.get(id.substring("minecraft:netherite_".length()));
        if (target == null)
            return;
        stack.putString("id", target.getId().toString());
        CompoundTag components = new CompoundTag();
        components.putInt("minecraft:damage", displayDamage(target.toStack().getMaxDamage(), salt));
        stack.put("components", components);
    }
}
