package cc.thonly.reverie_dreams.registry.content;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.api.item.callback.ItemEvent;
import cc.thonly.reverie_dreams.api.registry.callback.BeveragePropertiesLoaderCallback;
import cc.thonly.reverie_dreams.data.BeverageProperty;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.item.beverage.BeverageConsumeContext;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.impl.RegistryProvider;
import cc.thonly.reverie_dreams.util.item.ItemStackTemplateHelper;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import it.unimi.dsi.fastutil.Pair;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

@SuppressWarnings("Convert2MethodRef")
@Slf4j
public class BeverageProperties {
    public static final Map<Item, Set<BeverageProperty>> ITEM_CACHE = new Object2ObjectLinkedOpenHashMap<>();
    public static final Map<BeverageProperty, Set<Item>> PROPERTY_CACHE = new Object2ObjectLinkedOpenHashMap<>();
    public static final Map<Item, Integer> PRICE_CALCULATION_TABLE = new Object2ObjectOpenHashMap<>();
    public static final BeverageProperty UNDEFINED = registerForBuiltIn("undefined", () -> new BeverageProperty());
    public static final BeverageProperty ALCOHOL_FREE = registerForBuiltIn("alcohol-free", () -> new BeverageProperty());
    public static final BeverageProperty LOW_ALCOHOL = registerForBuiltIn("low_alcohol", () -> new BeverageProperty());
    public static final BeverageProperty MID_ALCOHOL = registerForBuiltIn("mid_alcohol", () -> new BeverageProperty());
    public static final BeverageProperty HIGH_ALCOHOL = registerForBuiltIn("high_alcohol", () -> new BeverageProperty());
    public static final BeverageProperty CAN_ADD_ICE = registerForBuiltIn("can_add_ice", () -> new BeverageProperty());
    public static final BeverageProperty CAN_HEATED = registerForBuiltIn("can_heated", () -> new BeverageProperty());
    public static final BeverageProperty COCKTAIL = registerForBuiltIn("cocktail", () -> new BeverageProperty());
    public static final BeverageProperty WESTERN_WINE = registerForBuiltIn("western_wine", () -> new BeverageProperty());
    public static final BeverageProperty FRUIT = registerForBuiltIn("fruit", () -> new BeverageProperty());
    public static final BeverageProperty SWEET = registerForBuiltIn("sweet", () -> new BeverageProperty());
    public static final BeverageProperty BITTER = registerForBuiltIn("bitter", () -> new BeverageProperty());
    public static final BeverageProperty SOJU = registerForBuiltIn("soju", () -> new BeverageProperty());
    public static final BeverageProperty SAKE = registerForBuiltIn("sake", () -> new BeverageProperty());
    public static final BeverageProperty PUNGENT = registerForBuiltIn("pungent", () -> new BeverageProperty());
    public static final BeverageProperty BUBBLE = registerForBuiltIn("bubble", () -> new BeverageProperty());
    public static final BeverageProperty BEER = registerForBuiltIn("beer", () -> new BeverageProperty());
    public static final BeverageProperty DIRECT_DRINKING = registerForBuiltIn("direct_drinking", () -> new BeverageProperty());
    public static final BeverageProperty LIQUEUR = registerForBuiltIn("liqueur", () -> new BeverageProperty());
    public static final BeverageProperty REFRESHING = registerForBuiltIn("refreshing", () -> new BeverageProperty());
    public static final BeverageProperty CLASSICAL = registerForBuiltIn("classical", () -> new BeverageProperty());
    public static final BeverageProperty MODERN = registerForBuiltIn("modern", () -> new BeverageProperty());

