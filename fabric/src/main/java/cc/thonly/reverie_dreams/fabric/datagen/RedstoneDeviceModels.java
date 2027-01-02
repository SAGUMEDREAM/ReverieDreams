package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel;
import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel.Element;
import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel.Face;
import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel.Rotation;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import static cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel.coordinates;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Integer UV geometry: one texel per model unit, timber cabinets and copper/iron mechanisms. */
final class RedstoneDeviceModels {
    private RedstoneDeviceModels() {}
    private static Face face(String texture, double... uv) {
        return new Face("#" + texture, coordinates(uv), 0);
    }
    private static Map<String, Identifier> textures(boolean powered, String name) {
        Map<String, Identifier> textures = new LinkedHashMap<>();
        textures.put("particle", Identifier.withDefaultNamespace("block/spruce_planks"));
        textures.put("wood", Identifier.withDefaultNamespace("block/spruce_planks"));
        textures.put("frame", Identifier.withDefaultNamespace("block/stripped_spruce_log"));
        textures.put("copper", Identifier.withDefaultNamespace("block/copper_block"));
        textures.put("iron", Identifier.withDefaultNamespace("block/iron_block"));
        textures.put("dark", Identifier.withDefaultNamespace("block/polished_blackstone"));
        textures.put("dial", Identifier.withDefaultNamespace("block/quartz_block_side"));
        textures.put("indicator", Identifier.withDefaultNamespace(powered ? "block/redstone_block" : "block/red_nether_bricks"));
        if (name != null) textures.put("rail", ReverieDreams.id("block/" + name + (powered ? "_on" : "")));
        return textures;
    }
    private static void box(List<Element> out, String texture, double x, double y, double z, double xx, double yy, double zz) {
        Map<Direction, Face> faces = new EnumMap<>(Direction.class);
        for (Direction side : Direction.values()) {
            Face face = switch(side.getAxis()) {
                case Z -> face(texture,x,16-yy,xx,16-y);
                case X -> face(texture,z,16-yy,zz,16-y);
                case Y -> face(texture,x,z,xx,zz);
            };
            if (side==Direction.NORTH && z==0 || side==Direction.SOUTH && zz==16 || side==Direction.EAST && xx==16
                    || side==Direction.WEST && x==0 || side==Direction.UP && yy==16 || side==Direction.DOWN && y==0) face=face.culled(side);
            faces.put(side,face);
        }
        out.add(new Element(coordinates(x,y,z),coordinates(xx,yy,zz),faces));
    }
    static GeometryModel model(String name, boolean powered) {
        var textures = textures(powered, null); var e = new ArrayList<Element>();
        box(e,"wood",2,2,4,14,14,15);
        box(e,"wood",1,2,2,2,14,15); box(e,"wood",14,2,2,15,14,15);
        box(e,"frame",0,0,0,16,2,16); box(e,"frame",0,14,0,16,16,16);
        for (int x : new int[]{0,14}) for (int z : new int[]{0,14}) box(e,"frame",x,2,z,x+2,14,z+2);
        // Copper straps around the cabinet, with separate iron fasteners.
        for (int x : new int[]{0,15}) box(e,"copper",x,7,2,x+1,9,14);
        box(e,"copper",2,7,15,14,9,16);
        for (int x : new int[]{1,14}) for (int y : new int[]{1,14}) box(e,"iron",x,y,0,x+1,y+1,1);
        switch (name) {
            case "remote_server" -> {
                box(e,"dark",4,3,1,12,5,4); // transformer foot
                box(e,"iron",7,5,1,9,13,4);
                for (int y : new int[]{5,7,9,11}) box(e,"copper",5,y,0,11,y+1,3);
                box(e,"iron",3,12,1,13,13,4);
                box(e,"indicator",7,3,0,9,4,1);
            }
            case "remote_client" -> {
                box(e,"dark",4,3,1,12,5,4);
                box(e,"copper",4,7,0,12,8,4);
                box(e,"iron",4,8,0,5,13,3); box(e,"iron",11,8,0,12,13,3);
                box(e,"copper",3,12,0,6,13,4); box(e,"copper",10,12,0,13,13,4);
                box(e,"iron",7,5,1,9,10,4); box(e,"indicator",7,3,0,9,5,1);
            }
            case "signal_delayer" -> {
                box(e,"dark",3,3,3,13,13,5);
                box(e,"dial",4,4,2,12,12,4);
                box(e,"copper",3,5,0,4,11,4); box(e,"copper",12,5,0,13,11,4);
                box(e,"copper",5,3,0,11,4,4); box(e,"copper",5,12,0,11,13,4);
                for (int x : new int[]{4,11}) for (int y : new int[]{4,11}) box(e,"copper",x,y,0,x+1,y+1,4);
                box(e,"dark",7,7,1,8,11,3); box(e,"dark",8,7,1,11,8,3);
                box(e,"indicator",13,3,0,14,4,1);
            }
            default -> {
                box(e,"copper",3,3,0,13,4,5); box(e,"copper",3,12,0,13,13,5);
                box(e,"copper",3,4,0,4,12,5); box(e,"copper",12,4,0,13,12,5);
                box(e,"dark",4,4,3,12,12,5);
                box(e,"iron",5,5,2,11,11,4);
                box(e,"dark",7,7,1,9,9,3);
                for (int y : new int[]{4,7,10}) box(e,"frame",4,y,0,12,y+1,1);
                box(e,"indicator",13,3,0,14,4,1);
            }
        }
        return new GeometryModel(GeometryModel.BLOCK_PARENT, textures, mesh(e));
    }
    static GeometryModel rail(String name, boolean powered, int slope) {
        var textures=textures(powered,name);
        var e=new ArrayList<Element>();
        Map<Direction, Face> faces=new EnumMap<>(Direction.class);
        faces.put(Direction.UP,face("rail",0,0,16,16));faces.put(Direction.DOWN,face("rail",0,16,16,0));
        var base=new Element(coordinates(0,1,0),coordinates(16,1,16),faces);e.add(base);
        box(e,"copper",4,1,3,5,2,13); box(e,"copper",11,1,3,12,2,13);
        box(e,"copper",5,1,3,11,2,4); box(e,"copper",5,1,12,11,2,13);
        if (name.equals("rail_controller_block")) {
            box(e,"dark",5,1,5,11,2,11); box(e,"indicator",6,1,6,10,2,10);
        } else {
            for (int z : new int[]{5,9}) {
                box(e,"iron",5,1,z,11,2,z+2); box(e,"indicator",7,1,z,9,2,z+2);
            }
        }
        var merged=new ArrayList<Element>();merged.add(base);
        for(var part:mesh(e.subList(1,e.size()))) {
            if(!part.faces().containsKey(Direction.DOWN)) merged.add(part);
        }
        if(slope!=0) for(int i=0;i<merged.size();i++) {
            var part=merged.get(i);
            Map<Direction,Face> slopedFaces=new EnumMap<>(Direction.class);
            part.faces().forEach((side,face)->slopedFaces.put(side,face.withoutCull()));
            merged.set(i,new Element(coordinates(part.from().get(0),part.from().get(1)+8,part.from().get(2)),
                    coordinates(part.to().get(0),part.to().get(1)+8,part.to().get(2)),slopedFaces,
                    Optional.of(new Rotation(coordinates(8,9,8),Direction.Axis.X,slope*45,true)),part.shade()));
        }
        return new GeometryModel(Optional.of(GeometryModel.BLOCK_PARENT),textures,merged,false);
    }

