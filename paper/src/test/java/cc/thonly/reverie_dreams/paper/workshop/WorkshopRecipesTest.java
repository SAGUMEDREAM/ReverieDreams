package cc.thonly.reverie_dreams.paper.workshop;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static cc.thonly.reverie_dreams.paper.workshop.WorkshopKind.HERB_DRYING_TRAY;
import static cc.thonly.reverie_dreams.paper.workshop.WorkshopKind.STONE_MILL;
import static cc.thonly.reverie_dreams.paper.workshop.WorkshopKind.YAGEN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WorkshopRecipesTest {
    @Test void bundledIngredientsStayInTheirOwnStation() {
        var recipes = new WorkshopRecipes();
        assertEquals(21, recipes.recipes(YAGEN).size());
        assertEquals(2, recipes.recipes(STONE_MILL).size());
        assertEquals(1, recipes.recipes(HERB_DRYING_TRAY).size());
        for (var kind : WorkshopKind.values()) for (var recipe : recipes.recipes(kind)) {
            assertEquals(kind.tray() ? 1200 : 8, recipe.work());
            for (String input : recipe.inputs()) assertSame(recipe, recipes.match(kind, input));
        }
        assertNull(recipes.match(YAGEN, "minecraft:paper"));
        assertNull(recipes.match(STONE_MILL, "minecraft:bone"));
        assertNull(recipes.match(HERB_DRYING_TRAY, "reverie_dreams:dried_herbs"));
        assertEquals(4, recipes.match(YAGEN, "minecraft:bone").count());
        assertEquals("reverie_dreams:ingredient/soy_milk",
                recipes.match(STONE_MILL, "reverie_dreams:ingredient/soybean").output());
        for (String plant : List.of("fern", "dandelion", "blue_orchid")) {
            var dried = recipes.match(HERB_DRYING_TRAY, "minecraft:" + plant);
            assertEquals("reverie_dreams:dried_herbs", dried.output());
            var powder = recipes.match(YAGEN, dried.output());
            assertEquals("reverie_dreams:herbal_powder", powder.output());
            assertEquals(2, powder.count());
        }
    }

    @Test void exactIngredientWinsThenRecipeIdAndWorkSignature() {
        var fresh = List.of("minecraft:fern");
        var tag = new WorkshopRecipes.Recipe("example:a", "#example:plant", fresh, "example:out", 1, 8);
        var exact = new WorkshopRecipes.Recipe("example:b", fresh.getFirst(), fresh, "example:out", 1, 8);
        var other = new WorkshopRecipes.Recipe("example:c", fresh.getFirst(), fresh, "example:out", 1, 8);
        assertSame(exact, WorkshopRecipes.index(List.of(tag, other, exact)).get(fresh.getFirst()));
        for (var alternative : List.of(tag, other,
                new WorkshopRecipes.Recipe(exact.id(), exact.ingredient(), fresh, "example:out", 2, 8),
                new WorkshopRecipes.Recipe(exact.id(), exact.ingredient(), fresh, "example:out", 1, 9),
                new WorkshopRecipes.Recipe(exact.id(), exact.ingredient(), fresh, "example:new", 1, 8))) {
            assertNotEquals(exact.signature(), alternative.signature());
        }
    }

    @Test void invalidRowsNeverTurnIntoFreeOrInstantCrafts() {
        var valid = JsonParser.parseString("""
                {"ingredient":"minecraft:wheat","output":{"id":"minecraft:bread","count":1}}
                """).getAsJsonObject();
        assertEquals(8, WorkshopRecipes.decode("example:test", valid, List.of()).work());
        for (String value : List.of("0", "72001", "true", "\"8\"", "8.5")) {
            var row = valid.deepCopy();
            row.add("work", JsonParser.parseString(value));
            assertThrows(RuntimeException.class, () -> WorkshopRecipes.decode("example:test", row, List.of()));
        }
        for (String value : List.of("0", "65", "null", "-1", "\"1\"")) {
            var row = valid.deepCopy();
            row.getAsJsonObject("output").add("count", JsonParser.parseString(value));
            assertThrows(IllegalArgumentException.class, () -> WorkshopRecipes.decode("example:test", row, List.of()));
        }
        var missing = valid.deepCopy();
        missing.getAsJsonObject("output").remove("count");
        assertThrows(IllegalArgumentException.class, () -> WorkshopRecipes.decode("example:test", missing, List.of()));
        var changed = valid.deepCopy();
        changed.addProperty("ingredient", "#example:crops");
        assertThrows(IllegalArgumentException.class, () -> WorkshopRecipes.decode("example:test", changed, List.of()));
        valid.getAsJsonObject("output").add("components", JsonParser.parseString("{}"));
        assertThrows(IllegalArgumentException.class, () -> WorkshopRecipes.decode("example:test", valid, List.of()));
    }

    @Test void privateFontPreservesOriginalGlyphsAndWidths() throws Exception {
        var root = Path.of(System.getProperty("craftengine.packDirectory"));
        var font = root.resolve("resourcepack/assets/reverie_dreams/font/workshop.json");
        var providers = JsonParser.parseString(Files.readString(font)).getAsJsonObject().getAsJsonArray("providers");
        assertEquals(4, providers.size());
        var spaces = providers.get(0).getAsJsonObject().getAsJsonObject("advances");
        assertEquals(2, spaces.size());
        for (int delta : List.of(-8, -168)) assertEquals(delta, spaces.get(Character.toString(0xd0000 + delta)).getAsInt());
        for (var kind : WorkshopKind.values()) {
            var source = providers.asList().stream().map(row -> row.getAsJsonObject())
                    .filter(row -> row.has("file") && row.get("file").getAsString()
                            .equals("reverie_dreams:gui/workshop_" + kind.id() + ".png")).findFirst().orElseThrow();
            assertEquals(256, source.get("height").getAsInt());
            assertEquals(13, source.get("ascent").getAsInt());
            assertEquals(String.valueOf(kind.glyph), source.getAsJsonArray("chars").get(0).getAsString());
        }
    }
}
