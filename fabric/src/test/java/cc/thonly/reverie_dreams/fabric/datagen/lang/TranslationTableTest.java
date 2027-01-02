package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.util.BundledLanguage;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TranslationTableTest {
    private static final Pattern FORMAT = Pattern.compile("%(?:[0-9]+\\$)?[sd%]");

    @Test
    void missingRepeatedAndForgottenBindingsIdentifyTheSource() {
        var table = new TranslationTable("test/world.json", Map.of("a", "A", "b", "B"));
        assertEquals("A", table.get("a"));
        assertThrows(IllegalStateException.class, () -> table.get("a"));
        var missing = assertThrows(IllegalStateException.class, () -> table.get("typo"));
        assertTrue(missing.getMessage().contains("test/world.json"));
        assertTrue(missing.getMessage().contains("typo"));
        assertThrows(IllegalStateException.class, () -> table.addGroup((key, value) -> {}, "none.", ""));
        assertTrue(assertThrows(IllegalStateException.class, table::verifyComplete).getMessage().contains("b"));
        assertThrows(IllegalArgumentException.class, () -> new TranslationTable("bad", Map.of(" ", "")));
    }

    @Test
    void regionalChangesApplyToFinalKeysWithoutMutatingTheBase() {
        var source = Map.of("hint", "Old %s", "empty", "");
        var region = new TranslationTable("regional", Map.of("gui.hint", "New %s"));
        var output = new HashMap<String, String>();
        var base = new TranslationTable("base", source);
        base.addGroup(region.override(output::put), "", "gui.");
        base.verifyComplete();
        region.verifyComplete();
        assertEquals(Map.of("gui.hint", "New %s", "gui.empty", ""), output);
        assertEquals("Old %s", source.get("hint"));
        assertThrows(IllegalStateException.class, () -> new TranslationTable("region",
                Map.of("gui.unknown", "Wrong")).verifyComplete());
    }

    @Test
    void sharedDomainsHaveMatchingKeysAndFormatArguments() throws IOException {
        for (var domain : List.of("commands", "challenge", "journey", "interface", "settlement",
                "relationships", "keepsakes", "accessories", "world")) {
            var reference = read(BundledLanguage.ZH_CN, domain);
            for (var language : List.of(BundledLanguage.EN_US, BundledLanguage.JA_JP, BundledLanguage.ZH_TW)) {
                var translated = read(language, domain);
                assertEquals(reference.keySet(), translated.keySet(), language + "/" + domain);
                reference.forEach((key, value) -> assertEquals(arguments(value), arguments(translated.get(key)),
                        () -> language + "/" + domain + "/" + key));
            }
        }
    }

    @Test
    void eachLanguageHasItsOwnSource() throws IOException {
        for (var language : BundledLanguage.values()) {
            String domain = language == BundledLanguage.ZH_HK ? "overrides" : "catalog";
            assertFalse(read(language, domain).isEmpty());
        }
        assertEquals(BundledLanguage.ZH_HK, BundledLanguage.forCode("zh_hk"));
        assertEquals(BundledLanguage.EN_US, BundledLanguage.forCode("unavailable"));
    }

    @Test
    void packagedLanguagesPreserveClientSettingKeysAndRegionalOverrides() throws IOException {
        for (var language : BundledLanguage.values()) {
            var entries = packaged(language);
            assertTrue(entries.containsKey("reverie_dreams.settings.client.sprite_renderer"), language.code());
            assertTrue(entries.containsKey("reverie_dreams.settings.client.sprite_renderer_hint"), language.code());
        }
        var expected = packaged(BundledLanguage.ZH_TW);
        var overrides = read(BundledLanguage.ZH_HK, "overrides");
        assertTrue(expected.keySet().containsAll(overrides.keySet()));
        expected.putAll(overrides);
        assertEquals(expected, packaged(BundledLanguage.ZH_HK));
    }

    // Indexed arguments may legitimately be reordered, e.g. Japanese challenge report rates.
    private static List<String> arguments(String text) {
        return FORMAT.matcher(text).results().map(match -> match.group()).sorted().toList();
    }

    private static Map<String, String> packaged(BundledLanguage language) throws IOException {
        return readFile("/assets/reverie_dreams/lang/" + language.code() + ".json");
    }

    private static Map<String, String> read(BundledLanguage language, String domain) throws IOException {
        return readFile("/reverie_dreams/datagen/lang/" + language.code() + "/" + domain + ".json");
    }

    // Inspect the token stream before JSON object decoding can silently replace a duplicate key.
    private static Map<String, String> readFile(String path) throws IOException {
        var entries = new HashMap<String, String>();
        try (var stream = TranslationTableTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            try (var reader = new JsonReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                reader.beginObject();
                while (reader.hasNext()) {
                    String key = reader.nextName();
                    assertEquals(JsonToken.STRING, reader.peek(), path + "/" + key);
                    assertNull(entries.put(key, reader.nextString()), path + "/" + key);
                }
                reader.endObject();
                assertEquals(JsonToken.END_DOCUMENT, reader.peek(), path);
            }
        }
        return entries;
    }
}
