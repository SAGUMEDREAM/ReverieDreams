package cc.thonly.reverie_dreams.paper.spellcard;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.danmaku.spellcard.KeyframeFunctions;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuBulletSpec;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuDefaults;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuEmitter;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuPattern;
import cc.thonly.reverie_dreams.data.danmaku.stg.shape.EmitShape;
import cc.thonly.reverie_dreams.registry.content.danmaku.soku.SokuMoves;
import cc.thonly.reverie_dreams.registry.content.danmaku.touhou.TouhouSpell;
import cc.thonly.reverie_dreams.registry.content.danmaku.touhou.TouhouSpells;
import net.minecraft.resources.Identifier;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The registered set is smaller than or equal to the artwork catalogue. Never fabricate missing factories. */
public final class PatternLibrary {
    public static final Identifier PRACTICE = ReverieDreams.id("npc_prototype/practice");
    private static final Map<Identifier, DanmakuPattern> BUILTINS = load();
    private static final List<Identifier> CARDS = TouhouSpells.catalog().stream()
            .filter(spell -> spell.patternFactory() != null).map(TouhouSpell::id).toList();

    private PatternLibrary() {}

    private static Map<Identifier, DanmakuPattern> load() {
        KeyframeFunctions.bootstrap();
        var all = new LinkedHashMap<Identifier, DanmakuPattern>();
        TouhouSpells.register((id, pattern) -> add(all, id, pattern));
        for (var spell : TouhouSpells.catalog()) {
            if (all.containsKey(spell.id()) != (spell.patternFactory() != null)) {
                throw new IllegalStateException("Unexpected Touhou pattern registration " + spell.id());
            }
        }
        SokuMoves.register((id, pattern) -> add(all, id, pattern));
        // Same single prototype as Common's DanmakuPatterns.bootstrap. It has no dedicated art or chest entry.
        var bullet = DanmakuBulletSpec.of(DanmakuDefaults.DEFAULT_TYPE, .22f).withLifetime(36);
        add(all, PRACTICE, DanmakuPattern.of(DanmakuEmitter.of(EmitShape.fan(5, 42f), bullet).withTiming(10, 110, 16)));
        return Collections.unmodifiableMap(all);
    }

    private static void add(Map<Identifier, DanmakuPattern> all, Identifier id, DanmakuPattern pattern) {
        if (pattern == null || all.putIfAbsent(id, pattern) != null) {
            throw new IllegalStateException("Missing or duplicate pattern " + id);
        }
    }

    public static List<Identifier> cards() { return CARDS; }
    public static Map<Identifier, DanmakuPattern> builtins() { return BUILTINS; }

    public static Optional<DanmakuPattern> find(Identifier id) {
        return Optional.ofNullable(BUILTINS.get(id));
    }
}
