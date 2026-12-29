package cc.thonly.reverie_dreams.recipe.entry;

import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.recipe.BaseRecipe;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType;
import cc.thonly.reverie_dreams.recipe.view.StrengthTableExamples;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.*;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor(access = AccessLevel.PUBLIC)
@Builder(toBuilder = true)
public class StrengthTableRecipe extends BaseRecipe {
    public static final Codec<StrengthTableRecipe> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    IngredientStack.CODEC.fieldOf("main_item").forGetter(StrengthTableRecipe::getMainItem),
                    IngredientStack.CODEC.fieldOf("off_item").forGetter(StrengthTableRecipe::getOffItem),
                    IngredientStack.CODEC.fieldOf("output").forGetter(StrengthTableRecipe::getOutput)
            ).apply(instance, StrengthTableRecipe::new)
    );
    private final IngredientStack mainItem;
    private final IngredientStack offItem;
    private final IngredientStack output;

    @Override
    public IngredientStack getOutput() {
        return this.output.copy();
    }

    public static List<StrengthTableRecipe> createRecipeList() {
        var type = StrengthTableRecipeType.getInstance();
        // Client viewers may ask before the first recipe sync.
        var recipes = type.values();
        return recipes.isEmpty() && net.minecraft.world.item.Items.IRON_SWORD.builtInRegistryHolder().areComponentsBound()
                ? List.copyOf(StrengthTableExamples.create(type).values()) : recipes;
    }
}
