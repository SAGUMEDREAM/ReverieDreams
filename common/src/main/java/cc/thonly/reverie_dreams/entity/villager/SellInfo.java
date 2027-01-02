package cc.thonly.reverie_dreams.entity.villager;

import cc.thonly.reverie_dreams.item.IngredientStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Getter
public class SellInfo {
    private static final Codec<SellInfo> LEGACY = Codec.unboundedMap(
            Codec.LONG,
            Codec.unboundedMap(IngredientStack.CODEC, Codec.INT)
    ).xmap(SellInfo::new, SellInfo::getData);

    // NBT compound keys are strings. Neither the daily seed nor a stack can be a compound key.
    private record Sale(long seed, IngredientStack item, int count) {
        private static final Codec<Sale> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("seed").forGetter(Sale::seed),
                IngredientStack.CODEC.fieldOf("item").forGetter(Sale::item),
                Codec.intRange(1, Integer.MAX_VALUE).fieldOf("count").forGetter(Sale::count)
        ).apply(instance, Sale::new));
    }

    public static final Codec<SellInfo> CODEC = Codec.withAlternative(
            Sale.CODEC.listOf().xmap(SellInfo::fromSales, SellInfo::sales), LEGACY);

    private static SellInfo fromSales(List<Sale> sales) {
        SellInfo info = new SellInfo();
        for (var sale : sales) {
            info.data.computeIfAbsent(sale.seed, ignored -> new Object2ObjectOpenHashMap<>()).put(sale.item, sale.count);
        }
        return info;
    }

    private List<Sale> sales() {
        List<Sale> rows = new ArrayList<>();
        data.forEach((seed, items) -> items.forEach((item, count) -> rows.add(new Sale(seed, item, count))));
        return rows;
    }

    // Seed -> Item -> Amount;
    private final Map<Long, Map<IngredientStack, Integer>> data = new Object2ObjectOpenHashMap<>();

    public SellInfo() {}

    public SellInfo(Map<Long, Map<IngredientStack, Integer>> data) {
        data.forEach((key, value) -> {
            Map<IngredientStack, Integer> copiedInner = new Object2ObjectOpenHashMap<>(value);
            this.data.put(key, copiedInner);
        });
    }

    public void sell(long seed, IngredientStack wrapper) {
        Map<IngredientStack, Integer> archiveMap = this.data.computeIfAbsent(seed, x -> new Object2ObjectOpenHashMap<>());
        wrapper = IngredientStack.findEquivalentKey(archiveMap, wrapper);
        Integer number = archiveMap.getOrDefault(wrapper, 0);
        archiveMap.put(wrapper, ++number);
    }

    public int getSellArchive(long seed, IngredientStack wrapper) {
        Map<IngredientStack, Integer> archiveMap = this.data.get(seed);
        if (archiveMap == null) {
            return 0;
        }
        wrapper = IngredientStack.findEquivalentKey(archiveMap, wrapper);
        return archiveMap.getOrDefault(wrapper, 0);
    }
}