    public static void registerDefaultItemUsingProperty() {
        ItemEvent.BEVERAGE_PROPERTY_USE.register((world, user, itemStack, property, effectInstances, negativeEffectInstances) -> {
            if (world.isClientSide()) {
                return;
            }
            RandomSource random = user.getRandom();
            if (property.is(BeverageProperties.LOW_ALCOHOL)) {
                effectInstances.add(new MobEffectInstance(MobEffects.REGENERATION, 6 * 20, 0));
                negativeEffectInstances.add(new MobEffectInstance(MobEffects.NAUSEA, 3 * 20, 0));
            }

            if (property.is(BeverageProperties.MID_ALCOHOL)) {
                effectInstances.add(new MobEffectInstance(MobEffects.STRENGTH, 12 * 20, 0));
                negativeEffectInstances.add(new MobEffectInstance(MobEffects.NAUSEA, 6 * 20, 0));
                negativeEffectInstances.add(new MobEffectInstance(MobEffects.WEAKNESS, 3 * 20, 0));
            }

            if (property.is(BeverageProperties.HIGH_ALCOHOL)) {
                effectInstances.add(new MobEffectInstance(MobEffects.STRENGTH, 15 * 20, 1));
                effectInstances.add(new MobEffectInstance(MobEffects.RESISTANCE, 15 * 20, 0));
                negativeEffectInstances.add(new MobEffectInstance(MobEffects.NAUSEA, 8 * 20, 0));
                negativeEffectInstances.add(new MobEffectInstance(MobEffects.BLINDNESS, 3 * 20, 0));
            }

            if (property.is(BeverageProperties.CAN_ADD_ICE)) {
                user.clearFire();
                negativeEffectInstances.add(new MobEffectInstance(MobEffects.SLOWNESS, 3 * 20, 0));
            }

            if (property.is(BeverageProperties.SWEET)) {
                effectInstances.add(new MobEffectInstance(MobEffects.SPEED, 10 * 20, 1));
                negativeEffectInstances.add(new MobEffectInstance(MobEffects.HUNGER, 5 * 20, 0));
            }

            if (property.is(BeverageProperties.REFRESHING)) {
                effectInstances.add(new MobEffectInstance(MobEffects.SPEED, 10 * 20, 0));
                effectInstances.add(new MobEffectInstance(MobEffects.HASTE, 10 * 20, 0));
            }

            if (property.is(BeverageProperties.BITTER)) {
                effectInstances.add(new MobEffectInstance(MobEffects.HASTE, 10 * 20, 1));
                negativeEffectInstances.add(new MobEffectInstance(MobEffects.MINING_FATIGUE, 3 * 20, 0));
            }

            if (property.is(BeverageProperties.BUBBLE)) {
                effectInstances.add(new MobEffectInstance(MobEffects.JUMP_BOOST, 10 * 20, 1));
            }

            if (property.is(BeverageProperties.COCKTAIL)) {
                if (random.nextFloat() < 0.6F) {
                    effectInstances.add(new MobEffectInstance(MobEffects.LUCK, 15 * 20, 0));
                } else {
                    negativeEffectInstances.add(new MobEffectInstance(MobEffects.UNLUCK, 6 * 20, 0));
                }
            }
        });
    }

    /**
     * 将酒精梯度 Tag 对应的醉意层数与持续时长写入饮用管线。
     */
    public static void collectTipsyFromProperty(BeverageProperty property, BeverageConsumeContext ctx) {
        if (property.is(BeverageProperties.LOW_ALCOHOL)) {
            ctx.addTipsy(1, 45 * 20);
        } else if (property.is(BeverageProperties.MID_ALCOHOL)) {
            ctx.addTipsy(1, 60 * 20);
        } else if (property.is(BeverageProperties.HIGH_ALCOHOL)) {
            ctx.addTipsy(2, 75 * 20);
        }
    }

    /**
     * 同 {@link FoodProperties#get(ItemStack)}：纯查询，不回写 ItemStack 组件。
     */
    public static List<BeverageProperty> get(IngredientStack stack) {
        List<BeverageProperty> existing = stack.getOrDefault(RDDataComponentTypes.BEVERAGE_PROPERTIES.value(), List.of());
        if (!existing.isEmpty()) {
            return existing;
        }

        return getCached(stack.getItem());
    }

    public static List<BeverageProperty> get(ItemStack stack) {
        List<BeverageProperty> existing = stack.getOrDefault(RDDataComponentTypes.BEVERAGE_PROPERTIES.value(), List.of());
        if (!existing.isEmpty()) {
            return existing;
        }

        return getCached(stack.getItem());
    }

    public static Collection<BeverageProperty> get(ItemStackTemplate template) {
        List<BeverageProperty> existing = ItemStackTemplateHelper.getOrDefault(template, RDDataComponentTypes.BEVERAGE_PROPERTIES.value(), List.of());
        if (!existing.isEmpty()) {
            return existing;
        }

        return getCached(template.item().value());
    }

    public static List<BeverageProperty> getDefault(Item item) {
        Set<BeverageProperty> cached = ITEM_CACHE.get(item);
        if (cached == null || cached.isEmpty()) {
            return List.of();
        }
        return List.copyOf(cached);
    }

    private static List<BeverageProperty> getCached(Item item) {
        return getDefault(item);
    }

    /**
     * 同 {@link FoodProperties#normalize(ItemStack)}，清理旧版本写入的冗余饮料属性组件。
     */
    public static void normalize(ItemStack stack) {
        List<BeverageProperty> explicit = stack.get(RDDataComponentTypes.BEVERAGE_PROPERTIES.value());
        if (explicit == null) {
            return;
        }
        if (explicit.isEmpty() || explicit.equals(getDefault(stack.getItem()))) {
            stack.remove(RDDataComponentTypes.BEVERAGE_PROPERTIES.value());
        }
    }

    public static Map<Item, Integer> getPriceCalculationTable() {
        return Map.copyOf(PRICE_CALCULATION_TABLE);
    }

