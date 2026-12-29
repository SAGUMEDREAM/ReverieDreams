package cc.thonly.reverie_dreams.server.dialog.canvas;

import net.minecraft.resources.Identifier;

/**
 * One 1:1 bitmap in a canvas font. Reserve a character per supported vertical
 * offset from the drawing line. The rightmost column must
 * contain ink so that the client advances by exactly width + 1.
 */
public record CanvasSprite(Identifier texture, int width, int height, int firstGlyph, int offset, int variants) {
    /** Freely positionable sprite. For static art a single known offset avoids extra font providers. */
    public CanvasSprite(Identifier texture, int width, int height, int firstGlyph) {
        this(texture, width, height, firstGlyph, 0, DialogCanvas.LINE_HEIGHT);
    }

    public CanvasSprite {
        if (width < 1 || width > 256 || height < 7 || height > 256) {
            throw new IllegalArgumentException("Bitmap dimensions outside 1..256 × 7..256: " + texture);
        }
        if (offset < 0 || offset > 1023 || variants < 1 || variants > DialogCanvas.LINE_HEIGHT) {
            throw new IllegalArgumentException("Invalid vertical range: " + texture);
        }
        if (firstGlyph < 0xE020 || firstGlyph > 0xF8FF - (variants - 1)) {
            throw new IllegalArgumentException("Expected private-use bitmap characters: " + texture);
        }
    }

    public char glyph(int variant) {
        if (variant < 0 || variant >= variants) throw new IllegalArgumentException("Bad variant " + variant + " for " + texture);
        return (char) (firstGlyph + variant);
    }
}
