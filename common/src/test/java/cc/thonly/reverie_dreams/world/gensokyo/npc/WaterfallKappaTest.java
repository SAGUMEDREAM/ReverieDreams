package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaterfallKappaTest {
    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test void approachesActivateTheCaveButTheUpperRiverAndGenbuDoNot() {
        assertTrue(KappaSettlement.nearCave(5319.5, 731, 5023.5));
        assertTrue(KappaSettlement.nearCave(5409, 731, 4948));
        assertFalse(KappaSettlement.nearCave(5362, 764, 4974));
        assertFalse(KappaSettlement.nearCave(10106, 694, 2223));
    }

    @Test void distinctDryPostsAvoidTheRailAndMainAisle() {
        var names = new HashSet<String>();
        var positions = new HashSet<BlockPos>();
        for (var post : KappaSettlement.CAVE_POSTS) {
            var p = post.anchor();
            assertTrue(names.add(post.name()) && post.name().startsWith("waterfall/"));
            assertTrue(positions.add(p) && KappaSettlement.isCavePost(p));
            assertEquals(731, p.getY());
            assertFalse(p.getZ() == 4980 || p.getZ() == 4981 || p.getX() == 5373);
            assertFalse(p.getX() == 5359 && p.getZ() >= 4981);
            assertTrue(KappaSettlement.nearCave(p.getX(), p.getY(), p.getZ()));
        }
        assertEquals(6, positions.size());
        assertEquals(4, KappaSettlement.CAVE_POSTS.stream().filter(p -> p.caveFloor() == Blocks.BAMBOO_MOSAIC).count());
        assertFalse(KappaSettlement.isCavePost(new BlockPos(10106, 694, 2223)));
    }

    @Test void savedSlotsSurviveReloadAndOnlyTheDeadWorkerIsReplaced() {
        var roster = new KappaSettlement();
        var worker = UUID.randomUUID();
        var posts = KappaSettlement.CAVE_POSTS;
        var river = new KappaSettlement.Post("freight", posts.getFirst().job(), 10147, 699, 2217);
        roster.fill(river, UUID.randomUUID());
        for (var post : posts) {
            assertTrue(roster.due(post, 0));
            roster.fill(post, post == posts.getFirst() ? worker : UUID.randomUUID());
        }
        var restored = reload(roster);
        for (var post : posts) assertFalse(restored.due(post, 48000));
        restored.release(worker, 50000);
        var pending = reload(restored);
        assertFalse(pending.due(posts.getFirst(), 73999));
        assertTrue(pending.due(posts.getFirst(), 74000));
        assertFalse(pending.due(posts.getLast(), 74000));
        assertFalse(pending.due(river, 74000));
        pending.fill(posts.getFirst(), UUID.randomUUID());
        pending.release(worker, 75000);
        assertFalse(pending.due(posts.getFirst(), 100000));
    }

    private static KappaSettlement reload(KappaSettlement roster) {
        var data = KappaSettlement.CODEC.encodeStart(NbtOps.INSTANCE, roster).getOrThrow();
        return KappaSettlement.CODEC.parse(NbtOps.INSTANCE, data).getOrThrow();
    }
}
