package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import cc.thonly.reverie_dreams.util.BundledLanguage;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/** One locale and one domain. Every source entry must be bound exactly once. */
public final class TranslationTable {
    private static final Codec<Map<String, String>> CODEC = Codec.unboundedMap(Codec.STRING, Codec.STRING);
    private final String path;
    private final Map<String, String> remaining;

    TranslationTable(String path, Map<String, String> entries) {
        this.path = path;
        this.remaining = new TreeMap<>(entries);
        if (remaining.keySet().stream().anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("Blank translation key in " + path);
        }
    }

    public static void use(BundledLanguage language, String domain, Consumer<TranslationTable> bind) {
        String path = "/reverie_dreams/datagen/lang/" + language.code() + "/" + domain + ".json";
        var table = new TranslationTable(path, DataProviderHelper.readResource(TranslationTable.class, path, CODEC));
        bind.accept(table);
        table.verifyComplete();
    }

    public String get(String key) {
        String value = remaining.remove(key);
        if (value == null) {
            throw new IllegalStateException("Missing or already bound translation " + key + " in " + path);
        }
        return value;
    }

    public void addGroup(TranslationBuilder builder, String prefix, String outputPrefix) {
        var keys = remaining.keySet().stream().filter(key -> key.startsWith(prefix)).toList();
        if (keys.isEmpty()) {
            throw new IllegalStateException("Missing translation group " + prefix + " in " + path);
        }
        for (String key : keys) {
            builder.add(outputPrefix + key.substring(prefix.length()), get(key));
        }
    }

    /** A regional translation can replace only a key actually emitted by its base language. */
    public TranslationBuilder override(TranslationBuilder builder) {
        return (key, value) -> {
            String replacement = remaining.remove(key);
            builder.add(key, replacement == null ? value : replacement);
        };
    }

    void verifyComplete() {
        if (!remaining.isEmpty()) {
            throw new IllegalStateException("Unbound translations in " + path + ": " + remaining.keySet());
        }
    }
}
