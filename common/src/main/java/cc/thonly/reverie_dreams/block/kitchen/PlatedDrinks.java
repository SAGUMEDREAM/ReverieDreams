package cc.thonly.reverie_dreams.block.kitchen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import net.minecraft.resources.Identifier;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** A display model is applied only to a temporary stack, never to stored contents. */
public final class PlatedDrinks {
    private PlatedDrinks() {}

    public static final Map<Identifier, Identifier> MODELS;

    static {
        Map<Identifier, Identifier> models = new LinkedHashMap<>();
        for (var drink : RDBeverageItems.BEVERAGE_ITEMS) {
            Identifier id = drink.unwrapKey().orElseThrow().identifier();
            if (id.getNamespace().equals(ReverieDreams.MOD_ID))
                models.put(id, id.withPrefix("plated_drink/"));
        }
        for (String name : new String[]{"glass_bottle", "potion", "milk_bucket", "bucket"})
            models.put(Identifier.withDefaultNamespace(name), ReverieDreams.id("plated_drink/minecraft/" + name));
        MODELS = Collections.unmodifiableMap(models);
    }
}
