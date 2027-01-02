package cc.thonly.reverie_dreams.recipe.type;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.item.ItemComparatorView;
import cc.thonly.reverie_dreams.recipe.BaseRecipeType;
import cc.thonly.reverie_dreams.recipe.entry.BrewingBarrelRecipe;
import com.mojang.serialization.Codec;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.ArrayList;
import java.util.List;
import cc.thonly.reverie_dreams.recipe.RecipeResourceLoader;

@Slf4j
public class BrewingBarrelRecipeType extends BaseRecipeType<BrewingBarrelRecipe> {
    private static BrewingBarrelRecipeType INSTANCE;

    public BrewingBarrelRecipeType() {
        INSTANCE = this;
    }

    public static synchronized BrewingBarrelRecipeType getInstance() {
        return INSTANCE;
    }

    @Override
    public void bootstrap() {

    }

    @Override
    public List<BrewingBarrelRecipe> getMatches(List<IngredientStack> stackList) {
        List<BrewingBarrelRecipe> recipeList = new ArrayList<>();

        for (BrewingBarrelRecipe recipe : this.registries.values()) {
            List<IngredientStack> materials = recipe.getMaterials();

            if (materials.size() > stackList.size()) {
                continue;
            }

            boolean matched = true;

            for (int i = 0; i < materials.size(); i++) {
                ItemComparatorView material = ItemComparatorView.of(materials.get(i));
                ItemComparatorView input = ItemComparatorView.of(stackList.get(i));

                if (!material.matches(input)) {
                    matched = false;
                    break;
                }
            }

            if (matched) {
                recipeList.add(recipe);
            }
        }

        recipeList.sort((a, b) -> Integer.compare(
                b.getMaterials().size(),
                a.getMaterials().size()
        ));

        return recipeList;
    }

    @Override
    public Boolean isMatch(IngredientStack input, IngredientStack recipe) {
        return false;
    }

    @Override
    public void reload(ResourceManager manager) {
        RecipeResourceLoader.load(manager, this.getTypeId() + "_recipe",
                id -> true, this.getCodec(), this::add);
    }

    @Override
    public Codec<BrewingBarrelRecipe> getCodec() {
        return BrewingBarrelRecipe.CODEC;
    }

    @Override
    public String getTypeId() {
        return "barrel";
    }

    @Override
    public Identifier getId() {
        return ReverieDreams.id(this.getTypeId());
    }
}
