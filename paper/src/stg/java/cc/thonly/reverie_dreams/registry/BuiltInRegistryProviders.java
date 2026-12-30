package cc.thonly.reverie_dreams.registry;

import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuPattern;
import cc.thonly.reverie_dreams.paper.spellcard.PatternLibrary;
import net.minecraft.resources.Identifier;

import java.util.Optional;

/** Lookup used by Common's cast and boss phase entry points. */
public final class BuiltInRegistryProviders {
    public static final Patterns DANMAKU_PATTERN = PatternLibrary::find;

    @FunctionalInterface
    public interface Patterns {
        Optional<DanmakuPattern> findValue(Identifier id);
    }

    private BuiltInRegistryProviders() {}
}
