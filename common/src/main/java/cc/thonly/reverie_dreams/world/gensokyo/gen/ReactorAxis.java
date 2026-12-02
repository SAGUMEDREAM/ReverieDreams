package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import java.util.List;

/** Interface points in the two human-authored templates, before placement transforms. */
public final class ReactorAxis {
    public static final BlockPos EMITTER = new BlockPos(39, 21, 39);
    public static final BlockPos SKYLIGHT_FLOOR = new BlockPos(95, 0, 47);
    private record Placement(GensokyoMapData map, BlockPos start, BlockPos end) {}
    private static volatile Placement cached;

    private ReactorAxis() {}

    private static BlockPos resolve(GensokyoMapData map, String template, BlockPos local) {
        for (var anchor : map.anchors()) {
            if (anchor.template() == null || !anchor.template().getNamespace().equals("reverie_dreams")
                    || !anchor.template().getPath().equals(template) || anchor.scale() != 1) continue;
            return StructureTemplate.transform(local, Mirror.valueOf(anchor.mirror()), Rotation.valueOf(anchor.rotation()),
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
        if (start == null || end == null || x != start.getX() || z != start.getZ()
                || x != end.getX() || z != end.getZ() || start.getY() >= end.getY()) return;
        // The authored sphere and skylights are placed after terrain. Only bore the connecting column.
        spans.add(new GensokyoOldHellTerrain.Span(start.getY()+1, end.getY(), Blocks.AIR.defaultBlockState()));
        var route = GensokyoOldHellTerrain.routeSample(GensokyoOldHellTerrain.DESCENT, x, z);
        if (route.distanceSquared() <= 25) {
            int step = map.seaLevel() + route.floor();
            if (step > start.getY() && step < end.getY()) {
                // A short glazed sleeve separates the beam from walkers on the adjoining stairs.
                spans.add(new GensokyoOldHellTerrain.Span(step, Math.min(step+3,end.getY()), Blocks.GLASS.defaultBlockState()));
            }
        }
    }
}
