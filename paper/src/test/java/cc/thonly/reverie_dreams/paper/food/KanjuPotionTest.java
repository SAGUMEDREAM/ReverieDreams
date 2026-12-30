package cc.thonly.reverie_dreams.paper.food;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KanjuPotionTest {
    @Test void acceptsOnlyTheOriginalDrinkablePotionWithoutDiscardingComponents() throws IOException {
        var source = Path.of(System.getProperty("mod.sourceDirectory"),
                "generated/resources/data/reverie_dreams/gensokyo_altar_recipe/kanju_kusuri.json");
        var output = JsonParser.parseString(Files.readString(source)).getAsJsonObject().getAsJsonObject("output");
        assertTrue(KanjuPotion.matchesOutput(output));
        var invalid = output.deepCopy();
        invalid.addProperty("count", 2);
        assertFalse(KanjuPotion.matchesOutput(invalid));
        invalid.addProperty("count", "1");
        assertFalse(KanjuPotion.matchesOutput(invalid));
        invalid = output.deepCopy();
        invalid.addProperty("id", "minecraft:splash_potion");
        assertFalse(KanjuPotion.matchesOutput(invalid));
        invalid = output.deepCopy();
        invalid.getAsJsonObject("components").addProperty("minecraft:custom_name", "test");
        assertFalse(KanjuPotion.matchesOutput(invalid));
        var contents = output.getAsJsonObject("components").getAsJsonObject("minecraft:potion_contents");
        contents.addProperty("custom_color", 123);
        assertFalse(KanjuPotion.matchesOutput(output));
        contents.remove("custom_color");
        contents.addProperty("potion", "other:kanju_kusuri");
        assertFalse(KanjuPotion.matchesOutput(output));
    }
}
