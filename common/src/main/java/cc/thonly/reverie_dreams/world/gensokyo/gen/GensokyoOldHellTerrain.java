package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Local TH11 terrain prototype: Wind Cave, Deep Road, former capital reserve,
 * palace chamber and the deeper furnace. Coordinates and walking grades are
 * Minecraft adaptations, not claims about canonical distances or floor plans.
 * All Y values follow sea level; existing saved chunks are never rewritten.
 */
public final class GensokyoOldHellTerrain {
    record Span(int bottom, int top, BlockState state) {}
    record Node(int x, int z, int y) {}
    record RouteSample(double distanceSquared, double grade, int floor, BlockState ground, boolean endCap) {}
    private record Chamber(int x, int z, int rx, int rz, int y, int height) {}
    // Routes use world X/Z and sea-relative Y, shared by generation and the underground atmosphere.
    private record Layout(Map<String, Chamber> chambers, List<Node> approach, List<Node> arrival,
                          List<Node> palaceRoad, List<Node> descent, List<Integer> hangerRows) {
        static Layout load() {
            String path = "/data/reverie_dreams/gensokyo/old-hell-layout.json";
            try (var stream = Objects.requireNonNull(Layout.class.getResourceAsStream(path), path);
                 var reader = new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8)) {
                return new com.google.gson.Gson().fromJson(reader, Layout.class);
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        }
    }
    private static final Layout LAYOUT = Layout.load();
    private static final Chamber CAPITAL = Objects.requireNonNull(LAYOUT.chambers.get("capital"));
    private static final Chamber PRISON = Objects.requireNonNull(LAYOUT.chambers.get("prison"));
    private static final Chamber PALACE = LAYOUT.chambers.get("palace");
    private static final Chamber FURNACE = LAYOUT.chambers.get("furnace");
    // Level ground shared by the city streets. The rock beneath it stays continuous.
    static final int CITY_EAST = 4016;
    private static final List<Chamber> CHAMBERS = List.of(CAPITAL, PALACE, PRISON, FURNACE);
    static final Node CITY_GATE = LAYOUT.palaceRoad.getFirst();
    static final List<Node> ARRIVAL = List.copyOf(LAYOUT.arrival);
    static final List<Node> MAIN = java.util.stream.Stream.of(LAYOUT.approach, ARRIVAL, LAYOUT.palaceRoad)
            .flatMap(List::stream).toList();
    static final List<Node> DESCENT = List.copyOf(LAYOUT.descent);
    // Empty vanilla chunk sections read back as AIR, including fully carved sections.
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState STONE = Blocks.STONE.defaultBlockState();

    private GensokyoOldHellTerrain() {}

    /** Match the generated capital cavity without loading map data on the render thread. */
    public static boolean inCapitalSpace(double x,double y,double z,int seaLevel) {
        return inside(CAPITAL,x,y,z,seaLevel)
                || GensokyoOldCapitalLandscape.containsLowCavity(x,y,z,seaLevel);
    }

    /** Include the excavated shoulders beyond the narrower atmospheric route. */
    public static boolean excludesHairballs(BlockPos pos, int seaLevel) {
        int x = pos.getX(), z = pos.getZ(), y = pos.getY();
        if (!containsColumn(x, z) || y >= seaLevel + 20) return false;
        return inDeepChamber(x, y, z, seaLevel)
                || z < 8620 && inTunnel(MAIN, x, y, z, seaLevel, 8, 14)
                || inTunnel(DESCENT, x, y, z, seaLevel, 5, 9);
    }

    private static boolean inTunnel(List<Node> route, int x, int y, int z, int sea, int radius, int clearance) {
        var row = routeSample(route, x, z);
        int floor = sea + row.floor();
        return y > floor && y < tunnelRoof(x, z, floor, row.distanceSquared(), radius, clearance, false);
    }

    public static boolean inDeepChamber(double x,double y,double z,int seaLevel) {
        if(GensokyoOldCapitalLandscape.containsLowCavity(x,y,z,seaLevel))return true;
        if(CHAMBERS.stream().anyMatch(c->inside(c,x,y,z,seaLevel)))return true;
        // Both excavations open into galleries through the intervening rock stratum.
        // Camera points in that stratum must use the same sky and fog as the two chambers.
        double upper = chamberRadius(PALACE, x, z);
        if (upper < 1 && chamberRadius(FURNACE, x, z) < 1
                && y <= chamberFloor(PALACE, x, z, seaLevel) + 1
                && y > chamberFloor(FURNACE, x, z, seaLevel)) return true;
        if(z<8640&&inRoute(MAIN,x,y,z,seaLevel,8,14))return true;
        return inRoute(DESCENT,x,y,z,seaLevel,5,9)
                || GensokyoOldHellDetails.inBasin(x,y,z,seaLevel);
    }

    /** Local heat glow for the former prison; not a change to physical block light or mob spawning. */
    public static float prisonWarmth(double x,double y,double z,int seaLevel) {
        var c=PRISON;double q=chamberRadius(c,x,z);
        if(q>=1)return 0;
        double bottom=seaLevel-512,roof=chamberRoof(c,x,z,seaLevel,q);
        if(y<=bottom||y>=roof)return 0;
        return (float)(Math.clamp((1-Math.sqrt(q))*4,0,1)*Math.clamp((y-bottom)/8,0,1)*Math.clamp((roof-y)/8,0,1));
    }

