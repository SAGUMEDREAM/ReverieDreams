package cc.thonly.reverie_dreams.creative_tab.content;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.base.FruitLeavesBlock;
import cc.thonly.reverie_dreams.block.bundle.DecorativeBlockBundle;
import cc.thonly.reverie_dreams.block.bundle.WoodBundle;
import cc.thonly.reverie_dreams.item.AncientIronEquipment;
import cc.thonly.reverie_dreams.registry.content.RDEnchantments;
import cc.thonly.reverie_dreams.registry.content.FumoTypes;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.effect.RDPotions;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDMedicineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDWorkshopItems;
import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class ItemBlockCreativeTab implements ItemGroupContentHelper {
    public static final ResourceKey<CreativeModeTab> ITEM_GROUP_KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, ReverieDreams.id("01_item_group"));

    public static void bootstrap() {
        ItemGroupContentHelper.registerGroup(ItemBlockCreativeTab.ITEM_GROUP_KEY, builder -> new CreativeModeTab.Builder(CreativeModeTab.Row.TOP, 0)
                .icon(() -> new ItemStack(RDItems.HAKUREI_CANE.asItem()))
                .title(Component.translatable("item_group.touhou_block_and_item"))
                .displayItems(ItemBlockCreativeTab::displayItems));
    }

    private static void displayItems(CreativeModeTab.ItemDisplayParameters parameters, CreativeModeTab.Output output) {
        Set<Item> remaining = collectItems();
        List<Item> buckets = new ArrayList<>();
        displayMatching(remaining, buckets::add, BucketItem.class::isInstance);

        // Shared drops precede source-related materials; mod-only families keep their own order.
        display(remaining, output::accept, RDItems.POINT, RDItems.POWER, RDItems.UPGRADED_HEALTH_FRAGMENT, RDItems.BOMB_FRAGMENT,
                RDItems.FAIRY_DUST, RDItems.GHOST_VEIL, RDItems.ONI_HORN, RDItems.EMPTY_PHOTO, RDItems.ICE_SCALES,
                RDItems.DANMAKU_CORE,
                RDItems.RED_ORB, RDItems.YELLOW_ORB, RDItems.BLUE_ORB, RDItems.GREEN_ORB, RDItems.PURPLE_ORB,
                RDItems.RAW_SILVER, RDItems.SILVER_INGOT, RDItems.SILVER_NUGGET, RDItems.WATERPROOF_LEATHER,
                RDItems.DREAM_CRYSTAL_FRAGMENT, RDItems.NIGHTMARE_CRYSTAL,
                RDItems.LANDER_PLANS, RDItems.LUNAR_LANDER,
                RDItems.LUNAR_POWER_CELL, RDItems.LUNAR_SIGNAL_COIL, RDItems.LUNAR_SIGNAL_CRYSTAL,
                RDWorkshopItems.DRIED_HERBS, RDWorkshopItems.HERBAL_POWDER,
                RDItems.COPPER_COIN, RDItems.SILVER_COIN, RDItems.GOLD_COIN);

        // Resource blocks are still materials, so they belong before every usable prop.
        display(remaining, output::accept, RDBlocks.POINT_BLOCK, RDBlocks.POWER_BLOCK,
                RDBlocks.ORB_ORE, RDBlocks.DEEPSLATE_ORB_ORE, RDBlocks.RED_ORB_BLOCK, RDBlocks.YELLOW_ORB_BLOCK,
                RDBlocks.BLUE_ORB_BLOCK, RDBlocks.GREEN_ORB_BLOCK, RDBlocks.PURPLE_ORB_BLOCK,
                RDBlocks.SILVER_ORE, RDBlocks.DEEPSLATE_SILVER_ORE, RDBlocks.SILVER_BLOCK,
                RDBlocks.MAGIC_ICE_BLOCK, RDBlocks.DREAM_CRYSTAL_ORE,
                RDBlocks.MOON_IRON_ORE, RDBlocks.MOON_GOLD_ORE, RDBlocks.MOON_DIAMOND_ORE, RDBlocks.MOON_QUARTZ_ORE);

        display(remaining, output::accept, RDItems.UPGRADED_HEALTH, RDItems.BOMB);

        // Concrete items use their own source; character-inspired adaptations use the character's debut.
        // PC-98 protagonists and Lotus Land Story.
        display(remaining, output::accept, RDItems.YIN_YANG_ORB, RDItems.HAKUREI_CANE, RDItems.EXORCISM_PAPER,
                cc.thonly.reverie_dreams.registry.content.item.RDOfudaItems.WARD_OFUDA,
                cc.thonly.reverie_dreams.registry.content.item.RDOfudaItems.SEALING_OFUDA,
                cc.thonly.reverie_dreams.registry.content.item.RDOfudaItems.ALARM_OFUDA,
                cc.thonly.reverie_dreams.registry.content.item.RDOfudaItems.PURIFYING_OFUDA,
                cc.thonly.reverie_dreams.registry.content.item.RDOfudaItems.GUIDANCE_OFUDA,
                cc.thonly.reverie_dreams.registry.content.item.RDOfudaItems.REVEALING_OFUDA,
                RDItems.MAGIC_BROOM, RDItems.YUKA_FLOWER_UMBRELLA, RDItems.SUNFLOWER);
        // TH06: keep Sakuya's props, weapon and complete outfit together.
        display(remaining, output::accept, RDItems.TIME_STOP_CLOCK, RDItems.KNIFE,
                RDItems.MAID_HAIRBAND, RDItems.MAID_UPPER_SKIRT, RDItems.MAID_LOWER_SKIRT, RDItems.MAID_SHOE,
                RDItems.LEVATIN);
        // TH07: the Prismrivers, Youmu, Yuyuko and Yukari.
        display(remaining, output::accept, RDItems.VIOLIN, RDItems.TRUMPET, RDItems.KEYBOARD,
                RDItems.ROKANKEN, RDItems.HAKUROKEN, RDItems.PAPILIO_PATTERN_FAN, RDItems.BOUNDARY_OFUDA);
        // Mini-Hakkero is named in Curiosities of Lotus Asia, chapter 6 (2004-06-03), before TH08.
        // https://thwiki.cc/东方香霖堂/第6话
        display(remaining, output::accept, RDItems.BAGUA_FURNACE);
        // TH08 was released before TH7.5; potion variants retain their full components.
        display(remaining, output::accept, RDItems.HORAI_DAMA_NO_EDA);
        output.accept(RDPotions.createStackTemplate(RDPotions.ELIXIR_OF_LIFE_POTION).create());
        output.accept(RDPotions.createStackTemplate(RDPotions.ELIXIR_OF_LIFE_POTION_INF).create());
        // TH7.5: Gungnir's named spell and Suika's gourd.
        display(remaining, output::accept, RDItems.GUNGNIR, RDItems.IBUKIHO);
        // Aya's book debut, then TH09.
        display(remaining, output::accept, RDItems.TENGU_CAMERA, RDItems.MAPLE_LEAF_FAN,
                RDItems.DEATH_SCYTHE);
        // TH10, TH10.5, TH11, TH12 and TH12.5.
        display(remaining, output::accept, RDItems.TENGU_SHIELD, RDItems.WIND_BLESSING_CANE,
                RDItems.SWORD_OF_HISOU, RDItems.SATORI_EYE, RDItems.KOISHI_HAT,
                RDItems.TREASURE_HUNTING_ROD, RDItems.VAISRAVANAS_PAGODA, RDItems.NUE_TRIDENT,
                RDItems.HIMEKAIDOU_HATATES_PHONE);
        // TH13, Symposium of Post-mysticism (2012) and TH14.
        // https://thwiki.cc/东方求闻口授/霍青娥
        display(remaining, output::accept, RDItems.EARPHONE, RDItems.CROSSING_CHISEL, RDItems.MANPOZUCHI);
        // TH14.3 and TH15.
        display(remaining, output::accept, RDItems.CURSED_DECOY_DOLL);
        output.accept(RDPotions.createStackTemplate(RDPotions.KANJU_KUSURI_POTION).create());

        // Mod systems follow the source-related props, with travel and dream tools kept together.
        display(remaining, output::accept, RDItems.GUIDEBOOK, RDItems.GENSOKYO_COMPASS,
                RDItems.GAP_BALL, RDItems.DREAM_STEP, RDItems.DIRECTED_DREAM_STEP,
                RDItems.DREAM_PILLOW, RDItems.DREAM_MIRROR, RDItems.DREAM_COCOON, RDItems.DREAM_SPOOL);
        display(remaining, output::accept, RDItems.ROLE_CARD, RDItems.ROLE_ARCHIVE, RDItems.SOUL_CARD, RDItems.FUMO_LICENSE,
                RDItems.DANMAKU_SHAPE_CREATOR, RDItems.SPELL_CARD_TEMPLATE,
                RDItems.CHEQUE, RDItems.SCARECROW, RDItems.SPEED_FEATHER,
                RDItems.LOW_GRAVITY_BOOT, RDItems.CROWN_OF_THE_UNDERWORLD, RDItems.ONI_MASK, RDItems.BAD_APPLE);
        display(remaining, output::accept, WingAccessory.BLANK);
        RDMedicineItems.ALL.forEach(item -> display(remaining, output::accept, item));
        for (var potion : RDPotions.POTIONS) {
            if (potion != RDPotions.ELIXIR_OF_LIFE_POTION && potion != RDPotions.ELIXIR_OF_LIFE_POTION_INF
                    && potion != RDPotions.KANJU_KUSURI_POTION) {
                output.accept(RDPotions.createStackTemplate(potion).create());
            }
        }

        // Each mod equipment family is complete before the next one begins.
        display(remaining, output::accept, RDItems.IRON_BAR, RDItems.ONI_IRON_BAR, RDItems.TRUMPET_GUN,
                AncientIronEquipment.SWORD, AncientIronEquipment.SPEAR, AncientIronEquipment.AXE,
                AncientIronEquipment.PICKAXE, AncientIronEquipment.SHOVEL, AncientIronEquipment.HOE,
                AncientIronEquipment.HELMET, AncientIronEquipment.CHESTPLATE, AncientIronEquipment.LEGGINGS, AncientIronEquipment.BOOTS,
                RDItems.SILVER_SWORD, RDItems.SILVER_SPEAR, RDItems.SILVER_AXE, RDItems.SILVER_PICKAXE, RDItems.SILVER_SHOVEL, RDItems.SILVER_HOE,
                RDItems.SILVER_HELMET, RDItems.SILVER_CHESTPLATE, RDItems.SILVER_LEGGINGS, RDItems.SILVER_BOOTS,
                RDItems.MAGIC_ICE_SWORD, RDItems.MAGIC_ICE_SPEAR, RDItems.MAGIC_ICE_AXE, RDItems.MAGIC_ICE_PICKAXE, RDItems.MAGIC_ICE_SHOVEL, RDItems.MAGIC_ICE_HOE,
                RDItems.MAGIC_ICE_HELMET, RDItems.MAGIC_ICE_CHESTPLATE, RDItems.MAGIC_ICE_LEGGINGS, RDItems.MAGIC_ICE_BOOTS,
                RDItems.WATER_PROOF_HAT, RDItems.WATER_PROOF_CLOTHING, RDItems.WATER_PROOF_LEGGINGS, RDItems.WATER_PROOF_BOOTS,
                RDItems.DREAM_SWORD, RDItems.DREAM_SPEAR, RDItems.DREAM_AXE, RDItems.DREAM_PICKAXE, RDItems.DREAM_SHOVEL, RDItems.DREAM_HOE,
                RDItems.DREAM_HELMET, RDItems.DREAM_CHESTPLATE, RDItems.DREAM_LEGGINGS, RDItems.DREAM_BOOTS);
        for (int index = 0; index < RDItems.LUNAR_WEAPONS.size(); index++) {
            display(remaining, output::accept, RDItems.LUNAR_WEAPONS.get(index), RDItems.LUNAR_MAGAZINES.get(index));
        }

        display(remaining, output::accept, RDBlocks.DANMAKU_CRAFTING_TABLE, RDBlocks.STRENGTH_TABLE, RDBlocks.GENSOKYO_ALTAR,
                RDBlocks.REACTOR_BEACON, RDBlocks.DREAM_RESONANCE, RDBlocks.NIGHTMARE_KNOT,
                RDBlocks.DREAM_RED_BLOCK, RDBlocks.DREAM_BLUE_BLOCK);
        display(remaining, output::accept, RDBlocks.BLUE_MUSHROOM, RDBlocks.PURPLE_MUSHROOM,
                RDBlocks.BLUE_MUSHROOM_BLOCK, RDBlocks.PURPLE_MUSHROOM_BLOCK, RDBlocks.MAGIC_MUSHROOM_STEM);
        displayMatching(remaining, output::accept, item -> !(item instanceof BlockItem));
        remaining.forEach(output::accept);

        buckets.forEach(output::accept);
        for (ResourceKey<Enchantment> key : RDEnchantments.KEYS) {
            RDEnchantments.getEnchantmentBook(parameters.holders(), key).forEach(output::accept);
        }
    }

    private static Set<Item> collectItems() {
        Set<Item> excluded = new HashSet<>(DecorationCreativeTab.getItems());
        excluded.removeAll(DecorationCreativeTab.getLeaves());
        excluded.addAll(AccessoryCreativeTab.getItems());
        excluded.addAll(KitchenwareCreativeTab.getItems());
        excluded.addAll(SeedCreativeTab.getItems());
        excluded.add(RDItems.SPELLCARD.asItem());
        FumoTypes.getView().forEach(fumo -> excluded.add(fumo.item()));

        Set<Item> items = new LinkedHashSet<>();
        RDItems.getItemView().forEach(item -> items.add(item.asItem()));
        Set<Item> woodItems = new LinkedHashSet<>();
        WoodBundle.INSTANCES.forEach(wood -> wood.stream().forEach(block -> woodItems.add(block.asItem())));
        for (Holder<Block> holder : RDBlocks.HOLDERS) {
            Item item = holder.value().asItem();
            if (!woodItems.contains(item)) items.add(item);
        }
        items.addAll(woodItems);
        DecorativeBlockBundle.INSTANCES.forEach(bundle -> bundle.stream().forEach(block -> items.add(block.asItem())));
        FruitLeavesBlock.FRUIT_LEAVES_BLOCKS.forEach(block -> items.add(block.asItem()));
        items.remove(Items.AIR);
        items.removeAll(excluded);
        return items;
    }

    private static void display(Set<Item> remaining, Consumer<Item> output, ItemLike... entries) {
        for (ItemLike entry : entries) {
            Item item = entry.asItem();
            if (remaining.remove(item)) output.accept(item);
        }
    }

    private static void displayMatching(Set<Item> remaining, Consumer<Item> output, Predicate<Item> matches) {
        for (Iterator<Item> iterator = remaining.iterator(); iterator.hasNext(); ) {
            Item item = iterator.next();
            if (matches.test(item)) {
                output.accept(item);
                iterator.remove();
            }
        }
    }
}
