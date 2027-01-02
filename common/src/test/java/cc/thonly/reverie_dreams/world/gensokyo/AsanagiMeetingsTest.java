package cc.thonly.reverie_dreams.world.gensokyo;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AsanagiMeetingsTest {
    @BeforeAll static void bootstrap() { SharedConstants.tryDetectVersion(); Bootstrap.bootStrap(); }

    @Test void currentMapFramePlacesDistinctMeetingsAtItsCurrentHeight() {
        var anchor = anchor(AsanagiMeetings.ANCHOR, AsanagiMeetings.TEMPLATE, "template", 1);
        assertEquals(new BlockPos(7451, 648, 1666), AsanagiMeetings.world(anchor, AsanagiMeetings.NAREKO));
        assertEquals(new BlockPos(7441, 648, 1673), AsanagiMeetings.world(anchor, AsanagiMeetings.YUIMAN));
        assertEquals(new BlockPos(7466, 648, 1677), AsanagiMeetings.world(anchor, AsanagiMeetings.ARIYA));
        assertEquals(new BlockPos(7419, 651, 1680), AsanagiMeetings.world(anchor, AsanagiMeetings.NINA));
        assertEquals(4, Set.of(AsanagiMeetings.NAREKO, AsanagiMeetings.YUIMAN, AsanagiMeetings.ARIYA, AsanagiMeetings.NINA).size());
    }

    @Test void passageDoesNotAcceptAliasNamespacesMarkersOtherTemplatesOrScaledCopies() {
        var good = anchor(AsanagiMeetings.ANCHOR, AsanagiMeetings.TEMPLATE, "template", 1);
        assertTrue(AsanagiMeetings.anchor(map(good)).isPresent());
        for (var invalid : List.of(
                anchor(Identifier.fromNamespaceAndPath("addon", AsanagiMeetings.ANCHOR.getPath()), AsanagiMeetings.TEMPLATE, "template", 1),
                anchor(AsanagiMeetings.ANCHOR, Identifier.parse("addon:another_mountain"), "template", 1),
                anchor(AsanagiMeetings.ANCHOR, AsanagiMeetings.TEMPLATE, "marker", 1),
                anchor(AsanagiMeetings.ANCHOR, AsanagiMeetings.TEMPLATE, "template", 2)))
            assertTrue(AsanagiMeetings.anchor(map(invalid)).isEmpty());
    }

    private static GensokyoMapData.Anchor anchor(Identifier id, Identifier template, String kind, float scale) {
        return new GensokyoMapData.Anchor(id, kind, template, null, new BlockPos(7338, 634, 1570), "NONE", "NONE", 1, scale);
    }

    private static GensokyoMapData map(GensokyoMapData.Anchor anchor) {
        return new GensokyoMapData(1, 75, GensokyoChunkGenerator.DEFAULT_MAP, 1, 1, 0, 0, 0, 1280, 640, 3, 0,
                new GensokyoMapData.Spawn(BlockPos.ZERO, 0, 0), List.of(), List.of(Blocks.STONE.defaultBlockState()),
                new short[]{640}, new byte[1], new short[1], List.of(anchor), Map.of());
    }
}
