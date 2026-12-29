package cc.thonly.reverie_dreams.creative_tab.content;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.TouhouCharacterCatalog;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class TouhouCreativeOrder {
    private static final Map<String, Integer> ROLE_CARDS = ranks(List.of(
            "protagonist_group reiiden fuumaroku yumejikuu gensoukyou kaikidan koumakyou youyoumu hifuu",
            "eiyashou tasogare_furontia sangetsusei publications kaeizuka bunkachou illustrations fuujinroku",
            "chireiden seirensen shinreibyou kishinjou kanjuden tenkuushou kikeijuu kouryuudou juuouen kinjoukyou"
    ));

    private TouhouCreativeOrder() {
    }

    static int character(Identifier id) {
        var entry = TouhouCharacterCatalog.find(id);
        return entry == null ? Integer.MAX_VALUE : entry.rank();
    }

    static int roleCard(Identifier id) {
        return rank(ROLE_CARDS, id);
    }

    private static int rank(Map<String, Integer> order, Identifier id) {
        return id.getNamespace().equals(ReverieDreams.MOD_ID)
                ? order.getOrDefault(id.getPath(), Integer.MAX_VALUE)
                : Integer.MAX_VALUE;
    }

    private static Map<String, Integer> ranks(List<String> groups) {
        Map<String, Integer> order = new HashMap<>();
        for (String group : groups) {
            for (String id : group.split(" ")) {
                order.put(id, order.size());
            }
        }
        return Map.copyOf(order);
    }
}
