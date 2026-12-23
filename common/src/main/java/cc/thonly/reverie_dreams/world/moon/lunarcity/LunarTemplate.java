package cc.thonly.reverie_dreams.world.moon.lunarcity;

import cc.thonly.reverie_dreams.ReverieDreams;

import net.minecraft.resources.Identifier;

/** Authoring origin is the northwest floor corner; public hall doors face local south. */
public enum LunarTemplate {
    RAVINE_DECK("bridge/ravine_deck", 1, 2, 7),
    MAIN_HALL("palace/main_hall", 49, 28, 29),
    ARCHIVE("palace/archive", 23, 14, 17),
    CEREMONIAL("gate/ceremonial", 27, 23, 15),
    RESIDENCE("watatsuki/residence", 35, 25, 23),
    PRACTICE_HALL("watatsuki/practice_hall", 21, 14, 17),
    COURTYARD_HOUSE("residential/courtyard_house", 23, 13, 17),
    GALLERY_HOUSE("residential/gallery_house", 27, 22, 19),
    DORMITORY("rabbit/dormitory", 21, 13, 15),
    APOTHECARY("rabbit/apothecary", 23, 13, 17),
    TEA_CHESS_GALLERY("rabbit/tea_chess_gallery", 23, 11, 13),
    RECORDS("administration/records", 29, 23, 19),
    OPTICS_LAB("technology/optics_lab", 25, 17, 19),
    OBSERVATORY("technology/observatory", 33, 41, 25),
    TIDE_PAVILION("waterfront/tide_pavilion", 17, 14, 15),
    MOON_PAVILION("outskirts/moon_pavilion", 13, 11, 13),
    SCREEN_WALL("palace/screen_wall", 8, 6, 3),
    MOONSTONE_SPAN("bridge/moonstone_span", 11, 3, 7),
    STREET_LANTERN("decoration/street_lantern", 3, 7, 3),
    BLOSSOM_TREE("garden/blossom_tree", 9, 9, 9),
    MIRROR_POOL("garden/mirror_pool", 15, 2, 11),
    CRANE_POND("garden/crane_pond", 27, 4, 19),
    GRINDING_ROOM("rabbit/grinding_room", 19, 14, 17),
    MEDICINE_STORE("rabbit/medicine_store", 19, 14, 17),
    CALLIGRAPHY_STUDIO("residential/calligraphy_studio", 25, 14, 17),
    DISPATCH_HALL("administration/dispatch_hall", 25, 14, 17),
    CRESCENT_HOUSE("residential/crescent_house", 27, 12, 21),
    LENS_ATELIER("technology/lens_atelier", 27, 10, 19),
    MOON_GATE_GALLERY("garden/moon_gate_gallery", 33, 9, 25),
    APOTHECARY_YARD("garden/apothecary_yard", 25, 9, 19),
    MERIDIAN_COURT("garden/meridian_court", 25, 9, 21),
    SILK_MARKET("garden/silk_market", 30, 10, 20),
    AZALEA_SEAT("decoration/azalea_seat", 9, 2, 5),
    INK_PRINTER("trades/ink_printer", 17, 9, 17),
    TEA_BALCONY("trades/tea_balcony", 17, 13, 17),
    SILK_DYER("trades/silk_dyer", 17, 9, 17),
    HERB_ARCADE("trades/herb_arcade", 17, 9, 17),
    PAPER_MILL("trades/paper_mill", 17, 9, 17),
    WOODCUT_SHOP("trades/woodcut_shop", 17, 10, 17),
    POTTERY_KILN("trades/pottery_kiln", 17, 8, 17),
    WEAVERS_COURT("trades/weavers_court", 17, 8, 17),
    BAKERS_LANE("trades/bakers_lane", 17, 11, 17),
    PICKLE_YARD("trades/pickle_yard", 17, 10, 17),
    BELL_FOUNDRY("trades/bell_foundry", 17, 11, 17),
    COPPER_BEATER("trades/copper_beater", 17, 9, 17),
    CLOCK_GUILD("scholars/clock_guild", 17, 14, 17),
    SURVEY_OFFICE("scholars/survey_office", 17, 13, 17),
    MAP_LIBRARY("scholars/map_library", 17, 15, 17),
    WATER_CLOCK("scholars/water_clock", 17, 10, 17),
    SPECTRAL_HALL("scholars/spectral_hall", 17, 12, 17),
    STAR_CHART_ROOM("scholars/star_chart_room", 17, 14, 17),
    TIDE_OFFICE("quays/tide_office", 17, 13, 17),
    BOAT_HOUSE("quays/boat_house", 17, 10, 17),
    NET_LOFT("quays/net_loft", 17, 13, 17),
    FERRY_LODGE("quays/ferry_lodge", 17, 9, 17),
    POET_CLOISTER("gardens/poet_cloister", 17, 8, 17),
    PEACH_TERRACE("gardens/peach_terrace", 17, 8, 17),
    STONE_GALLERY("gardens/stone_gallery", 17, 9, 17),
    RAIN_PAVILION("gardens/rain_pavilion", 17, 10, 17),
    MUSIC_SCHOOL("gardens/music_school", 17, 11, 17),
    CEREMONIAL_V3("gate/ceremonial_v3", 27, 23, 15),
    RECORDS_V3("administration/records_v3", 29, 23, 19),
    MOONSTONE_SPAN_V3("bridge/moonstone_span_v3", 11, 3, 7),
    PAPER_DRYING_RACK("decoration/paper_drying_rack", 7, 5, 3),
    WOODBLOCK_PRESS("artisans/woodblock_press", 17, 11, 17),
    MOON_TEA_HOUSE("artisans/moon_tea_house", 17, 16, 17),
    INDIGO_WORKS("artisans/indigo_works", 17, 10, 17),
    HERB_NURSERY("artisans/herb_nursery", 17, 10, 17),
    PESTLE_MILL("artisans/pestle_mill", 17, 12, 17),
    DISPENSARY("artisans/dispensary", 17, 11, 17);

    public LunarTemplate assetForVersion(int layoutVersion) {
        if (layoutVersion < 3) return this;
        return switch (this) {
            case CEREMONIAL -> CEREMONIAL_V3;
            case MOONSTONE_SPAN -> MOONSTONE_SPAN_V3;
            case RECORDS -> RECORDS_V3;
            default -> this;
        };
    }

    public final Identifier id;
    public final int width, height, depth;

    LunarTemplate(String path, int width, int height, int depth) {
        this.id = ReverieDreams.id("lunar_city/" + path);
        this.width = width;
        this.height = height;
        this.depth = depth;
    }
}
