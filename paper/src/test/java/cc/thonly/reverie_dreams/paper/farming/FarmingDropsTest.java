package cc.thonly.reverie_dreams.paper.farming;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FarmingDropsTest {
    private static final String NS = "reverie_dreams:";
    private FarmingDrops drops;

    @BeforeEach
    void load() throws IOException {
        try (var input = Objects.requireNonNull(getClass().getResourceAsStream("/migration/farming-domain.json"))) {
            var data = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals(2, data.get("schemaVersion").getAsInt());
            drops = new Gson().fromJson(data.get("seedPools"), FarmingDrops.class);
            assertEquals(12, data.getAsJsonArray("crops").size());
        }
    }

    private static RandomGenerator draws(float first, float second, int... ints) {
        return new RandomGenerator() {
            int f, n;
            @Override public long nextLong() { throw new AssertionError("Unexpected roll"); }
            @Override public float nextFloat() {
                return switch (f++) {
                    case 0 -> first;
                    case 1 -> second;
                    default -> throw new AssertionError("Unexpected chance roll");
                };
            }
            @Override public int nextInt(int bound) { return nextInt(0, bound); }
            @Override public int nextInt(int origin, int bound) {
                int value = ints[n++];
                assertTrue(value >= origin && value < bound);
                return value;
            }
        };
    }

    @Test void independentShortGrassPools() {
        assertEquals(8, drops.grass().size());
        assertEquals(4, drops.rareGrass().size());
        assertTrue(drops.grass().stream().noneMatch(drops.rareGrass()::contains));
        assertEquals(List.of(NS + "rice_seeds", NS + "grape_seeds"),
                drops.block("SHORT_GRASS", false, draws(.049999f, .009999f, 7, 3)));
        assertEquals(List.of(NS + "toon_seeds"), drops.block("SHORT_GRASS", false, draws(.05f, 0, 2)));
        assertEquals(List.of(NS + "tomato_seeds"), drops.block("SHORT_GRASS", false, draws(0, .01f, 0)));
        assertTrue(drops.block("SHORT_GRASS", false, draws(.05f, .01f)).isEmpty());
        assertTrue(drops.block("TALL_GRASS", false, draws(0, 0)).isEmpty());
    }

    @Test void vineNeedsHoeAndUsesTenToThreeWeights() {
        assertTrue(drops.block("VINE", false, draws(0, 0)).isEmpty());
        assertTrue(drops.block("VINE", true, draws(.1f, 0)).isEmpty());
        for (int i = 0; i < 13; i++) {
            assertEquals(List.of(NS + (i < 10 ? "ingredient/grape" : "grape_seeds")),
                    drops.block("VINE", true, draws(.09999f, 0, i)));
        }
    }

    @Test void leavesLogsAndIceHaveExactBlockLists() {
        for (var leaf : List.of("OAK_LEAVES", "BIRCH_LEAVES")) {
            assertEquals(List.of(NS + "toon_seeds"), drops.block(leaf, false, draws(.00499f, 0)));
            assertTrue(drops.block(leaf, false, draws(.005f, 0)).isEmpty());
        }
        for (var log : List.of("OAK_LOG", "BIRCH_LOG", "DARK_OAK_LOG", "SPRUCE_LOG")) {
            assertEquals(List.of(NS + "ingredient/truffle"), drops.block(log, false, draws(.06999f, 0)));
            assertTrue(drops.block(log, false, draws(.07f, 0)).isEmpty());
        }
        assertEquals(List.of(NS + "magic_ice"), drops.block("ICE", false, draws(.09999f, 0)));
        assertTrue(drops.block("ICE", false, draws(.1f, 0)).isEmpty());
        for (var other : List.of("SPRUCE_LEAVES", "JUNGLE_LOG", "PACKED_ICE", "STRIPPED_OAK_LOG")) {
            assertTrue(drops.block(other, false, draws(0, 0)).isEmpty());
        }
    }

    @Test void wildSeedAndScaleBoundaries() {
        for (var zombie : List.of("HUSK", "ZOMBIE_VILLAGER", "ZOMBIE")) {
            assertEquals(List.of(NS + "sweet_potato_seeds"), FarmingDrops.mob(zombie, draws(0, 0, 2)));
            assertTrue(FarmingDrops.mob(zombie, draws(0, 0, 3)).isEmpty());
        }
        assertEquals(List.of(NS + "white_radish_seeds"), FarmingDrops.mob("RABBIT", draws(0, 0, 2)));
        assertTrue(FarmingDrops.mob("RABBIT", draws(0, 0, 3)).isEmpty());
        assertTrue(FarmingDrops.mob("DROWNED", draws(0, 0)).isEmpty());
        assertEquals(List.of(NS + "ice_scales"), FarmingDrops.mob("STRAY", draws(0, 0, 24)));
        assertTrue(FarmingDrops.mob("STRAY", draws(0, 0, 25)).isEmpty());
    }

    @Test void chestsStillChooseWithReplacement() {
        assertEquals(5, drops.chests().size());
        assertTrue(drops.chest(draws(.24f, 0)).isEmpty());
        assertEquals(List.of(NS + "sweet_potato_seeds"), drops.chest(draws(.23999f, 0, 1, 0)));
        assertEquals(List.of(NS + "grape_seeds", NS + "grape_seeds"), drops.chest(draws(0, 0, 2, 4, 4)));
    }
}
