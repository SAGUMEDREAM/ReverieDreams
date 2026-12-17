package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractRecipeTypeProvider;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.recipe.RecipeManager;
import cc.thonly.reverie_dreams.recipe.entry.WorkshopProcessRecipe;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDWorkshopItems;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.concurrent.CompletableFuture;

/** Uses the same format and typed recipe domains as datapack reload and recipe sync. */
public final class WorkshopRecipeProvider extends AbstractRecipeTypeProvider {
    public static final TagKey<Item> FRESH_HERBS = TagKey.create(Registries.ITEM, ReverieDreams.id("workshop_fresh_herbs"));
    private final Factory<WorkshopProcessRecipe> grinding = getOrCreateFactory(RecipeManager.GRINDING, WorkshopProcessRecipe.class);
    private final Factory<WorkshopProcessRecipe> milling = getOrCreateFactory(RecipeManager.MILLING, WorkshopProcessRecipe.class);
    private final Factory<WorkshopProcessRecipe> drying = getOrCreateFactory(RecipeManager.HERB_DRYING, WorkshopProcessRecipe.class);

    public WorkshopRecipeProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    public void configured(HolderLookup.Provider lookup) {
        milling.register(milling.getRecipeType().createKey(ReverieDreams.id("soybean")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(RDIngredientItems.SOYBEAN.asItem()).toString(), IngredientStack.of(RDIngredientItems.SOY_MILK.asItem(), 1), 8));
        milling.register(milling.getRecipeType().createKey(ReverieDreams.id("wheat")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.WHEAT.asItem()).toString(), IngredientStack.of(RDIngredientItems.FLOUR.asItem(), 1), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("poppy")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.POPPY.asItem()).toString(), IngredientStack.of(Items.RED_DYE.asItem(), 2), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("dandelion")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.DANDELION.asItem()).toString(), IngredientStack.of(Items.YELLOW_DYE.asItem(), 2), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("blue_orchid")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.BLUE_ORCHID.asItem()).toString(), IngredientStack.of(Items.LIGHT_BLUE_DYE.asItem(), 2), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("allium")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.ALLIUM.asItem()).toString(), IngredientStack.of(Items.MAGENTA_DYE.asItem(), 2), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("azure_bluet")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.AZURE_BLUET.asItem()).toString(), IngredientStack.of(Items.LIGHT_GRAY_DYE.asItem(), 2), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("red_tulip")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.RED_TULIP.asItem()).toString(), IngredientStack.of(Items.RED_DYE.asItem(), 2), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("orange_tulip")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.ORANGE_TULIP.asItem()).toString(), IngredientStack.of(Items.ORANGE_DYE.asItem(), 2), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("white_tulip")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.WHITE_TULIP.asItem()).toString(), IngredientStack.of(Items.LIGHT_GRAY_DYE.asItem(), 2), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("pink_tulip")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.PINK_TULIP.asItem()).toString(), IngredientStack.of(Items.PINK_DYE.asItem(), 2), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("oxeye_daisy")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.OXEYE_DAISY.asItem()).toString(), IngredientStack.of(Items.LIGHT_GRAY_DYE.asItem(), 2), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("cornflower")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.CORNFLOWER.asItem()).toString(), IngredientStack.of(Items.BLUE_DYE.asItem(), 2), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("lily_of_the_valley")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.LILY_OF_THE_VALLEY.asItem()).toString(), IngredientStack.of(Items.WHITE_DYE.asItem(), 2), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("wither_rose")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.WITHER_ROSE.asItem()).toString(), IngredientStack.of(Items.BLACK_DYE.asItem(), 2), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("torchflower")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.TORCHFLOWER.asItem()).toString(), IngredientStack.of(Items.ORANGE_DYE.asItem(), 2), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("sunflower")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.SUNFLOWER.asItem()).toString(), IngredientStack.of(Items.YELLOW_DYE.asItem(), 3), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("lilac")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.LILAC.asItem()).toString(), IngredientStack.of(Items.MAGENTA_DYE.asItem(), 3), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("rose_bush")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.ROSE_BUSH.asItem()).toString(), IngredientStack.of(Items.RED_DYE.asItem(), 3), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("peony")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.PEONY.asItem()).toString(), IngredientStack.of(Items.PINK_DYE.asItem(), 3), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("blaze_rod")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.BLAZE_ROD.asItem()).toString(), IngredientStack.of(Items.BLAZE_POWDER.asItem(), 3), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("bone")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(Items.BONE.asItem()).toString(), IngredientStack.of(Items.BONE_MEAL.asItem(), 4), 8));
        grinding.register(grinding.getRecipeType().createKey(ReverieDreams.id("dried_herbs")),
                new WorkshopProcessRecipe(BuiltInRegistries.ITEM.getKey(RDWorkshopItems.DRIED_HERBS.asItem()).toString(), IngredientStack.of(RDWorkshopItems.HERBAL_POWDER.asItem(), 2), 8));
        drying.register(drying.getRecipeType().createKey(ReverieDreams.id("herbs")),
                new WorkshopProcessRecipe("#" + FRESH_HERBS.location(), IngredientStack.of(RDWorkshopItems.DRIED_HERBS.asItem(), 1), 1200));
    }

    @Override
    public String getName() { return "Workshop processing recipes"; }
}
