package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import java.util.List;

/** Interface points in the two human-authored templates, before placement transforms. */
public final class ReactorAxis {
    public static final BlockPos EMITTER = new BlockPos(39, 21, 39);
    public static final BlockPos SKYLIGHT_FLOOR = new BlockPos(96, 0, 44);
    private record Placement(GensokyoMapData map, BlockPos start, BlockPos end) {}
    private static volatile Placement cached;

    private ReactorAxis() {}

    private static BlockPos resolve(GensokyoMapData map, String template, BlockPos local) {
        for (var anchor : map.anchors()) {
            if (anchor.template() == null || !anchor.template().getNamespace().equals("reverie_dreams")
                    || !anchor.template().getPath().equals(template) || anchor.scale() != 1) continue;
            return StructureTemplate.transform(local, GensokyoStructureGeneration.parseMirror(anchor.mirror()),
                    GensokyoStructureGeneration.parseRotation(anchor.rotation()),
                    BlockPos.ZERO).offset(anchor.pos());
        }
        return null;
    }

    static void column(List<GensokyoOldHellTerrain.Span> spans, GensokyoMapData map, int x, int z) {
        var placement = cached;
        if (placement == null || placement.map != map) {
            placement = new Placement(map, resolve(map, "gensokyo/nuclear_fusion_furnace", EMITTER),
                    resolve(map, "gensokyo/chireiden", SKYLIGHT_FLOOR));
            cached = placement;
        }
        var start = placement.start;
        var end = placement.end;
        if (start == null || end == null || start.getX() != end.getX() || start.getZ() != end.getZ()
                || Math.abs(x - start.getX()) + Math.abs(z - start.getZ()) > 1 || start.getY() >= end.getY()) return;
        // The authored sphere and skylights are placed after terrain. Only bore the connecting column.
        spans.add(new GensokyoOldHellTerrain.Span(start.getY()+1, end.getY(), Blocks.AIR.defaultBlockState()));
    }
}
