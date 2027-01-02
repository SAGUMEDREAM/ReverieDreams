package cc.thonly.reverie_dreams.recipe;

import cc.thonly.reverie_dreams.item.IngredientStack;
import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.ResourceManager;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RecipeKeyTest {
    private final BaseRecipeType<BaseRecipe> type = new BaseRecipeType<>() {
        @Override public void reload(ResourceManager manager) {}
        @Override public void bootstrap() {}
        @Override public List<BaseRecipe> getMatches(List<IngredientStack> inputs) { return List.of(); }
        @Override public Boolean isMatch(IngredientStack a, IngredientStack b) { return false; }
        @Override public Codec<BaseRecipe> getCodec() { return null; }
        @Override public String getTypeId() { return "sample"; }
        @Override public Identifier getId() { return Identifier.parse("test:sample"); }
    };

    @Test void typedKeysKeepNamespacesAndHierarchicalPathsDistinct() {
        var nested = type.createKey(Identifier.parse("addon:food/soup"));
        var flat = type.createKey(Identifier.parse("addon:food-soup"));
        assertNotEquals(nested, flat);
        BaseRecipe recipe = new BaseRecipe() { @Override public IngredientStack getOutput() { return null; } };
        type.add(nested.identifier(), recipe);
        assertSame(recipe, type.getRecipeByKey(nested));
        assertNull(type.getRecipeByKey(flat));
        assertEquals(Identifier.parse("addon:food-soup"), type.normalizeRecipeId(nested.identifier()));
    }

    @Test void wrongRecipeDomainFailsBeforeLookup() {
        var foreignDomain = ResourceKey.<BaseRecipe>createRegistryKey(Identifier.parse("test:other"));
        assertThrows(IllegalArgumentException.class, () -> type.getRecipeByKey(ResourceKey.create(foreignDomain, Identifier.parse("addon:food/soup"))));
    }
}
