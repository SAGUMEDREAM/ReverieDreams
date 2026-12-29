package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.registry.content.danmaku.touhou.TouhouSpell;
import cc.thonly.reverie_dreams.world.gensokyo.npc.BossPlan.Difficulty;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuDefaults;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;

/** One slot per distinct family. Local arrangements stay private to arena challenges. */
record BossDeck(List<TouhouSpell> cards, List<TouhouSpell> repertoire, String arrangement) {
    BossDeck {
        cards = List.copyOf(cards);
        repertoire = List.copyOf(repertoire);
    }

    static BossDeck select(List<TouhouSpell> catalog, String role, String arrangement) {
        var owned = new ArrayList<>(catalog.stream()
                .filter(s -> s.characterKey() != null && s.characterKey().endsWith("." + role)).toList());
        if (owned.isEmpty()) throw new IllegalStateException("Missing duel cards for " + role);
        if (arrangement != null) {
            var opener = owned.stream().filter(s -> s.id().getPath().equals("touhou/" + arrangement))
                    .findFirst().orElseThrow(() -> new IllegalStateException("Missing duel card for " + role));
            owned.remove(opener);
            owned.addFirst(opener);
        }
        // These three have only one family in the source catalog.
        String encore = switch (role) {
            case "aki_shizuha" -> "秋符「枫影回廊」";
            case "kisume" -> "井符「落桶回声」";
            case "nishida_satono" -> "舞符「双拍交错」";
            default -> null;
        };
        if (encore != null) owned.add(TouhouSpell.catalogOnly("boss/encore/" + role, encore, 1800)
                .withCharacter(owned.getFirst().characterKey()));
        return new BossDeck(selectFamilies(owned, Difficulty.NORMAL), owned, arrangement);
    }

    boolean signatureCard(TouhouSpell card) {
        return arrangement != null && card.id().getPath().equals("touhou/" + arrangement);
    }

    static Component title(TouhouSpell card) {
        return card.id().getPath().startsWith("boss/encore/") ? Component.literal(card.chineseName())
                : DanmakuDefaults.displayName(card.id());
    }

    List<TouhouSpell> forDifficulty(Difficulty difficulty) {
        return difficulty == Difficulty.NORMAL ? cards : selectFamilies(repertoire, difficulty);
    }

    private static List<TouhouSpell> selectFamilies(List<TouhouSpell> owned, Difficulty difficulty) {
        var slots = new LinkedHashMap<Identifier, TouhouSpell>();
        var preference = Comparator.comparingInt((TouhouSpell card) -> priority(card, difficulty));
        for (var card : owned) {
            slots.merge(BossCardFamilies.of(card.id()), card,
                    (a, b) -> preference.compare(a, b) <= 0 ? a : b);
        }
        return List.copyOf(slots.values());
    }

    private static int priority(TouhouSpell card, Difficulty difficulty) {
        String path = card.id().getPath();
        if (path.endsWith("_" + difficulty.id)) return 0;
        if (difficulty == Difficulty.LUNATIC && path.endsWith("_hard")) return 1;
        return path.endsWith("_normal") ? 2 : 3;
    }
}
