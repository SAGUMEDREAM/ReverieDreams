package cc.thonly.reverie_dreams.registry;

import cc.thonly.reverie_dreams.registry.content.ItemColor;
import cc.thonly.reverie_dreams.registry.impl.CustomRegistryProvider;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

import java.util.Map;

@SuppressWarnings("unchecked")
public class BuiltInBiRegistryProviders {
    public static final Map<Identifier, CustomRegistryProvider<?, ?>> ROOT = new Object2ObjectLinkedOpenHashMap<>();
    public static final CustomRegistryProvider<Holder<Item>, ItemColor> ITEM_COLOR = (CustomRegistryProvider<Holder<Item>, ItemColor>) (Object) CustomRegistryProvider.createRegistrar(Identifier.parse("item_color"), Holder.class, ItemColor.class);

    public static void bootstrap() {
        ItemColor.bootstrap();
    }

    public static <K, V> V register(CustomRegistryProvider<K, V> registry, K key, V value) {
        registry.add(key, value);
        return value;
    }

}
