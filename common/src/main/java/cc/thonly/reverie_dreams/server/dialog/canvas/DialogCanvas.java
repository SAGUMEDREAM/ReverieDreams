package cc.thonly.reverie_dreams.server.dialog.canvas;

import cc.thonly.reverie_dreams.server.dialog.CommonDialogDataBuilder;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pixel coordinates relative to the top left of a vanilla centered PlainMessage.
 * No client classes or cursor packets. Bitmaps paint in scanline
 * order, then insertion order within the line. Localized labels reserve their own lines.
 */
public final class DialogCanvas {
    public static final int LINE_HEIGHT = 9;
    public static final char HIT_PIXEL = '\uE01F';
    private static final int POSITIVE = 0xE000;
    private static final int NEGATIVE = 0xE010;
    private static final int LIMIT = 1024;
    // Vanilla FocusableTextWidget reserves 4px at each edge. The last bitmap
    // can advance 1px beyond its ink; round up to keep the widget centered.
    private static final int MARGIN = 10;
    private final Style bitmap;
    private final int width;
    private final int height;
    private final List<Row> rows = new ArrayList<>();

    public DialogCanvas(Identifier font, int width, int height) {
        if (width < 2 || width > LIMIT - MARGIN || width % 2 != 0 || height < 1 || height > LIMIT) {
            throw new IllegalArgumentException("Canvas needs an even width in 2..1014 and height in 1..1024");
        }
        this.width = width;
        this.height = height;
        bitmap = Style.EMPTY.withFont(new FontDescription.Resource(font)).withColor(0xFFFFFF).withShadowColor(0);
        for (int y = 0; y < height; y += LINE_HEIGHT) rows.add(new Row());
    }

    /** Shared with font datagen. A displacement needs at most eleven characters. */
    public static Map<Integer, Float> advances() {
        Map<Integer, Float> map = new LinkedHashMap<>();
        for (int bit = 0; (1 << bit) <= LIMIT; bit++) {
            map.put(POSITIVE + bit, (float) (1 << bit));
            map.put(NEGATIVE + bit, (float) -(1 << bit));
        }
        return map;
    }

    public DialogCanvas image(int x, int y, CanvasSprite sprite) {
        return image(x, y, sprite, bitmap);
    }

    /** The hit rectangle follows the bitmap, including its transparent margins. */
    public DialogCanvas button(int x, int y, CanvasSprite sprite, ClickEvent click, Component tooltip) {
        return image(x, y, sprite, interactive(bitmap, click, tooltip));
    }

    private DialogCanvas image(int x, int y, CanvasSprite sprite, Style style) {
        checkBounds(x, y, sprite.width(), sprite.height());
        int anchor = y - sprite.offset();
        if (anchor < 0) throw new IllegalArgumentException("Sprite anchor above canvas: " + sprite.texture());
        char glyph = sprite.glyph(anchor % LINE_HEIGHT);
        Row row = fixedRow(anchor);
        row.moveTo(x);
        row.content.append(Component.literal(String.valueOf(glyph)).setStyle(style));
        row.cursor += sprite.width() + 1;
        return this;
    }

    /** Invisible clickable space. Empty advances alone don't establish vanilla text bounds. */
    public DialogCanvas hotspot(int x, int y, int width, int height, ClickEvent click, Component tooltip) {
        checkBounds(x, y, width, height);
        requireLine(y);
        requireLine(height);
        Style style = interactive(bitmap, click, tooltip);
        for (int top = y; top < y + height; top += LINE_HEIGHT) {
            Row row = fixedRow(top);
            row.moveTo(x);
            // A transparent 1x9 bitmap at each end gives the line real bounds.
            // Its ink width is zero, so the vanilla advance is exactly one.
            String span = width == 1 ? String.valueOf(HIT_PIXEL) : HIT_PIXEL + displacement(width - 2) + HIT_PIXEL;
            row.content.append(Component.literal(span).setStyle(style));
            row.cursor += width;
        }
        return this;
    }

