package cc.thonly.reverie_dreams.fabric.datagen.tag;

import cc.thonly.reverie_dreams.block.bundle.CropBlockBundle;
import cc.thonly.reverie_dreams.block.bundle.WoodBundle;
import cc.thonly.reverie_dreams.data.FumoType;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuType;
import cc.thonly.reverie_dreams.fabric.datagen.WorkshopRecipeProvider;
import cc.thonly.reverie_dreams.item.ItemTypeGroup;
import cc.thonly.reverie_dreams.item.base.AlbumItem;
import cc.thonly.reverie_dreams.item.base.ArmorItem;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.FumoTypes;
import cc.thonly.reverie_dreams.registry.content.block.RDGensokyoSaplings;
import cc.thonly.reverie_dreams.registry.content.block.RDKitchenBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.Adornment;
import cc.thonly.reverie_dreams.registry.content.item.Keepsake;
import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;
import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import cc.thonly.reverie_dreams.registry.impl.RegistryProvider;
import cc.thonly.reverie_dreams.registry.tag.RDItemTags;
import eu.pb4.trinkets.api.DefaultTrinketSlotTags;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.tags.TagAppender;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;
import cc.thonly.reverie_dreams.registry.content.block.RDDeadwoodBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDLandmarkBlocks;

@SuppressWarnings("deprecation")
public class ItemTagProvider extends FabricTagsProvider.ItemTagsProvider {

