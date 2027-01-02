package cc.thonly.reverie_dreams.world.gensokyo;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.Optional;

/** Project meetings in the existing authored cavern. Offsets never modify its blocks. */
public final class AsanagiMeetings {
    public static final Identifier ANCHOR = ReverieDreams.id("sacred_asanagi_mountain");
    public static final Identifier TEMPLATE = ReverieDreams.id("gensokyo/sacred_asanagi_mountain");
    public static final BlockPos NAREKO = new BlockPos(113, 14, 96);
    public static final BlockPos YUIMAN = new BlockPos(103, 14, 103);
    public static final BlockPos ARIYA = new BlockPos(128, 14, 107);
    public static final BlockPos NINA = new BlockPos(81, 17, 110);
    public static final BlockPos SURFACE_CHEST = new BlockPos(12, 122, 104);
    public static final BlockPos CAVERN_CHEST = new BlockPos(115, 15, 100);
    public static final BlockPos SURFACE_LANDING = new BlockPos(10, 122, 104);
    public static final BlockPos CAVERN_LANDING = new BlockPos(112, 14, 100);

    private AsanagiMeetings() {}

    public static Optional<GensokyoMapData.Anchor> anchor(GensokyoMapData map) {
        return map.anchors().stream().filter(a -> a.id().equals(ANCHOR) && TEMPLATE.equals(a.template())
                && "template".equalsIgnoreCase(a.type()) && a.scale() == 1).findFirst();
    }

    public static BlockPos world(GensokyoMapData.Anchor anchor, BlockPos local) {
        return StructureTemplate.transform(local, Mirror.valueOf(anchor.mirror()), Rotation.valueOf(anchor.rotation()),
                BlockPos.ZERO).offset(anchor.pos());
    }
}
