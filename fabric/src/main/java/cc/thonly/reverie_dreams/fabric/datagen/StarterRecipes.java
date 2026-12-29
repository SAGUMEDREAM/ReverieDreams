package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDMedicineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDWorkshopItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

public final class StarterRecipes extends AbstractRecipeDefinitions {
    public StarterRecipes(HolderLookup.Provider registries, RecipeOutput output) { super(registries, output); }

    @Override
    public void buildRecipes() {
        buildStarterRecipes();
        buildMedicines();
        buildUtilityItemRecipes();
    }

    public void buildStarterRecipes() {
        shaped(RecipeCategory.MISC, RDBlocks.RECORD_PLAYER).pattern(" I ").pattern("BNB").pattern("PPP")
                .define('I', Items.IRON_INGOT).define('B', Items.BLACK_DYE).define('N', Items.NOTE_BLOCK).define('P', ItemTags.PLANKS)
                .unlockedBy("has_note_block", has(Items.NOTE_BLOCK)).save(output, getSimpleRecipeName(RDBlocks.RECORD_PLAYER));
        shaped(RecipeCategory.TOOLS, RDItems.LUNAR_LANDER).pattern(" I ").pattern("IPI").pattern("CFC")
                .define('I', Items.IRON_BLOCK).define('P', RDItems.LANDER_PLANS)
                .define('C', Items.COPPER_BLOCK).define('F', Items.BLAST_FURNACE)
                .unlockedBy("has_plans", has(RDItems.LANDER_PLANS)).save(output, getSimpleRecipeName(RDItems.LUNAR_LANDER));
        shaped(RecipeCategory.MISC, RDItems.LUNAR_POWER_CELL).pattern("IRI").pattern("RQR").pattern("IRI")
                .define('I', Items.IRON_INGOT).define('R', Items.REDSTONE).define('Q', Items.QUARTZ)
                .unlockedBy("has_redstone", has(Items.REDSTONE)).save(output, getSimpleRecipeName(RDItems.LUNAR_POWER_CELL));
        shaped(RecipeCategory.MISC, RDItems.LUNAR_SIGNAL_COIL).pattern("CCC").pattern("CIC").pattern("CCC")
                .define('C', Items.COPPER_INGOT).define('I', Items.IRON_INGOT)
                .unlockedBy("has_copper", has(Items.COPPER_INGOT)).save(output, getSimpleRecipeName(RDItems.LUNAR_SIGNAL_COIL));
        shaped(RecipeCategory.MISC, RDItems.LUNAR_SIGNAL_CRYSTAL, 2).pattern(" Q ").pattern("QIQ").pattern(" Q ")
                .define('Q', Items.QUARTZ).define('I', Items.IRON_INGOT)
                .unlockedBy("has_quartz", has(Items.QUARTZ)).save(output, getSimpleRecipeName(RDItems.LUNAR_SIGNAL_CRYSTAL));
        // 入门书
        shaped(RecipeCategory.MISC, RDItems.GUIDEBOOK)
                .pattern("XXX")
                .pattern("X#X")
                .pattern("XXX")
                .define('X', RDItems.POWER)
                .define('#', Items.BOOK)
                .unlockedBy("has_diamond", has(Items.DIAMOND))
                .save(output, getSimpleRecipeName(RDItems.GUIDEBOOK));

        shaped(RecipeCategory.TOOLS, RDItems.GENSOKYO_COMPASS)
                .pattern(" P ")
                .pattern("PCP")
                .pattern(" P ")
                .define('P', RDItems.POWER)
                .define('C', Items.COMPASS)
                .unlockedBy("has_compass", has(Items.COMPASS))
                .save(output);

        // Point / 块
        offerIngotToBlockRecipe(output, RDItems.POINT.asItem(), RDBlocks.POINT_BLOCK.asItem());
        offerBlockToIngotRecipe(output, RDBlocks.POINT_BLOCK.asItem(), RDItems.POINT.asItem());

        // Power / 块
        offerIngotToBlockRecipe(output, RDItems.POWER.asItem(), RDBlocks.POWER_BLOCK.asItem());
        offerBlockToIngotRecipe(output, RDBlocks.POWER_BLOCK.asItem(), RDItems.POWER.asItem());

        // 速度羽毛
        shaped(RecipeCategory.DECORATIONS, RDItems.SPEED_FEATHER)
                .pattern("XXX")
                .pattern("X#X")
                .pattern("XXX")
                .define('X', Items.FEATHER)
                .define('#', Items.DIAMOND)
                .unlockedBy("has_diamond", has(Items.DIAMOND))
                .save(output, getSimpleRecipeName(RDItems.SPEED_FEATHER));

        // 梦境枕头
        shaped(RecipeCategory.DECORATIONS, RDItems.DREAM_PILLOW)
                .pattern("XXX")
                .pattern("Y#Y")
                .define('X', Items.PINK_WOOL)
                .define('Y', Items.GOLD_INGOT)
                .define('#', Items.EMERALD)
                .unlockedBy("has_emerald", has(Items.EMERALD))
                .save(output, getSimpleRecipeName(RDItems.DREAM_PILLOW));

        shaped(RecipeCategory.TOOLS, RDItems.DREAM_MIRROR)
                .pattern(" C ")
                .pattern("CGC")
                .pattern(" D ")
                .define('C', Items.COPPER_INGOT)
                .define('G', Items.GLASS_PANE)
                .define('D', RDItems.DREAM_CRYSTAL_FRAGMENT.asItem())
                .unlockedBy("has_dream_crystal", has(RDItems.DREAM_CRYSTAL_FRAGMENT.asItem()))
                .save(output, getSimpleRecipeName(RDItems.DREAM_MIRROR));
        shapeless(RecipeCategory.MISC, RDItems.DREAM_COCOON.asItem(), 2)
                .requires(Items.WHITE_WOOL).requires(Items.STRING).requires(RDItems.DREAM_CRYSTAL_FRAGMENT.asItem())
                .unlockedBy("has_dream_crystal", has(RDItems.DREAM_CRYSTAL_FRAGMENT.asItem()))
                .save(output);
        shaped(RecipeCategory.TOOLS, RDItems.DREAM_SPOOL)
                .pattern(" S ")
                .pattern("TDT")
                .pattern(" S ")
                .define('S', Items.STICK)
                .define('T', Items.STRING)
                .define('D', RDItems.DREAM_CRYSTAL_FRAGMENT.asItem())
                .unlockedBy("has_dream_crystal", has(RDItems.DREAM_CRYSTAL_FRAGMENT.asItem()))
                .save(output, getSimpleRecipeName(RDItems.DREAM_SPOOL));
        shapeless(RecipeCategory.DECORATIONS, RDBlocks.FOOTSTEP_MOSS.asItem(), 4)
                .requires(Items.MOSS_CARPET).requires(RDItems.DREAM_CRYSTAL_FRAGMENT.asItem())
                .unlockedBy("has_dream_crystal", has(RDItems.DREAM_CRYSTAL_FRAGMENT.asItem()))
                .save(output);
    }