    public ItemTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, registriesFuture);
    }

    @Override
    protected void addTags(HolderLookup.Provider wrapperLookup) {
        valueLookupBuilder(WorkshopRecipeProvider.FRESH_HERBS)
                .add(Items.FERN, Items.DANDELION, Items.BLUE_ORCHID);
        valueLookupBuilder(RDItemTags.YOUKAI_MEAT).addOptionalTag(ItemTags.MEAT)
                .addOptionalTag(cc.thonly.reverie_dreams.api.registry.tag.ConventionalItemTags.RAW_MEAT_FOODS)
                .addOptionalTag(cc.thonly.reverie_dreams.api.registry.tag.ConventionalItemTags.COOKED_MEAT_FOODS)
                .addOptionalTag(cc.thonly.reverie_dreams.api.registry.tag.ConventionalItemTags.RAW_MEATS_FOODS)
                .addOptionalTag(cc.thonly.reverie_dreams.api.registry.tag.ConventionalItemTags.COOKED_MEATS_FOODS);
        // 基础工具方法
        BiConsumer<TagKey<Item>, Collection<? extends Item>> addAll = (tag, items) -> valueLookupBuilder(tag).add(items.toArray(Item[]::new));
        Supplier<List<Item>> allDanmakuItemGetter = () -> {
            RegistryProvider<DanmakuType> registry = BuiltInRegistryProviders.DANMAKU_TYPE;
            Stream<Item> itemStream = registry.values().stream().map(DanmakuType::getItemHolder).map(ItemLike::asItem);
            return itemStream.toList();
        };
        Supplier<List<Item>> allToolGetter = () -> {
            List<Item> list = new ArrayList<>();
            list.add(RDItems.NUE_TRIDENT.asItem());
            list.addAll(allDanmakuItemGetter.get());
            return list;
        };
        TagAppender<Item, Item> logs = valueLookupBuilder(ItemTags.LOGS);
        TagAppender<Item, Item> logsThatBurn = valueLookupBuilder(ItemTags.LOGS_THAT_BURN);
        for (var entry : RDDeadwoodBlocks.SPLINTERED_LOGS.values()) {
            logs.add(entry.asItem());
            logsThatBurn.add(entry.asItem());
        }
        TagAppender<Item, Item> strippedLogs = valueLookupBuilder(ConventionalItemTags.STRIPPED_LOGS);
        TagAppender<Item, Item> strippedWoods = valueLookupBuilder(ConventionalItemTags.STRIPPED_WOODS);
        TagAppender<Item, Item> planks = valueLookupBuilder(ItemTags.PLANKS);
        TagAppender<Item, Item> saplings = valueLookupBuilder(ItemTags.SAPLINGS);
        RDGensokyoSaplings.SAPLINGS.values()
                .forEach(sapling -> saplings.add(sapling.asItem()));
        saplings.add(RDLandmarkBlocks.PURPLE_CHERRY_SAPLING.asItem());
        saplings.add(RDWoodBlocks.PLUM_SAPLING.asItem(), RDWoodBlocks.PINE_SAPLING.asItem(), RDWoodBlocks.CHESTNUT_SAPLING.asItem());
        valueLookupBuilder(ItemTags.LEAVES).add(RDLandmarkBlocks.PURPLE_CHERRY_LEAVES.asItem());
        valueLookupBuilder(ItemTags.LEAVES).add(
                RDWoodBlocks.PLUM_FRUIT_LEAVES.asItem(),
                RDWoodBlocks.PINE_FRUIT_LEAVES.asItem(),
                RDWoodBlocks.CHESTNUT_FRUIT_LEAVES.asItem()
        );
        Consumer<WoodBundle> woodBundleFunction = (bundle) -> {
            logs.add(bundle.log().asItem(), bundle.wood().asItem(), bundle.strippedLog().asItem(), bundle.strippedWood().asItem());
            logsThatBurn.add(bundle.log().asItem(), bundle.wood().asItem(), bundle.strippedLog().asItem(), bundle.strippedWood().asItem());
            strippedLogs.add(bundle.strippedLog().asItem());
            strippedWoods.add(bundle.strippedWood().asItem());
            planks.add(bundle.planks().asItem());
            saplings.add(bundle.sapling().asItem());
        };
        for (WoodBundle instance : WoodBundle.INSTANCES) {
            woodBundleFunction.accept(instance);
        }
        strippedLogs.add(RDWoodBlocks.BLESSED_SPIRITUAL_LOG.asItem());

        List<Item> allTool = allToolGetter.get();

        // 通用 Tag
        valueLookupBuilder(RDItemTags.EMPTY).add(Items.BEDROCK).add(Items.BARRIER);
        valueLookupBuilder(ConventionalItemTags.HIDDEN_FROM_RECIPE_VIEWERS).add(RDItems.COMBAT_TECHNIQUE.asItem());
        valueLookupBuilder(RDItemTags.ZABUTONS).add(RDBlocks.ZABUTON.asItem())
                .add(RDBlocks.ZABUTONS.values().stream().map(block -> block.asItem()).toArray(Item[]::new));
        addAll.accept(RDItemTags.FUMO, FumoTypes.getView().stream().map(FumoType::item).toList());
        addAll.accept(ItemTags.CREEPER_DROP_MUSIC_DISCS, AlbumItem.ITEMS);

        // 工具类 Tag
        addAll.accept(ItemTags.SWORDS, ItemTypeGroup.SWORD.items());
        addAll.accept(ItemTags.PICKAXES, ItemTypeGroup.PICKAXES.items());
        addAll.accept(ItemTags.AXES, ItemTypeGroup.AXES.items());
        addAll.accept(ItemTags.SHOVELS, ItemTypeGroup.SHOVELS.items());
        addAll.accept(ItemTags.HOES, ItemTypeGroup.HOES.items());
        addAll.accept(ItemTags.SPEARS, ItemTypeGroup.SPEARS.items());
        addAll.accept(ItemTags.TRIDENT_ENCHANTABLE, allTool);
        addAll.accept(ItemTags.DURABILITY_ENCHANTABLE, allTool);
        addAll.accept(ItemTags.DURABILITY_ENCHANTABLE, List.of(RDItems.TENGU_SHIELD.asItem()));
        addAll.accept(ItemTags.DURABILITY_ENCHANTABLE, List.of(RDItems.IRON_BAR.asItem()));
        addAll.accept(ItemTags.DURABILITY_ENCHANTABLE, List.of(RDItems.ONI_IRON_BAR.asItem()));
        addAll.accept(ConventionalItemTags.SHIELD_TOOLS, List.of(RDItems.TENGU_SHIELD.asItem()));

        // 盔甲类 Tag
        addAll.accept(ItemTags.HEAD_ARMOR, ArmorItem.HEAD_ITEMS);
        addAll.accept(ItemTags.CHEST_ARMOR, ArmorItem.CHEST_ITEMS);
        addAll.accept(ItemTags.LEG_ARMOR, ArmorItem.LEG_ITEMS);
        addAll.accept(ItemTags.FOOT_ARMOR, ArmorItem.FEET_ITEMS);
        addAll.accept(RDItemTags.ARMOR, ArmorItem.ITEMS);

        // 工具材料
        valueLookupBuilder(RDItemTags.SILVER_ITEM).add(
                RDItems.SILVER_AXE.asItem(),
                RDItems.SILVER_BOOTS.asItem(),
                RDItems.SILVER_CHESTPLATE.asItem(),
                RDItems.SILVER_LEGGINGS.asItem(),
                RDItems.SILVER_COIN.asItem(),
                RDItems.SILVER_HELMET.asItem(),
                RDItems.SILVER_NUGGET.asItem(),
                RDItems.SILVER_PICKAXE.asItem(),
                RDItems.SILVER_SHOVEL.asItem(),
                RDItems.SILVER_SWORD.asItem(),
                RDItems.SILVER_HOE.asItem(),
                RDItems.SILVER_SPEAR.asItem(),
                RDItems.SILVER_INGOT.asItem(),
                RDBlocks.SILVER_BLOCK.asItem(),
                RDBlocks.SILVER_CHEST_BLOCK.chestBlock().asItem(),
                RDBlocks.SILVER_ORE.asItem(),
                RDBlocks.DEEPSLATE_SILVER_ORE.asItem()
        );
        valueLookupBuilder(RDItemTags.SILVER_ARMOR).add(RDItems.SILVER_HELMET.asItem(), RDItems.SILVER_CHESTPLATE.asItem(), RDItems.SILVER_LEGGINGS.asItem(), RDItems.SILVER_BOOTS.asItem());
        valueLookupBuilder(RDItemTags.IRON_BAR_MATERIALS).add(Items.IRON_BLOCK).add(RDItems.ONI_HORN.asItem());
        valueLookupBuilder(RDItemTags.ONI_MASK_MATERIALS).add(RDItems.ONI_HORN.asItem());
        valueLookupBuilder(RDItemTags.SILVER_TOOL_MATERIALS).add(RDItems.SILVER_INGOT.asItem());
        valueLookupBuilder(RDItemTags.MAGIC_ICE_ARMOR).add(RDItems.MAGIC_ICE_HELMET.asItem(), RDItems.MAGIC_ICE_CHESTPLATE.asItem(), RDItems.MAGIC_ICE_LEGGINGS.asItem(), RDItems.MAGIC_ICE_BOOTS.asItem());
        valueLookupBuilder(RDItemTags.MAGIC_ICE_TOOL_MATERIALS).add(RDItems.ICE_SCALES.asItem());
        valueLookupBuilder(RDItemTags.MAGIC_ICE_WEAPON).add(RDItems.MAGIC_ICE_AXE.asItem()).add(RDItems.MAGIC_ICE_PICKAXE.asItem()).add(RDItems.MAGIC_ICE_HOE.asItem()).add(RDItems.MAGIC_ICE_SHOVEL.asItem()).add(RDItems.MAGIC_ICE_SWORD.asItem());
        valueLookupBuilder(RDItemTags.MAID_ARMOR).add(RDItems.MAID_HAIRBAND.asItem(), RDItems.MAID_UPPER_SKIRT.asItem(), RDItems.MAID_LOWER_SKIRT.asItem(), RDItems.MAID_SHOE.asItem());
        valueLookupBuilder(RDItemTags.DREAM_ARMOR).add(RDItems.DREAM_HELMET.asItem()).add(RDItems.DREAM_CHESTPLATE.asItem()).add(RDItems.DREAM_LEGGINGS.asItem()).add(RDItems.DREAM_BOOTS.asItem());
        valueLookupBuilder(RDItemTags.DREAM_TOOL_MATERIALS).add(RDItems.DREAM_CRYSTAL_FRAGMENT.asItem());

        // 弹幕
        var wings = valueLookupBuilder(WingAccessory.ALLOWED);
        WingAccessory.ALL.forEach(wing -> wings.add(wing.item().asItem()));
        for (var slot : Adornment.Slot.values()) {
            var allowed = valueLookupBuilder(slot.allowed);
            Adornment.ALL.stream().filter(piece -> piece.slot == slot).forEach(piece -> allowed.add(piece.item.asItem()));
        }
        for (var slot : Keepsake.NEW_SLOTS) {
            var allowed = valueLookupBuilder(slot.allowed);
            Keepsake.ALL.stream().filter(piece -> piece.slot == slot).forEach(piece -> allowed.add(piece.item.asItem()));
        }
        var backs = valueLookupBuilder(DefaultTrinketSlotTags.CHEST_BACK)
                .add(RDItems.KOGASA_UMBRELLA_OPEN.asItem())
                .add(RDTenguItems.MANTLE.asItem());
        var capes = valueLookupBuilder(DefaultTrinketSlotTags.CHEST_CAPE)
                .add(RDItems.HAKUREI_RIBBON.asItem(), RDItems.TENGU_CHARM.asItem(), RDItems.GRAZE_BELL.asItem());
        for (var piece : Keepsake.ALL) {
            if (piece.slot == Keepsake.Slot.BACK) backs.add(piece.item.asItem());
            if (piece.slot == Keepsake.Slot.CAPE) capes.add(piece.item.asItem());
        }
        TagAppender<Item, Item> danmaku = valueLookupBuilder(RDItemTags.DANMAKU_ITEM);
        for (DanmakuType danmakuType : BuiltInRegistryProviders.DANMAKU_TYPE) {
            danmaku.add(danmakuType.getItemHolder().asItem());
        }
        danmaku.add(RDItems.KNIFE.asItem());
        valueLookupBuilder(RDItemTags.DANMAKU_SHOOTERS).addTag(RDItemTags.DANMAKU_ITEM)
                .add(RDItems.SPELLCARD.asItem(), RDItems.COMBAT_TECHNIQUE.asItem(), RDItems.TRUMPET_GUN.asItem(),
                        RDItems.HAKUREI_CANE.asItem(), RDItems.PAPILIO_PATTERN_FAN.asItem(),
                        RDItems.HORAI_DAMA_NO_EDA.asItem(), RDItems.VAISRAVANAS_PAGODA.asItem())
                .addAll(RDItems.LUNAR_WEAPONS.stream().map(ItemLike::asItem).toList());
        TagAppender<Item, Item> danmakuRepairAcceptableItems = valueLookupBuilder(RDItemTags.DANMAKU_REPAIR_ACCEPTABLE_ITEM);
        danmakuRepairAcceptableItems.add(RDItems.POWER.asItem());

        // 自定义方块
        valueLookupBuilder(RDItemTags.ORB_BLOCK).add(
                RDBlocks.RED_ORB_BLOCK.asItem(),
                RDBlocks.YELLOW_ORB_BLOCK.asItem(),
                RDBlocks.BLUE_ORB_BLOCK.asItem(),
                RDBlocks.GREEN_ORB_BLOCK.asItem(),
                RDBlocks.PURPLE_ORB_BLOCK.asItem()
        );
        valueLookupBuilder(RDItemTags.POWER_BLOCK).add(RDBlocks.POWER_BLOCK.asItem());
        valueLookupBuilder(RDItemTags.POINT_BLOCK).add(RDBlocks.POINT_BLOCK.asItem());
        valueLookupBuilder(RDItemTags.SILVER_BLOCK).add(RDBlocks.SILVER_BLOCK.asItem());
        valueLookupBuilder(RDItemTags.VAISRAVANAS_PAGODA).add(Items.BLAZE_POWDER);
        valueLookupBuilder(RDItemTags.INGREDIENT).addAll(RDIngredientItems.INGREDIENTS.stream().map(ItemLike::asItem).toList());
        valueLookupBuilder(RDItemTags.CUISINE).addAll(RDCuisineItems.CUISINE_ITEMS.stream().map(ItemLike::asItem).toList());
        valueLookupBuilder(RDItemTags.FOOD).addOptionalTag(RDItemTags.CUISINE);
        valueLookupBuilder(RDItemTags.BEVERAGE).addAll(RDBeverageItems.BEVERAGE_ITEMS.stream().map(ItemLike::asItem).toList());
        valueLookupBuilder(RDItemTags.DRINK_ITEM).addOptionalTag(RDItemTags.BEVERAGE);

        valueLookupBuilder(RDItemTags.ROLE_TAME_FOOD)
                .add(Items.CAKE)
                .add(RDCuisineItems.ORDINARY_SMALL_CAKE.asItem())
                .add(RDCuisineItems.SCARLET_DEVILS_CAKE.asItem());
        valueLookupBuilder(ConventionalItemTags.ORES).add(RDItems.RAW_SILVER.asItem());
        valueLookupBuilder(RDItemTags.COMMON_SILVER_ORE).add(RDItems.RAW_SILVER.asItem());

        // 兼容物品
        valueLookupBuilder(ConventionalItemTags.FOODS).addOptionalTag(RDItemTags.CUISINE).addAll(RDCuisineItems.CUISINE_ITEMS.stream().map(ItemLike::asItem).toList());
        valueLookupBuilder(RDItemTags.PEACH).add(RDIngredientItems.PEACH.asItem());
        valueLookupBuilder(RDItemTags.REPLACEABLE_BLANK_PHOTOS).add(RDItems.EMPTY_PHOTO.asItem());

        valueLookupBuilder(RDItemTags.MUSICAL_INSTRUMENTS).add(RDItems.KEYBOARD.asItem(), RDItems.VIOLIN.asItem(), RDItems.TRUMPET.asItem());
        valueLookupBuilder(RDItemTags.COIN).add(RDItems.COPPER_COIN.asItem(), RDItems.SILVER_COIN.asItem(), RDItems.GOLD_COIN.asItem());
        valueLookupBuilder(RDItemTags.COMMON_COIN).addOptionalTag(RDItemTags.COIN);

        // 方块物品分类
        for (BlockFamilyTags family : BlockFamilyTags.FAMILIES) {
            valueLookupBuilder(family.itemTag()).addAll(family.group().items());
        }

        // 种子
        TagAppender<Item, Item> seeds = valueLookupBuilder(ConventionalItemTags.SEEDS);
        TagAppender<Item, Item> villagerPlantableSeeds = valueLookupBuilder(ItemTags.VILLAGER_PLANTABLE_SEEDS);
        for (var entry : CropBlockBundle.getViews()) {
            Item seed = entry.getValue().getSeed().asItem();
            villagerPlantableSeeds.add(seed);
            seeds.add(seed);
        }

        TagAppender<Item, Item> pigFoods = valueLookupBuilder(ItemTags.PIG_FOOD);
        pigFoods.add(RDIngredientItems.WHITE_RADISH.asItem());

        TagAppender<Item, Item> rabbitFoods = valueLookupBuilder(ItemTags.RABBIT_FOOD);
        rabbitFoods.add(RDIngredientItems.WHITE_RADISH.asItem());

        TagAppender<Item, Item> cookingTop = valueLookupBuilder(RDItemTags.COOKING_TOP);
        TagAppender<Item, Item> cuttingBoard = valueLookupBuilder(RDItemTags.CUTTING_BOARD);
        TagAppender<Item, Item> fryingPan = valueLookupBuilder(RDItemTags.FRYING_PAN);
        TagAppender<Item, Item> grill = valueLookupBuilder(RDItemTags.GRILL);
        TagAppender<Item, Item> steamer = valueLookupBuilder(RDItemTags.STEAMER);
        TagAppender<Item, Item> kitchenware = valueLookupBuilder(RDItemTags.KITCHENWARE);
        cookingTop.add(
                RDKitchenBlocks.COOKING_POT.asItem(),
                RDKitchenBlocks.MYSTIA_COOKING_POT.asItem(),
                RDKitchenBlocks.SUPER_COOKING_POT.asItem(),
                RDKitchenBlocks.EXTREME_COOKING_POT.asItem(),
                RDKitchenBlocks.NUKE_COOKING_POT.asItem()
        );
        cuttingBoard.add(
                RDKitchenBlocks.CUTTING_BOARD.asItem(),
                RDKitchenBlocks.MYSTIA_CUTTING_BOARD.asItem(),
                RDKitchenBlocks.SUPER_CUTTING_BOARD.asItem(),
                RDKitchenBlocks.EXTREME_CUTTING_BOARD.asItem(),
                RDKitchenBlocks.NUKE_CUTTING_BOARD.asItem()
        );
        fryingPan.add(
                RDKitchenBlocks.FRYING_PAN.asItem(),
                RDKitchenBlocks.MYSTIA_FRYING_PAN.asItem(),
                RDKitchenBlocks.SUPER_FRYING_PAN.asItem(),
                RDKitchenBlocks.EXTREME_FRYING_PAN.asItem(),
                RDKitchenBlocks.NUKE_FRYING_PAN.asItem()
        );
        grill.add(
                RDKitchenBlocks.GRILL.asItem(),
                RDKitchenBlocks.MYSTIA_GRILL.asItem(),
                RDKitchenBlocks.SUPER_GRILL.asItem(),
                RDKitchenBlocks.EXTREME_GRILL.asItem(),
                RDKitchenBlocks.NUKE_GRILL.asItem()
        );
        steamer.add(
                RDKitchenBlocks.STEAMER.asItem(),
                RDKitchenBlocks.MYSTIA_STEAMER.asItem(),
                RDKitchenBlocks.SUPER_STEAMER.asItem(),
                RDKitchenBlocks.EXTREME_STEAMER.asItem(),
                RDKitchenBlocks.NUKE_STEAMER.asItem()
        );
        kitchenware.addOptionalTag(RDItemTags.COOKING_TOP);
        kitchenware.addOptionalTag(RDItemTags.CUTTING_BOARD);
        kitchenware.addOptionalTag(RDItemTags.FRYING_PAN);
        kitchenware.addOptionalTag(RDItemTags.GRILL);
        kitchenware.addOptionalTag(RDItemTags.STEAMER);

        valueLookupBuilder(ItemTags.RAILS)
                .add(RDBlocks.RAIL_CONTROLLER_BLOCK.asItem())
                .add(RDBlocks.SIGNAL_RAIL_BLOCK.asItem());

        TagAppender<Item, Item> iceMakingMachineOutput = valueLookupBuilder(RDItemTags.ICE_MAKING_MACHINE_OUTPUT);
        iceMakingMachineOutput.add(Items.ICE);
        iceMakingMachineOutput.add(Items.SNOWBALL);
        iceMakingMachineOutput.add(RDBlocks.MAGIC_ICE_BLOCK.asItem());

        // 模组兼容扩展
        this.configureDLCFoodItem(wrapperLookup);
        this.configureDLCBeverageItem(wrapperLookup);
        this.configureDLCIngredientItem(wrapperLookup);
        this.configureCompat(wrapperLookup);
    }

    protected void configureDLCFoodItem(HolderLookup.Provider wrapperLookup) {
        CuisineItemTags.generate(this::valueLookupBuilder);
    }

    protected void configureDLCBeverageItem(HolderLookup.Provider wrapperLookup) {
        BeverageItemTags.generate(this::valueLookupBuilder);
    }

    protected void configureDLCIngredientItem(HolderLookup.Provider wrapperLookup) {
        IngredientItemTags.generate(this::valueLookupBuilder);
    }


    protected void configureCompat(HolderLookup.Provider wrapperLookup) {
        CompatItemTags.generate(this::valueLookupBuilder);
    }





}
