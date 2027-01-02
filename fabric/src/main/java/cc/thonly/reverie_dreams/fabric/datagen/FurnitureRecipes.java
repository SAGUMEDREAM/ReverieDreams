package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.block.bundle.DecorativeBlockBundle;
import cc.thonly.reverie_dreams.block.bundle.WoodBundle;
import cc.thonly.reverie_dreams.registry.content.RDEnchantments;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDWoolBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.BlockFamily;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

public final class FurnitureRecipes extends AbstractRecipeDefinitions {
    public FurnitureRecipes(HolderLookup.Provider registries, RecipeOutput output) { super(registries, output); }

    @Override
    public void buildRecipes() {
        buildTablesAndTrading();
        buildStorageAndPantry();
        buildDecorativeBlock();
    }

    void buildTablesAndTrading() {
        // 桌子
        shaped(RecipeCategory.MISC, RDBlocks.TABLE)
                .pattern("###")
                .pattern("A A")
                .pattern("X X")
                .define('#', ItemTags.PLANKS)
                .define('A', ItemTags.WOODEN_SLABS)
                .define('X', Items.STICK)
                .unlockedBy("has_stick", has(Items.STICK))
                .save(output, getSimpleRecipeName(RDBlocks.TABLE));
        // 椅子
        shaped(RecipeCategory.MISC, RDBlocks.CHAIR)
                .pattern("###")
                .pattern("# #")
                .define('#', ItemTags.WOODEN_SLABS)
                .unlockedBy("has_slab", has(ItemTags.WOODEN_SLABS))
                .save(output, getSimpleRecipeName(RDBlocks.CHAIR));
        // 酿酒桶
        shaped(RecipeCategory.DECORATIONS, RDBlocks.BREWING_BARREL)
                .pattern("# #")
                .pattern("#C#")
                .pattern("# #")
                .define('#', ItemTags.WOODEN_SLABS)
                .define('C', Items.BARREL)
                .unlockedBy("has_barrel", has(Items.BARREL))
                .save(output, getSimpleRecipeName(RDBlocks.BREWING_BARREL));
        // 支票
        shaped(RecipeCategory.TOOLS, RDItems.CHEQUE)
                .pattern("  G")
                .pattern("## ")
                .pattern("## ")
                .define('#', Items.PAPER)
                .define('G', RDItems.GOLD_COIN)
                .unlockedBy("has_gold_coin", has(RDItems.GOLD_COIN))
                .save(output, getSimpleRecipeName(RDItems.CHEQUE));
    }

