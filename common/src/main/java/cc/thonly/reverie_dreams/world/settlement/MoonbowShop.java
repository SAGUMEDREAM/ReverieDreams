package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.item.danmaku.SpellcardItem;
import cc.thonly.reverie_dreams.registry.content.ItemColor;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDMedicineItems;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static cc.thonly.reverie_dreams.registry.content.item.RDItems.BOMB;
import static cc.thonly.reverie_dreams.registry.content.item.RDItems.COPPER_COIN;
import static cc.thonly.reverie_dreams.registry.content.item.RDItems.DANMAKU_CORE;
import static cc.thonly.reverie_dreams.registry.content.item.RDItems.GAP_BALL;
import static cc.thonly.reverie_dreams.registry.content.item.RDItems.GOLD_COIN;
import static cc.thonly.reverie_dreams.registry.content.item.RDItems.GRAZE_BELL;
import static cc.thonly.reverie_dreams.registry.content.item.RDItems.LUNAR_TYPE_1_MAGAZINE;
import static cc.thonly.reverie_dreams.registry.content.item.RDItems.LUNAR_TYPE_5_MAGAZINE;
import static cc.thonly.reverie_dreams.registry.content.item.RDItems.SILVER_COIN;
import static cc.thonly.reverie_dreams.registry.content.item.RDItems.TENGU_CHARM;
import static cc.thonly.reverie_dreams.registry.content.item.RDItems.UPGRADED_HEALTH;
import static cc.thonly.reverie_dreams.registry.content.item.RDItems.UPGRADED_HEALTH_FRAGMENT;

/** The four counter inventories are independent from the residents' equipment. */
public final class MoonbowShop {
    public enum Stall {
        RED, BLUE, PURPLE, GREEN;

        public String key() { return "shop.reverie_dreams.moonbow." + name().toLowerCase(Locale.ROOT); }

        // Build fresh stacks for each window. Special items must retain their actual gameplay components.
        public List<Offer> offers() {
            return switch (this) {
                case RED -> List.of(
                        buy("feather", Items.FEATHER, 8, 6),
                        sell("paper", Items.PAPER, 12, 10),
                        sell("map", Items.MAP, 2, 16),
                        sell("quill", Items.WRITABLE_BOOK, 1, 18),
                        sell("compass", Items.COMPASS, 1, 28),
                        rare("star", 6, DanmakuTypes.STAR.toShape().getItemStackOrThrow(), 2),
                        rare("butterfly", 9, DanmakuTypes.BUTTERFLY.toShape().getItemStackOrThrow(), 2),
                        rare("rainbow", 32, SpellcardItem.createCard(ReverieDreams.id("touhou/th18/s04_034_normal")), 1));
                case BLUE -> List.of(
                        buy("thread", Items.STRING, 8, 4),
                        sell("silk_blue", Items.LIGHT_BLUE_WOOL, 4, 12),
                        sell("dye", Items.CYAN_DYE, 6, 8),
                        sell("banner", Items.BLUE_BANNER, 1, 20),
                        sell("painting", Items.PAINTING, 1, 16),
                        rare("bell", 18, GRAZE_BELL.createStack(), 1),
                        rare("knot", 22, TENGU_CHARM.createStack(), 1),
                        rare("gap", 28, GAP_BALL.createStack(), 1));
                case PURPLE -> List.of(
                        buy("quartz", Items.QUARTZ, 6, 6),
                        sell("copper", Items.COPPER_INGOT, 6, 12),
                        sell("crystal", Items.AMETHYST_SHARD, 8, 14),
                        sell("core", DANMAKU_CORE, 4, 32),
                        rare("bullet", 8, DanmakuTypes.BULLET.getColoredTemplate(ItemColor.PURPLE).create(), 2),
                        sell("rifle", LUNAR_TYPE_1_MAGAZINE, 1, 40),
                        sell("sniper", LUNAR_TYPE_5_MAGAZINE, 1, 48),
                        rare("bomb", 12, BOMB.createStack(), 2));
                case GREEN -> List.of(
                        buy("rice", RDIngredientItems.RICE, 6, 5),
                        sell("tea", RDBeverageItems.GREEN_TEA, 1, 4),
                        sell("rice_ball", RDCuisineItems.RICE_BALL, 2, 8),
                        sell("peach", RDIngredientItems.PEACH, 3, 6),
                        sell("mooncake", RDCuisineItems.MOON_CAKE, 1, 12),
                        sell("salve", RDMedicineItems.HERBAL_SALVE, 1, 16),
                        rare("fragment", 8, UPGRADED_HEALTH_FRAGMENT.createStack(), 2),
                        new Offer("life", GOLD_COIN.toStack(6), UPGRADED_HEALTH.createStack(), 1));
            };
        }
    }

    public record Offer(String id, ItemStack cost, ItemStack result, int limit) {}

    private static Offer buy(String id, ItemLike item, int count, int coins) {
        return new Offer("buy/" + id, new ItemStack(item, count), COPPER_COIN.toStack(coins), 6);
    }

    private static Offer sell(String id, ItemLike item, int count, int coins) {
        return new Offer(id, COPPER_COIN.toStack(coins), new ItemStack(item, count), 8);
    }

    static Offer rare(String id, int silver, ItemStack item, int limit) {
        return new Offer(id, SILVER_COIN.toStack(silver), item, limit);
    }

    private static final Codec<Map<String, Integer>> SALES = Codec.unboundedMap(Codec.STRING, Codec.intRange(0, 64));
    private final Map<String, Integer> sold = new HashMap<>();
    private long day = Long.MIN_VALUE;

    /** A replacement inherits the day's sales, not its predecessor's entity or combat state. */
    public record Stock(long day, Map<String, Integer> sold) {
        public static final Codec<Stock> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("day").forGetter(Stock::day),
                SALES.fieldOf("sold").forGetter(Stock::sold)
        ).apply(instance, Stock::new));

        public Stock {
            sold = Map.copyOf(sold);
        }
    }

    public Stock stock() { return new Stock(day, sold); }

    public void restore(Stock stock) {
        day = stock.day();
        sold.clear();
        sold.putAll(stock.sold());
    }

    // Use the same saved day as the quota, even if an operator moves the clock backwards.
    List<Offer> offers(ServerLevel level, Stall stall, boolean bookseller) {
        return bookseller ? MoonbowBooks.offers(level, stall, day) : stall.offers();
    }

    void open(long today) {
        if (today > day) {
            sold.clear();
            day = today;
        }
    }

    boolean current(long today) { return day >= today; }
    int used(Offer offer) { return sold.getOrDefault(offer.id(), 0); }

    void take(Offer offer, int previous) {
        if (used(offer) != previous || previous >= offer.limit()) throw new IllegalStateException("Stale moonbow trade");
        sold.put(offer.id(), previous + 1);
    }

    public void load(ValueInput in) {
        day = in.getLongOr("MoonbowDay", Long.MIN_VALUE);
        sold.clear();
        sold.putAll(in.read("MoonbowSales", SALES).orElse(Map.of()));
    }

    public void save(ValueOutput out) {
        if (day == Long.MIN_VALUE) return;
        out.putLong("MoonbowDay", day);
        out.store("MoonbowSales", SALES, sold);
    }
}