    private static boolean inRoute(List<Node> route,double x,double y,double z,int sea,int radius,int clearance) {
        for(int i=1;i<route.size();i++) {
            var a=route.get(i-1);var b=route.get(i);double dx=b.x-a.x,dz=b.z-a.z;
            double t=Math.clamp(((x-a.x)*dx+(z-a.z)*dz)/(dx*dx+dz*dz),0,1);
            double d=(x-a.x-t*dx)*(x-a.x-t*dx)+(z-a.z-t*dz)*(z-a.z-t*dz);
            double floor=sea+a.y+t*(b.y-a.y);
            if(d<radius*radius&&y>floor&&y<floor+4+clearance*Math.sqrt(1-d/(radius*radius)))return true;
        }
        return false;
    }

    private static boolean inside(Chamber c,double x,double y,double z,int seaLevel) {
        double q=chamberRadius(c,x,z);
        if(q>=1)return false;
        int floor=chamberFloor(c,x,z,seaLevel),roof=chamberRoof(c,x,z,seaLevel,q);
        return y>floor&&y<roof;
    }

    private static double chamberRadius(Chamber c,double x,double z) {
        double dx=(x-c.x)/c.rx,dz=(z-c.z)/c.rz;
        double warp=1.08+.13*rockNoise(x,z,53,17)+.07*rockNoise(x,z,21,31);
        return (dx*dx+dz*dz)/warp;
    }

    private static int chamberRoof(Chamber c,double x,double z,int sea,double q) {
        // Retain the high central vault, but soften the short waves where the
        // ceiling already drops steeply towards the chamber rim.
        double rim = Math.clamp((q - .52) / .45, 0, 1);
        rim *= rim * (3 - 2 * rim);
        double ribs = 23 * rockNoise(x,z,47,53)
                + (11 - 5 * rim) * rockNoise(x,z,19,71)
                + (4 - 3 * rim) * rockNoise(x,z,7,97);
        int roof=sea+c.y+8+(int)((c.height-8)*Math.sqrt(1-q)+ribs);
        if(c.y < -400)return lowerCaveCeiling(x,z,sea,roof);
        // The palace needs clearance, but a clipped rectangular minimum left a flat roof
        // and vertical walls at its footprint. Blend a rough rock vault beyond all four edges.
        double edge=Math.hypot(Math.max(3824-x,Math.max(0,x-4016)),Math.max(7680-z,Math.max(0,z-7768)));
        double weight=Math.clamp(1-edge/72,0,1);weight=weight*weight*(3-2*weight);
        int vault=sea-266+(int)Math.round(14*rockNoise(x,z,67,401)+7*rockNoise(x,z,23,409));
        roof=Math.max(roof,(int)Math.round(roof+(vault-roof)*weight));
        return roof;
    }

    private static int chamberFloor(Chamber c,double x,double z,int sea) {
        if(c.y < -400)return sea+c.y+(int)Math.round(15*rockNoise(x,z,61,419)+7*rockNoise(x,z,23,431)+3*rockNoise(x,z,9,439));
        double relief=c==CAPITAL
                ?8*rockNoise(x,z,29,113)+4*rockNoise(x,z,11,131)
                :15*rockNoise(x,z,61,419)+7*rockNoise(x,z,23,431)+3*rockNoise(x,z,9,439);
        if(c==CAPITAL) {
            // Rising talus meets the vaulted wall over a broad belt outside the town.
            // Keep the river banks, residential floor and shared palace chamber level.
            double shore=Math.clamp((z-(CITY_GATE.z()+230))/38,0,1);
            double rim=Math.clamp((chamberRadius(c,x,z)-.50)/.53,0,1);
            relief+=shore*rim*rim*(20+6*rockNoise(x,z,61,457));
        }
        return sea+c.y+(int)Math.round(relief*(1-upperGroundWeight(x,z)));
    }

    /** Distance outside the level city ground, or zero within it. */
    private static double cityDistance(double x,double z) {
        return Math.hypot(Math.max(3528-x,Math.max(0,x-CITY_EAST)),Math.max(7824-z,Math.max(0,z-8048)));
    }

    private static double upperGroundWeight(double x,double z) {
        double palace=Math.hypot(Math.max(3808-x,Math.max(0,x-4016)),Math.max(7616-z,Math.max(0,z-7824)));
        double weight=Math.clamp(1-Math.min(palace,cityDistance(x,z))/48,0,1);
        return weight*weight*(3-2*weight);
    }

    // Keep a continuous stratum beneath the upper land while the lower roof tapers into the surrounding caves.
    static int lowerCaveCeiling(double x,double z,int sea,int roof) {
        int cap=sea-433+(int)Math.round(7*rockNoise(x,z,53,467)+2*rockNoise(x,z,17,479));
        return roof-(int)Math.round(Math.max(0,roof-cap)*upperGroundWeight(x,z));
    }