    void buildStorageAndPantry() {
        // 橱柜
        shaped(RecipeCategory.DECORATIONS, RDBlocks.CUPBOARD)
                .pattern("###")
                .pattern("#C#")
                .pattern("#G#")
                .define('#', ItemTags.WOODEN_SLABS)
                .define('C', Items.CHEST)
                .define('G', Items.GLASS)
                .unlockedBy("has_chest", has(Items.CHEST))
                .save(output, getSimpleRecipeName(RDBlocks.CUPBOARD));
        // 制冰机
        shaped(RecipeCategory.DECORATIONS, RDBlocks.ICE_MAKING_MACHINE)
                .pattern("ICI")
                .pattern("IBI")
                .pattern("CWC")
                .define('I', Items.IRON_INGOT)
                .define('C', Items.COPPER_INGOT)
                .define('B', Items.BLUE_ICE)
                .define('W', Items.BUCKET)
                .unlockedBy("has_iron", has(Items.IRON_INGOT))
                .save(output, getSimpleRecipeName(RDBlocks.ICE_MAKING_MACHINE));

        slabBuilder(RecipeCategory.BUILDING_BLOCKS, RDBlocks.DIRT_PATH_SLAB.asItem(), Ingredient.of(Items.DIRT))
                .unlockedBy("has_dirt", has(Items.DIRT))
                .save(output);

        for (RDWoolBlocks.Family wool : RDWoolBlocks.FAMILIES) {
            Ingredient material = Ingredient.of(wool.wool());
            slabBuilder(RecipeCategory.BUILDING_BLOCKS, wool.slab(), material)
                    .group("woolen_slab")
                    .unlockedBy("has_wool", has(wool.wool()))
                    .save(output);
            stairBuilder(wool.stairs(), material)
                    .group("woolen_stairs")
                    .unlockedBy("has_wool", has(wool.wool()))
                    .save(output);
        }
        this.buildWoodBundle(RDWoodBlocks.SPIRITUAL_BUNDLE);
        this.buildWoodBundle(RDWoodBlocks.LEMON_BUNDLE);
        this.buildWoodBundle(RDWoodBlocks.GINKGO_BUNDLE);
        this.buildWoodBundle(RDWoodBlocks.PEACH_BUNDLE);
        this.buildWoodBundle(RDWoodBlocks.IROHA_MAPLE_BUNDLE);
        this.buildWoodBundle(RDWoodBlocks.ITAYA_MAPLE_BUNDLE);
        this.buildWoodBundle(RDWoodBlocks.HAUCHIWA_MAPLE_BUNDLE);
        shapeless(RecipeCategory.BUILDING_BLOCKS, RDWoodBlocks.SPIRITUAL_BUNDLE.strippedLog())
                .requires(RDWoodBlocks.BLESSED_SPIRITUAL_LOG)
                .unlockedBy("has_blessed_spiritual_log", has(RDWoodBlocks.BLESSED_SPIRITUAL_LOG))
                .save(output, "cutting_" + getSimpleRecipeName(RDWoodBlocks.BLESSED_SPIRITUAL_LOG));
        shaped(RecipeCategory.BUILDING_BLOCKS, RDWoodBlocks.BLESSED_SPIRITUAL_LOG, 1)
                .pattern("Y")
                .pattern("X")
                .define('Y', Items.PAPER)
                .define('X', RDWoodBlocks.SPIRITUAL_BUNDLE.strippedLog())
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(output, getSimpleRecipeName(RDWoodBlocks.BLESSED_SPIRITUAL_LOG));
        // 附魔桃子
        HolderLookup.RegistryLookup<Enchantment> enchantmentRegistryLookup = this.registries.lookupOrThrow(Registries.ENCHANTMENT);
        Holder.Reference<Enchantment> powerful = enchantmentRegistryLookup.getOrThrow(RDEnchantments.POWERFUL);
        ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        enchantments.upgrade(powerful, 1);
        ItemStackTemplate peachStack = new ItemStackTemplate(RDIngredientItems.PEACH.asItem(),
                DataComponentPatch.builder().set(DataComponents.ENCHANTMENTS, enchantments.toImmutable()).build());
        shapedItemStack(RecipeCategory.MISC, peachStack)
                .pattern("XXX")
                .pattern("X#X")
                .pattern("XXX")
                .define('X', Items.GOLD_NUGGET)
                .define('#', RDIngredientItems.PEACH)
                .unlockedBy("has_gold_nugget", has(Items.GOLD_NUGGET))
                .save(output, getSimpleRecipeName(RDIngredientItems.PEACH));
        // 鲜花
        shaped(RecipeCategory.FOOD, RDIngredientItems.FLOWERS, 4)
                .pattern("XXX")
                .pattern("X X")
                .pattern("XXX")
                .define('X', ItemTags.FLOWERS)
                .unlockedBy("has_flowers", has(ItemTags.FLOWERS))
                .save(output, getSimpleRecipeName(RDIngredientItems.FLOWERS));
        // 盐
        shaped(RecipeCategory.FOOD, RDIngredientItems.BLACK_SALT, 9)
                .pattern("X")
                .define('X', RDBlocks.BLACK_SALT_BLOCK)
                .unlockedBy("has_salt_block", has(RDBlocks.BLACK_SALT_BLOCK))
                .save(output, getSimpleRecipeName(RDIngredientItems.BLACK_SALT));
        shaped(RecipeCategory.FOOD, RDBlocks.BLACK_SALT_BLOCK, 1)
                .pattern("XXX")
                .pattern("XXX")
                .pattern("XXX")
                .define('X', RDIngredientItems.BLACK_SALT)
                .unlockedBy("has_salt", has(RDIngredientItems.BLACK_SALT))
                .save(output, getSimpleRecipeName(RDBlocks.BLACK_SALT_BLOCK));
    }

