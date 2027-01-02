package cc.thonly.reverie_dreams.server;

import cc.thonly.reverie_dreams.server.dialog.canvas.CanvasSprite;
import cc.thonly.reverie_dreams.server.dialog.canvas.DialogCanvas;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DialogCanvasTest {
    private static final Identifier FONT = Identifier.parse("example:dialog");
    private static final CanvasSprite TILE = new CanvasSprite(Identifier.parse("example:tile.png"), 16, 10, 0xE120);

    @Test void overlappingImagesPaintInOrderAndReturnToTheSameRightEdge() {
        var canvas = new DialogCanvas(FONT, 160, 27).image(144, 0, TILE).image(3, 7, TILE);
        var frame = canvas.render();
        String[] lines = frame.getString().split("\n");
        assertEquals(3, lines.length);
        var widths = DialogCanvas.advances();
        int x = 0;
        int seen = 0;
        for (int code : lines[0].codePoints().toArray()) {
            if (widths.containsKey(code)) {
                x += widths.get(code).intValue();
            } else {
                assertEquals(seen == 0 ? 144 : 3, x);
                assertEquals(TILE.glyph(seen++ == 0 ? 0 : 7), code);
                x += TILE.width() + 1;
            }
        }
        assertEquals(2, seen);
        assertEquals(161, x);
        assertEquals(frame, canvas.render());
        canvas.image(5, 15, TILE);
        assertEquals(lines[1], frame.getString().split("\n")[1], "rendered pages must be snapshots");
    }

    @Test void labelAnchorIsIndependentOfTranslationWidth() {
        var widths = DialogCanvas.advances();
        for (int center : new int[]{32, 80, 102}) {
            for (String label : new String[]{"Ab", "食堂", "Restaurant"}) {
                String line = new DialogCanvas(FONT, 160, 9).label(center, 0, Component.literal(label), 0x332211)
                        .render().getString();
                int start = line.indexOf(label);
                int before = line.substring(0, start).codePoints().map(c -> widths.get(c).intValue()).sum();
                int after = line.substring(start + label.length()).codePoints().map(c -> widths.get(c).intValue()).sum();
                assertEquals(2 * center, 160 + before - after);
            }
        }
    }

    @Test void staticOffsetsKeepArtworkClearOfLocalizedLines() {
        var art = new CanvasSprite(TILE.texture(), 16, 10, 0xE130, 12, 1);
        var canvas = new DialogCanvas(FONT, 128, 36)
                .label(32, 9, Component.literal("入门"), 0x333333)
                .image(80, 12, art);
        var lines = canvas.render().getString().split("\n");
        assertTrue(lines[0].contains(String.valueOf(art.glyph(0))));
        assertTrue(lines[1].contains("入门"));
        assertThrows(IllegalArgumentException.class, () -> canvas.image(80, 13, art));
        assertThrows(IllegalArgumentException.class, () -> canvas.image(80, 12, TILE));
        assertThrows(IllegalArgumentException.class, () -> canvas.label(80, 0, Component.literal("fixed"), 0));
    }

    @Test void transparentButtonsKeepTheirBoundsAndDoNotConsumeAdjacentPixels() {
        var widths = DialogCanvas.advances();
        for (int width : new int[]{1, 2, 3, 53, 128}) {
            var canvas = new DialogCanvas(FONT, 160, 18)
                    .hotspot(10, 0, width, 18, new ClickEvent.Custom(FONT, Optional.empty()), Component.literal("open"));
            String[] lines = canvas.render().getString().split("\n");
            assertEquals(2, lines.length);
            for (String line : lines) {
                int start = line.indexOf(DialogCanvas.HIT_PIXEL);
                int end = line.lastIndexOf(DialogCanvas.HIT_PIXEL);
                assertTrue(start >= 0);
                assertEquals(10, line.substring(0, start).codePoints().map(c -> widths.get(c).intValue()).sum());
                assertEquals(width, line.substring(start, end + 1).codePoints()
                        .map(c -> c == DialogCanvas.HIT_PIXEL ? 1 : widths.get(c).intValue()).sum());
                assertEquals(161 - 10 - width, line.substring(end + 1).codePoints().map(c -> widths.get(c).intValue()).sum());
            }
        }
    }

    @Test void invalidBoundsAndAccidentalOverwritesFailBeforeSending() {
        var canvas = new DialogCanvas(FONT, 128, 36);
        assertThrows(IllegalArgumentException.class, () -> canvas.image(-1, 0, TILE));
        assertThrows(IllegalArgumentException.class, () -> canvas.image(113, 10, TILE));
        assertThrows(IllegalArgumentException.class, () -> canvas.image(1, 27, TILE));
        assertThrows(IllegalArgumentException.class, () -> canvas.text(125, 0, Component.literal("0"), 6));
        assertThrows(IllegalArgumentException.class, () -> canvas.label(48, 1, Component.empty(), 0));
        canvas.label(48, 9, Component.empty(), 0);
        assertThrows(IllegalArgumentException.class, () -> canvas.label(16, 9, Component.empty(), 0));
        assertThrows(IllegalArgumentException.class, () -> canvas.hotspot(1, 9, 32, 13,
                new ClickEvent.Custom(FONT, Optional.empty()), Component.empty()));
    }
}
