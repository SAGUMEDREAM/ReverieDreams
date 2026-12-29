package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.danmaku.trajectory.PlayerTrajectoryType;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTemplates;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.SmithingTransformRecipeBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class EquipmentRecipes extends AbstractRecipeDefinitions {
    public EquipmentRecipes(HolderLookup.Provider registries, RecipeOutput output) { super(registries, output); }

    @Override
    public void buildRecipes() {
        buildDirectedDreamStep();
        buildCombatAndRoleRecipes();
        buildTrajectoryTemplates();
        buildWorkBlock();
        buildOrb();
        buildSilver();
        buildMaid();
        buildMagicIce();
        buildDream();
        buildWings();
        buildMusicBlock();
    }

    void buildDirectedDreamStep() {
        SmithingTransformRecipeBuilder.smithing(Ingredient.of(Items.AMETHYST_SHARD),
                        Ingredient.of(RDItems.DREAM_STEP.asItem()), Ingredient.of(RDItems.NIGHTMARE_CRYSTAL.asItem()),
                        RecipeCategory.TOOLS, RDItems.DIRECTED_DREAM_STEP.asItem())
                .unlocks("has_nightmare_crystal", has(RDItems.NIGHTMARE_CRYSTAL.asItem()))
                .save(output, ResourceKey.create(Registries.RECIPE, RDItems.DIRECTED_DREAM_STEP.getId()));
    }

    public void buildWings() {
        shaped(RecipeCategory.TOOLS, WingAccessory.BLANK)
                .pattern("FSF").pattern("FLF").pattern("ISI")
                .define('F', Items.FEATHER).define('S', Items.STRING)
                .define('L', Items.LEATHER).define('I', Items.IRON_NUGGET)
                .unlockedBy("has_feather", has(Items.FEATHER))
                .save(output, getSimpleRecipeName(WingAccessory.BLANK));
    }

    public void buildCombatAndRoleRecipes() {
        // 残机
        offer1To4Recipe(output, RDItems.UPGRADED_HEALTH.asItem(), RDItems.UPGRADED_HEALTH_FRAGMENT.asItem());
        offer4To1Recipe(output, RDItems.UPGRADED_HEALTH_FRAGMENT.asItem(), RDItems.UPGRADED_HEALTH.asItem());
        shaped(RecipeCategory.MISC, RDItems.UPGRADED_HEALTH_FRAGMENT, 2)
                .pattern(" X ")
                .pattern("X#X")
                .pattern(" X ")
                .define('X', RDBlocks.POWER_BLOCK)
                .define('#', RDItems.UPGRADED_HEALTH_FRAGMENT)
                .unlockedBy("has_health_fragment", has(RDItems.UPGRADED_HEALTH_FRAGMENT))
                .save(output, getSimpleRecipeName(RDItems.UPGRADED_HEALTH_FRAGMENT) + "_copy");

        // Bomb
        offer1To4Recipe(output, RDItems.BOMB.asItem(), RDItems.BOMB_FRAGMENT.asItem());
        offer4To1Recipe(output, RDItems.BOMB_FRAGMENT.asItem(), RDItems.BOMB.asItem());
        shaped(RecipeCategory.MISC, RDItems.BOMB_FRAGMENT, 2)
                .pattern(" X ")
                .pattern("X#X")
                .pattern(" X ")
                .define('X', RDBlocks.POINT_BLOCK)
                .define('#', RDItems.BOMB_FRAGMENT)
                .unlockedBy("has_bomb_fragment", has(RDItems.BOMB_FRAGMENT))
                .save(output, getSimpleRecipeName(RDItems.BOMB_FRAGMENT) + "_copy");

        // 保留弹幕形状图纸的配方 ID，兼容旧配方解锁记录。
        shaped(RecipeCategory.MISC, RDItems.DANMAKU_SHAPE_CREATOR)
                .pattern("RRR")
                .pattern("R#R")
                .pattern("RRR")
                .define('R', RDItems.POWER)
                .define('#', Items.WRITABLE_BOOK)
                .unlockedBy("has_power", has(RDItems.POWER))
                .save(output, ReverieDreams.id("danmaku_recipe_creator").toString());

        // 空白角色卡
        shaped(RecipeCategory.MISC, RDItems.ROLE_CARD)
                .pattern(" R ")
                .pattern("R#R")
                .pattern(" R ")
                .define('R', Items.REDSTONE)
                .define('#', Items.PAPER)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(output, getSimpleRecipeName(RDItems.ROLE_CARD));
    }

    public void buildTrajectoryTemplates() {
        this.trajectoryTemplate(PlayerTrajectoryType.RAMP_SHOT, Items.FEATHER, RDItems.POWER);
        this.trajectoryTemplate(PlayerTrajectoryType.LOB_SHOT, Items.SLIME_BALL, RDItems.POWER);
        this.trajectoryTemplate(PlayerTrajectoryType.BEAT_BURST, Items.COPPER_INGOT, Items.REDSTONE, RDItems.POWER);
        this.trajectoryTemplate(PlayerTrajectoryType.RANGE_CONVERGENCE, Items.IRON_NUGGET, Items.QUARTZ, RDItems.POWER);
    }

    private void trajectoryTemplate(PlayerTrajectoryType type, ItemLike material, ItemLike... additional) {
        var builder = this.shapeless(RecipeCategory.COMBAT, DanmakuTemplates.createItemStackTemplate(type.id()))
                .requires(Items.PAPER).requires(material)
                .group("danmaku_trajectory_template")
                .unlockedBy("has_power", this.has(RDItems.POWER));
        for (ItemLike ingredient : additional) {
            builder.requires(ingredient);
        }
        builder.save(this.output, "reverie_dreams:danmaku_trajectory/" + type.id().getPath());
    }

    public void buildWorkBlock() {
        // 弹幕工作台
        shaped(RecipeCategory.DECORATIONS, RDBlocks.DANMAKU_CRAFTING_TABLE)
                .pattern("XXX")
                .pattern("X#X")
                .pattern("XXX")
                .define('X', Items.REDSTONE)
                .define('#', Items.CRAFTING_TABLE)
                .unlockedBy("has_redstone", has(Items.REDSTONE))
                .save(output, getSimpleRecipeName(RDBlocks.DANMAKU_CRAFTING_TABLE));

        // 幻想乡祭坛
        shaped(RecipeCategory.DECORATIONS, RDBlocks.GENSOKYO_ALTAR)
                .pattern("X")
                .pattern("#")
                .define('X', Items.EMERALD_BLOCK)
                .define('#', Items.ENCHANTING_TABLE)
                .unlockedBy("has_emerald", has(Items.EMERALD_BLOCK))
                .save(output, getSimpleRecipeName(RDBlocks.GENSOKYO_ALTAR));

        // 强化台
        shaped(RecipeCategory.DECORATIONS, RDBlocks.STRENGTH_TABLE)
                .pattern("XXX")
                .pattern("X#X")
                .pattern("XXX")
                .define('X', RDItems.SILVER_INGOT)
                .define('#', Items.ENCHANTING_TABLE)
                .unlockedBy("has_silver", has(RDItems.SILVER_INGOT))
                .save(output, getSimpleRecipeName(RDBlocks.STRENGTH_TABLE));
    }

    public void buildOrb() {
        // 宝玉 / 宝玉块
        offerIngotToBlockRecipe(output, RDItems.RED_ORB.asItem(), RDBlocks.RED_ORB_BLOCK.asItem());
        offerBlockToIngotRecipe(output, RDBlocks.RED_ORB_BLOCK.asItem(), RDItems.RED_ORB.asItem());

        offerIngotToBlockRecipe(output, RDItems.YELLOW_ORB.asItem(), RDBlocks.YELLOW_ORB_BLOCK.asItem());
        offerBlockToIngotRecipe(output, RDBlocks.YELLOW_ORB_BLOCK.asItem(), RDItems.YELLOW_ORB.asItem());

        offerIngotToBlockRecipe(output, RDItems.BLUE_ORB.asItem(), RDBlocks.BLUE_ORB_BLOCK.asItem());
        offerBlockToIngotRecipe(output, RDBlocks.BLUE_ORB_BLOCK.asItem(), RDItems.BLUE_ORB.asItem());

        offerIngotToBlockRecipe(output, RDItems.GREEN_ORB.asItem(), RDBlocks.GREEN_ORB_BLOCK.asItem());
        offerBlockToIngotRecipe(output, RDBlocks.GREEN_ORB_BLOCK.asItem(), RDItems.GREEN_ORB.asItem());

        offerIngotToBlockRecipe(output, RDItems.PURPLE_ORB.asItem(), RDBlocks.PURPLE_ORB_BLOCK.asItem());
        offerBlockToIngotRecipe(output, RDBlocks.PURPLE_ORB_BLOCK.asItem(), RDItems.PURPLE_ORB.asItem());

    }

    public void buildSilver() {
        // 银武器/工具
        offerSwordRecipe(output, RDItems.SILVER_SWORD.asItem(), RDItems.SILVER_INGOT.asItem());
        offerPickaxeRecipe(output, RDItems.SILVER_PICKAXE.asItem(), RDItems.SILVER_INGOT.asItem());
        offerAxeRecipe(output, RDItems.SILVER_AXE.asItem(), RDItems.SILVER_INGOT.asItem());
        offerShovelRecipe(output, RDItems.SILVER_SHOVEL.asItem(), RDItems.SILVER_INGOT.asItem());
        offerHoeRecipe(output, RDItems.SILVER_HOE.asItem(), RDItems.SILVER_INGOT.asItem());
        offerSpearRecipe(output, RDItems.SILVER_SPEAR.asItem(), RDItems.SILVER_INGOT.asItem());

        // 银盔甲
        offerHelmetRecipe(output, RDItems.SILVER_HELMET.asItem(), RDItems.SILVER_INGOT.asItem());
        offerChestplateRecipe(output, RDItems.SILVER_CHESTPLATE.asItem(), RDItems.SILVER_INGOT.asItem());
        offerLeggingsRecipe(output, RDItems.SILVER_LEGGINGS.asItem(), RDItems.SILVER_INGOT.asItem());
        offerBootsRecipe(output, RDItems.SILVER_BOOTS.asItem(), RDItems.SILVER_INGOT.asItem());

        // 银粒 / 锭 / 块
        offerIngotToBlockRecipe(output, RDItems.SILVER_NUGGET.asItem(), RDItems.SILVER_INGOT.asItem());
        offerBlockToIngotRecipe(output, RDItems.SILVER_INGOT.asItem(), RDItems.SILVER_NUGGET.asItem());
        offerIngotToBlockRecipe(output, RDItems.SILVER_INGOT.asItem(), RDBlocks.SILVER_BLOCK.asItem());
        offerBlockToIngotRecipe(output, RDBlocks.SILVER_BLOCK.asItem(), RDItems.SILVER_INGOT.asItem());

        shaped(RecipeCategory.DECORATIONS, RDBlocks.SILVER_CHEST_BLOCK.chestBlock())
                .pattern("XXX")
                .pattern("X#X")
                .pattern("XXX")
                .define('X', RDItems.SILVER_INGOT)
                .define('#', Items.CHEST)
                .unlockedBy("has_silver", has(RDItems.SILVER_INGOT))
                .save(output, getSimpleRecipeName(RDBlocks.SILVER_CHEST_BLOCK.chestBlock()));

        // 烧银矿
        oreSmelting(SILVER, RecipeCategory.MISC, CookingBookCategory.BLOCKS, RDItems.SILVER_INGOT, 0.7F, 250, "silver_ingot");
        oreBlasting(SILVER, RecipeCategory.MISC, CookingBookCategory.BLOCKS, RDItems.SILVER_INGOT, 0.7F, 250, "silver_ingot");

        oreSmelting(MOON_IRON, RecipeCategory.MISC, CookingBookCategory.BLOCKS, Items.IRON_INGOT, 0.7F, 250, "iron_ingot");
        oreBlasting(MOON_IRON, RecipeCategory.MISC, CookingBookCategory.BLOCKS, Items.IRON_INGOT, 0.7F, 250, "iron_ingot");

        oreSmelting(MOON_GOLD, RecipeCategory.MISC, CookingBookCategory.BLOCKS, Items.GOLD_INGOT, 0.7F, 250, "gold_ingot");
        oreBlasting(MOON_GOLD, RecipeCategory.MISC, CookingBookCategory.BLOCKS, Items.GOLD_INGOT, 0.7F, 250, "gold_ingot");

        oreSmelting(MOON_DIAMOND, RecipeCategory.MISC, CookingBookCategory.BLOCKS, Items.DIAMOND, 0.7F, 250, "diamond");
        oreBlasting(MOON_DIAMOND, RecipeCategory.MISC, CookingBookCategory.BLOCKS, Items.DIAMOND, 0.7F, 250, "diamond");

        oreSmelting(MOON_QUARTZ, RecipeCategory.MISC, CookingBookCategory.BLOCKS, Items.QUARTZ, 0.7F, 250, "quartz");
        oreBlasting(MOON_QUARTZ, RecipeCategory.MISC, CookingBookCategory.BLOCKS, Items.QUARTZ, 0.7F, 250, "quartz");

    }

    public void buildMaid() {
        Map<Item, Item> itemItemMap = new HashMap<>(
                Map.of(
                        RDItems.SILVER_HELMET.asItem(), RDItems.MAID_HAIRBAND.asItem(),
                        RDItems.SILVER_CHESTPLATE.asItem(), RDItems.MAID_UPPER_SKIRT.asItem(),
                        RDItems.SILVER_LEGGINGS.asItem(), RDItems.MAID_LOWER_SKIRT.asItem(),
                        RDItems.SILVER_BOOTS.asItem(), RDItems.MAID_SHOE.asItem()
                )
        );
        for (Map.Entry<Item, Item> itemItemEntry : itemItemMap.entrySet()) {
            Item left = itemItemEntry.getKey();
            Item right = itemItemEntry.getValue();
            shaped(RecipeCategory.REDSTONE, right)
                    .pattern("XXX")
                    .pattern("X#X")
                    .pattern("XXX")
                    .define('X', ItemTags.WOOL)
                    .define('#', left)
                    .unlockedBy("has_wool", has(ItemTags.WOOL))
                    .save(output, getSimpleRecipeName(right));
        }
    }

    public void buildMagicIce() {
        oreSmelting(List.of(RDBlocks.MAGIC_ICE_BLOCK.asItem()), RecipeCategory.MISC, CookingBookCategory.BLOCKS, RDItems.ICE_SCALES, 0.7F, 140, "silver_ingot");
        oreBlasting(List.of(RDBlocks.MAGIC_ICE_BLOCK.asItem()), RecipeCategory.MISC, CookingBookCategory.BLOCKS, RDItems.ICE_SCALES, 0.7F, 70, "silver_ingot");
        // 魔法冰
        shaped(RecipeCategory.DECORATIONS, RDBlocks.MAGIC_ICE_BLOCK, 8)
                .pattern("XXX")
                .pattern("X#X")
                .pattern("XXX")
                .define('#', RDItems.POWER)
                .define('X', Items.ICE)
                .unlockedBy("has_ice", has(Items.ICE))
                .save(output, getSimpleRecipeName(RDBlocks.MAGIC_ICE_BLOCK));

        // 冰武器/工具
        offerSwordRecipe(output, RDItems.MAGIC_ICE_SWORD.asItem(), RDItems.ICE_SCALES.asItem());
        offerPickaxeRecipe(output, RDItems.MAGIC_ICE_PICKAXE.asItem(), RDItems.ICE_SCALES.asItem());
        offerAxeRecipe(output, RDItems.MAGIC_ICE_AXE.asItem(), RDItems.ICE_SCALES.asItem());
        offerShovelRecipe(output, RDItems.MAGIC_ICE_SHOVEL.asItem(), RDItems.ICE_SCALES.asItem());
        offerHoeRecipe(output, RDItems.MAGIC_ICE_HOE.asItem(), RDItems.ICE_SCALES.asItem());
        offerSpearRecipe(output, RDItems.MAGIC_ICE_SPEAR.asItem(), RDItems.ICE_SCALES.asItem());

        // 冰盔甲
        offerHelmetRecipe(output, RDItems.MAGIC_ICE_HELMET.asItem(), RDBlocks.MAGIC_ICE_BLOCK.asItem());
        offerChestplateRecipe(output, RDItems.MAGIC_ICE_CHESTPLATE.asItem(), RDBlocks.MAGIC_ICE_BLOCK.asItem());
        offerLeggingsRecipe(output, RDItems.MAGIC_ICE_LEGGINGS.asItem(), RDBlocks.MAGIC_ICE_BLOCK.asItem());
        offerBootsRecipe(output, RDItems.MAGIC_ICE_BOOTS.asItem(), RDBlocks.MAGIC_ICE_BLOCK.asItem());

    }

    public void buildDream() {
        shaped(RecipeCategory.TOOLS, RDItems.TENGU_CHARM)
                .pattern("F F").pattern(" C ").pattern(" R ")
                .define('F', Items.FEATHER).define('R', Items.RED_WOOL)
                .define('C', RDItems.DREAM_CRYSTAL_FRAGMENT.asItem())
                .unlockedBy("has_dream_crystal_fragment", has(RDItems.DREAM_CRYSTAL_FRAGMENT.asItem()))
                .save(output, getSimpleRecipeName(RDItems.TENGU_CHARM));
        shaped(RecipeCategory.TOOLS, RDItems.GRAZE_BELL)
                .pattern(" S ").pattern("GCG").pattern(" P ")
                .define('S', Items.STRING).define('G', Items.GOLD_INGOT).define('P', RDItems.POINT.asItem())
                .define('C', RDItems.DREAM_CRYSTAL_FRAGMENT.asItem())
                .unlockedBy("has_dream_crystal_fragment", has(RDItems.DREAM_CRYSTAL_FRAGMENT.asItem()))
                .save(output, getSimpleRecipeName(RDItems.GRAZE_BELL));
        shaped(RecipeCategory.TOOLS, RDItems.HAKUREI_RIBBON)
                .pattern("W W")
                .pattern("RCR")
                .pattern("F F")
                .define('W', Items.WHITE_WOOL)
                .define('R', Items.RED_WOOL)
                .define('C', RDItems.DREAM_CRYSTAL_FRAGMENT.asItem())
                .define('F', Items.FEATHER)
                .unlockedBy("has_dream_crystal_fragment", has(RDItems.DREAM_CRYSTAL_FRAGMENT.asItem()))
                .save(output, getSimpleRecipeName(RDItems.HAKUREI_RIBBON));

        // 梦境水晶武器/工具
        offerSwordRecipe(output, RDItems.DREAM_SWORD.asItem(), RDItems.DREAM_CRYSTAL_FRAGMENT.asItem());
        shaped(RecipeCategory.TOOLS, RDItems.DREAM_PICKAXE)
                .pattern("XXX")
                .pattern(" C ")
                .pattern(" # ")
                .define('X', RDItems.DREAM_CRYSTAL_FRAGMENT.asItem())
                .define('C', RDItems.NIGHTMARE_CRYSTAL.asItem())
                .define('#', Items.STICK)
                .unlockedBy("has_nightmare_crystal", has(RDItems.NIGHTMARE_CRYSTAL.asItem()))
                .save(output, getSimpleRecipeName(RDItems.DREAM_PICKAXE));
        offerAxeRecipe(output, RDItems.DREAM_AXE.asItem(), RDItems.DREAM_CRYSTAL_FRAGMENT.asItem());
        offerShovelRecipe(output, RDItems.DREAM_SHOVEL.asItem(), RDItems.DREAM_CRYSTAL_FRAGMENT.asItem());
        offerHoeRecipe(output, RDItems.DREAM_HOE.asItem(), RDItems.DREAM_CRYSTAL_FRAGMENT.asItem());
        offerSpearRecipe(output, RDItems.DREAM_SPEAR.asItem(), RDItems.DREAM_CRYSTAL_FRAGMENT.asItem());

        // 梦境水晶盔甲
        offerHelmetRecipe(output, RDItems.DREAM_HELMET.asItem(), RDItems.DREAM_CRYSTAL_FRAGMENT.asItem());
        offerChestplateRecipe(output, RDItems.DREAM_CHESTPLATE.asItem(), RDItems.DREAM_CRYSTAL_FRAGMENT.asItem());
        offerLeggingsRecipe(output, RDItems.DREAM_LEGGINGS.asItem(), RDItems.DREAM_CRYSTAL_FRAGMENT.asItem());
        offerBootsRecipe(output, RDItems.DREAM_BOOTS.asItem(), RDItems.DREAM_CRYSTAL_FRAGMENT.asItem());

        // 防水衣
        shaped(RecipeCategory.MISC, RDItems.WATERPROOF_LEATHER)
                .define('X', Items.LEATHER)
                .define('Y', Items.TURTLE_SCUTE)
                .define('R', Items.REDSTONE)
                .define('E', Items.HONEYCOMB)
                .unlockedBy("has_leather", has(Items.LEATHER))
                .pattern("RYR")
                .pattern("RXR")
                .pattern("RER")
                .save(output);
        offerHelmetRecipe(output, RDItems.WATER_PROOF_HAT.asItem(), RDItems.WATERPROOF_LEATHER.asItem());
        offerChestplateRecipe(output, RDItems.WATER_PROOF_CLOTHING.asItem(), RDItems.WATERPROOF_LEATHER.asItem());
        offerLeggingsRecipe(output, RDItems.WATER_PROOF_LEGGINGS.asItem(), RDItems.WATERPROOF_LEATHER.asItem());
        offerBootsRecipe(output, RDItems.WATER_PROOF_BOOTS.asItem(), RDItems.WATERPROOF_LEATHER.asItem());

        // 烧梦境水晶矿
        oreSmelting(DREAM, RecipeCategory.MISC, CookingBookCategory.BLOCKS, RDItems.DREAM_CRYSTAL_FRAGMENT, 0.7F, 250, "dream_ingot");
        oreBlasting(DREAM, RecipeCategory.MISC, CookingBookCategory.BLOCKS, RDItems.DREAM_CRYSTAL_FRAGMENT, 0.7F, 250, "dream_ingot");

    }

    public void buildMusicBlock() {
        // 音乐盒
        shaped(RecipeCategory.REDSTONE, RDBlocks.MUSIC_BLOCK)
                .pattern("XXX")
                .pattern("X#X")
                .pattern("XXX")
                .define('X', Items.EMERALD)
                .define('#', Items.NOTE_BLOCK)
                .unlockedBy("has_emerald", has(Items.EMERALD))
                .save(output, getSimpleRecipeName(RDBlocks.MUSIC_BLOCK));
        // 小提琴
        shaped(RecipeCategory.TOOLS, RDItems.VIOLIN)
                .pattern(" X ")
                .pattern("XYX")
                .pattern("X#X")
                .define('X', Items.SPRUCE_PLANKS)
                .define('Y', Items.STRING)
                .define('#', RDBlocks.MUSIC_BLOCK)
                .unlockedBy("has_music_block", has(RDBlocks.MUSIC_BLOCK))
                .save(output, getSimpleRecipeName(RDItems.VIOLIN));
        // 键盘
        shaped(RecipeCategory.TOOLS, RDItems.KEYBOARD)
                .pattern("XYX")
                .pattern("YXY")
                .pattern("Z#W")
                .define('X', Items.BLACK_WOOL)
                .define('Y', Items.HEAVY_WEIGHTED_PRESSURE_PLATE)
                .define('Z', Items.STONE_BUTTON)
                .define('W', Items.REDSTONE)
                .define('#', RDBlocks.MUSIC_BLOCK)
                .unlockedBy("has_music_block", has(RDBlocks.MUSIC_BLOCK))
                .save(output, getSimpleRecipeName(RDItems.KEYBOARD));
        // 小号
        shaped(RecipeCategory.TOOLS, RDItems.TRUMPET)
                .pattern("XXX")
                .pattern("XY#")
                .pattern("ZYX")
                .define('X', Items.GOLD_INGOT)
                .define('Y', Items.STONE_BUTTON)
                .define('Z', Items.REDSTONE)
                .define('#', RDBlocks.MUSIC_BLOCK)
                .unlockedBy("has_music_block", has(RDBlocks.MUSIC_BLOCK))
                .save(output, getSimpleRecipeName(RDItems.TRUMPET));
    }
}