    @SuppressWarnings("unchecked")
    private static <T extends BeverageProperty> T register(String name, Supplier<T> factory) {
        T property = factory.get();
        property.setId(ReverieDreams.id(name));
        return (T) BuiltInRegistryProviders.register(BuiltInRegistryProviders.BEVERAGE_PROPERTY, ReverieDreams.id(name), property);
    }

    @SuppressWarnings("unchecked")
    private static <T extends BeverageProperty> T registerForBuiltIn(String name, Supplier<T> factory) {
        T property = factory.get();
        property.setId(ReverieDreams.id(name));
        return (T) BuiltInRegistryProviders.registerForBuiltin(BuiltInRegistryProviders.BEVERAGE_PROPERTY, ReverieDreams.id(name), property);
    }

    public static void reload(ResourceManager manager) {
        unbound();
        List<BeverageProperty.Data> drinkPropertyData = new ArrayList<>();

        Map<Identifier, List<Resource>> resources = manager.listResourceStacks("beverage_property", id ->
                id.getPath().endsWith(".json")
        );

        for (Map.Entry<Identifier, List<Resource>> entry : resources.entrySet()) {
            Identifier resourceId = entry.getKey();
            List<BeverageProperty.Data> resourceData = new ArrayList<>();
            for (Resource resource : entry.getValue()) {
                try (InputStream stream = resource.open()) {
                    JsonElement json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
                    Dynamic<JsonElement> input = new Dynamic<>(JsonOps.INSTANCE, json);

                    DataResult<BeverageProperty.Data> result = BeverageProperty.Data.CODEC.parse(input);

                    result.error().ifPresent(error -> log.warn("Failed to parse {} from {}: {}", resourceId, resource.sourcePackId(), error));
                    result.result().ifPresent(data -> {
                        if (data.replace()) {
                            resourceData.removeIf(previous -> previous.id().equals(data.id()));
                        }
                        resourceData.add(data);
                    });

                } catch (IOException | RuntimeException e) {
                    log.error("Failed to load beverage_property {} from {}: {}", resourceId, resource.sourcePackId(), e.getMessage(), e);
                }
            }
            drinkPropertyData.addAll(resourceData);
        }
        Map<BeverageProperty, Set<Item>> drinkPropertySetMap = new Object2ObjectLinkedOpenHashMap<>();
        for (BeverageProperty.Data drinkPropertyDatum : drinkPropertyData) {
            Identifier id = drinkPropertyDatum.id();
            BeverageProperty property = BuiltInRegistryProviders.BEVERAGE_PROPERTY.getValue(id);
            if (property == null) {
                log.warn("Unknown food property {}", id);
                continue;
            }
            HashSet<Item> callbackSets = new HashSet<>();
            BeveragePropertiesLoaderCallback.EVENT.invoker().modify(new BeveragePropertiesLoaderCallback.Context() {
                @Override
                public BeverageProperty getProperty() {
                    return property;
                }

                @Override
                public Set<Item> getItems() {
                    return callbackSets;
                }
            });
            Set<Item> items = drinkPropertySetMap.computeIfAbsent(property, x -> new LinkedHashSet<>());
            items.addAll(drinkPropertyDatum.items());
            items.addAll(callbackSets);
        }
        drinkPropertySetMap.forEach((property, items) -> {
            for (Item item : items) {
                ITEM_CACHE.computeIfAbsent(item, k -> new LinkedHashSet<>())
                        .add(property);
            }
            PROPERTY_CACHE.computeIfAbsent(property, p -> new LinkedHashSet<>()).addAll(items);
        });
        ITEM_CACHE.forEach((item, drinkProperties) -> {
            int cost = 8;
            cost += drinkProperties.size() * 2;
            PRICE_CALCULATION_TABLE.put(item, cost);
        });
        log.info("Ingredients TAG loading completed");
    }

    public static void unbound() {
        BuiltInRegistryProviders.BEVERAGE_PROPERTY.clear();
        ITEM_CACHE.clear();
        PROPERTY_CACHE.clear();
        PRICE_CALCULATION_TABLE.clear();
    }

    public static void registerByPair(Pair<BeverageProperty, Collection<Item>> pair) {
        BeverageProperty property = pair.key();
        Collection<Item> itemCollection = pair.value();
        itemCollection.forEach(item -> ITEM_CACHE.computeIfAbsent(item, x -> new LinkedHashSet<>()).add(property));
        for (Item item : itemCollection) {
            Set<BeverageProperty> drinkProperties = ITEM_CACHE.get(item);
            if (drinkProperties == null) {
                continue;
            }
            int cost = 8;
            cost += drinkProperties.size() * 2;
            PRICE_CALCULATION_TABLE.put(item, cost);
        }
    }

    public static void bootstrap(RegistryProvider<BeverageProperty> registry) {

    }
}
