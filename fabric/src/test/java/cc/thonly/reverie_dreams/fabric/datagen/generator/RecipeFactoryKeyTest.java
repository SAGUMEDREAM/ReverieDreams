package cc.thonly.reverie_dreams.fabric.datagen.generator;

import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.recipe.BaseRecipe;
import cc.thonly.reverie_dreams.recipe.BaseRecipeType;
import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RecipeFactoryKeyTest {
    private BaseRecipeType<BaseRecipe> type(String name) {
        return new BaseRecipeType<>() {
            @Override public void reload(ResourceManager manager) {}
            @Override public void bootstrap() {}
            @Override public List<BaseRecipe> getMatches(List<IngredientStack> inputs) { return List.of(); }
            @Override public Boolean isMatch(IngredientStack a, IngredientStack b) { return false; }
            @Override public Codec<BaseRecipe> getCodec() { return null; }
            @Override public String getTypeId() { return name; }
            @Override public Identifier getId() { return Identifier.parse("test:" + name); }
        };
    }

    private BaseRecipe recipe() { return new BaseRecipe() { @Override public IngredientStack getOutput() { return null; } }; }

    @Test void addonNamespacesAndNestedKeysSurviveRegistrationAndLookup() {
        var type = type("sample");
        var factory = new AbstractRecipeTypeProvider.Factory<>(type, BaseRecipe.class);
        var nested = type.createKey(Identifier.parse("addon:food/soup"));
        var flat = type.createKey(Identifier.parse("addon:food-soup"));
        var first = recipe(); var second = recipe();
        factory.register(nested, first).register(flat, second);
        assertSame(first, type.getRecipeByKey(nested));
        assertSame(second, type.getRecipeByKey(flat));
        assertThrows(IllegalArgumentException.class, () -> factory.register(nested, recipe()));
        assertThrows(IllegalArgumentException.class, () -> factory.register(Identifier.parse("addon:food/soup"), recipe()));
        assertSame(first, type.getRecipeByKey(nested));
    }

    @Test void aKeyFromAnotherCustomRecipeDomainIsRejectedBeforeRegistration() {
        var type = type("sample");
        var factory = new AbstractRecipeTypeProvider.Factory<>(type, BaseRecipe.class);
        var foreign = type("other").createKey(Identifier.parse("addon:food/soup"));
        assertThrows(IllegalArgumentException.class, () -> factory.register(foreign, recipe()));
        assertEquals(0, type.size());
    }
}
