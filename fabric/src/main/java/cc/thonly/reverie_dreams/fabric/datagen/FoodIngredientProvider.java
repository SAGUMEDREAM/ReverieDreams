package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractFoodIngredientProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;

import java.util.concurrent.CompletableFuture;

public class FoodIngredientProvider extends AbstractFoodIngredientProvider {
    public FoodIngredientProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> future) {
        super(output, future);
    }

    @Override
    protected void configured(HolderLookup.Provider provider) {
        IngredientFoodProperties.register(this::createFactory);
        CuisineFoodProperties.register(this::createFactory);
    }

    @Override
    public String getName() {
        return "Ingredient";
    }
}
