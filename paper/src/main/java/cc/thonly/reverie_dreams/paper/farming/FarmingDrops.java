package cc.thonly.reverie_dreams.paper.farming;

import cc.thonly.reverie_dreams.paper.util.Ids;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.random.RandomGenerator;

/** The three seed lists come from RDCropBlocks.initialize. Keep independent pools independent. */
record FarmingDrops(List<String> grass, List<String> rareGrass, List<String> chests) {
    private static final String NS = Ids.MOD_ID + ":";

    FarmingDrops {
        grass = validated(grass);
        rareGrass = validated(rareGrass);
        chests = validated(chests);
    }

    private static List<String> validated(List<String> seeds) {
        if (seeds.isEmpty() || new HashSet<>(seeds).size() != seeds.size()) {
            throw new IllegalArgumentException("Empty or duplicate crop pool: " + seeds);
        }
        return List.copyOf(seeds);
    }

    private static String seed(RandomGenerator random, List<String> pool) {
        return pool.get(random.nextInt(pool.size()));
    }

    List<String> chest(RandomGenerator random) {
        if (random.nextFloat() >= .24f) return List.of();
        int rolls = random.nextInt(1, 3);
        var drops = new ArrayList<String>(rolls);
        for (int i = 0; i < rolls; i++) drops.add(seed(random, chests));
        return drops;
    }

    List<String> block(String material, boolean hoe, RandomGenerator random) {
        return switch (material) {
            case "SHORT_GRASS" -> {
                var drops = new ArrayList<String>(2);
                if (random.nextFloat() < .05f) drops.add(seed(random, grass));
                if (random.nextFloat() < .01f) drops.add(seed(random, rareGrass));
                yield drops;
            }
            case "VINE" -> hoe && random.nextFloat() < .1f
                    ? List.of(NS + (random.nextInt(13) < 10 ? "ingredient/grape" : "grape_seeds")) : List.of();
            case "OAK_LEAVES", "BIRCH_LEAVES" -> single(random, .005f, "toon_seeds");
            case "OAK_LOG", "BIRCH_LOG", "DARK_OAK_LOG", "SPRUCE_LOG" -> single(random, .07f, "ingredient/truffle");
            case "ICE" -> single(random, .1f, "magic_ice");
            default -> List.of();
        };
    }

    private static List<String> single(RandomGenerator random, float chance, String path) {
        return random.nextFloat() < chance ? List.of(NS + path) : List.of();
    }

    static List<String> mob(String type, RandomGenerator random) {
        return switch (type) {
            case "ZOMBIE", "HUSK", "ZOMBIE_VILLAGER" -> random.nextInt(100) < 3 ? List.of(NS + "sweet_potato_seeds") : List.of();
            case "RABBIT" -> random.nextInt(100) < 3 ? List.of(NS + "white_radish_seeds") : List.of();
            case "STRAY" -> random.nextInt(100) < 25 ? List.of(NS + "ice_scales") : List.of();
            default -> List.of();
        };
    }
}