    static int chamberGround(double x,double z,int sea) {
        int ground=Integer.MAX_VALUE;
        for(var c:CHAMBERS)if(chamberRadius(c,x,z)<1)ground=Math.min(ground,chamberFloor(c,x,z,sea));
        return ground;
    }

    /** The thermal basin meets the furnace vault underneath the higher palace chamber.
     * Blend the connecting roof before reaching the ellipse edge, where the lowest chamber
     * used by chamberGround switches abruptly from the furnace floor to the upper floor. */
    static int basinRoof(int x, int z, int sea, int surface) {
        int ground = chamberGround(x, z, sea);
        double rim = chamberRadius(FURNACE, x, z);
        if (rim > 0.54 && rim < 1) {
            int adjacent = Integer.MAX_VALUE;
            for (var chamber : CHAMBERS)
                if (chamber != FURNACE && chamberRadius(chamber, x, z) < 1)
                    adjacent = Math.min(adjacent, chamberFloor(chamber, x, z, sea));
            if (adjacent != Integer.MAX_VALUE) {
                double blend = (rim - 0.54) / 0.46;
                blend *= blend * (3 - 2 * blend);
                ground += (int) Math.round((adjacent - ground) * blend);
            }
        }
        return lowerCaveCeiling(x, z, sea, Math.max(surface + 8, ground + 1));
    }

    /** Coherent, non-periodic rock masses; identical for collision, generation and fog bounds. */
    static double rockNoise(double x,double z,double scale,long salt) {
        double px=x/scale,pz=z/scale;int ix=(int)Math.floor(px),iz=(int)Math.floor(pz);
        double tx=px-ix,tz=pz-iz;tx=tx*tx*(3-2*tx);tz=tz*tz*(3-2*tz);
        double a=rockHash(ix,iz,salt),b=rockHash(ix+1,iz,salt),c=rockHash(ix,iz+1,salt),d=rockHash(ix+1,iz+1,salt);
        return (a+(b-a)*tx)*(1-tz)+(c+(d-c)*tx)*tz;
    }

    static double rockHash(int x,int z,long salt) {
        long h=x*341873128712L^z*132897987541L^salt;
        h=(h^(h>>>30))*0xbf58476d1ce4e5b9L;h=(h^(h>>>27))*0x94d049bb133111ebL;h^=h>>>31;
        return (h>>>11)*0x1.0p-53*2-1;
    }

    static boolean enabled(GensokyoMapData map) {
        return map.mapVersion() >= 46 && map.id().equals(GensokyoChunkGenerator.DEFAULT_MAP);
    }

    static boolean containsColumn(int x, int z) { return x>=3280 && x<=4260 && z>=7570 && z<=8720; }

    static List<Span> column(GensokyoMapData map, int x, int z) {
        if (!enabled(map) || !containsColumn(x,z)) return List.of();
        var spans = new ArrayList<Span>(10);
        for (var c : CHAMBERS) {
            double q=chamberRadius(c,x,z);
            if(q>=1)continue;
            int floor=chamberFloor(c,x,z,map.seaLevel());
            int roof=chamberRoof(c,x,z,map.seaLevel(),q);
            int base = floor - 3;
            if (c == PALACE && chamberRadius(CAPITAL,x,z) < 1) {
                base = Math.min(base, chamberFloor(CAPITAL,x,z,map.seaLevel()));
            }
            spans.add(new Span(base,floor+1,STONE));
            spans.add(new Span(floor+1,roof,AIR));
            // The palace-side roof trim can fall inside the taller capital cavity.
            // Keep the higher of the two vaults open across the entire overlap.
            int rockBottom = floor + 1;
            int trimBottom = roof;
            if (c == PALACE) {
                double capitalRadius = chamberRadius(CAPITAL, x, z);
                if (capitalRadius < 1 && roof >= chamberFloor(CAPITAL, x, z, map.seaLevel())) {
                    int openTo = chamberRoof(CAPITAL, x, z, map.seaLevel(), capitalRadius);
                    rockBottom = Math.max(rockBottom, openTo);
                    trimBottom = Math.max(roof, openTo);
                }
            }
            if (trimBottom < roof + 3 && Math.sin(x*.025)+Math.cos(z*.031) > .6) {
                spans.add(new Span(trimBottom, roof + 3, Blocks.TUFF.defaultBlockState()));
            }
            boolean protectedSpace=cityDistance(x,z)==0
                    ||x>=3824&&x<=4016&&z>=7616&&z<=7824;
            if(c==CAPITAL) {
                double taper=Math.clamp(cityDistance(x,z)/36,0,1);
                double band=Math.clamp((q-.32)/.5,0,1)*taper*taper*(3-2*taper);
                int shelf=(int)Math.round(band*(8+7*rockNoise(x,z,49,557)+4*rockNoise(x,z,19,563)));
                if(shelf>0) {
                    int cap=Math.min(floor+shelf,roof-1);
                    spans.add(new Span(floor,cap-2,Blocks.ANDESITE.defaultBlockState()));
                    spans.add(new Span(Math.max(floor,cap-2),cap+1,Blocks.TUFF.defaultBlockState()));
                }
            } else if(!protectedSpace&&q>.35) {
                double field=Math.sin(x*.087)+Math.cos(z*.063)+Math.sin((x+z)*.041);
                if(field>1.5) {
                    int mass=(int)((field-1.5)*18);
                    int hangingBottom = Math.max(rockBottom, roof - mass);
                    if (hangingBottom < roof) {
                        spans.add(new Span(hangingBottom, roof, Blocks.ANDESITE.defaultBlockState()));
                    }
                }
            }
        }
        GensokyoOldHellDetails.basins(spans,map,x,z);
        arrivalLedge(spans,map,x,z);
        GensokyoOldCapitalLandscape.column(spans,map,x,z);
        path(spans,map,x,z,MAIN,8,14);
        path(spans,map,x,z,DESCENT,5,9);
        windCave(spans,map,x,z);
        deepRoadBridge(spans,map,x,z);
        GensokyoOldCapitalDistrict.column(spans,map,x,z);
        GensokyoOldCapitalLandscape.southernYard(spans,map,x,z);
        OldCapitalQuayside.column(spans, x, z, map.seaLevel() - 400);
        GensokyoOldHellDetails.navigation(spans,map,x,z);
        upperTurn(spans,map,x,z);
        furnaceLanding(spans,map,x,z);
        if (x>=4100 && x<=4150 && z>=7770 && z<=7805)
            FormerHellGrounds.walks(spans,x,z,map.seaLevel(),y->foundation(map,x,z,y));
        structureFoundations(spans,map,x,z);
        GensokyoPalaceGardens.column(spans,map,x,z);
        suspendPalaceFlight(spans,map,x,z);
        ReactorAxis.column(spans,map,x,z);
        return List.copyOf(spans);
    }