    public void buildMedicines() {
        var herbs = RDWorkshopItems.DRIED_HERBS;
        var powder = RDWorkshopItems.HERBAL_POWDER;
        shapeless(RecipeCategory.MISC, RDMedicineItems.HERBAL_SALVE.asItem(), 2)
                .requires(powder.asItem())
                .requires(Items.SLIME_BALL)
                .unlockedBy("has_herbal_powder", has(powder.asItem()))
                .save(output);
        shapeless(RecipeCategory.MISC, RDMedicineItems.ANTIDOTE_POWDER.asItem(), 2)
                .requires(powder.asItem())
                .requires(Items.CHARCOAL)
                .unlockedBy("has_herbal_powder", has(powder.asItem()))
                .save(output);
        shapeless(RecipeCategory.MISC, RDMedicineItems.CLARITY_PILL.asItem(), 2)
                .requires(powder.asItem())
                .requires(Items.AMETHYST_SHARD)
                .unlockedBy("has_herbal_powder", has(powder.asItem()))
                .save(output);
        shapeless(RecipeCategory.MISC, RDMedicineItems.WARMING_MEDICINE.asItem(), 2)
                .requires(herbs.asItem())
                .requires(Items.BLAZE_POWDER)
                .unlockedBy("has_dried_herbs", has(herbs.asItem()))
                .save(output);
        shapeless(RecipeCategory.MISC, RDMedicineItems.COOLING_SALVE.asItem(), 2)
                .requires(powder.asItem())
                .requires(Items.CLAY_BALL)
                .requires(Items.KELP)
                .unlockedBy("has_herbal_powder", has(powder.asItem()))
                .save(output);
        shapeless(RecipeCategory.MISC, RDMedicineItems.DIVING_PILL.asItem(), 2)
                .requires(powder.asItem())
                .requires(herbs.asItem())
                .requires(Items.KELP)
                .unlockedBy("has_herbal_powder", has(powder.asItem()))
                .save(output);
    }