    /**
     * Position a run whose exact advance is known (e.g. a fixed-width counter or icon).
     * Multiple runs may share a row. Use label for text measured by the player's client.
     */
    public DialogCanvas text(int x, int y, Component text, int advance) {
        checkBounds(x, y, advance, LINE_HEIGHT);
        requireLine(y);
        Row row = fixedRow(y);
        row.moveTo(x);
        row.content.append(text.copy());
        row.cursor += advance;
        return this;
    }

    /** One localized, single-line label per row, anchored at (centerX, topY). */
    public DialogCanvas label(int centerX, int topY, Component text, int rgb) {
        checkBounds(centerX, topY, 1, LINE_HEIGHT);
        requireLine(topY);
        Row row = rows.get(topY / LINE_HEIGHT);
        if (row.label != null || row.cursor != 0) throw new IllegalArgumentException("Label needs its own row at " + topY);
        row.center = centerX;
        row.label = text.copy().withStyle(s -> s.withColor(rgb).withShadowColor(0));
        return this;
    }

    public DialogCanvas link(int centerX, int topY, Component text, int rgb, ClickEvent click, Component tooltip) {
        return label(centerX, topY, text.copy().withStyle(s -> interactive(s, click, tooltip)), rgb);
    }

    public void appendTo(CommonDialogDataBuilder common) {
        common.addTextBody(render(), width + MARGIN);
    }

    public Component render() {
        MutableComponent result = Component.empty();
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) result.append("\n");
            Row row = rows.get(i);
            // Each line is centered independently. For localized text, leading - trailing
            // padding = 2 * centerX - width, so the label width cancels out at any locale.
            // width + 1 centers like width (integer division) and keeps the vanilla
            // second pass for measuring height from wrapping a full bleed image.
            int offset = row.label == null ? width + 1 : 2 * row.center - width;
            int padding = Math.max(0, offset) - row.cursor;
            if (row.cursor != 0) result.append(row.content.copy());
            if (padding != 0) result.append(shift(padding, bitmap));
            if (row.label != null) result.append(row.label.copy());
            if (offset < 0) result.append(shift(-offset, bitmap));
        }
        return result;
    }

    private static Style interactive(Style style, ClickEvent click, Component tooltip) {
        return style.withClickEvent(Objects.requireNonNull(click)).withHoverEvent(new HoverEvent.ShowText(tooltip));
    }

    private static Component shift(int distance, Style style) {
        return Component.literal(displacement(distance)).setStyle(style);
    }

    private static String displacement(int distance) {
        int base = distance < 0 ? NEGATIVE : POSITIVE;
        StringBuilder codes = new StringBuilder();
        for (int n = Math.abs(distance); n != 0; n &= n - 1) {
            codes.append((char) (base + Integer.numberOfTrailingZeros(n)));
        }
        return codes.toString();
    }

    private void checkBounds(int x, int y, int w, int h) {
        if (x < 0 || y < 0 || w < 1 || h < 1 || x > width - w || y > height - h) {
            throw new IllegalArgumentException("Out of bounds at " + x + "," + y + " size " + w + "x" + h);
        }
    }

    private static void requireLine(int n) {
        if (n % LINE_HEIGHT != 0) throw new IllegalArgumentException("Expected a multiple of " + LINE_HEIGHT + ", got " + n);
    }

    private Row fixedRow(int y) {
        Row row = rows.get(y / LINE_HEIGHT);
        if (row.label != null) throw new IllegalArgumentException("Row reserved for a localized label at " + y);
        return row;
    }

    private final class Row {
        final MutableComponent content = Component.empty();
        int cursor;
        int center;
        Component label;

        void moveTo(int x) {
            if (x != cursor) content.append(shift(x - cursor, bitmap));
            cursor = x;
        }
    }
}
