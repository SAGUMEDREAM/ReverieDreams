package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.registry.content.RDEnchantments;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Each counter advances three places along its own world-seeded shelf every game day. */
final class MoonbowBooks {
    private static final int DAILY = 3;

    private MoonbowBooks() {}

    private static List<ResourceKey<Enchantment>> shelf(MoonbowShop.Stall stall) {
        return switch (stall) {
            case RED -> List.of(Enchantments.SHARPNESS, Enchantments.SMITE, Enchantments.LOOTING,
                    Enchantments.SWEEPING_EDGE, Enchantments.KNOCKBACK, Enchantments.FIRE_ASPECT,
                    RDEnchantments.EXTERMINATION, RDEnchantments.MOON_DAMAGE, RDEnchantments.FROZEN, RDEnchantments.CHARGE);
            case BLUE -> List.of(Enchantments.PROTECTION, Enchantments.FIRE_PROTECTION, Enchantments.BLAST_PROTECTION,
                    Enchantments.PROJECTILE_PROTECTION, Enchantments.FEATHER_FALLING, Enchantments.THORNS,
                    Enchantments.RESPIRATION, Enchantments.AQUA_AFFINITY, Enchantments.DEPTH_STRIDER, RDEnchantments.DANMAKU_PROTECTION);
            case PURPLE -> List.of(Enchantments.POWER, Enchantments.PUNCH, Enchantments.FLAME, Enchantments.INFINITY,
                    Enchantments.MULTISHOT, Enchantments.QUICK_CHARGE, Enchantments.PIERCING,
                    Enchantments.LOYALTY, Enchantments.RIPTIDE, Enchantments.CHANNELING);
            case GREEN -> List.of(Enchantments.EFFICIENCY, Enchantments.UNBREAKING, Enchantments.FORTUNE,
                    Enchantments.SILK_TOUCH, Enchantments.MENDING, Enchantments.LUCK_OF_THE_SEA, Enchantments.LURE,
                    Enchantments.FROST_WALKER, Enchantments.SOUL_SPEED, Enchantments.SWIFT_SNEAK);
        };
    }

    static List<MoonbowShop.Offer> offers(ServerLevel level, MoonbowShop.Stall stall, long day) {
        var keys = new ArrayList<>(shelf(stall));
        long seed = level.getSeed() ^ stall.key().hashCode();
        Collections.shuffle(keys, new Random(seed));
        int start = Math.floorMod(day, keys.size()) * DAILY;
        var grades = new Random(seed + day * 0x9E3779B97F4A7C15L);
        var registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var offers = new ArrayList<MoonbowShop.Offer>(DAILY);
        for (int i = 0; i < DAILY; i++) {
            var key = keys.get((start + i) % keys.size());
            var holder = registry.getOrThrow(key);
            int max = holder.value().getMaxLevel();
            int grade = Math.max(holder.value().getMinLevel(), max - grades.nextInt(2));
            var book = new ItemStack(Items.ENCHANTED_BOOK);
            book.enchant(holder, grade);
            int silver = 5 + grade * 3 + (grade == max ? 4 : 0);
            if (key.equals(Enchantments.MENDING)) silver = 36;
            else if (key.equals(Enchantments.SWIFT_SNEAK) || key.equals(Enchantments.SOUL_SPEED)
                    || key.equals(Enchantments.SILK_TOUCH) || key.equals(Enchantments.INFINITY)) silver += 10;
            offers.add(MoonbowShop.rare("book/" + key.identifier(), silver, book, 1));
        }
        return offers;
    }
}