    /** Rock buttress follows the west descent into the chamber. Taper it before the
     * natural bank, leaving space beneath the short crossing at the foot of the flight. */
    private static void arrivalLedge(List<Span> spans,GensokyoMapData map,int x,int z) {
        var bend=ARRIVAL.get(2);
        if(x<bend.x()-65 || x>ARRIVAL.get(8).x()+10 || z<bend.z()-190 || z>ARRIVAL.getFirst().z()+56) return;
        var route=routeSample(MAIN,x,z);
        if(route.floor()<=CAPITAL.y || route.floor()>-240) return;
        double side=Math.sqrt(route.distanceSquared());
        double shelf=8 + 2*rockNoise(x,z,18,573);
        int ridge=map.seaLevel()+route.floor()-1;
        int toe=chamberFloor(CAPITAL,x,z,map.seaLevel());
        int top=ridge-(int)Math.ceil(Math.max(0,side-shelf)*1.45);
        if(top<=toe || chamberRadius(CAPITAL,x,z)>=1) return;
        spans.add(new Span(toe-2,top-4,STONE));
        spans.add(new Span(Math.max(toe-2,top-4),top,Blocks.TUFF.defaultBlockState()));
        spans.add(new Span(top,top+1,Blocks.ANDESITE.defaultBlockState()));
    }

    private static void upperTurn(List<Span> spans,GensokyoMapData map,int x,int z) {
        // The diagonal shortcut across the inside corner needs the same complete stair rows.
        int distance=(x-3920)*(x-3920)+(z-7770)*(z-7770);
        if(z<7763||distance>100)return;
        var row=routeSample(DESCENT.subList(2,4),x,z);int y=map.seaLevel()+row.floor();
        spans.add(new Span(roadBase(map,x,z,y),y,STONE));
        spans.add(new Span(y,y+1,row.ground()));
        spans.add(new Span(y+1,y+6,AIR));
        if(distance>=81&&routeSample(DESCENT,x,z).distanceSquared()>20.3) {
            spans.add(new Span(y+1,y+2,Blocks.STONE_BRICKS.defaultBlockState()));
            boolean lamp=Math.floorMod(x+2*z,7)==0;
            spans.add(new Span(y+2,y+3,(lamp?Blocks.STONE_BRICKS:Blocks.STONE_BRICK_SLAB).defaultBlockState()));
            if(lamp)spans.add(new Span(y+3,y+4,Blocks.LANTERN.defaultBlockState()));
        }
    }

    private static void structureFoundations(List<Span> spans,GensokyoMapData map,int x,int z) {
        // A continuous slab supports the hall. The basement template cuts its own entrance.
        if(x>=3824&&x<=4016&&z>=7680&&z<=7768)
            spans.add(new Span(map.seaLevel()-401,map.seaLevel()-399,STONE));
        if(GensokyoOldHellDetails.furnaceFootprint(x,z)) {
            int floor=map.seaLevel()-592;
            spans.add(new Span(map.seaLevel()-639,floor,Blocks.BASALT.defaultBlockState()));
            spans.add(new Span(floor,floor+1,STONE));
        }
        // The template's stair piers end at the old cave floor, above the new lake bed.
        if(x==3875&&z>=7675&&z<=7715&&(z-7675)%8==0) {
            int floor=map.seaLevel()-592;
            spans.add(new Span(foundation(map,x,z,floor),floor,Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()));
        }
    }

