package cc.thonly.reverie_dreams.world.moon.lunarcity;

import cc.thonly.reverie_dreams.entity.LunarRabbit;
import cc.thonly.reverie_dreams.entity.Lunarian;
import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDMedicineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDWorkshopItems;
import cc.thonly.reverie_dreams.world.moon.MoonChunkGenerator;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/** Quotas belong to the actual seller. Never draw stock from a citizen's equipment or the player's wallet. */
public final class LunarMarket {
    public enum Stall {
        PEACH, SWEETS, CLOTH, BOOKS, MEDICINE, TEA, WORKSHOP, OBSERVATORY;

        public String key() { return "shop.reverie_dreams.lunar." + name().toLowerCase(Locale.ROOT); }

        public List<Offer> offers() {
            return switch (this) {
                case PEACH -> List.of(
                        sell("peach", () -> RDIngredientItems.PEACH.asItem(), 3, 6, 8),
                        sell("peach_dessert", () -> RDCuisineItems.LONGYIN_PEACH.asItem(), 1, 14, 4),
                        buy("wheat", () -> Items.WHEAT, 6, 3, 4));
                case SWEETS -> List.of(
                        sell("mochi", () -> RDCuisineItems.MOCHI.asItem(), 3, 6, 8),
                        sell("moon_cake", () -> RDCuisineItems.MOON_CAKE.asItem(), 1, 12, 4),
                        buy("sticky_rice", () -> RDIngredientItems.STICKY_RICE.asItem(), 4, 4, 6));
                case CLOTH -> List.of(
                        sell("blue", () -> Items.LIGHT_BLUE_WOOL, 4, 12, 6),
                        sell("white", () -> Items.WHITE_WOOL, 4, 10, 6),
                        buy("thread", () -> Items.STRING, 8, 4, 5));
                case BOOKS -> List.of(
                        sell("book", () -> Items.BOOK, 1, 12, 6),
                        sell("quill", () -> Items.WRITABLE_BOOK, 1, 18, 3),
                        buy("paper", () -> Items.PAPER, 8, 6, 4));
                case MEDICINE -> List.of(
                        sell("salve", () -> RDMedicineItems.HERBAL_SALVE.asItem(), 1, 16, 4),
                        sell("antidote", () -> RDMedicineItems.ANTIDOTE_POWDER.asItem(), 1, 18, 3),
                        buy("herbs", () -> RDWorkshopItems.DRIED_HERBS.asItem(), 4, 6, 5));
                case TEA -> List.of(
                        sell("tea", () -> RDBeverageItems.GREEN_TEA.asItem(), 1, 4, 8),
                        sell("rice_ball", () -> RDCuisineItems.RICE_BALL.asItem(), 2, 8, 6),
                        buy("rice", () -> RDIngredientItems.RICE.asItem(), 4, 3, 4));
                case WORKSHOP -> List.of(
                        sell("coil", () -> RDItems.LUNAR_SIGNAL_COIL.asItem(), 1, 32, 3),
                        sell("power", () -> RDItems.LUNAR_POWER_CELL.asItem(), 1, 48, 2),
                        buy("copper", () -> Items.COPPER_INGOT, 8, 8, 5));
                case OBSERVATORY -> List.of(
                        sell("lens", () -> Items.SPYGLASS, 1, 24, 3),
                        sell("crystal", () -> RDItems.LUNAR_SIGNAL_CRYSTAL.asItem(), 2, 40, 2),
                        buy("quartz", () -> Items.QUARTZ, 6, 6, 4));
            };
        }
    }

    public record Offer(String id, Supplier<Item> item, int count, int coins, int limit, boolean buying) {
        public ItemStack payment() {
            return new ItemStack(buying ? item.get() : RDItems.COPPER_COIN.asItem(), buying ? count : coins);
        }
        public ItemStack result() {
            return new ItemStack(buying ? RDItems.COPPER_COIN.asItem() : item.get(), buying ? coins : count);
        }
    }

    private static Offer sell(String id, Supplier<Item> item, int count, int coins, int limit) {
        return new Offer(id, item, count, coins, limit, false);
    }

    private static Offer buy(String id, Supplier<Item> item, int count, int coins, int limit) {
        return new Offer("buy/" + id, item, count, coins, limit, true);
    }

    // V5 shopfronts, market and tea benches in the same local coordinates as plan.nbt.
    static Stall shopAt(int u, int v) {
        if (v >= 100) {
            if (u > 0) return Stall.MEDICINE;
            if (u < -30) return v < 120 ? Stall.PEACH : Stall.SWEETS;
            if (u == -23) return v < 120 ? Stall.CLOTH : Stall.MEDICINE;
            return v > 125 ? Stall.PEACH : Stall.SWEETS;
        }
        if (v > 40) return u < -80 ? Stall.SWEETS : Stall.MEDICINE;
        if (v < 0) {
            if (u == -123 || u == -36) return Stall.CLOTH;
            return u == -51 ? Stall.TEA : Stall.BOOKS;
        }
        if (u == -114 || u == -8) return Stall.SWEETS;
        if (u == -46) return Stall.MEDICINE;
        return Stall.PEACH;
    }

    static Stall stall(Mob seller) {
        if (seller instanceof Lunarian citizen) return switch (citizen.profession()) {
            case PHYSICIAN -> Stall.MEDICINE;
            case ARCHIVIST -> Stall.BOOKS;
            case ENGINEER -> Stall.WORKSHOP;
            case ASTRONOMER -> Stall.OBSERVATORY;
            default -> null;
        };
        if (!(seller instanceof LunarRabbit rabbit) || rabbit.duty() != LunarRabbit.Duty.VENDOR) return null;
        BlockPos pos = rabbit.post();
        if (pos != null && seller.level() instanceof ServerLevel level
                && level.getChunkSource().getGenerator() instanceof MoonChunkGenerator moon && moon.lunarCoast() != null) {
            var site = moon.lunarCoast();
            if (!LunarWatch.contains(site, pos.getX(), pos.getZ())) return Stall.WORKSHOP;
            return shopAt(site.localX(pos.getX(), pos.getZ()), site.localZ(pos.getX(), pos.getZ()));
        }
        return Stall.SWEETS;
    }

    private static final Codec<Map<String, Integer>> USES = Codec.unboundedMap(Codec.STRING, Codec.intRange(0, 64));
    private long day = Long.MIN_VALUE;
    private final Map<String, Integer> used = new HashMap<>();

    public void begin(long current) {
        if (current > day) {
            used.clear();
            day = current;
        }
    }

    public boolean current(long now) { return now <= day; }
    public int used(Offer offer) { return used.getOrDefault(offer.id(), 0); }

    public boolean take(Offer offer, int previous) {
        if (previous != used(offer) || previous >= offer.limit()) return false;
        used.put(offer.id(), previous + 1);
        return true;
    }

    void load(ValueInput input) {
        day = input.getLongOr("LunarTradeDay", Long.MIN_VALUE);
        used.clear();
        used.putAll(input.read("LunarUses", USES).orElse(Map.of()));
    }

    void save(ValueOutput output) {
        if (day != Long.MIN_VALUE) {
            output.putLong("LunarTradeDay", day);
            output.store("LunarUses", USES, used);
        }
    }
}
