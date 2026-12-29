package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.RandomSupport;

import java.util.List;

/** Shared soft preferences, never permission to move a landmark or ignore a placement constraint. */
final class GensokyoVillageRenewal {
    enum District { RIVERSIDE, CRAFT, MARKET, RESIDENTIAL, SCHOOL }
    private static final List<String> FORMS = List.of("gable", "hip", "lean_to");

    private GensokyoVillageRenewal() {}

    static District district(BlockPos pos) {
        if (pos.getX() < 6875) return District.RIVERSIDE;
        if (pos.getZ() < 5050) return District.SCHOOL;
        if (pos.getX() > 7150) return District.CRAFT;
        if (pos.getZ() >= 5240) return District.RESIDENTIAL;
        return District.MARKET;
    }

    static boolean fullProtectedPlot(GensokyoMapData.Anchor anchor) {
        if (anchor.template() == null || !anchor.id().getNamespace().equals("reverie_dreams")
                || !anchor.id().getPath().startsWith("human_village_")) return false;
        String id = anchor.id().getPath();
        if (id.startsWith("human_village_lot_") || id.startsWith("human_village_infill_")
                || id.startsWith("human_village_quarter_") || id.startsWith("human_village_frontage_")) return false;
        String path = anchor.template().getPath();
        // Linear/public infrastructure crosses ordinary lots; its actual blocks and roads
        // remain protected by the existing fixed-column mask instead of its giant envelope.
        return !path.endsWith("human_village_wall") && !path.endsWith("human_village_bridge")
                && !path.endsWith("human_village_canalworks") && !path.endsWith("human_village_public_realm")
                && !path.endsWith("human_village_waterfront_realm") && !path.endsWith("human_village_dock_landing");
    }

    static int preference(Identifier template, BlockPos position, List<GensokyoMapData.Anchor> neighbours) {
        String path = template.getPath();
        int result = switch (district(position)) {
            case RIVERSIDE, CRAFT -> path.contains("work") || path.contains("house_d") || path.contains("boat") ? 12 : 0;
            case SCHOOL -> path.contains("family") || path.contains("house_a") || path.contains("house_c") ? 12 : 0;
            case RESIDENTIAL -> path.contains("family") || path.contains("rear") || path.contains("row") ? 12 : 0;
            case MARKET -> path.contains("tea") || path.contains("shop") || path.contains("corner") ? 12 : 0;
        };
        String family = family(path);
        for (var neighbour : neighbours) {
            if (neighbour.template() == null || horizontalDistanceSquared(position, neighbour.pos()) > 36 * 36) continue;
            if (template.equals(neighbour.template())) result -= 100;
            else if (family.equals(family(neighbour.template().getPath()))) result -= 18;
        }
        return result;
    }

    private static String family(String path) {
        if (path.contains("court_")) return "courtyard";
        if (path.contains("b_row_")) return "row";
        if (path.contains("house_b") || path.contains("/human_village_b_")) return "timber_b";
        if (path.contains("house_d") || path.contains("/human_village_d_")) return "workshop";
        return path;
    }

    static String form(BlockPos position, List<GensokyoVillageDecorations.Group> nearby, long seed) {
        int preferred = switch (district(position)) {
            case MARKET -> 1;
            case CRAFT, RIVERSIDE -> 2;
            case SCHOOL, RESIDENTIAL -> 0;
        };
        int first = Math.floorMod(RandomSupport.mixStafford13(seed ^ position.asLong()), FORMS.size());
        String best = null;
        int bestScore = Integer.MIN_VALUE;
        for (int i = 0; i < FORMS.size(); i++) {
            int index = (first + i) % FORMS.size();
            String form = FORMS.get(index);
            int score = index == preferred ? 8 : 0;
            for (var group : nearby)
                if (horizontalDistanceSquared(position, group.origin()) < 28 * 28 && group.theme().endsWith("_" + form))
                    score -= 30;
            if (score > bestScore) { bestScore = score; best = form; }
        }
        return best;
    }

    static int trade(BlockPos position, long variation) {
        // Same six existing trades; their relative frequency follows the neighbourhood.
        int[] choices = switch (district(position)) {
            case CRAFT -> new int[]{0, 3, 3, 5};
            case RIVERSIDE -> new int[]{3, 4, 4, 2};
            case SCHOOL -> new int[]{1, 5, 1, 4};
            case RESIDENTIAL -> new int[]{0, 1, 2, 5};
            case MARKET -> new int[]{2, 4, 0, 4};
        };
        return choices[Math.floorMod(variation, choices.length)];
    }

    static boolean breathingSpace(BlockPos position, long seed) {
        var district = district(position);
        if (district != District.RESIDENTIAL && district != District.SCHOOL) return false;
        // One deterministic street-sized pocket in four stays available to the already
        // planned courts, passage margins and landscaping, rather than another tiny shop.
        long cell = BlockPos.asLong(Math.floorDiv(position.getX(), 24), 0, Math.floorDiv(position.getZ(), 24));
        return Math.floorMod(RandomSupport.mixStafford13(cell ^ seed), 4) == 0;
    }

    private static long horizontalDistanceSquared(BlockPos a, BlockPos b) {
        long x = (long) a.getX() - b.getX(), z = (long) a.getZ() - b.getZ();
        return x * x + z * z;
    }
}
