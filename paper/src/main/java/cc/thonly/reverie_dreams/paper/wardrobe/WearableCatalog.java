package cc.thonly.reverie_dreams.paper.wardrobe;

import cc.thonly.reverie_dreams.paper.util.Ids;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Same registry, slot order and pivots as the Paper CE projection. No client-only types. */
final class WearableCatalog {
    enum Slot {
        HORNS("head.rd_horns", "角饰"), WINGS("chest.rd_wings", "翼饰"), TAILS("legs.rd_tails", "尾饰"),
        CAPE("chest.cape", "披风栏");

        final String translation, label;
        Slot(String path, String label) {
            this.translation = "trinkets.slot." + path;
            this.label = label;
        }

        int menuIndex() { return 1 + ordinal() * 2; }

        static Slot at(int raw) {
            for (var slot : values()) if (slot.menuIndex() == raw) return slot;
            return null;
        }
    }

    enum Kind {
        FLANDRE, REMILIA, NUE, CROW_TENGU, CIRNO, DAIYOUSEI, LILY_WHITE, MYSTIA, UTSUHO, CLOWNPIECE, HATATE, LARVA,
        STAR, KNOTTED, HAKUTAKU, JADE_HORNS, WOLF, FOX, CAT, TANUKI, RABBIT, HORSE, DRAGON, NINE
    }

    record Piece(String id, Slot slot, Kind kind, int ritual, List<Bone> bones) {}
    record Bone(String name, String model, int parent, float x, float y, float z, int index) {}
    private record Pivot(float x, float y, float z) {}
    private static final Pivot BODY = new Pivot(0, 24, 0);
    private final Map<String, Piece> pieces = new LinkedHashMap<>();

    WearableCatalog() {
        var rows = read("wearables-shared-assets.json").getAsJsonObject("wearables");
        var seen = EnumSet.noneOf(Kind.class);
        for (var row : rows.entrySet()) {
            String path = row.getKey();
            var definition = row.getValue().getAsJsonObject();
            var slot = Slot.valueOf(definition.get("slot").getAsString().toUpperCase(Locale.ROOT));
            var kind = Kind.valueOf(definition.get("kind").getAsString());
            if (!path.matches("[a-z0-9_]+") || !seen.add(kind)) throw new IllegalStateException("Invalid wearable " + path);
            int ritual = slot == Slot.WINGS ? definition.get("ritual").getAsInt() : -1;
            String id = Ids.MOD_ID + ":" + path;
            pieces.put(id, new Piece(id, slot, kind, ritual, bones(path)));
        }
        if (seen.size() != Kind.values().length) throw new IllegalStateException("Incomplete wearable catalog");
        var charms = EnumSet.noneOf(CombatCharm.class);
        for (var entry : read("data/trinkets/tags/item/chest/cape.json").getAsJsonArray("values")) {
            String id = entry.getAsString();
            var charm = CombatCharm.of(id);
            if (charm == CombatCharm.NONE || !charms.add(charm) || pieces.containsKey(id))
                throw new IllegalStateException("Invalid cape " + id);
        }
        if (charms.size() != CombatCharm.values().length - 1) throw new IllegalStateException("Incomplete cape tag");
    }

    Slot slot(String id) {
        if (CombatCharm.of(id) != CombatCharm.NONE) return Slot.CAPE;
        var piece = find(id);
        return piece == null ? null : piece.slot();
    }

    Piece find(String id) { return pieces.get(id); }
    List<Piece> all() { return List.copyOf(pieces.values()); }

    private static List<Bone> bones(String path) {
        var geometry = read("wearables/" + path + ".geo.json").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        var bones = new ArrayList<Bone>();
        var indices = new LinkedHashMap<String, Integer>();
        var pivots = new ArrayList<Pivot>();
        for (var row : geometry.getAsJsonArray("bones")) {
            var data = row.getAsJsonObject();
            String name = data.get("name").getAsString();
            int parent = data.has("parent") ? indices.getOrDefault(data.get("parent").getAsString(), -2) : -1;
            if (!name.matches("[a-z0-9_]+") || parent == -2 || indices.putIfAbsent(name, bones.size()) != null)
                throw new IllegalStateException("Invalid parent or name for " + path + "/" + name);
            var pivot = data.getAsJsonArray("pivot");
            var p = new Pivot(pivot.get(0).getAsFloat(), pivot.get(1).getAsFloat(), pivot.get(2).getAsFloat());
            var root = parent < 0 ? BODY : pivots.get(parent);
            int n = Character.isDigit(name.charAt(name.length() - 1))
                    ? Integer.parseInt(name.substring(name.lastIndexOf('_') + 1)) : -1;
            bones.add(new Bone(name, "worn/" + path + "/" + name, parent,
                    (p.x - root.x) / 16f, (root.y - p.y) / 16f, (p.z - root.z) / 16f, n));
            pivots.add(p);
        }
        if (bones.isEmpty()) throw new IllegalStateException("No display bones for " + path);
        return List.copyOf(bones);
    }

    private static JsonObject read(String file) {
        var input = WearableCatalog.class.getResourceAsStream("/migration/" + file);
        if (input == null) throw new IllegalStateException("Missing wearable input " + file);
        try (var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException failure) {
            throw new UncheckedIOException("Cannot read " + file, failure);
        }
    }
}
