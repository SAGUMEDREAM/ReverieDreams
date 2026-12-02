package cc.thonly.reverie_dreams.registry.content;

import cc.thonly.reverie_dreams.registry.BuiltInBiRegistryProviders;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

@SuppressWarnings("deprecation")
public record ItemColor(Holder<Item> dyeItem, Long color, Map<Class<?>, Map<Identifier, ?>> values) {
    public static final ItemColor WHITE = registerItemColor(Items.WHITE_DYE.builtInRegistryHolder(), 16777215L);
    public static final ItemColor ORANGE = registerItemColor(Items.ORANGE_DYE.builtInRegistryHolder(), 16749605L);
    public static final ItemColor MAGENTA = registerItemColor(Items.MAGENTA_DYE.builtInRegistryHolder(), 15082670L);
    public static final ItemColor LIGHT_BLUE = registerItemColor(Items.LIGHT_BLUE_DYE.builtInRegistryHolder(), 2067967L);
    public static final ItemColor YELLOW = registerItemColor(Items.YELLOW_DYE.builtInRegistryHolder(), 16776998L);
    public static final ItemColor LIME = registerItemColor(Items.LIME_DYE.builtInRegistryHolder(), 14352166L);
    public static final ItemColor PINK = registerItemColor(Items.PINK_DYE.builtInRegistryHolder(), 16724365L);
    public static final ItemColor GRAY = registerItemColor(Items.GRAY_DYE.builtInRegistryHolder(), 10197915L);
    public static final ItemColor LIGHT_GRAY = registerItemColor(Items.LIGHT_GRAY_DYE.builtInRegistryHolder(), 7434609L);
    public static final ItemColor CYAN = registerItemColor(Items.CYAN_DYE.builtInRegistryHolder(), 1099519L);
    public static final ItemColor PURPLE = registerItemColor(Items.PURPLE_DYE.builtInRegistryHolder(), 16721620L);
    public static final ItemColor BLUE = registerItemColor(Items.BLUE_DYE.builtInRegistryHolder(), 526591L);
    public static final ItemColor BROWN = registerItemColor(Items.BROWN_DYE.builtInRegistryHolder(), 10495744L);
    public static final ItemColor GREEN = registerItemColor(Items.GREEN_DYE.builtInRegistryHolder(), 3473204L);
    public static final ItemColor RED = registerItemColor(Items.RED_DYE.builtInRegistryHolder(), 16724273L);
    public static final ItemColor BLACK = registerItemColor(Items.BLACK_DYE.builtInRegistryHolder(), 2500134L);

    public static void bootstrap() {
        // Calling this method initializes the dye constants; ItemColor.class alone does not.
    }

    public ItemColor(Holder<Item> item, Long color) {
        this(item, color, new ConcurrentHashMap<>(8));
    }

    // Registered views are mutable metadata, not part of a color's registry identity.
    @Override
    public boolean equals(Object other) {
        return other instanceof ItemColor itemColor && this.dyeItem.equals(itemColor.dyeItem);
    }

    @Override
    public int hashCode() {
        return this.dyeItem.hashCode();
    }

    public ItemStack color(Item item) {
        ItemStack itemStack = item.getDefaultInstance();
        return this.color(itemStack);
    }

    public ItemStack color(ItemStack itemStack) {
        itemStack.set(DataComponents.DYED_COLOR, new DyedItemColor(this.color().intValue()));
        return itemStack;
    }

    public static ItemColor registerItemColor(Holder<Item> item, Long value) {
        return BuiltInBiRegistryProviders.register(BuiltInBiRegistryProviders.ITEM_COLOR, item, new ItemColor(item, value));
    }

    public static ItemColor fromDyeColor(DyeColor color) {
        Objects.requireNonNull(color, "color");
        Holder<Item> dye = BuiltInRegistries.ITEM.get(Identifier.withDefaultNamespace(color.getName() + "_dye"))
                .orElseThrow(() -> new IllegalArgumentException("Missing dye for " + color));
        return Objects.requireNonNull(BuiltInBiRegistryProviders.ITEM_COLOR.get(dye), "Unregistered dye color: " + color);
    }

    @SuppressWarnings("unchecked")
    public <T> Registrar<T> view(Class<T> type) {
        Objects.requireNonNull(type, "type");
        Map<Identifier, T> entries = (Map<Identifier, T>) this.values.computeIfAbsent(type, _ -> new ConcurrentHashMap<>());
        return new RegistrarImpl<>(type, this.color, entries);
    }

    static class RegistrarImpl<ITEM> implements Registrar<ITEM> {
        private final Class<ITEM> type;
        private final Long color;
        private final Map<Identifier, ITEM> values;

        public RegistrarImpl(Class<ITEM> type, Long color, Map<Identifier, ITEM> values) {
            this.type = type;
            this.color = color;
            this.values = values;
        }

        @Override
        public ITEM register(Identifier key, ITEM value) {
            Objects.requireNonNull(key, "key");
            ITEM checked = this.type.cast(Objects.requireNonNull(value, "value"));
            if (this.values.putIfAbsent(key, checked) != null) {
                throw new IllegalStateException("Duplicate color entry: " + key + " for " + this.type.getName());
            }
            return checked;
        }

        @Override
        public ITEM get(Identifier key) {
            return this.values.get(Objects.requireNonNull(key, "key"));
        }

        @Override
        public ITEM getOrCreate(Identifier key, Supplier<? extends ITEM> factory) {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(factory, "factory");
            return this.values.computeIfAbsent(key,
                    _ -> this.type.cast(Objects.requireNonNull(factory.get(), "factory result")));
        }

        @Override
        public Long color() {
            return this.color;
        }

        @Override
        public Class<ITEM> getType() {
            return this.type;
        }
    }

    public interface Registrar<T> {
        T register(Identifier key, T value);

        @Nullable T get(Identifier key);

        T getOrCreate(Identifier key, Supplier<? extends T> factory);

        Long color();

        Class<T> getType();
    }
}
