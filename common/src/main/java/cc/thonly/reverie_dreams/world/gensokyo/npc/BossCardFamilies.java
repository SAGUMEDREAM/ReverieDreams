package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.resources.Identifier;

import java.util.Map;

/**
 * Family identity is the canonical card ID. Only explicitly linked variants share a slot.
 * A stage number alone is ambiguous (e.g. th07/s02_004_normal and _hard are separate cards).
 * Some families even span two different stages or numbers.
 */
final class BossCardFamilies {
    private static final Map<Identifier, Identifier> ALIASES = Map.ofEntries(
            // Arena arrangements with explicit cross-difficulty counterparts.
            alias("th06/s04_021_hard", "th06/s04_021_normal"),
            alias("th06/s04_028_hard", "th06/s04_028_normal"),
            alias("th06/s04_031_hard", "th06/s04_031_normal"),
            alias("th06/s06_040_hard", "th06/s06_040_normal"),
            alias("th08/s01_002_hard", "th08/s01_001_normal"),
            alias("th08/s01_004_hard", "th08/s01_003_normal"),
            alias("th08/s02_003_hard", "th08/s02_003_normal"),
            alias("th08/s02_004_hard", "th08/s02_004_normal"),
            alias("th08/s02_005_hard", "th08/s02_005_normal"),
            alias("th08/s03_002_hard", "th08/s03_002_normal"),
            alias("th08/s03_009_hard", "th08/s03_009_normal"),
            alias("th08/s04a_006_hard", "th08/s04a_006_normal"),
            alias("th08/s04b_006_hard", "th08/s04b_006_normal"),
            alias("th08/s05_005_hard", "th08/s05_005_normal"),
            alias("th08/s05_006_hard", "th08/s05_006_normal"),
            alias("th08/s06a_001_hard", "th08/s06a_001_normal"),
            alias("th08/s06a_005_hard", "th08/s06a_005_normal"),
            alias("th08/s06a_006_hard", "th08/s06a_006_normal"),
            alias("th08/s06a_007_hard", "th08/s06a_007_normal"),
            alias("th08/s06b_001_hard", "th08/s06b_001_normal"),
            alias("th10/s04_051_hard", "th10/s04_050_normal"),
            normalAndHard("th06/s01_001"),
            normalAndHard("th06/s01_002"),
            normalAndHard("th06/s02_005"),
            normalAndHard("th06/s02_006"),
            normalAndHard("th06/s03_009"),
            normalAndHard("th06/s03_013"),
            normalAndHard("th06/s04_019"),
            normalAndHard("th06/s04_020"),
            normalAndHard("th06/s04_027"),
            normalAndHard("th06/s04_029"),
            normalAndHard("th06/s04_030"),
            normalAndHard("th08/s03_001"),
            alias("th11/s03_029_hard", "th11/s03_028_normal"),
            alias("th11/s03_041_hard", "th11/s03_040_normal"),
            alias("th11/s06_141_hard", "th11/s06_140_normal"),
            alias("th12/s05_060_hard", "th12/s05_059_normal"),
            alias("th12/s05_076_hard", "th12/s05_075_normal"),
            alias("th12/s06_092_hard", "th12/s06_091_normal"),
            alias("th12/s06_095_hard", "th12/s06_094_normal"),
            normalAndHard("th13/s01_008"),
            normalAndHard("th13/s02_018"),
            normalAndHard("th13/s03_032"),
            normalAndHard("th13/s04_047"),
            normalAndHard("th13/s04_055"),
            alias("th13/s06_060_normal", "th13/s05_059_normal"),
            normalAndHard("th13/s05_066"),
            normalAndHard("th13/s05_074"),
            normalAndHard("th13/s06_086"),
            alias("th14/s01_005_hard", "th14/s01_004_normal"),
            alias("th14/s02_013_hard", "th14/s02_012_normal"),
            alias("th14/s02_025_hard", "th14/s02_024_normal"),
            alias("th14/s04_043_hard", "th14/s04_042_normal"),
            alias("th14/s04_055_hard", "th14/s04_054_normal"),
            alias("th14/s05_067_hard", "th14/s05_066_normal"),
            alias("th14/s06_095_hard", "th14/s06_094_normal"),
            alias("th14/s06_099_hard", "th14/s06_098_normal"),
            normalAndHard("th15/s01_002"),
            normalAndHard("th15/s01_006"),
            normalAndHard("th15/s02_014"),
            normalAndHard("th15/s02_018"),
            normalAndHard("th15/s03_038"),
            normalAndHard("th15/s04_054"),
            normalAndHard("th15/s05_066"),
            normalAndHard("th15/s05_070"),
            normalAndHard("th15/s06_078"),
            normalAndHard("th15/s06_082"),
            normalAndHard("th15/s06_090"),
            normalAndHard("th15/s06_094"),
            normalAndHard("th15/s06_098"),
            normalAndHard("th16/s03_030"),
            normalAndHard("th16/s04_034"),
            normalAndHard("th16/s05_050"),
            normalAndHard("th16/s05_054"),
            normalAndHard("th16/s05_058"),
            normalAndHard("th16/s05_062"),
            normalAndHard("th17/s02_012"),
            normalAndHard("th17/s04_032"),
            normalAndHard("th17/s04_040"),
            normalAndHard("th17/s06_076"),
            normalAndHard("th17/s06_080"),
            normalAndHard("th17/s06_084"),
            alias("th18/s01_003_hard", "th18/s01_002_normal"),
            alias("th18/s01_007_hard", "th18/s01_006_normal"),
            alias("th18/s04_035_hard", "th18/s04_034_normal"),
            alias("th18/s04_043_hard", "th18/s04_042_normal"),
            alias("th18/s05_059_hard", "th18/s05_058_normal"),
            alias("th18/s06_063_hard", "th18/s06_062_normal"),
            alias("th18/s06_067_hard", "th18/s06_066_normal"),
            alias("th18/s06_075_hard", "th18/s06_074_normal"),
            alias("th18/s06_083_hard", "th18/s06_082_normal")
    );

    private static Map.Entry<Identifier, Identifier> normalAndHard(String number) {
        return alias(number + "_hard", number + "_normal");
    }

    private static Map.Entry<Identifier, Identifier> alias(String variant, String canonical) {
        return Map.entry(ReverieDreams.id("touhou/" + variant), ReverieDreams.id("touhou/" + canonical));
    }

    static Identifier of(Identifier card) {
        return ALIASES.getOrDefault(card, card);
    }

    private BossCardFamilies() {}
}
