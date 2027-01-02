package cc.thonly.reverie_dreams.world.moon.lunarcity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.thonly.reverie_dreams.entity.LunarRabbit;
import cc.thonly.reverie_dreams.entity.Lunarian;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

class LunarFolkTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static LunarCoast site(int turn) {
        return new LunarCoast(71L, 3200, -6250, turn, new int[0], new int[0], 5);
    }

    private boolean inside(LunarCoast site, int u, int v) {
        return LunarWatch.contains(site, site.worldX(u, v), site.worldZ(u, v));
    }

    @Test
    void amnestyFollowsTheActualRotatedCity() {
        for (int turn = 0; turn < 4; turn++) {
            var capital = site(turn);
            assertTrue(inside(capital, -346, -196));
            assertTrue(inside(capital, 250, 250));
            assertFalse(inside(capital, -347, 0));
            assertFalse(inside(capital, 251, 0));
            assertFalse(inside(capital, 0, -197));
            assertFalse(inside(capital, 0, 251));
            var legacy = capital.withLayoutVersion(4);
            assertTrue(inside(legacy, -256, 319));
            assertFalse(inside(legacy, -257, 0));
            assertFalse(inside(legacy, 0, 320));
        }
    }

    @Test
    void onlyTheAggressorIsTargetedAndNewHitsExtendTheAlarm() {
        var watch = new LunarWatch();
        var first = UUID.randomUUID();
        var second = UUID.randomUUID();
        var bystander = UUID.randomUUID();
        assertFalse(watch.provoked(first, 0));
        watch.remember(first, 50);
        watch.remember(second, 80);
        assertFalse(watch.provoked(bystander, 80));
        assertTrue(watch.provoked(first, 649));
        watch.remember(first, 649);
        assertTrue(watch.provoked(second, 679));
        assertFalse(watch.provoked(second, 680));
        assertTrue(watch.provoked(first, 1000));
        assertFalse(watch.provoked(first, 1249));
    }

    @Test
    void absentIsNotDeadAndVacanciesSurviveReload() {
        var population = new LunarPopulation();
        var position = new BlockPos(-104125, -9, 1237);
        assertTrue(population.due(position, false, 0));
        assertFalse(population.due(position, true, 90000));
        population.set(position, false, Long.MAX_VALUE);
        population.set(position, true, 5000 + LunarPopulation.REPLACEMENT_DELAY);
        var encoded = LunarPopulation.CODEC.encodeStart(JsonOps.INSTANCE, population).getOrThrow();
        var reloaded = LunarPopulation.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
        assertFalse(reloaded.due(position, false, 9_000_000));
        assertFalse(reloaded.due(position, true, 28999));
        assertTrue(reloaded.due(position, true, 29000));
        reloaded.set(position, true, Long.MAX_VALUE);
        assertFalse(reloaded.due(position, true, 90000));
    }

    @Test
    void capitalHasDistinctPostsAndAllShopTypes() throws IOException {
        var positions = new HashSet<BlockPos>();
        var specialties = EnumSet.noneOf(LunarMarket.Stall.class);
        int vendors = 0;
        try (var in = getClass().getResourceAsStream("/data/reverie_dreams/lunar_capital/plan.nbt")) {
            assertNotNull(in);
            var residents = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap()).getListOrEmpty("residents");
            for (var entry : residents.compoundStream().toList()) {
                int u = entry.getIntOr("u", 0), v = entry.getIntOr("v", 0);
                positions.add(new BlockPos(u, entry.getIntOr("y", 0), v));
                if (entry.getStringOr("duty", "").equals("vendor")) {
                    vendors++;
                    specialties.add(LunarMarket.shopAt(u, v));
                }
            }
        }
        assertEquals(23, vendors);
        assertEquals(EnumSet.complementOf(EnumSet.of(LunarMarket.Stall.OBSERVATORY, LunarMarket.Stall.WORKSHOP)), specialties);
        var jobs = EnumSet.noneOf(Lunarian.Profession.class);
        assertEquals(36, LunarPopulation.POSTS.size());
        for (var post : LunarPopulation.POSTS) {
            assertTrue(positions.add(new BlockPos(post.u(), post.y(), post.v())), post.toString());
            assertTrue(inside(site(1), post.u(), post.v()));
            jobs.add(post.job());
        }
        assertEquals(EnumSet.allOf(Lunarian.Profession.class), jobs);
    }

    @Test
    void onlySentriesWorkThroughTheNight() {
        assertEquals(LunarLife.Shift.REST, LunarLife.shift(499, false));
        assertEquals(LunarLife.Shift.WORK, LunarLife.shift(500, false));
        assertEquals(LunarLife.Shift.WORK, LunarLife.shift(10999, false));
        assertEquals(LunarLife.Shift.LEISURE, LunarLife.shift(11000, false));
        assertEquals(LunarLife.Shift.REST, LunarLife.shift(14000, false));
        assertEquals(LunarLife.Shift.WORK, LunarLife.shift(18000, true));
        assertEquals(LunarLife.Shift.WORK, LunarLife.shift(24500, false));
    }

    @Test
    void tradesRejectReplayAndClockRollbackCannotRestock() {
        for (var type : LunarMarket.Stall.values()) {
            var market = new LunarMarket();
            var ids = new HashSet<String>();
            market.begin(3);
            assertEquals(3, type.offers().size());
            assertEquals(1, type.offers().stream().filter(LunarMarket.Offer::buying).count());
            for (var offer : type.offers()) {
                assertTrue(ids.add(offer.id()));
                assertTrue(offer.coins() > 0 && offer.count() > 0 && offer.limit() > 0);
                for (int i = 0; i < offer.limit(); i++) {
                    assertTrue(market.take(offer, i));
                    assertFalse(market.take(offer, i));
                }
                assertFalse(market.take(offer, offer.limit()));
                market.begin(1);
                assertEquals(offer.limit(), market.used(offer));
            }
            assertFalse(market.current(4));
            market.begin(4);
            for (var offer : type.offers()) assertEquals(0, market.used(offer));
        }
    }

    @Test
    void eachCivilianOutfitHasItsOwnTextureOnTheRightUvGrid() throws IOException {
        Set<Integer> images = new HashSet<>();
        for (var duty : LunarRabbit.Duty.values()) {
            if (!duty.armed()) checkStyles("lunar_rabbit/" + duty.key(), 256, images);
        }
        for (var job : Lunarian.Profession.values()) checkStyles("lunarian/" + job.key(), 64, images);
        assertEquals(48, images.size());
    }

    private void checkStyles(String key, int side, Set<Integer> images) throws IOException {
        for (int i = 0; i < 4; i++) {
            String name = "/assets/reverie_dreams/textures/entity/" + key + "_" + i + ".png";
            try (var in = getClass().getResourceAsStream(name)) {
                assertNotNull(in, name);
                var image = ImageIO.read(in);
                assertEquals(side, image.getHeight());
                assertEquals(side, image.getWidth());
                var pixels = image.getRGB(0, 0, side, side, null, 0, side);
                assertTrue(images.add(Arrays.hashCode(pixels)), name);
                assertTrue(Arrays.stream(pixels).allMatch(p -> (p >>> 24) == 0 || (p >>> 24) == 255), name);
                assertTrue(Arrays.stream(pixels).filter(p -> p < 0).count() > 1024, name);
            }
        }
    }
}
