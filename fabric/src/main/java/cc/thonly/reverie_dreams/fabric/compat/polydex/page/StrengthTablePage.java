package cc.thonly.reverie_dreams.fabric.compat.polydex.page;

import cc.thonly.reverie_dreams.recipe.view.StrengthTablePreview;
import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.recipe.entry.StrengthTableRecipe;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDGuiPlaceholderItems;
import eu.pb4.polydex.api.v1.recipe.PageBuilder;
import eu.pb4.polydex.api.v1.recipe.PolydexCategory;
import eu.pb4.polydex.api.v1.recipe.PolydexEntry;
import eu.pb4.polydex.api.v1.recipe.PolydexIngredient;
import eu.pb4.polydex.api.v1.recipe.PolydexPage;
import eu.pb4.polydex.api.v1.recipe.PolydexStack;
import eu.pb4.sgui.api.elements.GuiElementBuilder;
import lombok.Getter;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@Getter
public class StrengthTablePage implements PolydexPage {
    public static final Identifier id = ReverieDreams.id("recipe/strength_table");
    public static final PolydexCategory CATEGORY = PolydexCategory.of(id);
    private static final Component TEXTURE = Component.empty();
    public static final ItemStack ICON = new GuiElementBuilder(RDBlocks.STRENGTH_TABLE.asItem()).setName(Component.translatable(id.toLanguageKey())).asStack();
    public final Identifier key;
    public final StrengthTableRecipe value;
    private final List<PolydexIngredient<?>> ingredients;
    private final PolydexStack<?> output;
    private final PolydexStack<?> returned;

    public StrengthTablePage(Identifier key, StrengthTableRecipe value) {
        this.key = key.withPrefix("recipe/");
        this.value = value;
        List<PolydexIngredient<?>> list = new ArrayList<>();

        for (var x : List.of(value.getMainItem(), value.getOffItem())) {
            if (x.isEmpty()) continue;
            list.add(PolydexIngredient.of(Ingredient.of(x.getItem()), x.getCount()));
        }
        this.ingredients = list;
        this.output = PolydexStack.of(this.value.getOutput().build());
        var extra = StrengthTablePreview.of(value, false).returned();
        this.returned = extra.isEmpty() ? null : PolydexStack.of(extra);
    }

    @Override
    public Identifier identifier() {
        return key;
    }

    @Override
    public ItemStack typeIcon(ServerPlayer serverPlayerEntity) {
        return ICON;
    }

    @Override
    public ItemStack entryIcon(@Nullable PolydexEntry polydexEntry, ServerPlayer serverPlayerEntity) {
        return this.value.getOutput().build();
    }

    @Override
    public void createPage(@Nullable PolydexEntry polydexEntry, ServerPlayer serverPlayerEntity, PageBuilder layout) {
        var preview = StrengthTablePreview.of(value, serverPlayerEntity.clientInformation().language().startsWith("zh"));
        layout.set(1, 2, value.getMainItem().build());
        layout.set(2, 2, value.getOffItem().build());
        layout.set(4, 2, RDGuiPlaceholderItems.PROGRESS_TO_RESULT.createStack());
        layout.set(6, 2, value.getOutput().build());
        if (!preview.returned().isEmpty()) layout.set(7, 2, preview.returned());
        if (!preview.costIcon().isEmpty()) layout.set(4, 1, preview.costIcon());
    }

    @Override
    public List<PolydexIngredient<?>> ingredients() {
        return this.getIngredients();
    }

    @Override
    public List<PolydexCategory> categories() {
        return List.of(CATEGORY);
    }

    @Override
    public boolean isOwner(MinecraftServer minecraftServer, PolydexEntry polydexEntry) {
        return polydexEntry.isPartOf(output) || (returned != null && polydexEntry.isPartOf(returned));
    }
}
