package cc.thonly.reverie_dreams.recipe.view;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.item.danmaku.DanmakuItem;
import cc.thonly.reverie_dreams.item.weapon.WeaponMaintenance;
import cc.thonly.reverie_dreams.recipe.entry.StrengthTableRecipe;
import cc.thonly.reverie_dreams.recipe.type.DanmakuStrengthening;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTemplates;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Examples supply inputs only. The same evaluator handles previews and real transactions. */
public final class StrengthTableExamples {
    private final StrengthTableRecipeType type;
    private final Map<Identifier, StrengthTableRecipe> recipes = new TreeMap<>();

    private StrengthTableExamples(StrengthTableRecipeType type) {
        this.type = type;
    }

    public static Map<Identifier, StrengthTableRecipe> create(StrengthTableRecipeType type) {
        var examples = new StrengthTableExamples(type);
        var templates = DanmakuTemplates.getRegistryItemStackView();
        ItemStack sample = ItemStack.EMPTY;
        for (Item item : BuiltInRegistries.ITEM) {
            if (!(item instanceof DanmakuItem ammo) || ammo.type() == null || ammo.type().isDeleteFromList()) continue;
            var fresh = item.getDefaultInstance();
            examples.add(fresh, RDItems.SPEED_FEATHER.createStack());
            for (var path : DanmakuStrengthening.values()) {
                var subject = fresh;
                for (int rank = 1; rank <= path.stat.limit; rank++) {
                    subject = examples.add(subject, path.material(rank), "rank_" + rank);
                    if (subject.isEmpty()) break;
                    if (path == DanmakuStrengthening.POWER && rank == 3) {
                        examples.add(worn(subject), RDItems.DANMAKU_CORE.createStack());
                    }
                }
            }
            boolean cleared = false;
            for (var template : templates.entrySet()) {
                var applied = examples.add(fresh, template.getValue().create(), part(template.getKey()));
                if (!cleared && !applied.isEmpty()) {
                    cleared = !examples.add(applied, new ItemStack(Items.MILK_BUCKET)).isEmpty();
                }
            }
            if (!ammo.baseProperties().infinite()) {
                examples.refills(worn(fresh), "");
                examples.binding(Items.IRON_SWORD, worn(fresh));
                if (sample.isEmpty()) sample = worn(fresh);
            }
        }
        for (Item item : BuiltInRegistries.ITEM) {
            if (!WeaponMaintenance.canRepair(item)) continue;
            var weapon = worn(item.getDefaultInstance());
            WeaponMaintenance.materials(weapon).forEach(material -> examples.add(weapon, material.getDefaultInstance()));
            // One representative round per supported weapon avoids a weapon × ammunition cross product.
            if (!sample.isEmpty()) examples.binding(item, sample);
        }
        return new LinkedHashMap<>(examples.recipes);
    }

    private void binding(Item host, ItemStack ammo) {
        var bound = add(host.getDefaultInstance(), ammo);
        if (bound.isEmpty()) return;
        String variant = part(BuiltInRegistries.ITEM.getKey(ammo.getItem()));
        refills(bound, variant);
        add(bound, new ItemStack(Items.SHEARS), variant);
    }

    private void refills(ItemStack subject, String variant) {
        add(subject, RDItems.POWER.createStack(), variant);
        add(subject, RDBlocks.POWER_BLOCK.createStack(), variant);
    }

    private static ItemStack worn(ItemStack stack) {
        var copy = stack.copy();
        copy.setDamageValue(Math.max(1, copy.getMaxDamage() / 2));
        return copy;
    }

    private static String part(Identifier id) {
        return id.getNamespace() + "/" + id.getPath().length() + "/" + id.getPath();
    }

    private ItemStack add(ItemStack subject, ItemStack material) {
        return add(subject, material, "");
    }

    private ItemStack add(ItemStack subject, ItemStack material, String variant) {
        var main = new IngredientStack(subject);
        var off = new IngredientStack(material);
        var upgrade = type.evaluateUpgrade(main, off);
        if (upgrade.status() != StrengthTableRecipeType.UpgradeStatus.READY) return ItemStack.EMPTY;
        var id = ReverieDreams.id("strength_table/" + upgrade.fee().name().toLowerCase(Locale.ROOT)
                + "/" + part(BuiltInRegistries.ITEM.getKey(subject.getItem()))
                + "/" + part(BuiltInRegistries.ITEM.getKey(material.getItem()))
                + (variant.isEmpty() ? "" : "/" + variant));
        var recipe = new StrengthTableRecipe(main, off, upgrade.output());
        recipe.setVirtual(true);
        recipe.setId(id);
        if (recipes.putIfAbsent(id, recipe) != null) throw new IllegalStateException("Duplicate example " + id);
        return upgrade.output().build();
    }
}