    private static void furnaceLanding(List<Span> spans,GensokyoMapData map,int x,int z) {
        var landing = DESCENT.get(DESCENT.size()-2);
        int distance=(x-landing.x)*(x-landing.x)+(z-landing.z)*(z-landing.z);
        if(distance>81)return;
        int floor=map.seaLevel()-592;
        spans.add(new Span(foundation(map,x,z,floor),floor+1,Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()));
        spans.add(new Span(floor+1,floor+5,AIR));
        boolean passage=routeSample(DESCENT,x,z).distanceSquared()<=9||x<=landing.x&&Math.abs(z-DESCENT.getLast().z)<=2;
        if(distance>=64&&!passage)spans.add(new Span(floor+1,floor+2,Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState()));
    }

    /** TH11 stage 1's dark, damp stalactite cave. Lamps are walking aids for Minecraft. */
    private static void windCave(List<Span> spans,GensokyoMapData map,int x,int z) {
        int side=Math.abs(x-3424);
        if(z<8536||z>=8620||side>8)return;
        int floor=map.seaLevel()+routeSample(MAIN,3424,z).floor();
        int roof = tunnelRoof(x, z, floor, side * side, 8, 14, false);
        // Patch the actual arched ceiling; each hanging tip has a solid support.
        boolean cluster=side>=4&&side<=6&&Math.floorMod(z+side*3,17)<=2;
        if(cluster) {
            spans.add(new Span(roof,roof+2,Blocks.DRIPSTONE_BLOCK.defaultBlockState()));
            int length=1+Math.floorMod(z+side,3);
            for(int i=1;i<=length;i++)spans.add(new Span(roof-i,roof-i+1,
                    Blocks.POINTED_DRIPSTONE.defaultBlockState()
                            .setValue(BlockStateProperties.VERTICAL_DIRECTION,Direction.DOWN)
                            .setValue(BlockStateProperties.DRIPSTONE_THICKNESS,
                                    i==length?DripstoneThickness.TIP:i==1?DripstoneThickness.BASE:DripstoneThickness.FRUSTUM)));
        }
        if(side>=6) {
            var rock=(Math.floorMod(z/3+side,5)<2?Blocks.MOSSY_COBBLESTONE:Blocks.TUFF).defaultBlockState();
            spans.add(new Span(floor-1,floor+1,rock));
            if(side==8)spans.add(new Span(floor+1,roof+2,rock));
        }
        // Keep the central five-block route and both joins free of posts and hanging rock.
        if(side==4&&Math.floorMod(8636-z,8)==0) {
            spans.add(new Span(floor+1,floor+2,Blocks.MOSSY_COBBLESTONE.defaultBlockState()));
            spans.add(new Span(floor+2,floor+3,Blocks.LANTERN.defaultBlockState()));
        }
        // Kisume's well bucket hangs beside the path, out of the walking lane.
        if(x==3420&&z==8568) {
            spans.add(new Span(floor+3,floor+4,Blocks.BARREL.defaultBlockState()
                    .setValue(BlockStateProperties.FACING,Direction.UP).setValue(BlockStateProperties.OPEN,true)));
            spans.add(new Span(floor+4,roof,Blocks.IRON_CHAIN.defaultBlockState()));
        }
    }

    /** Yamame's web closes one side of the shaft beside the bridge. Its spokes run on to the rock. */
    private static boolean spiderWeb(int x,int y,int z) {
        if(z!=8333)return false;
        int across=x-3377,up=y+120,a=Math.abs(across),b=Math.abs(up);
        if(a==b||up==0||across==0&&b<=13)return true;
        // Threads between the spokes sag towards the hub, which gives an orb web its scalloped rings.
        double angle=Math.atan2(up,across)/(Math.PI/4),bow=Math.abs(angle-Math.round(angle))*2;
        double radius=Math.hypot(across,up);
        for(int ring:new int[]{4,8,12})if(Math.abs(radius-ring*(.86+.14*(1-bow)*(1-bow)))<.62)return true;
        return false;
    }