    public void buildUtilityItemRecipes() {
        // 魔理沙的帽子
        shaped(RecipeCategory.DECORATIONS, RDBlocks.MARISA_HAT_BLOCK)
                .pattern(" X ")
                .pattern("X#X")
                .pattern("XYX")
                .define('X', Items.WHITE_WOOL)
                .define('Y', Items.LEATHER)
                .define('#', Items.BLACK_WOOL)
                .unlockedBy("has_diamond", has(Items.DIAMOND))
                .save(output, getSimpleRecipeName(RDBlocks.MARISA_HAT_BLOCK));

        // 塞钱箱
        shaped(RecipeCategory.MISC, RDBlocks.CASH_BOX_BLOCK)
                .pattern("YYY")
                .pattern("X#X")
                .pattern("YYY")
                .define('X', RDWoodBlocks.SPIRITUAL_BUNDLE.planks())
                .define('Y', RDWoodBlocks.SPIRITUAL_BUNDLE.slab())
                .define('#', Items.CHEST)
                .unlockedBy("has_wool", has(Items.CHEST))
                .save(output, getSimpleRecipeName(RDBlocks.CASH_BOX_BLOCK));

        // 防撞桶
        shaped(RecipeCategory.MISC, RDBlocks.ANTI_COLLISION_BARREL)
                .pattern("YXY")
                .pattern("Z#Z")
                .pattern("YXY")
                .define('X', Items.YELLOW_WOOL)
                .define('Y', Items.RED_WOOL)
                .define('Z', Items.WHITE_WOOL)
                .define('#', Items.IRON_BLOCK)
                .unlockedBy("has_iron_block", has(Items.IRON_BLOCK))
                .save(output, getSimpleRecipeName(RDBlocks.ANTI_COLLISION_BARREL));
        // 轮椅
        shaped(RecipeCategory.MISC, RDBlocks.WHEEL_CHAIR)
                .pattern("Z  ")
                .pattern("X# ")
                .pattern("YYY")
                .define('#', Items.IRON_INGOT)
                .define('X', Items.IRON_BLOCK)
                .define('Y', Items.RESIN_BRICK)
                .define('Z', Items.BLACK_WOOL)
                .unlockedBy("has_iron", has(Items.IRON_INGOT))
                .save(output, getSimpleRecipeName(RDBlocks.WHEEL_CHAIR));

        // 木板箱
        shaped(RecipeCategory.MISC, RDBlocks.WOODEN_BOX.chestBlock())
                .pattern("YZY")
                .pattern("X#X")
                .pattern("YZY")
                .define('#', Items.CHEST)
                .define('X', Items.OAK_SLAB)
                .define('Y', Items.OAK_PLANKS)
                .define('Z', Items.STICK)
                .unlockedBy("has_stick", has(Items.STICK))
                .save(output, getSimpleRecipeName(RDBlocks.WOODEN_BOX.chestBlock()));

        // Fumo销售许可
        shaped(RecipeCategory.MISC, RDItems.FUMO_LICENSE)
                .pattern("YXY")
                .pattern("X#X")
                .pattern("YXY")
                .define('X', Items.WHITE_WOOL)
                .define('Y', Items.DIAMOND)
                .define('#', Items.PAPER)
                .unlockedBy("has_wool", has(Items.WHITE_WOOL))
                .save(output, getSimpleRecipeName(RDItems.FUMO_LICENSE));

        // 烟火之星
        shaped(RecipeCategory.MISC, Items.FIREWORK_STAR)
                .pattern("###")
                .pattern("#X#")
                .pattern("###")
                .define('#', Items.GUNPOWDER)
                .define('X', Items.SAND)
                .unlockedBy("has_sand", has(Items.GUNPOWDER))
                .save(output, "rd_provided_" + getSimpleRecipeName(Items.FIREWORK_STAR));

        // 弹幕核心
        shaped(RecipeCategory.MISC, RDItems.DANMAKU_CORE)
                .pattern("XXX")
                .pattern("X#X")
                .pattern("XXX")
                .define('#', Items.FIREWORK_STAR)
                .define('X', Items.IRON_NUGGET)
                .unlockedBy("has_sand", has(Items.FIREWORK_STAR))
                .save(output, getSimpleRecipeName(RDItems.DANMAKU_CORE));

        // 空照片
        shaped(RecipeCategory.MISC, RDItems.EMPTY_PHOTO, 2)
                .pattern("YYY")
                .pattern("###")
                .pattern("XXX")
                .define('#', Items.PAPER)
                .define('Y', Items.GLASS_PANE)
                .define('X', Items.IRON_NUGGET)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(output, getSimpleRecipeName(RDItems.EMPTY_PHOTO));

        // 稻草人
        shaped(RecipeCategory.MISC, RDItems.SCARECROW)
                .pattern("#A#")
                .pattern("#X#")
                .pattern("#A#")
                .define('A', Items.REDSTONE_TORCH)
                .define('X', Items.REDSTONE)
                .define('#', Items.WHEAT)
                .unlockedBy("has_wheat", has(Items.WHEAT))
                .save(output, getSimpleRecipeName(RDItems.SCARECROW));

        // 快速食谱
        shaped(RecipeCategory.MISC, RDItems.FAST_RECIPE_BOOK)
                .pattern("FRP")
                .pattern("RXR")
                .pattern("PRP")
                .define('X', Items.BOOK)
                .define('R', Items.REDSTONE)
                .define('F', Items.FEATHER)
                .define('P', RDItems.POWER)
                .unlockedBy("has_book", has(Items.BOOK))
                .save(output, getSimpleRecipeName(RDItems.FAST_RECIPE_BOOK));
        // 魂符
        shaped(RecipeCategory.MISC, RDItems.SOUL_CARD)
                .pattern("###")
                .pattern("#X#")
                .pattern("###")
                .define('X', Items.PAPER)
                .define('#', Items.SOUL_SAND)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(output, getSimpleRecipeName(RDItems.SOUL_CARD));
        // 自定义皮肤选择器
        shaped(RecipeCategory.MISC, RDItems.CUSTOM_SKIN_SELECTOR)
                .pattern("###")
                .pattern("#X#")
                .pattern("###")
                .define('X', Items.STICK)
                .define('#', ItemTags.DYES)
                .unlockedBy("has_dye", has(ItemTags.DYES))
                .save(output, getSimpleRecipeName(RDItems.CUSTOM_SKIN_SELECTOR));
    }
}