    public void buildWoodBundle(WoodBundle creator) {
        HolderGetter<Item> itemImpl = this.registries.lookupOrThrow(Registries.ITEM);
        Block log = creator.log().asBlock();
        Block wood = creator.wood().asBlock();
        Block strippedLog = creator.strippedLog().asBlock();
        Block strippedWood = creator.strippedWood().asBlock();
        Block planks = creator.planks().asBlock();
        Block stair = creator.stairs().asBlock();
        Block slab = creator.slab().asBlock();
        Block door = creator.door().asBlock();
        Block trapdoor = creator.trapdoor().asBlock();
        Block fence = creator.fence().asBlock();
        Block fenceGate = creator.fenceGate().asBlock();
        Block button = creator.button().asBlock();
        Block pressurePlate = creator.pressurePlate().asBlock();

        BlockFamily family = new BlockFamily.Builder(planks)
                .stairs(stair)
                .slab(slab)
                .fence(fence)
                .fenceGate(fenceGate)
                .button(button)
                .pressurePlate(pressurePlate)
                .door(door)
                .trapdoor(trapdoor)
                .getFamily();
        generateRecipes(family, FeatureFlagSet.of());
        woodFromLogs(wood, log);
        woodFromLogs(strippedWood, strippedLog);

        // 原木 -> 木板（shapeless）
        ShapelessRecipeBuilder.shapeless(itemImpl, RecipeCategory.DECORATIONS, planks, 4)
                              .requires(log)
                              .group("planks")
                              .unlockedBy("has_log", has(log))
                              .save(output, getConversionRecipeName(planks, log));

        ShapelessRecipeBuilder.shapeless(itemImpl, RecipeCategory.DECORATIONS, planks, 4)
                              .requires(wood)
                              .group("planks")
                              .unlockedBy("has_wood", has(wood))
                              .save(output, getConversionRecipeName(planks, wood));

        // 去皮木 -> 木板（shapeless）
        ShapelessRecipeBuilder.shapeless(itemImpl, RecipeCategory.DECORATIONS, planks, 4)
                              .requires(strippedLog)
                              .group("planks")
                              .unlockedBy("has_log", has(strippedLog))
                              .save(output, getConversionRecipeName(planks, strippedLog));

        ShapelessRecipeBuilder.shapeless(itemImpl, RecipeCategory.DECORATIONS, planks, 4)
                              .requires(strippedWood)
                              .group("planks")
                              .unlockedBy("has_wood", has(strippedWood))
                              .save(output, getConversionRecipeName(planks, strippedWood));

        // 木板 -> 楼梯
        stairBuilder(stair, Ingredient.of(planks))
                .unlockedBy("has_planks", has(planks))
                .save(output);

        // 木板 -> 台阶
        slabBuilder(RecipeCategory.DECORATIONS, slab, Ingredient.of(planks))
                .unlockedBy("has_planks", has(planks))
                .save(output);

        // 木板 + 棍子 -> 栅栏
        fenceBuilder(fence, Ingredient.of(planks))
                .unlockedBy("has_planks", has(planks))
                .save(output);

        // 木板 + 棍子 -> 栅栏门
        fenceGateBuilder(fenceGate, Ingredient.of(planks))
                .unlockedBy("has_planks", has(planks))
                .save(output);

        // 木板 -> 活板门
        trapdoorBuilder(trapdoor, Ingredient.of(planks))
                .unlockedBy("has_planks", has(planks))
                .save(output);

        // 木板 -> 门
        doorBuilder(door, Ingredient.of(planks))
                .unlockedBy("has_planks", has(planks))
                .save(output);

        // 木板 -> 按钮
        buttonBuilder(button, Ingredient.of(planks)).
                group("wooden_button")
                .unlockedBy("has_planks", has(planks))
                .save(output);

        // 木板 -> 压力板
        pressurePlate(pressurePlate, planks);
    }

    public void buildDecorativeBlock() {
        this.offerDecorativeBlockBundleRecipe(RDBlocks.ICE_SCALES, RDItems.ICE_SCALES, 3);
        this.offerDecorativeBlockBundleRecipe(RDBlocks.DREAM_STONE, RDBlocks.DREAM_STONE.block(), 2);
        this.offerDecorativeBlockBundleRecipe(RDBlocks.DREAM_STONE_BRICK, RDBlocks.DREAM_STONE_BRICK.block(), 2);
        this.offerDecorativeBlockBundleRecipe(RDBlocks.MOON_STONE, RDBlocks.MOON_STONE.block(), 2);
        this.offerDecorativeBlockBundleRecipe(RDBlocks.MOON_STONE_BRICK, RDBlocks.MOON_STONE_BRICK.block(), 2);
        this.shaped(RecipeCategory.BUILDING_BLOCKS, RDBlocks.CLOUDSTONE_BRICKS, 4)
                .define('#', RDBlocks.CLOUDSTONE)
                .pattern("##").pattern("##")
                .unlockedBy(getHasName(RDBlocks.CLOUDSTONE), this.has(RDBlocks.CLOUDSTONE))
                .save(this.output);
        this.stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, RDBlocks.CLOUDSTONE_BRICKS, RDBlocks.CLOUDSTONE);
    }

    private void offerDecorativeBlockBundleRecipe(DecorativeBlockBundle bundle, ItemLike material, int batchSize) {
        Identifier id = BuiltInRegistries.ITEM.getKey(material.asItem());
        ItemLike start = bundle.base() == null ? material : bundle.base();
        if (start != bundle.block()) {
            this.shaped(RecipeCategory.DECORATIONS, bundle.block(), batchSize)
                .pattern("XX")
                .pattern("XX")
                .define('X', start)
                .unlockedBy("has_" + id.getPath(), this.has(start))
                .save(this.output, RecipeProvider.getSimpleRecipeName(bundle.block()));
        }
        this.shaped(RecipeCategory.BUILDING_BLOCKS, bundle.slab(), batchSize * 3)
            .define('#', material).pattern("###")
            .unlockedBy(getHasName(material), this.has(material))
            .save(this.output);
        this.stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, bundle.slab(), bundle.block(), 2);
        this.shaped(RecipeCategory.BUILDING_BLOCKS, bundle.stair(), batchSize * 2)
            .define('#', material).pattern("#  ").pattern("## ").pattern("###")
            .unlockedBy("has_" + id.getPath(), this.has(material))
            .save(this.output, RecipeProvider.getSimpleRecipeName(bundle.stair()));
        this.stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, bundle.stair(), bundle.block());
        this.shaped(RecipeCategory.BUILDING_BLOCKS, bundle.wall(), batchSize * 3)
            .define('#', material).pattern("###").pattern("###")
            .unlockedBy(getHasName(material), this.has(material))
            .save(this.output);
    }
}