    /** TH11's vertical passage; the plain bridge/rails use WaHH 28 as a later official reference.
     * Dimensions, timber and lanterns are Minecraft adaptations, not canonical measurements. */
    private static void deepRoadBridge(List<Span> spans,GensokyoMapData map,int x,int z) {
        double dx=(x-3376+6*rockNoise(x,z,15,229))/24.0;
        double dz=(z-8320+5*rockNoise(x,z,13,251))/28.0,q=dx*dx+dz*dz;
        int sea=map.seaLevel(),deck=sea-128;
        if(q<1) {
            int bottom=sea-224+(int)(24*q*q+6*rockNoise(x,z,9,269)+2*rockNoise(x,z,4,283));
            int roof=Math.min(sea-56,sea-64+(int)(-24*q*q+8*rockNoise(x,z,11,307)+4*rockNoise(x,z,5,331)));
            spans.add(new Span(bottom-3,bottom+1,STONE));
            spans.add(new Span(bottom+1,roof,AIR));
            BridgeShrine.eyes(spans,x,z,bottom);
            for(int y=-150;z==8333&&y<=-90;y++)if(spiderWeb(x,y,z)&&sea+y>bottom&&sea+y<roof)
                spans.add(new Span(sea+y,sea+y+1,Blocks.COBWEB.defaultBlockState()));
            // The bridge lanterns only reach the lowest threads. A faint glow behind the web shows its whole shape.
            int hub=Math.abs(x-3377);
            if(z==8334&&(hub==0||hub==7||hub==14))for(int up:hub==0?new int[]{-9,0,9}:new int[]{-hub,0,hub})
                if(sea-120+up>bottom&&sea-120+up<roof)spans.add(new Span(sea-120+up,sea-119+up,
                        Blocks.LIGHT.defaultBlockState().setValue(BlockStateProperties.LEVEL,9)));
            // Subdued green-grey rock echoes the game's wavy ceiling without adding new lore.
            int vein=Math.floorMod(x/3+z/5,7);
            var ceiling=(vein==0?Blocks.MOSSY_COBBLESTONE:vein<3?Blocks.TUFF:Blocks.STONE).defaultBlockState();
            spans.add(new Span(roof,roof+3,ceiling));
        }
        BridgeShrine.column(spans,deck,x,z,q<1,!map.anchors().isEmpty());
        // Copper lanterns burn green, the colour of the bridge princess's eyes.
        var lantern=Blocks.COPPER_LANTERN.waxedOxidized().defaultBlockState();
        if(x==3340&&z==8332||x==3412&&z==8308) {
            spans.add(new Span(deck,deck+1,Blocks.STONE_BRICKS.defaultBlockState()));
            spans.add(new Span(deck+1,deck+3,Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState()));
            spans.add(new Span(deck+3,deck+4,lantern));
        }
        // Leave the two right-angle landings outside the rails, so either direction can turn.
        if(x<3348||x>3404||Math.abs(z-8320)>3)return;
        boolean post=(x-3348)%8==0,edge=Math.abs(z-8320)==3;
        if(post||edge)spans.add(new Span(deck-1,deck,Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS,edge?Direction.Axis.X:Direction.Axis.Z)));
        // Few people cross any more, so replacement boards of another wood were never matched.
        spans.add(new Span(deck,deck+1,(rockHash(x,z,971)>.5?Blocks.DARK_OAK_PLANKS:Blocks.SPRUCE_PLANKS).defaultBlockState()));
        spans.add(new Span(deck+1,deck+5,AIR));
        var gate=z==8317?BridgeShrine.gate(x):null;
        if(gate!=null)spans.add(new Span(deck+1,deck+2,gate));
        else if(edge) {
            var rail=Blocks.SPRUCE_FENCE.defaultBlockState().setValue(FenceBlock.EAST,true).setValue(FenceBlock.WEST,true);
            spans.add(new Span(deck+1,deck+(post?3:2),post?Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState():rail));
            if(post)spans.add(new Span(deck+3,deck+4,lantern));
        }
    }

    private static int tunnelRoof(int x, int z, int floor, double distanceSquared,
                                  int radius, int clearance, boolean mouth) {
        double width = mouth ? radius : radius + 2 + 1.5 * (rockNoise(x,z,17,157) + 1);
        if (distanceSquared > width * width) return floor;
        double crown = Math.sqrt(Math.max(0, 1 - distanceSquared / (width * width)));
        double relief = mouth ? 0 : 4 * rockNoise(x,z,9,173);
        return floor + 5 + Math.max(0, (int) (clearance * crown + relief));
    }

    private static void path(List<Span> spans,GensokyoMapData map,int x,int z,List<Node> path,int radius,int clearance) {
        var sample=routeSample(path,x,z);
        double best=sample.distanceSquared();
        if(path==MAIN && z>=8656)radius=3;
        if(path==MAIN && sample.floor()==CAPITAL.y && z>=CITY_GATE.z()-5 && x<=CITY_GATE.x())radius=3;
        int floor=map.seaLevel()+sample.floor();
        boolean mouth=path==MAIN && z>=8620;
        int terrain=map.heightAt(x,z);
        if(mouth && best>9) {
            double side=Math.sqrt(best)-3;
            int bank=terrain>floor?Math.min(terrain,floor+(int)Math.ceil(side*1.5)):
                    Math.max(terrain,floor-(int)Math.ceil(side));
            if(best<=32*32 && bank!=terrain) {
                if(terrain<bank-3)spans.add(new Span(terrain,bank-3,STONE));
                spans.add(new Span(Math.min(terrain,bank-3),bank,Blocks.DIRT.defaultBlockState()));
                spans.add(new Span(bank,bank+1,Blocks.GRASS_BLOCK.defaultBlockState()));
                if(bank<terrain)spans.add(new Span(bank+1,terrain+8,AIR));
            }
            return;
        }
        int roof = tunnelRoof(x, z, floor, best, radius, clearance, mouth);
        if (roof <= floor) return;
        if(best>radius*radius) {
            // Excavated rock shoulders remain rock, rather than widening the paved stair deck.
            spans.add(new Span(floor+1,roof,AIR));
            return;
        }
        if(mouth)roof=Math.max(roof,terrain+8);
        BlockState ground=sample.ground();
        if(mouth) {
            long halfSteps=Math.round(sample.grade()*2)+2;
            boolean slab=(halfSteps&1)!=0;
            floor=map.seaLevel()+(int)Math.floorDiv(halfSteps,2)-(slab?0:1);
            ground=(slab?Blocks.COBBLESTONE_SLAB:Blocks.COBBLESTONE).defaultBlockState();
        }
        int base=mouth?Math.min(floor-2,terrain):roadBase(map,x,z,floor);
        spans.add(new Span(base,floor-2,Blocks.STONE_BRICKS.defaultBlockState()));
        spans.add(new Span(Math.max(base,floor-2),floor,STONE));
        spans.add(new Span(floor,floor+1,ground));
        spans.add(new Span(floor+1,roof,AIR));
    }

    /** A stair row shares one elevation across its width; flat rows stay flat between rises. */
    static RouteSample routeSample(List<Node> path,int x,int z) {
        double best=Double.POSITIVE_INFINITY,tAt=0; Node from=null,to=null;
        boolean endCap=false;
        for(int i=1;i<path.size();i++) {
            var a=path.get(i-1);var b=path.get(i);double dx=b.x-a.x,dz=b.z-a.z;
            double raw=((x-a.x)*dx+(z-a.z)*dz)/(dx*dx+dz*dz),t=Math.clamp(raw,0,1);
            double ex=x-a.x-t*dx,ez=z-a.z-t*dz,d=ex*ex+ez*ez;
            if(d<best){best=d;tAt=t;from=a;to=b;endCap=i==1&&raw<0||i==path.size()-1&&raw>1;}
        }
        int dx=to.x-from.x,dz=to.z-from.z;
        boolean alongX=Math.abs(dx)>Math.abs(dz);
        int start=alongX?from.x:from.z,end=alongX?to.x:to.z,at=alongX?x:z;
        double length=Math.abs(end-start);
        // Steep shafts retain their run; gentler flights have level turning landings.
        double landing=Math.min(6,Math.max(0,(length-Math.abs(to.y-from.y))/2));
        if(path==MAIN&&from.z>=8528&&to.z>=8528)landing=0;
        double first=rowGrade(from,to,start,end,at,landing),last=rowGrade(from,to,start,end,at+1,landing);
        int low=(int)Math.floor(Math.min(first,last)+1e-8),high=(int)Math.floor(Math.max(first,last)+1e-8);
        var ground=STONE;
        if(high>low) {
            Direction uphill=alongX?(last>first?Direction.EAST:Direction.WEST):(last>first?Direction.SOUTH:Direction.NORTH);
            ground=Blocks.COBBLESTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,uphill);
        }
        return new RouteSample(best,from.y+tAt*(to.y-from.y),high,ground,endCap);
    }

    private static double rowGrade(Node from,Node to,int start,int end,int at,double landing) {
        if(from.y==to.y)return from.y;
        double distance=(at-start)*Math.signum(end-start),length=Math.abs(end-start);
        double t=Math.clamp((distance-landing)/(length-2*landing),0,1);
        return from.y+t*(to.y-from.y);
    }

    static int foundation(GensokyoMapData map,int x,int z,int floor) {
        int base=floor-3;
        for(var c:CHAMBERS)if(chamberRadius(c,x,z)<1)
            base=Math.min(base,chamberFloor(c,x,z,map.seaLevel())-3);
        base=GensokyoOldHellDetails.foundation(x,z,map.seaLevel(),base);
        // A load path above the manual furnace must not fill its authored interior.
        int furnaceTop=map.seaLevel()-482;
        if(GensokyoOldHellDetails.furnaceFootprint(x,z)&&floor>=furnaceTop)base=Math.max(base,furnaceTop);
        return base;
    }

    // The first stair crosses the reactor's authored, mostly empty roof selection.
    // Hang this flight from the continuous palace foundation instead of using the selection lid as ground.
    private static boolean aboveReactor(int x, int z) {
        var entry = DESCENT.getFirst();
        return Math.abs(x-entry.x) <= 10 && z >= entry.z-5 && z <= DESCENT.get(2).z
                && GensokyoOldHellDetails.furnaceFootprint(x,z);
    }

    private static void suspendPalaceFlight(List<Span> spans, GensokyoMapData map, int x, int z) {
        if (!aboveReactor(x,z)) return;
        var entry = DESCENT.getFirst();
        int side = Math.abs(x-entry.x);
        if (side > 5 || !LAYOUT.hangerRows.contains(z)) return;
        int floor = map.seaLevel() + routeSample(DESCENT,x,z).floor();
        int anchor = map.seaLevel() + PALACE.y - 1;
        spans.add(new Span(floor-3,floor-2,Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()));
        if (side == 5 && floor < anchor) {
            spans.add(new Span(floor-2,floor+1,Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()));
            spans.add(new Span(floor+1,anchor,Blocks.IRON_CHAIN.defaultBlockState()));
            spans.add(new Span(anchor,anchor+1,Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()));
        }
    }

    static int roadBase(GensokyoMapData map,int x,int z,int floor) {
        if (aboveReactor(x,z) && floor >= map.seaLevel() + DESCENT.get(1).y) return floor-3;
        var westBank=ARRIVAL.get(9);
        var eastBank=ARRIVAL.get(10);
        if(x>=westBank.x() && x<=eastBank.x() && Math.abs(z-westBank.z())<=10 &&
                floor==map.seaLevel()+westBank.y() && GensokyoOldCapitalLandscape.riverMargin(x,z)<=1)
            return floor-2;
        int bed=foundation(map,x,z,floor);
        if(floor-bed<=16)return bed;
        var main=routeSample(MAIN,x,z);var descent=routeSample(DESCENT,x,z);
        var route=main.distanceSquared()<descent.distanceSquared()?MAIN:DESCENT;
        // The palace porch is on an unbroken rock stratum. The rounded cap past the
        // last road node needs only its deck bedding, not a bridge pier down to the lava.
        if (route == MAIN && main.endCap() && main.floor() == MAIN.getLast().y) return floor - 3;
        double nearest=Double.POSITIVE_INFINITY;int axis=x;
        for(int i=1;i<route.size();i++) {
            var a=route.get(i-1);var b=route.get(i);double dx=b.x-a.x,dz=b.z-a.z;
            double t=Math.clamp(((x-a.x)*dx+(z-a.z)*dz)/(dx*dx+dz*dz),0,1);
            double d=Math.pow(x-a.x-t*dx,2)+Math.pow(z-a.z-t*dz,2);
            if(d<nearest){nearest=d;axis=Math.abs(dx)>Math.abs(dz)?x:z;}
        }
        int phase=Math.floorMod(axis,18),distance=Math.min(phase,18-phase);
        // Grounded piers alternate with haunches. At city crossings the transverse opening
        // leaves three blocks above the street, with the load carried by its side masonry.
        boolean streetCrossing=route==MAIN&&floor>map.seaLevel()-396&&GensokyoOldCapitalDistrict.walkway(x,z);
        if(distance<=2)return streetCrossing?Math.min(floor-2,Math.max(bed,map.seaLevel()-396)):bed;
        int arch=Math.max(bed,floor-Math.max(3,14-distance*2));
        if(streetCrossing)arch=Math.max(arch,map.seaLevel()-396);
        return Math.min(arch,floor-2);
    }

    static boolean reserved(GensokyoMapData map,BlockPos pos) {
        if(!enabled(map)||!containsColumn(pos.getX(),pos.getZ())||pos.getY()<map.seaLevel()-624||pos.getY()>map.seaLevel()+64)return false;
        for(var span:column(map,pos.getX(),pos.getZ()))
            if(pos.getY()>=span.bottom-2 && pos.getY()<span.top+2)return true;
        return false;
    }

    static void apply(GensokyoMapData map,ChunkAccess chunk) {
        if(!enabled(map) || !containsChunk(chunk))return;
        var floor=chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        var surface=chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        var point=new BlockPos.MutableBlockPos();
        for(int z=0;z<16;z++)for(int x=0;x<16;x++) {
            int wx=chunk.getPos().getMinBlockX()+x,wz=chunk.getPos().getMinBlockZ()+z;
            for(var span:column(map,wx,wz))for(int y=Math.max(chunk.getMinY()+1,span.bottom);y<Math.min(chunk.getMaxY()+1,span.top);y++) {
                point.set(wx,y,wz);if(chunk.getBlockState(point)==span.state)continue;
                chunk.setBlockState(point,span.state,Block.UPDATE_NONE);
                floor.update(x,y,z,span.state);surface.update(x,y,z,span.state);
            }
        }
        OldCapitalQuayside.initializeFixtures(chunk, map.seaLevel() - 400);
        var cache=new BlockPos(3430,map.seaLevel()+13,8580);
        if(chunk.getPos().equals(net.minecraft.world.level.ChunkPos.containing(cache))
                &&chunk.getBlockState(cache).is(Blocks.BARREL)&&chunk.getBlockEntity(cache)==null) {
            var barrel=new net.minecraft.world.level.block.entity.BarrelBlockEntity(cache,chunk.getBlockState(cache));
            barrel.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                    net.minecraft.resources.Identifier.parse("reverie_dreams:chest/gensokyo/old_hell_supplies")));
            barrel.setLootTableSeed(net.minecraft.util.Mth.getSeed(cache.getX(),1024+13,cache.getZ()));
            chunk.setBlockEntity(barrel);
        }
    }

    private static boolean containsChunk(ChunkAccess chunk) {
        var p=chunk.getPos();return p.getMaxBlockX()>=3280 && p.getMinBlockX()<=4260 && p.getMaxBlockZ()>=7570 && p.getMinBlockZ()<=8720;
    }

    static GensokyoChunkGenerator.ColumnSpanSink overlay(GensokyoMapData map,int x,int z,GensokyoChunkGenerator.ColumnSpanSink sink) {
        var spans=column(map,x,z);if(spans.isEmpty())return sink;
        return (bottom,top,state)-> {
            var cuts=new java.util.TreeSet<Integer>();cuts.add(bottom);cuts.add(top);
            for(var s:spans){if(s.bottom>bottom&&s.bottom<top)cuts.add(s.bottom);if(s.top>bottom&&s.top<top)cuts.add(s.top);}
            Integer start=null;
            for(int end:cuts){if(start!=null){var selected=state;for(var s:spans)if(start>=s.bottom&&start<s.top)selected=s.state;sink.span(start,end,selected);}start=end;}
        };
    }
}