    /** Union the integer mechanisms, remove hidden/overlapping faces, merge coplanar texels. */
    private static List<Element> mesh(List<Element> boxes) {
        String[][][] cells = new String[16][16][16];
        for (var item : boxes) {
            var b=item; var f=b.from(); var t=b.to();
            String material=b.faces().get(Direction.UP).texture().substring(1);
            for(int x=f.get(0).intValue();x<t.get(0).intValue();x++) for(int y=f.get(1).intValue();y<t.get(1).intValue();y++)
                for(int z=f.get(2).intValue();z<t.get(2).intValue();z++) cells[x][y][z]=material;
        }
        var out=new ArrayList<Element>();
        for (String side:List.of("north","south","east","west","up","down")) {
            int axis=side.equals("east")||side.equals("west")?0:side.equals("up")||side.equals("down")?1:2;
            int uAxis=axis==0?2:0, vAxis=axis==1?2:1;
            boolean positive=side.equals("east")||side.equals("up")||side.equals("south");
            for(int plane=0;plane<=16;plane++) {
                String[][] grid=new String[16][16];
                int a=positive?plane-1:plane;
                if(a<0||a>=16)continue;
                for(int u=0;u<16;u++)for(int v=0;v<16;v++) {
                    int[] at=new int[3];at[axis]=a;at[uAxis]=u;at[vAxis]=v;
                    String material=cells[at[0]][at[1]][at[2]];if(material==null)continue;
                    at[axis]+=positive?1:-1;
                    if(at[axis]<0||at[axis]>=16||cells[at[0]][at[1]][at[2]]==null) grid[u][v]=material;
                }
                for(int v=0;v<16;v++)for(int u=0;u<16;u++) {
                    String material=grid[u][v];if(material==null)continue;
                    int width=1,height=1;
                    while(u+width<16&&material.equals(grid[u+width][v]))width++;
                    outer:while(v+height<16) {for(int n=0;n<width;n++)if(!material.equals(grid[u+n][v+height]))break outer;height++;}
                    for(int x=0;x<width;x++)for(int y=0;y<height;y++)grid[u+x][v+y]=null;
                    double[] from=new double[3],to=new double[3];from[axis]=to[axis]=plane;
                    from[uAxis]=u;to[uAxis]=u+width;from[vAxis]=v;to[vAxis]=v+height;

                    var surfaces=new EnumMap<Direction,Face>(Direction.class);var surface=axis==1?face(material,u,v,u+width,v+height):face(material,u,16-v-height,u+width,16-v);
                    if(plane==0||plane==16)surface=surface.culled(Direction.byName(side));
                    surfaces.put(Direction.byName(side),surface);out.add(new Element(coordinates(from),coordinates(to),surfaces));
                }
            }
        }
        return out;
    }

}
