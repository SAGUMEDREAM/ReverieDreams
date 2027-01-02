package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.decor.RakedGravelBlock;
import cc.thonly.reverie_dreams.block.decor.RakedGravelGeometry;

import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel;
import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel.Element;
import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel.Face;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;

/** Six groove layouts, each with four endpoint combinations, all using vanilla gravel. */
final class RakedGravelModels {
    private RakedGravelModels() { }
    static void generate(BlockModelGenerators generator, Block block) {
        for (var shape : RakedGravelBlock.Shape.values()) for (int connections = 0; connections < 4; connections++) {
            GeometryModel model = model(shape,connections);
            generator.modelOutput.accept(ReverieDreams.id("block/" + RakedGravelBlock.modelName(shape,connections)), () -> model.toJson());
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(block).with(PropertyDispatch.initial(
                RakedGravelBlock.SHAPE,RakedGravelBlock.NORTH,RakedGravelBlock.EAST,RakedGravelBlock.SOUTH,RakedGravelBlock.WEST)
                .generate((shape,n,e,s,w) -> {
                    int connections = (connected(shape.first,n,e,s,w) ? 1 : 0) | (connected(shape.second,n,e,s,w) ? 2 : 0);
                    return plainVariant(ReverieDreams.id("block/" + RakedGravelBlock.modelName(shape,connections)));
                })));
        var parent = ReverieDreams.id("block/" + RakedGravelBlock.modelName(RakedGravelBlock.Shape.NORTH_SOUTH,0));
        new ModelTemplate(Optional.of(parent), Optional.empty()).create(ReverieDreams.id("block/raked_gravel"), new TextureMapping(), generator.modelOutput);
        generator.registerSimpleItemModel(block,ReverieDreams.id("block/raked_gravel"));
    }
    private static boolean connected(Direction direction, boolean n, boolean e, boolean s, boolean w) {
        return switch (direction) { case NORTH -> n; case EAST -> e; case SOUTH -> s; case WEST -> w; default -> false; };
    }
    private static GeometryModel model(RakedGravelBlock.Shape shape, int connections) {
        Map<String, Identifier> textures = Map.of("particle", Identifier.withDefaultNamespace("block/gravel"),
                "gravel", Identifier.withDefaultNamespace("block/gravel"),
                "groove", Identifier.withDefaultNamespace("block/gray_concrete_powder"));
        List<Element> elements = new ArrayList<>();
        Element base = box(0,0,0,16,RakedGravelGeometry.BASE,16,"gravel");
        base.faces().remove(Direction.UP); elements.add(base);
        for (var patch : RakedGravelGeometry.patches(shape,connections)) {
            double top = patch.groove() ? RakedGravelGeometry.GROOVE : RakedGravelGeometry.RIDGE;
            Element part = box(patch.x1(),RakedGravelGeometry.BASE,patch.z1(),patch.x2(),top,patch.z2(),patch.groove() ? "groove" : "gravel");
            part.faces().remove(Direction.DOWN);
            for (Direction side : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST))
                if (hidden(shape,connections,patch,side)) part.faces().remove(side);
            elements.add(part);
        }
        return new GeometryModel(GeometryModel.BLOCK_PARENT,textures,elements);
    }
    private static boolean hidden(RakedGravelBlock.Shape shape, int connections, RakedGravelGeometry.Patch p, Direction side) {
        if (side == Direction.NORTH && p.z1()==0 || side == Direction.SOUTH && p.z2()==16
                || side == Direction.WEST && p.x1()==0 || side == Direction.EAST && p.x2()==16) return false;
        if (p.groove()) return true;
        if (side.getAxis()==Direction.Axis.Z) {
            int z = side==Direction.NORTH ? p.z1()-1 : p.z2();
            for (int x=p.x1();x<p.x2();x++) if (RakedGravelGeometry.groove(shape,connections,x,z)) return false;
        } else {
            int x = side==Direction.WEST ? p.x1()-1 : p.x2();
            for (int z=p.z1();z<p.z2();z++) if (RakedGravelGeometry.groove(shape,connections,x,z)) return false;
        }
        return true;
    }
    private static Element box(double x1,double y1,double z1,double x2,double y2,double z2,String material) {
        Map<Direction, Face> faces = new EnumMap<>(Direction.class);
        for (Direction direction : Direction.values()) {
            var uv = direction.getAxis()==Direction.Axis.Y ? GeometryModel.coordinates(x1,z1,x2,z2)
                    : GeometryModel.coordinates(0,16-y2,direction.getAxis()==Direction.Axis.Z ? x2-x1 : z2-z1,16-y1);
            faces.put(direction,new Face("#"+(direction==Direction.UP ? material : "gravel"),uv,0));
        }
        return new Element(GeometryModel.coordinates(x1,y1,z1),GeometryModel.coordinates(x2,y2,z2),faces);
    }
}
