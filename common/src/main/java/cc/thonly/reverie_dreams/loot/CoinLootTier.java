package cc.thonly.reverie_dreams.loot;

import net.minecraft.util.RandomSource;

/**
 * Ranges are copper values, never counts of randomly chosen denominations.
 */
public enum CoinLootTier {
    NONE(0, 0, 0),
    SMALL(25, 1, 1),
    COMMON(50, 1, 3),
    FAIRY(65, 1, 4),
    ELITE(75, 4, 8),
    WARDEN(100, 30, 50),
    WITHER(100, 60, 100);

    public final int chance, minimum, maximum;

    CoinLootTier(int chance, int minimum, int maximum) {
        this.chance = chance;
        this.minimum = minimum;
        this.maximum = maximum;
    }

    public int roll(RandomSource random) {
        if (chance == 0 || random.nextInt(100) >= chance)
            return 0;
        return random.nextIntBetweenInclusive(minimum, maximum);
    }
}
