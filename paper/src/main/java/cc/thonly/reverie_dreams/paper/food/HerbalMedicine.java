package cc.thonly.reverie_dreams.paper.food;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Registry IDs and entity-ticked durations from RDMedicineItems and HerbalMedicineItem. */
public enum HerbalMedicine {
    SALVE("herbal_salve", 160, 0x86A54B),
    ANTIDOTE("antidote_powder", 300, 0xB6A65B),
    CLARITY("clarity_pill", 0, 0),
    WARMING("warming_medicine", 3600, 0xD18748),
    COOLING("cooling_salve", 1200, 0x77B5A9),
    DIVING("diving_pill", 2400, 0x6A9FBE);

    private static final Map<String, HerbalMedicine> BY_ID = Stream.of(values())
            .collect(Collectors.toUnmodifiableMap(HerbalMedicine::id, Function.identity()));

    private final String id;
    private final int ticks;
    private final int color;

    HerbalMedicine(String path, int ticks, int color) {
        this.id = "reverie_dreams:" + path;
        this.ticks = ticks;
        this.color = color;
    }

    public String id() { return id; }
    public int ticks() { return ticks; }
    int color() { return color; }
    boolean topical() { return this == SALVE || this == COOLING; }
    public static HerbalMedicine fromId(String id) { return id == null ? null : BY_ID.get(id); }

    String denial(boolean injured, boolean recovering, boolean impaired) {
        return switch (this) {
            case SALVE -> recovering ? "already_healing" : injured ? null : "full_health";
            case CLARITY -> impaired ? null : "clear_senses";
            default -> null;
        };
    }

    static boolean recovers(int left) { return left > 0 && left % 40 == 0; }
    static boolean reserveAir(int age, int before, int after) { return (age & 1) == 0 && after == before - 1; }
}
