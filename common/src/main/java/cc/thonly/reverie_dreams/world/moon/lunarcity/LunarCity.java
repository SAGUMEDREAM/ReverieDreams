package cc.thonly.reverie_dreams.world.moon.lunarcity;

import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.APOTHECARY;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.APOTHECARY_YARD;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.ARCHIVE;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.AZALEA_SEAT;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.BAKERS_LANE;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.BELL_FOUNDRY;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.BLOSSOM_TREE;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.BOAT_HOUSE;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.CALLIGRAPHY_STUDIO;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.CEREMONIAL;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.CLOCK_GUILD;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.COPPER_BEATER;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.COURTYARD_HOUSE;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.CRANE_POND;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.CRESCENT_HOUSE;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.DISPATCH_HALL;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.DISPENSARY;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.DORMITORY;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.FERRY_LODGE;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.GALLERY_HOUSE;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.GRINDING_ROOM;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.HERB_ARCADE;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.HERB_NURSERY;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.INDIGO_WORKS;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.INK_PRINTER;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.LENS_ATELIER;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.MAIN_HALL;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.MAP_LIBRARY;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.MEDICINE_STORE;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.MERIDIAN_COURT;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.MIRROR_POOL;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.MOONSTONE_SPAN;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.MOON_GATE_GALLERY;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.MOON_PAVILION;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.MOON_TEA_HOUSE;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.MUSIC_SCHOOL;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.NET_LOFT;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.OBSERVATORY;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.OPTICS_LAB;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.PAPER_DRYING_RACK;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.PAPER_MILL;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.PEACH_TERRACE;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.PESTLE_MILL;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.PICKLE_YARD;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.POET_CLOISTER;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.POTTERY_KILN;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.PRACTICE_HALL;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.RAIN_PAVILION;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.RAVINE_DECK;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.RECORDS;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.RESIDENCE;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.SCREEN_WALL;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.SILK_DYER;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.SILK_MARKET;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.SPECTRAL_HALL;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.STAR_CHART_ROOM;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.STONE_GALLERY;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.STREET_LANTERN;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.SURVEY_OFFICE;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.TEA_BALCONY;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.TEA_CHESS_GALLERY;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.TIDE_OFFICE;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.TIDE_PAVILION;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.WATER_CLOCK;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.WEAVERS_COURT;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.WOODBLOCK_PRESS;
import static cc.thonly.reverie_dreams.world.moon.lunarcity.LunarTemplate.WOODCUT_SHOP;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.world.moon.MoonTerrain;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class LunarCity {
    private final LunarCoast coast;
    private final LunarRavineBridge crossing;

    public LunarRavineBridge crossing() {
        return crossing;
    }

    private final Map<Long, List<Lot>> chunks = new HashMap<>();
    private final List<Lot> lots = new ArrayList<>();
    private final Map<Long, List<Path>> streets = new HashMap<>();

    private record Path(int left, int north, int right, int south) {
        boolean contains(int u, int v) {
            return u >= left && u <= right && v >= north && v <= south;
        }
    }

    private record Lot(
            LunarTemplate type, BlockPos origin, Rotation rotation, BoundingBox bounds) {}

    public LunarCoast coast() {
        return coast;
    }

    public LunarCity(LunarCoast coast) {
        this.coast = coast;
        street(-6, -19, 6, 282);
        street(-3, -173, 3, -124);
        street(-181, -203, -175, 225);
        street(186, -212, 194, 221);
        int[] avenues = {-209, -125, -59, 64, 136, 212};
        crossing = LunarRavineBridge.survey(coast, avenues);
        if (crossing != null) {
            for (int u = crossing.first(); u <= crossing.last(); u++)
                add(RAVINE_DECK, u, crossing.v(), 0);
            if (Math.abs(crossing.v()) >= 230) {
                int end = crossing.u() < 0 ? -178 : 190;
                street(Math.min(0, end), crossing.v() - 3, Math.max(0, end), crossing.v() + 3);
                int row = crossing.v() > 0 ? 212 : -209;
                for (int x : new int[] {0, end})
                    street(x - 2, Math.min(row, crossing.v()), x + 2, Math.max(row, crossing.v()));
            }
        }
        for (int row : avenues) {
            int right = switch (row) { case -59 -> 83; case 136 -> 190; default -> 227; };
            street(-178, row - 3, right, row + 3);
        }
        street(-87, -210, -81, 215);
        street(79, -210, 85, 215);
        // The merchants' lane follows the canal; the instrument quarter and the herb
        // quarter have separate bent lanes opening into shared courts.
        windingLane(-125, -208, 211, 7, 41);
        windingLane(140, -208, -51, 9, 28);
        windingLane(139, 69, 208, 12, 29);
        street(81, -76, 188, -72);
        street(81, 94, 190, 98);
        street(-78, 166, -4, 170);
        compound(0, -4, 56, 48);
        add(MAIN_HALL, 0, -29, 0);
        add(ARCHIVE, -37, -4, 0);
        add(ARCHIVE, 37, -4, 0);
        street(-39, 7, 39, 11);
        street(-39, -2, -35, 10);
        street(35, -2, 39, 10);
        add(MIRROR_POOL, -27, 23, 0);
        add(MIRROR_POOL, 27, 23, 0);
        compound(0, -165, 32, 32);
        add(RESIDENCE, 0, -177, 0);
        add(PRACTICE_HALL, -16, -150, 0);
        street(-18, -142, 2, -138);
        add(OBSERVATORY, 141, -15, 0);
        street(139, -3, 143, 64);
        // Major public courts have their own program and silhouette before smaller
        // dwellings claim frontage. Each axis still has an uninterrupted walking lane.
        court(MOON_GATE_GALLERY, -36, 106, 0, 30, -40,136);
        court(MOON_GATE_GALLERY, 47, -92, 1, 17,30,-125);
        court(SILK_MARKET, -40, 191, 2, 23,-40,168);
        court(APOTHECARY_YARD,112,115,0,21,112,136);
        court(APOTHECARY_YARD,161,174,3,29,190,174);
        court(MERIDIAN_COURT,111,-39,3,16,127,-74);
        court(MERIDIAN_COURT,165,-175,1,25,140,-175);
        court(SILK_MARKET,-105,-96,3,21,-84,-96);
        add(CRANE_POND, 38, 170, 0);
        add(CRANE_POND, -48, -99, 2);
        if (coast.layoutVersion() >= 3) {
            artisansBlock();
            orchardWalk();
        }
        else add(CRANE_POND, 25, 84, 1);
        add(CRANE_POND, -113, 30, 3);
        if (coast.layoutVersion() >= 3) cityQuarters();
        // Each block has a different frontage rhythm. The seed changes the spacing,
        // house type and which of the adjacent streets a corner entrance addresses.
        for (int band = 0; band < 4; band++) {
            int west = new int[]{-145,-69,95,203}[band];
            int east = new int[]{-92,68,177,237}[band];
            for (int v = -229; v < 233;) {
                for (int u = west; u <= east;) {
                    double pick = MoonTerrain.unit(coast.seed()+137, u, v);
                    int x = u + (int)(pick * 6);
                    int z = v + (int)(MoonTerrain.unit(coast.seed()+421,u,v)*11);
                    if (!(Math.abs(x)<63 && (Math.abs(z+4)<56 || Math.abs(z+165)<40))) {
                        var type = frontageType(x,z,pick);
                        frontage(type,x,z,(int)(4*MoonTerrain.unit(coast.seed()+208,x,z)));
                    }
                    u += 29 + (int)(pick*13);
                }
                v += 22 + (int)(MoonTerrain.unit(coast.seed()+341,band,v)*13);
            }
        }
        for (int side : new int[] {-1, 1}) {
            add(AZALEA_SEAT, side * 13, 13, side < 0 ? 1 : 3);
            add(BLOSSOM_TREE, side * 20, -4, 0);
            add(AZALEA_SEAT, side * 31, -16, 0);
            add(BLOSSOM_TREE, side * 25, 35, 0);
        }
        add(CRANE_POND, 119, 21, 0);
        add(CRANE_POND, -123, -24, 1);
        if (coast.layoutVersion() < 3) add(CRANE_POND, 26, 103, 1);
        for (int row : avenues) {
            if (Math.abs(row) < 190) add(MOONSTONE_SPAN, -157, row, 0);
            for (int u : new int[] {-174, -72, 72, 179, 220}) add(STREET_LANTERN, u, row + 6, 0);
        }
        for (int v : new int[] {-177, -90, 9, 98, 175}) {
            if (coast.layoutVersion() >= 3) frontage(TIDE_PAVILION,-190,v,3);
            else add(TIDE_PAVILION, -177, v, 0);
            add(AZALEA_SEAT, -167, v + 12, 1);
            for (int u : new int[] {-108, -97, 54, 70}) add(BLOSSOM_TREE, u, v, 0);
        }
        for (int u = -122; u < 154; u += 12 + (int)(11*MoonTerrain.unit(coast.seed()+13,u,240)))
            for (int v : new int[] {240, 253}) {
                if (Math.abs(u) > 10)
                    add(BLOSSOM_TREE, u + (int)(10*MoonTerrain.unit(coast.seed()+39,u,v))-5, v + (int)(14*MoonTerrain.unit(coast.seed(),u,v))-7, 0);
            }
        add(MOON_PAVILION, 0, 284, 0);
        for (int z = 240; z < 283; z += 12) {
            add(BLOSSOM_TREE, -13, z, 0);
            add(BLOSSOM_TREE, 14, z + 3, 0);
        }
        if (coast.layoutVersion() < 3) orchardWalk();
        // Plant in groves with openings, preserving the water courts and sightlines.
        for (int[] grove : new int[][]{{-41,76},{47,117},{-23,-78},{53,-151},{-36,142},
                {52,191},{116,-91},{162,36},{-112,185},{32,222},{-35,-222},{63,32},
                {-72,-22},{172,-190},{216,-35},{-104,102},{-37,23},{32,-12}}) {
            for (int i=0;i<12;i++) {
                int x = grove[0]+(int)(MoonTerrain.unit(coast.seed()+i,grove[0],grove[1])*33)-16;
                int z = grove[1]+(int)(MoonTerrain.unit(coast.seed()-i-73,grove[0],grove[1])*25)-12;
                add(i%4 == 0 ? AZALEA_SEAT : BLOSSOM_TREE,x,z,i&3);
            }
        }
        if (coast.layoutVersion() >= 3) courtFurniture();
    }

    private void orchardWalk() {
        // Garden promenades curve between the grove and viewing terraces.
        for (int u = -115; u <= 155; u++) {
            int v = 233 + (int) Math.round(7 * Math.sin((u + 70) / 32.0));
            street(u, v - 1, u, v + 1);
        }
    }

    private void cityQuarters() {
        // The outbound walk forks around the moon pavilion and rejoins on a
        // ridge overlooking the open lunar plain, 88 blocks past the city.
        street(-2, 282, 2, 313);
        for (int v=270;v<=344;v++) {
            int left = westWalk(v), right = eastWalk(v);
            street(left-1,v,left+1,v);
            street(right-1,v,right+1,v);
        }
        street(westWalk(270),269,eastWalk(270),271);
        street(westWalk(313),312,eastWalk(313),314);
        street(westWalk(344),343,eastWalk(344),345);
        court(STONE_GALLERY,22,333,0,11,22,344);
        for (int v=292;v<=333;v+=12) {
            add(BLOSSOM_TREE,westWalk(v)-9,v,0);
            add(AZALEA_SEAT,eastWalk(v)+7,v+2,1);
        }
        // On the two long quays the service doors and steps address the inland route.
        quayCourt(LunarCoast.NORTH_QUAY, BOAT_HOUSE, NET_LOFT, FERRY_LODGE);
        quayCourt(LunarCoast.SOUTH_QUAY, TIDE_OFFICE, FERRY_LODGE, NET_LOFT);

        // Long scenic courts alternate enclosed viewing rooms with open reedwater.
        // Each entrance reaches the adjacent avenue through a short paved arm.
        waterGarden(110, -167, -125, RAIN_PAVILION);
        waterGarden(-49, -81, -59, STONE_GALLERY);
        waterGarden(111, 31, 64, POET_CLOISTER);
        waterGarden(-44, -189, -209, MUSIC_SCHOOL);

        // The bookbinders and market halls face across short shopping streets.
        shopRow(-70, -113, 0, PAPER_MILL, WOODCUT_SHOP, INK_PRINTER);
        shopRow(-68, -138, 2, CALLIGRAPHY_STUDIO, MAP_LIBRARY);
        shopRow(18, -113, 0, SURVEY_OFFICE, MAP_LIBRARY, WOODCUT_SHOP);
        shopRow(-65, 78, 2, SILK_DYER, WEAVERS_COURT, BAKERS_LANE);
        shopRow(-66, 151, 2, MUSIC_SCHOOL, BAKERS_LANE, PICKLE_YARD);
        shopRow(18, 150, 2, HERB_ARCADE, PICKLE_YARD, POTTERY_KILN);
        shopRow(17, 198, 0, PEACH_TERRACE, POET_CLOISTER, RAIN_PAVILION);
        shopRow(-65, -222, 0, STONE_GALLERY, RAIN_PAVILION, PEACH_TERRACE);

        // Instruments and administrative workshops share a longitudinal arcade.
        frontageRun(204, -193, 1, CLOCK_GUILD, WATER_CLOCK, BELL_FOUNDRY, COPPER_BEATER);
        frontageRun(204, -108, 1, STAR_CHART_ROOM, SPECTRAL_HALL, SURVEY_OFFICE,
                WATER_CLOCK, COPPER_BEATER, MAP_LIBRARY);
        frontageRun(204, 77, 1, POTTERY_KILN, WOODCUT_SHOP, WEAVERS_COURT);
        frontageRun(204, 151, 1, PICKLE_YARD, BAKERS_LANE, TEA_BALCONY);
        frontageRun(176, -108, 3, SURVEY_OFFICE, STAR_CHART_ROOM, BELL_FOUNDRY);
        frontageRun(97, -109, 1, SPECTRAL_HALL, WATER_CLOCK, COPPER_BEATER);
        frontageRun(97, 146, 1, MEDICINE_STORE, APOTHECARY, GRINDING_ROOM);

        // Narrow side courts line the canal's east bank. Give these workers their
        // own footpath and bridge access without closing the outer city.
        street(-149, -185, -147, 184);
        for (int z : new int[]{-125,-59,64,136}) street(-151,z-1,-147,z+1);
        frontageRun(-137, -187, 1, TIDE_OFFICE, BOAT_HOUSE, NET_LOFT);
        frontageRun(-137, -111, 1, PAPER_MILL, INK_PRINTER, SILK_DYER);
        frontageRun(-137, 76, 1, FERRY_LODGE, POET_CLOISTER, PEACH_TERRACE);
        frontageRun(-137, 150, 1, STONE_GALLERY, MUSIC_SCHOOL);
    }

    private static int westWalk(int v) {
        return -11 + (v-270)/4 - (int)Math.round(9*Math.sin((v-270)/18.0));
    }

    private static int eastWalk(int v) {
        return 10 + (v-270)/2 + (int)Math.round(5*Math.sin((v-270)/15.0));
    }

    private void waterGarden(int x, int z, int avenue, LunarTemplate retreat) {
        int direction = Integer.signum(avenue-z);
        int pathX = x+13;
        street(pathX-1,Math.min(z-12,avenue),pathX+1,Math.max(z+12,avenue));
        frontage(retreat,x,z+direction*12,3);
        if (add(MIRROR_POOL,x,z-direction*5,0)) {
            street(x-8,z-direction*5-6,x+13,z-direction*5-6);
            street(x-8,z-direction*5+6,x+13,z-direction*5+6);
            street(x-8,z-direction*5-6,x-8,z-direction*5+6);
            add(AZALEA_SEAT,x-6,z-direction*5+10,0);
        }
    }

    private void quayCourt(int v, LunarTemplate north, LunarTemplate center, LunarTemplate south) {
        street(-198,v-2,-176,v+2);
        street(-199,v-30,-197,v+30);
        frontageRun(-216,v-21,3,north,center,south);
        // Slip past the last harbor house and descend to the lower water's edge.
        int landing = v + LunarCoast.LANDING_OFFSET;
        street(-199,v+30,-197,landing+2);
        street(LunarCoast.LANDING_EDGE,landing-2,-198,landing+2);
        street(LunarCoast.LANDING_EDGE,landing-5,-244,landing+5);
    }

    private void courtFurniture() {
        // Place furniture after the buildings have claimed their parcels.
        add(AZALEA_SEAT,91,-42,1);
        add(AZALEA_SEAT,89,119,1);
        add(AZALEA_SEAT,177,198,0);
        add(AZALEA_SEAT,-18,194,1);
        add(STREET_LANTERN,-70,206,0);
        for (int quay : new int[]{LunarCoast.NORTH_QUAY,LunarCoast.SOUTH_QUAY}) {
            int landing = quay + LunarCoast.LANDING_OFFSET;
            add(STREET_LANTERN,-250,landing-7,0);
            add(STREET_LANTERN,-250,landing+7,0);
        }
        publicCourtyards();
    }

    private void publicCourtyards() {
        // The demonstration garden connects the shop quarter to the outdoor herb beds.
        street(83,86,101,88);
        court(RAIN_PAVILION,112,82,0,11,112,95);
        add(AZALEA_SEAT,95,77,0);
        add(PAPER_DRYING_RACK,128,82,1);
        add(STREET_LANTERN,100,92,0);

        // The estate wall remains intact. Shade and seating serve the outer walks.
        add(BLOSSOM_TREE,-45,-155,0);
        add(AZALEA_SEAT,-48,-166,0);
        add(AZALEA_SEAT,45,-191,1);
        add(BLOSSOM_TREE,71,-189,0);
        add(STREET_LANTERN,38,-184,0);

        // Two public instrument rooms flank the eastern demonstration terrace.
        street(190,4,240,6);
        court(SPECTRAL_HALL,230,-5,0,11,230,5);
        court(STAR_CHART_ROOM,234,19,2,13,234,5);
        add(AZALEA_SEAT,220,10,0);
        add(STREET_LANTERN,243,4,0);
    }

    private void shopRow(int x, int z, int turn, LunarTemplate... shops) {
        for (var shop : shops) {
            frontage(shop,x,z,turn);
            x += shop.width / 2 + 12;
        }
    }

    private void frontageRun(int x, int z, int turn, LunarTemplate... shops) {
        for (var shop : shops) {
            frontage(shop,x,z,turn);
            z += shop.width / 2 + 12;
        }
    }




    private void artisansBlock() {
        // The covered shopfronts face a shared street. Its north arm opens
        // into the palace approach and its east end joins the public avenue.
        street(6, 94, 81, 100);
        street(10, 65, 14, 124);
        street(12, 122, 79, 124);
        street(77, 96, 79, 123);
        boolean throughShops = coast.layoutVersion() >= 4;
        if (throughShops) {
            // Reserve the rear walks and the narrow passage between the tea house
            // and the dye works before assigning shop fronts and street furniture.
            street(12, 72, 81, 74);
            street(12, 119, 79, 121);
            street(55, 66, 56, 123);
            street(64, 75, 66, 75);
        }
        court(throughShops ? WOODBLOCK_PRESS : INK_PRINTER, 26, 83, 0, 12, 26, 96);
        court(throughShops ? MOON_TEA_HOUSE : TEA_BALCONY, 46, 83, 0, 12, 46, 96);
        court(throughShops ? INDIGO_WORKS : SILK_DYER, 65, 84, 0, 12, 65, 96);
        court(throughShops ? HERB_NURSERY : HERB_ARCADE, 24, 110, 2, 13, 24, 97);
        court(throughShops ? PESTLE_MILL : GRINDING_ROOM, 46, 110, 2, 13, 46, 97);
        court(throughShops ? DISPENSARY : MEDICINE_STORE, 66, 110, 2, 13, 66, 97);
        // Light the recesses between the frontages without taking up the street.
        street(35,66,37,94);
        street(33,100,35,124);
        street(33,124,35,129);
        street(24,128,43,129);
        street(24,124,25,129);
        add(STREET_LANTERN,15,95,0);
        add(STREET_LANTERN,15,103,0);
        if (!throughShops) {
            add(STREET_LANTERN,56,91,0);
            add(AZALEA_SEAT,25,71,0);
            add(AZALEA_SEAT,57,71,0);
        }
        add(PAPER_DRYING_RACK,29,126,0);
        add(AZALEA_SEAT,49,127,2);
        add(STREET_LANTERN,38,126,0);
        add(STREET_LANTERN,70,126,0);
    }

    private void court(LunarTemplate type,int x,int z,int turn,int approach,int endX,int endZ) {
        if (!add(type,x,z,turn)) return;
        // The gallery's moon gate is offset to one side of its lotus court.
        int offset = type == MOON_GATE_GALLERY ? -4 : 0;
        int dx = turn==1 ? -1 : turn==3 ? 1 : 0, dz = turn==0 ? 1 : turn==2 ? -1 : 0;
        int ax=x+dz*offset+dx*(type.depth/2), az=z-dx*offset+dz*(type.depth/2);
        int bx=x+dz*offset+dx*approach, bz=z-dx*offset+dz*approach;
        street(Math.min(ax,bx)-1,Math.min(az,bz)-1,Math.max(ax,bx)+1,Math.max(az,bz)+1);
        street(Math.min(bx,endX)-1,Math.min(bz,endZ)-1,Math.max(bx,endX)+1,Math.max(bz,endZ)+1);
    }

    private void windingLane(int center, int north, int south, int swing, int period) {
        for (int z=north;z<=south;z++) {
            int x = center + (int)Math.round(swing*Math.sin(z/(double)period));
            street(x-2,z,x+2,z);
        }
    }

    private static LunarTemplate frontageType(int x,int z,double pick) {
        if (x > 90 && z < 90) return pick < .24 ? RECORDS : pick < .5 ? DISPATCH_HALL : pick < .76 ? LENS_ATELIER : OPTICS_LAB;
        if (z > 88 && x > 0) return pick < .32 ? DORMITORY : pick < .52 ? APOTHECARY :
                pick < .69 ? GRINDING_ROOM : pick < .83 ? MEDICINE_STORE : TEA_CHESS_GALLERY;
        return pick < .26 ? COURTYARD_HOUSE : pick < .49 ? CRESCENT_HOUSE : pick < .68 ? CALLIGRAPHY_STUDIO : GALLERY_HOUSE;
    }

    private boolean onStreet(int x, int z) {
        long chunk = ChunkPos.pack(coast.worldX(x,z)>>4,coast.worldZ(x,z)>>4);
        for (var path : streets.getOrDefault(chunk,List.of())) if (path.contains(x,z)) return true;
        return false;
    }

    private boolean occupied(int x,int z) {
        int wx = coast.worldX(x,z), wz = coast.worldZ(x,z);
        for (var lot : chunks.getOrDefault(ChunkPos.pack(wx>>4,wz>>4),List.of()))
            if (lot.bounds.isInside(new BlockPos(wx,lot.origin.getY(),wz))) return true;
        return false;
    }

    private void frontage(LunarTemplate type, int x,int z,int firstTurn) {
        for (int i=0;i<4;i++) {
            int turn=(firstTurn+i)&3;
            int dx = turn==1 ? -1 : turn==3 ? 1 : 0, dz = turn==0 ? 1 : turn==2 ? -1 : 0;
            int edge = type.depth/2;
            for (int d=edge+1;d<=edge+21;d++) {
                int px=x+dx*d,pz=z+dz*d;
                if (occupied(px,pz) || occupied(px+dz,pz+dx) || occupied(px-dz,pz-dx)) break;
                if (!onStreet(px,pz)) continue;
                if (add(type,x,z,turn)) {
                    int ax=x+dx*edge,az=z+dz*edge;
                    street(Math.min(ax,px)-Math.abs(dz),Math.min(az,pz)-Math.abs(dx),
                            Math.max(ax,px)+Math.abs(dz),Math.max(az,pz)+Math.abs(dx));
                    return;
                }
                break;
            }
        }
    }

    private void compound(int u, int v, int halfWidth, int halfDepth) {
        for (int x = -halfWidth + 4; x < halfWidth; x += 8) {
            wall(u + x, v - halfDepth, 0);
            if (Math.abs(x) > 16) wall(u + x, v + halfDepth, 0);
        }
        for (int z = -halfDepth + 5; z < halfDepth - 1; z += 8) {
            wall(u - halfWidth, v + z, 1);
            wall(u + halfWidth, v + z, 1);
        }
        add(CEREMONIAL, u, v + halfDepth, 0);
        // Tie gate posts into the screens on both sides of the gatehouse.
        wall(u - 14, v + halfDepth, 0);
        wall(u + 14, v + halfDepth, 0);
    }

    private void wall(int x, int z, int turn) {
        add(SCREEN_WALL, x, z, turn);
    }

    private void street(int left, int north, int right, int south) {
        var path = new Path(left, north, right, south);
        int ax = coast.worldX(left, north) >> 4, az = coast.worldZ(left, north) >> 4;
        int bx = coast.worldX(right, south) >> 4, bz = coast.worldZ(right, south) >> 4;
        for (int x = Math.min(ax, bx); x <= Math.max(ax, bx); x++)
            for (int z = Math.min(az, bz); z <= Math.max(az, bz); z++)
                streets.computeIfAbsent(ChunkPos.pack(x, z), k -> new ArrayList<>()).add(path);
    }

    private boolean add(LunarTemplate type, int u, int v, int quarterTurns) {
        if (crossing != null
                && type != RAVINE_DECK
                && Math.abs(u - crossing.u()) < 23 + type.width / 2
                && Math.abs(v - crossing.v()) < 28 + type.depth / 2) return false;
        int halfX=((quarterTurns & 1)==0 ? type.width : type.depth)/2;
        int halfZ=((quarterTurns & 1)==0 ? type.depth : type.width)/2;
        if (type!=MOONSTONE_SPAN && Math.abs(u+157)<=halfX+4 && Math.abs(v)<185+halfZ) return false;
        var rotation = Rotation.values()[(coast.turns() + quarterTurns) & 3];
        int elevation = coast.grade(u, v);
        if (coast.layoutVersion() >= 3 && !(type == SCREEN_WALL || type == RAVINE_DECK
                || type == MOONSTONE_SPAN || type == MIRROR_POOL || type == CRANE_POND
                || type == STREET_LANTERN || type == AZALEA_SEAT || type == BLOSSOM_TREE)) {
            // Level the plot to the public threshold. Its rear retaining course may
            // meet a higher terrace; its front door must open directly onto the street.
            int reach = type.depth - type.depth / 2;
            int doorU = u + (quarterTurns == 1 ? -reach : quarterTurns == 3 ? reach : 0);
            int doorV = v + (quarterTurns == 0 ? reach : quarterTurns == 2 ? -reach : 0);
            elevation = coast.grade(doorU, doorV);
        }
        var center = new BlockPos(coast.worldX(u, v), elevation, coast.worldZ(u, v));
        var origin =
                center.subtract(new BlockPos(type.width / 2, 0, type.depth / 2).rotate(rotation));
        var far =
                origin.offset(
                        new BlockPos(type.width - 1, type.height - 1, type.depth - 1)
                                .rotate(rotation));
        var box = BoundingBox.fromCorners(origin, far);
        for (var lot : lots) {
            if ((lot.type == SCREEN_WALL || lot.type == CEREMONIAL) && type == SCREEN_WALL)
                continue;
            if (lot.bounds.intersects(box)) return false;
        }
        if (type != RAVINE_DECK && type != MOONSTONE_SPAN && type != CEREMONIAL
                && type != SCREEN_WALL && type != MAIN_HALL && type != TIDE_PAVILION
                && type != MOON_PAVILION && type != RESIDENCE) {
            for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
                for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++)
                    for (var path : streets.getOrDefault(ChunkPos.pack(cx, cz), List.of())) {
                        int left = u - ((quarterTurns & 1) == 0 ? type.width : type.depth) / 2;
                        int north = v - ((quarterTurns & 1) == 0 ? type.depth : type.width) / 2;
                        if (path.right >= left
                                && path.left <= 2 * u - left
                                && path.south >= north
                                && path.north <= 2 * v - north) return false;
                    }
        }
        var lot = new Lot(type, origin, rotation, box);
        lots.add(lot);
        for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++)
            for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++)
                chunks.computeIfAbsent(ChunkPos.pack(x, z), k -> new ArrayList<>()).add(lot);
        return true;
    }

    public void place(WorldGenLevel level, ChunkAccess chunk) {
        ChunkPos cp = chunk.getPos();
        int midX = cp.getMiddleBlockX(), midZ = cp.getMiddleBlockZ();
        int extent = coast.layoutVersion() >= 3 ? 400 : 320;
        if (Math.max(Math.abs(midX - coast.x()), Math.abs(midZ - coast.z())) > extent) return;
        var roads = streets.getOrDefault(cp.pack(), List.of());
        var buildings = chunks.getOrDefault(cp.pack(), List.of());
        boolean urban = coast.layoutVersion() >= 3;
        var pos = new BlockPos.MutableBlockPos();
        for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++)
            for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
                int u = coast.localX(x, z), v = coast.localZ(x, z);
                int floor = coast.grade(u,v);
                boolean canal = Math.abs(u + 157) <= 4 && Math.abs(v) < 185;
                boolean road = false;
                for (var path : roads) {
                    if (path.contains(u,v)) { road = true; break; }
                }
                LunarTemplate foundation = null;
                for (var lot : buildings)
                    if (lot.type != MOONSTONE_SPAN
                            && lot.type != RAVINE_DECK
                            && x >= lot.bounds.minX() && x <= lot.bounds.maxX()
                            && z >= lot.bounds.minZ() && z <= lot.bounds.maxZ()) {
                        foundation = lot.type;
                        floor = lot.origin.getY();
                        break;
                    }
                if (crossing != null && crossing.deck(u, v)) {
                    int endDistance = Math.min(u-crossing.first(),crossing.last()-u);
                    if (Math.abs(v-crossing.v()) == 2) {
                        chunk.setBlockState(pos.set(x,floor-1,z),Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState(),Block.UPDATE_NONE);
                        if (endDistance <= 1 || (endDistance == 8 && crossing.last()-crossing.first()>20)) {
                            for (int y=floor-2; y>MoonTerrain.MIN_Y && !chunk.getBlockState(pos.set(x,y,z)).isSolid(); y--)
                                chunk.setBlockState(pos,Blocks.POLISHED_ANDESITE.defaultBlockState(),Block.UPDATE_NONE);
                        }
                    }
                    continue;
                }
                if (!canal && !road && foundation == null) {
                    if (urban) {
                        int surface = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x & 15, z & 15);
                        if (LunarUrbanGround.outerTrail(u, v)) {
                            chunk.setBlockState(pos.set(x, surface, z), Blocks.ANDESITE.defaultBlockState(), Block.UPDATE_NONE);
                            continue;
                        }
                        if (Math.abs(u) < 252 && Math.abs(v) < 255 && surface == floor) {
                            var ground = LunarUrbanGround.surface(u, v, coast.seed());
                            if (ground == null) ground = LunarUrbanGround.publicApron(u, v);
                            if (ground == null) continue;
                            chunk.setBlockState(pos.set(x, floor, z), ground.defaultBlockState(), Block.UPDATE_NONE);
                            var plant = LunarUrbanGround.planting(u, v, coast.seed());
                            if (plant != null && chunk.getBlockState(pos.set(x, floor+1, z)).isAir())
                                chunk.setBlockState(pos, plant.defaultBlockState(), Block.UPDATE_NONE);
                        }
                        continue;
                    }
                    double edge = Math.max(Math.abs(u-29)-215,Math.abs(v-6)-245);
                    double margin = 8*Math.sin(v/13.0)+6*Math.cos(u/19.0)
                            + 9*MoonTerrain.noise(coast.seed()+971,u,v,26);
                    if (edge < margin
                            && chunk.getHeight(
                                            Heightmap.Types
                                                    .OCEAN_FLOOR_WG,
                                            x & 15,
                                            z & 15)
                                    == floor) {
                        double planting = MoonTerrain.noise(coast.seed()+802,u,v,19);
                        double ribbon = Math.sin(v/7.8 + 2*Math.sin(u/13.0) + planting);
                        Block ground = planting > -.38 ? Blocks.MOSS_BLOCK :
                                ribbon > .80 ? Blocks.POLISHED_DIORITE : Blocks.TUFF;
                        chunk.setBlockState(pos.set(x,floor,z),ground.defaultBlockState(),Block.UPDATE_NONE);
                        if (ground == Blocks.MOSS_BLOCK && planting > .29 && !onStreet(u-2,v)
                                && !onStreet(u+2,v) && !onStreet(u,v-2) && !onStreet(u,v+2)) {
                            double pick = MoonTerrain.unit(coast.seed()+337,u,v);
                            Block plant = ribbon > .77 && pick > .36 ? Blocks.FLOWERING_AZALEA :
                                    ribbon > .64 && pick > .62 ? Blocks.AZALEA :
                                            pick < .13 ? Blocks.PINK_PETALS : null;
                            if (plant != null) chunk.setBlockState(pos.set(x,floor+1,z),plant.defaultBlockState(),Block.UPDATE_NONE);
                        }
                    }
                    continue;
                }
                int top =
                        chunk.getHeight(
                                Heightmap.Types.WORLD_SURFACE_WG,
                                x & 15,
                                z & 15);
                for (int y = floor + 1; y <= top; y++)
                    chunk.setBlockState(
                            pos.set(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_NONE);
                if (canal) {
                    chunk.setBlockState(
                            pos.set(x, floor, z),
                            Blocks.AIR.defaultBlockState(),
                            Block.UPDATE_NONE);
                    chunk.setBlockState(
                            pos.set(x, floor - 1, z),
                            Blocks.WATER.defaultBlockState(),
                            Block.UPDATE_NONE);
                    chunk.setBlockState(
                            pos.set(x, floor - 2, z),
                            Blocks.PRISMARINE.defaultBlockState(),
                            Block.UPDATE_NONE);
                } else {
                    Block paving;
                    if (road) {
                        paving = coast.layoutVersion() >= 4 ? LunarUrbanGround.artisanPaving(u, v) : null;
                        if (paving == null) paving = RDBlocks.MOON_STONE_BRICK.block().asBlock();
                    } else if (urban) {
                        paving = LunarUrbanGround.foundation(foundation, u, v, coast.seed());
                    } else {
                        paving = foundation == BLOSSOM_TREE || foundation == CRANE_POND
                                || foundation == AZALEA_SEAT ? Blocks.MOSS_BLOCK : Blocks.SMOOTH_QUARTZ;
                    }
                    chunk.setBlockState(pos.set(x, floor, z), paving.defaultBlockState(), Block.UPDATE_NONE);
                    if (urban && road && foundation == null && LunarUrbanGround.roadStep(coast, u, v)
                            && chunk.getBlockState(pos.set(x, floor + 1, z)).isAir()) {
                        chunk.setBlockState(pos, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), Block.UPDATE_NONE);
                    }
                    for (int y = floor - 1;
                            y > MoonTerrain.MIN_Y
                                    && !chunk.getBlockState(pos.set(x, y, z)).isSolid();
                            y--)
                        chunk.setBlockState(
                                pos, Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_NONE);
                }
            }
        var clip =
                new BoundingBox(
                        cp.getMinBlockX(),
                        MoonTerrain.MIN_Y,
                        cp.getMinBlockZ(),
                        cp.getMaxBlockX(),
                        MoonTerrain.MAX_Y - 1,
                        cp.getMaxBlockZ());
        var manager = level.getLevel().getStructureManager();
        for (var lot : buildings) {
            var template =
                    manager.get(lot.type.assetForVersion(coast.layoutVersion()).id)
                            .orElseThrow(
                                    () ->
                                            new IllegalStateException(
                                                    "Missing lunar template " + lot.type.id));
            var settings =
                    new StructurePlaceSettings()
                            .setRotation(lot.rotation)
                            .setBoundingBox(clip)
                            .setKnownShape(true)
                            .setIgnoreEntities(true);
            template.placeInWorld(
                    level,
                    lot.origin,
                    lot.origin,
                    settings,
                    RandomSource.create(coast.seed() ^ lot.origin.asLong()),
                    Block.UPDATE_KNOWN_SHAPE);
        }
    }
}
