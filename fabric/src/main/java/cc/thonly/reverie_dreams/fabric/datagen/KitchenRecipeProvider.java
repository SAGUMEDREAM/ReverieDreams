package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractRecipeTypeProvider;
import cc.thonly.reverie_dreams.recipe.RecipeManager;
import cc.thonly.reverie_dreams.recipe.entry.KitchenRecipe;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;

import java.util.concurrent.CompletableFuture;

public class KitchenRecipeProvider extends AbstractRecipeTypeProvider {
    private final Factory<KitchenRecipe> factory = this.getOrCreateFactory(RecipeManager.KITCHEN_TYPE, KitchenRecipe.class);

    public KitchenRecipeProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> future) {
        super(output, future);
    }

    @Override
    public void configured(HolderLookup.Provider provider) {
        new KitchenRecipeDefinitions(this.factory).register();
    }

    @Override
    public String getName() {
        return "Kitchen Recipe Provider";
    }
}
