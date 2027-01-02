package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.item.AncientIronEquipment;
import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.entity.aquatic.AquaticSpecies;
import cc.thonly.reverie_dreams.armor.WaterproofArmorMaterial;
import cc.thonly.reverie_dreams.advancement.AdvancementIcons;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuType;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import cc.thonly.reverie_dreams.item.base.RoleCard;
import cc.thonly.reverie_dreams.item.base.ColoredSpawnEggItem;
import cc.thonly.reverie_dreams.item.prop.GenbuDevice;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.item.Adornment;
import cc.thonly.reverie_dreams.registry.content.item.Keepsake;
import cc.thonly.reverie_dreams.registry.content.item.RDAquaticItems;
import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDEntityHolderItems;
import cc.thonly.reverie_dreams.registry.content.item.RDGenbuItems;
import cc.thonly.reverie_dreams.registry.content.item.RDGuiPlaceholderItems;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDMedicineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDOfudaItems;
import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;
import cc.thonly.reverie_dreams.registry.content.item.RDWorkshopItems;
import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.color.item.Constant;
import net.minecraft.client.color.item.Dye;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import java.util.Optional;
import net.minecraft.client.renderer.item.properties.select.DisplayContext;
import net.minecraft.world.item.ItemDisplayContext;

final class OrdinaryItemModels {
    private OrdinaryItemModels() {}

