package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.resources.Identifier;

/** Stable quest keys shared by the settlement dialogue and the data generator. */
public enum SettlementRequest {
    SOYBEANS("human_village/soybeans"),
    BREAKFAST("human_village/breakfast"),
    NEWSPRINT("tengu/newsprint"),
    ROUNDS("tengu/rounds"),
    TEA("lunar_city/tea"),
    FEAST("old_capital/feast"),
    CARROTS("bamboo_forest/carrots"),
    WINE("tengu/wine"),
    PAPER("tengu/paper"),
    WATCH("human_village/watch"),
    DRILL("lunar_city/drill"),
    BANQUET("old_capital/banquet"),
    NIGHT("old_capital/night"),
    PRANK("bamboo_forest/prank"),
    VILLAGE_GOODS("human_village/special"),
    MOUNTAIN_GOODS("tengu/special"),
    MOON_GOODS("lunar_city/special"),
    ONI_GOODS("old_capital/special"),
    GROVE_GOODS("bamboo_forest/special"),
    NET("genbu_ravine/net"), COIL("genbu_ravine/coil"), LENS("genbu_ravine/lens"),
    WRAPPING("genbu_ravine/wrapping"), PICKLES("genbu_ravine/pickles"), RESERVOIR("genbu_ravine/reservoir"),
    SHRIMP("genbu_ravine/market/shrimp"), RAIL("genbu_ravine/market/rail"),
    DETECTOR("genbu_ravine/market/detector"), SENDER("genbu_ravine/market/sender"),
    RECEIVER("genbu_ravine/market/receiver"), SCOPE("genbu_ravine/market/scope"),
    DELAY("genbu_ravine/market/delay"), TONIC("genbu_ravine/market/tonic"),
    RADIO("genbu_ravine/market/radio"), CUCUMBERS("genbu_ravine/market/cucumbers"),
    RATIONS("genbu_ravine/market/rations"), LEATHER("genbu_ravine/market/leather");

    public static final String DIRECTORY = "settlement_request";
    public static final Identifier MARKET_OFFER = key("market_offer");
    public static final Identifier TOFU_COUNTER = key("human_village/buy_tofu");
    public static final Identifier REPORTER = key("tengu/talk_reporter");
    public static final Identifier SHOPKEEPER = key("tengu/talk_shopkeeper");
    public static final Identifier GUARD = key("lunar_city/drill_guard");
    public static final Identifier VENDOR = key("lunar_city/drill_vendor");
    public static final Identifier DEFENCE = key("human_village/defence");

    public boolean sale() { return this == NIGHT || id.getPath().startsWith("genbu_ravine/market/") || id.getPath().endsWith("/special"); }
    public String community() {
        return switch (this) {
            case SOYBEANS, BREAKFAST, WATCH, VILLAGE_GOODS -> "human";
            case NEWSPRINT, ROUNDS, WINE, PAPER, MOUNTAIN_GOODS -> "tengu";
            case TEA, DRILL, MOON_GOODS -> "moon";
            case FEAST, BANQUET, NIGHT, ONI_GOODS -> "oni";
            case CARROTS, PRANK, GROVE_GOODS -> "rabbit";
            case NET, COIL, LENS, WRAPPING, PICKLES, RESERVOIR, SHRIMP, RAIL, DETECTOR, SENDER,
                    RECEIVER, SCOPE, DELAY, TONIC, RADIO, CUCUMBERS, RATIONS, LEATHER -> "kappa";
        };
    }
    private final Identifier id;

    SettlementRequest(String path) { id = key(path); }
    static Identifier key(String path) { return Identifier.fromNamespaceAndPath(ReverieDreams.MOD_ID, path); }
    public static Identifier humanOffer(String offer) { return key("human_village/" + offer); }
    public Identifier id() { return id; }
    public String key() { return id.toLanguageKey("request"); }
}