    static void generateItemModels(ItemModelGenerators itemModelGenerator, ModContainer modContainer) {
        for (var type : GenbuDevice.Type.values()) {
            itemModelGenerator.generateFlatItem(RDGenbuItems.CATALOG.get(type).asItem(), ModelTemplates.FLAT_ITEM);
        }
        RDOfudaItems.ALL.forEach(item -> itemModelGenerator.generateFlatItem(item.asItem(), ModelTemplates.FLAT_ITEM));
        itemModelGenerator.generateFlatItem(RDItems.LANDER_PLANS.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.declareCustomModelItem(RDItems.LUNAR_LANDER.asItem());
        itemModelGenerator.declareCustomModelItem(RDItems.LUNAR_POWER_CELL.asItem());
        itemModelGenerator.declareCustomModelItem(RDItems.LUNAR_SIGNAL_COIL.asItem());
        itemModelGenerator.declareCustomModelItem(RDItems.LUNAR_SIGNAL_CRYSTAL.asItem());
        // 调试
        itemModelGenerator.generateFlatItem(RDItems.BATTLE_STICK.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.OWNER_STICK.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);

        // 图标
        itemModelGenerator.generateFlatItem(RDItems.ICON.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.FUMO_ICON.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.ROLE_ICON.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateTwoLayerDyedItem(RDItems.SPAWN_EGG.asItem());
        for (Item spawnEgg : ColoredSpawnEggItem.SPAWN_EGGS) {
            itemModelGenerator.itemModelOutput.accept(spawnEgg, ItemModelUtils.conditional(
                    ItemModelUtils.hasComponent(DataComponents.DYED_COLOR),
                    ItemModelUtils.tintedModel(ReverieDreams.id("item/spawn_egg_dyed"), new Constant(-1), new Dye(0)),
                    ItemModelUtils.plainModel(ReverieDreams.id("item/spawn_egg"))));
        }
        ModelTemplate advancementIcon = item("custom_icon", TextureSlot.LAYER0);
        AdvancementIcons.getIcons().keySet().forEach(id -> {
            Identifier model = id.withPrefix("item/");
            advancementIcon.create(model, TextureMapping.layer0(new Material(model)), itemModelGenerator.modelOutput);
        });
        itemModelGenerator.generateFlatItem(RDItems.DANMAKU.asItem(), ModelTemplates.FLAT_ITEM);

        // 材料
        itemModelGenerator.generateFlatItem(RDItems.POINT.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.POWER.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.DANMAKU_CORE.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.UPGRADED_HEALTH_FRAGMENT.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.BOMB_FRAGMENT.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.FAIRY_DUST.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.GHOST_VEIL.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.ONI_HORN.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.RED_ORB.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.BLUE_ORB.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.YELLOW_ORB.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.GREEN_ORB.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.PURPLE_ORB.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.YIN_YANG_ORB.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.SPEED_FEATHER.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.DREAM_CRYSTAL_FRAGMENT.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.EMPTY_PHOTO.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.WATERPROOF_LEATHER.asItem(), ModelTemplates.FLAT_ITEM);

        // 道具
        itemModelGenerator.generateFlatItem(RDItems.GUIDEBOOK.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.UPGRADED_HEALTH.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.BOMB.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.CROSSING_CHISEL.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.GAP_BALL.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.GENSOKYO_COMPASS.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.BOUNDARY_OFUDA.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.TIME_STOP_CLOCK.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.EARPHONE.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.KOISHI_HAT.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.ONI_MASK.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.FUMO_LICENSE.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.declareCustomModelItem(RDItems.CURSED_DECOY_DOLL.asItem());
        itemModelGenerator.generateFlatItem(RDItems.VAISRAVANAS_PAGODA.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.declareCustomModelItem(RDItems.DREAM_PILLOW.asItem());
        itemModelGenerator.generateFlatItem(RDItems.DREAM_MIRROR.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.DREAM_COCOON.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.DREAM_SPOOL.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.TENGU_CHARM.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(WingAccessory.BLANK.asItem(), ModelTemplates.FLAT_ITEM);
        for (var wing : WingAccessory.ALL)
            itemModelGenerator.generateFlatItem(wing.item().asItem(), ModelTemplates.FLAT_ITEM);
        for (var piece : Keepsake.ALL)
            itemModelGenerator.generateFlatItem(piece.item.asItem(), ModelTemplates.FLAT_ITEM);
        for (var adornment : Adornment.ALL)
            itemModelGenerator.generateFlatItem(adornment.item.asItem(), ModelTemplates.FLAT_ITEM);
        for (var item : RDTenguItems.ALL)
            itemModelGenerator.generateFlatItem(item.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.GRAZE_BELL.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.HAKUREI_RIBBON.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.DREAM_STEP.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.NIGHTMARE_CRYSTAL.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.itemModelOutput.accept(RDItems.DIRECTED_DREAM_STEP.asItem(),
                ItemModelUtils.plainModel(ModelLocationUtils.getModelLocation(RDItems.DREAM_STEP.asItem())));
        itemModelGenerator.declareCustomModelItem(RDItems.TENGU_CAMERA.asItem());
        itemModelGenerator.declareCustomModelItem(RDItems.HIMEKAIDOU_HATATES_PHONE.asItem());
        itemModelGenerator.generateFlatItem(RDItems.RAIJU_FANG.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.CELESTIAL_PEACH.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.BAD_APPLE.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.SCARECROW.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.EXORCISM_PAPER.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.COPPER_COIN.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.SILVER_COIN.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.GOLD_COIN.asItem(), ModelTemplates.FLAT_ITEM);
        SpellcardItemModels.generate(itemModelGenerator, modContainer);
        var techniqueModel = ModelTemplates.FLAT_ITEM.create(RDItems.COMBAT_TECHNIQUE.asItem(),
                new TextureMapping().put(TextureSlot.LAYER0,
                        new Material(Identifier.withDefaultNamespace("item/book"))),
                itemModelGenerator.modelOutput);
        itemModelGenerator.itemModelOutput.accept(RDItems.COMBAT_TECHNIQUE.asItem(),
                ItemModelUtils.plainModel(techniqueModel));
        itemModelGenerator.generateFlatItem(RDItems.SATORI_EYE.asItem(), ModelTemplates.FLAT_ITEM);
        RDItems.LUNAR_WEAPONS.forEach(item -> itemModelGenerator.declareCustomModelItem(item.asItem()));
        RDItems.LUNAR_MAGAZINES.forEach(item -> itemModelGenerator.declareCustomModelItem(item.asItem()));
        itemModelGenerator.generateFlatItem(RDItems.FAST_RECIPE_BOOK.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.LOW_GRAVITY_BOOT.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.CROWN_OF_THE_UNDERWORLD.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.declareCustomModelItem(RDItems.SUNFLOWER.asItem());
        itemModelGenerator.generateFlatItem(RDItems.CUSTOM_SKIN_SELECTOR.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.CHEQUE.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.SOUL_CARD.asItem(), ModelTemplates.FLAT_ITEM);

        for (var item : RDMedicineItems.ALL) {
            itemModelGenerator.generateFlatItem(item.asItem(), ModelTemplates.FLAT_ITEM);
        }
        // 普通工坊物品的模型及物品定义均由原生生成器拥有。
        for (var item : RDWorkshopItems.ALL) {
            itemModelGenerator.generateFlatItem(item.asItem(), ModelTemplates.FLAT_ITEM);
        }

        // 武器
        itemModelGenerator.generateFlatItem(RDItems.HAKUREI_CANE.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.declareCustomModelItem(RDItems.BAGUA_FURNACE.asItem());
        itemModelGenerator.generateFlatItem(RDItems.WIND_BLESSING_CANE.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.declareCustomModelItem(RDItems.MAGIC_BROOM.asItem());
        itemModelGenerator.generateFlatItem(RDItems.KNIFE.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
//        itemModelGenerator.generateSpear(RDItems.GUNGNIR);
        itemModelGenerator.itemModelOutput.accept(RDItems.LEVATIN.asItem(), ItemModelUtils.select(
                new DisplayContext(),
                ItemModelUtils.plainModel(ReverieDreams.id("item/levatin_staff")),
                ItemModelUtils.when(ItemDisplayContext.GUI,
                        ItemModelUtils.plainModel(ReverieDreams.id("item/levatin_staff_gui")))));
        itemModelGenerator.declareCustomModelItem(RDItems.ROKANKEN.asItem());
        itemModelGenerator.declareCustomModelItem(RDItems.HAKUROKEN.asItem());
//        itemModelGenerator.generateFlatItem(RDItems.ROKANKEN.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
//        itemModelGenerator.generateFlatItem(RDItems.HAKUROKEN.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.PAPILIO_PATTERN_FAN.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.HORAI_DAMA_NO_EDA.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.declareCustomModelItem(RDItems.KOGASA_UMBRELLA.asItem());
        var kogasa = RDItems.KOGASA_UMBRELLA_OPEN.asItem();
        var canopy = ItemModelUtils.plainModel(ModelLocationUtils.getModelLocation(kogasa));
        var clasp = ItemModelUtils.plainModel(ReverieDreams.id("item/kogasa_umbrella_clasp"));
        itemModelGenerator.itemModelOutput.accept(kogasa, ItemModelUtils.select(new DisplayContext(), canopy,
                ItemModelUtils.when(ItemDisplayContext.NONE, ItemModelUtils.composite(canopy, clasp))));
        var umbrella = RDItems.YUKA_FLOWER_UMBRELLA.asItem();
        var folded = ItemModelUtils.plainModel(ModelLocationUtils.getModelLocation(umbrella));
        var open = ItemModelUtils.plainModel(ModelLocationUtils.getModelLocation(umbrella, "_open"));
        itemModelGenerator.itemModelOutput.accept(umbrella, ItemModelUtils.select(
                new DisplayContext(),
                ItemModelUtils.conditional(ItemModelUtils.isUsingItem(), open, folded),
                ItemModelUtils.when(ItemDisplayContext.GUI, open)));
        itemModelGenerator.generateFlatItem(RDItems.IBUKIHO.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.SWORD_OF_HISOU.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.MAPLE_LEAF_FAN.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.declareCustomModelItem(RDItems.MANPOZUCHI.asItem());
//        itemModelGenerator.register(ModItems.NUE_TRIDENT);
        itemModelGenerator.declareCustomModelItem(RDItems.TRUMPET_GUN.asItem());
        itemModelGenerator.generateFlatItem(RDItems.TREASURE_HUNTING_ROD.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.declareCustomModelItem(RDItems.VIOLIN.asItem());
        itemModelGenerator.declareCustomModelItem(RDItems.KEYBOARD.asItem());
        itemModelGenerator.declareCustomModelItem(RDItems.TRUMPET.asItem());
        itemModelGenerator.declareCustomModelItem(RDItems.IRON_BAR.asItem());
        itemModelGenerator.declareCustomModelItem(RDItems.ONI_IRON_BAR.asItem());
        itemModelGenerator.generateFlatItem(RDItems.DEATH_SCYTHE.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.MAID_HAIRBAND.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.MAID_UPPER_SKIRT.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.MAID_LOWER_SKIRT.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.MAID_SHOE.asItem(), ModelTemplates.FLAT_ITEM);

        // 工具矿物类
        itemModelGenerator.generateFlatItem(AncientIronEquipment.HELMET.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(AncientIronEquipment.CHESTPLATE.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(AncientIronEquipment.LEGGINGS.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(AncientIronEquipment.BOOTS.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(AncientIronEquipment.SWORD.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(AncientIronEquipment.PICKAXE.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(AncientIronEquipment.AXE.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(AncientIronEquipment.SHOVEL.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(AncientIronEquipment.HOE.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateSpear(AncientIronEquipment.SPEAR.asItem());
        itemModelGenerator.generateFlatItem(RDItems.RAW_SILVER.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.SILVER_INGOT.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.SILVER_NUGGET.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.SILVER_SWORD.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.SILVER_AXE.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.SILVER_PICKAXE.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.SILVER_SHOVEL.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.SILVER_HOE.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateSpear(RDItems.SILVER_SPEAR.asItem());
        itemModelGenerator.generateFlatItem(RDItems.SILVER_HELMET.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.SILVER_CHESTPLATE.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.SILVER_LEGGINGS.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.SILVER_BOOTS.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.ICE_SCALES.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.MAGIC_ICE_SWORD.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.MAGIC_ICE_AXE.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.MAGIC_ICE_PICKAXE.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.MAGIC_ICE_SHOVEL.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.MAGIC_ICE_HOE.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateSpear(RDItems.MAGIC_ICE_SPEAR.asItem());
        itemModelGenerator.generateFlatItem(RDItems.MAGIC_ICE_HELMET.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.MAGIC_ICE_CHESTPLATE.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.MAGIC_ICE_LEGGINGS.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.MAGIC_ICE_BOOTS.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.DREAM_SWORD.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.DREAM_AXE.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.DREAM_PICKAXE.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.DREAM_SHOVEL.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.DREAM_HOE.asItem(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateSpear(RDItems.DREAM_SPEAR.asItem());
        itemModelGenerator.generateFlatItem(RDItems.DREAM_HELMET.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.DREAM_CHESTPLATE.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.DREAM_LEGGINGS.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.DREAM_BOOTS.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateTrimmableItem(RDItems.WATER_PROOF_HAT.asItem(), WaterproofArmorMaterial.REGISTRY_KEY, ItemModelGenerators.TRIM_PREFIX_HELMET, true);
        itemModelGenerator.generateTrimmableItem(RDItems.WATER_PROOF_CLOTHING.asItem(), WaterproofArmorMaterial.REGISTRY_KEY, ItemModelGenerators.TRIM_PREFIX_CHESTPLATE, true);
        itemModelGenerator.generateTrimmableItem(RDItems.WATER_PROOF_LEGGINGS.asItem(), WaterproofArmorMaterial.REGISTRY_KEY, ItemModelGenerators.TRIM_PREFIX_LEGGINGS, true);
        itemModelGenerator.generateTrimmableItem(RDItems.WATER_PROOF_BOOTS.asItem(), WaterproofArmorMaterial.REGISTRY_KEY, ItemModelGenerators.TRIM_PREFIX_BOOTS, true);

        // 符卡
        itemModelGenerator.generateFlatItem(RDItems.DANMAKU_SHAPE_CREATOR.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.SPELL_CARD_TEMPLATE.asItem(), ModelTemplates.FLAT_ITEM);

        // 角色卡
        itemModelGenerator.generateDyedItem(RDItems.ROLE_CARD.asItem(), RoleCard.DEFAULT_COLOR.intValue());
        itemModelGenerator.generateFlatItem(RDItems.ROLE_ARCHIVE.asItem(), ModelTemplates.FLAT_ITEM);

        // 唱片
        itemModelGenerator.generateFlatItem(RDItems.HR01_01.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.HR02_08.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.HR03_01.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.MELODIC_TASTE_NIGHTMARE_BEFORE_CROSSROADS.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.YV_FLOWER_CLOCK_AND_DREAMS.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.GLOWING_NEEDLES_LITTLE_PEOPLE.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.COOKIE.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.BADAPPLE.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.A_MELODY_BLOOMING_ON_THE_EARTH.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(RDItems.SPRAWLING_EARTH.asItem(), ModelTemplates.FLAT_ITEM);

        generateGuiItemModels(itemModelGenerator);
        generateDanmakuItemModels(itemModelGenerator);
        generateHolder(itemModelGenerator);
        generateMystiaItem(itemModelGenerator);
    }

    static void generateMystiaItem(ItemModelGenerators itemModelGenerator) {
        itemModelGenerator.generateFlatItem(RDItems.MYSTIA_ICON.asItem(), ModelTemplates.FLAT_ITEM);
        for (var item : RDIngredientItems.INGREDIENTS) {
            if (RDIngredientItems.EXISTS.contains(item)) {
                continue;
            }
            itemModelGenerator.generateFlatItem(item.asItem(), ModelTemplates.FLAT_ITEM);
        }
        for (var item : RDCuisineItems.CUISINE_ITEMS) {
            itemModelGenerator.generateFlatItem(item.asItem(), ModelTemplates.FLAT_ITEM);
        }
        for (var item : RDBeverageItems.BEVERAGE_ITEMS) {
            itemModelGenerator.generateFlatItem(item.asItem(), ModelTemplates.FLAT_ITEM);
        }
    }

    static void generateHolder(ItemModelGenerators itemModelGenerator) {
        for (var species : AquaticSpecies.values()) {
            itemModelGenerator.itemModelOutput.accept(RDAquaticItems.bucket(species),
                    ItemModelUtils.plainModel(ReverieDreams.id("item/aquatic/" + species.key() + "_bucket")));
        }
        RDEntityHolderItems.HOLDERS.stream().map(ItemLike::asItem).forEach(itemModelGenerator::declareCustomModelItem);
    }

    static void generateGuiItemModels(ItemModelGenerators itemModelGenerator) {
        for (Holder<Item> item : RDGuiPlaceholderItems.getGuiPlaceholderItemList()) {
            registerGuiItem(itemModelGenerator, item.value());
        }
    }

    static void registerGuiItem(ItemModelGenerators itemModelGenerator, Item item) {
//        Model guiSlotModel = dyeItem("custom_slot", TextureKey.LAYER0);
//        itemModelGenerator.register(dyeItem, guiSlotModel);
    }

    static void generateDanmakuItemModels(ItemModelGenerators itemModelGenerator) {
        for (Item item : BuiltInRegistryProviders.DANMAKU_TYPE.values()
                                                              .stream()
                                                              .filter(type -> !type.isDeleteFromList())
                                                              .map(DanmakuType::getItemHolder)
                                                              .map(ItemLike::asItem)
                                                              .toList()) {
            itemModelGenerator.generateTwoLayerDyedItem(item);
        }
        itemModelGenerator.generateTwoLayerDyedItem(DanmakuTypes.SHORT_LASER.getItemHolder().asItem());
        itemModelGenerator.generateFlatItem(DanmakuTypes.LUNATIC_MOON.getItemHolder().asItem(), ModelTemplates.FLAT_ITEM);
    }

    static ModelTemplate item(String parent, TextureSlot... requiredTextureKeys) {
        return new ModelTemplate(Optional.of(ReverieDreams.id("item/" + parent)), Optional.empty(), requiredTextureKeys);
    }
}
