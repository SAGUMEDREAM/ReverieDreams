package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractCodecProvider;
import cc.thonly.reverie_dreams.server.dialog.canvas.CanvasSprite;
import cc.thonly.reverie_dreams.server.dialog.canvas.DialogCanvas;
import cc.thonly.reverie_dreams.server.page.GuidebookCanvas;
import com.mojang.blaze3d.font.SpaceProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.client.gui.font.FontOption;
import net.minecraft.client.gui.font.providers.BitmapProvider;
import net.minecraft.client.gui.font.providers.GlyphProviderDefinition;
import net.minecraft.client.gui.font.providers.ProviderReferenceDefinition;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** Generates the book's named font only. FontManager's file wrapper is private. */
public final class DialogFontProvider extends AbstractCodecProvider<List<GlyphProviderDefinition.Conditional>> {
    public DialogFontProvider(FabricPackOutput output) {
        super(output, PackOutput.Target.RESOURCE_PACK, "font", GuidebookCanvas.FONT,
                GlyphProviderDefinition.Conditional.CODEC.listOf().fieldOf("providers").codec());
    }

    @Override
    protected List<GlyphProviderDefinition.Conditional> createData() throws IOException {
        var providers = new ArrayList<GlyphProviderDefinition.Conditional>();
        var advances = DialogCanvas.advances();
        var used = new HashSet<>(advances.keySet());
        providers.add(always(new SpaceProvider.Definition(advances)));
        Identifier pixel = GuidebookCanvas.FONT.withPath("gui/guidebook/hit.png");
        var mask = loadBitmap(pixel, 1, DialogCanvas.LINE_HEIGHT);
        for (int y = 0; y < mask.getHeight(); y++) {
            if ((mask.getRGB(0, y) >>> 24) != 0) throw new IOException("Hit mask must be transparent: " + pixel);
        }
        used.add((int) DialogCanvas.HIT_PIXEL);
        providers.add(always(new BitmapProvider.Definition(pixel, DialogCanvas.LINE_HEIGHT,
                7, new int[][]{{DialogCanvas.HIT_PIXEL}})));
        for (CanvasSprite sprite : GuidebookCanvas.SPRITES) {
            var image = loadBitmap(sprite.texture(), sprite.width(), sprite.height());
            int y = 0;
            while (y < image.getHeight() && (image.getRGB(sprite.width() - 1, y) >>> 24) == 0) y++;
            if (y == image.getHeight()) throw new IOException("Empty last column changes glyph advance for " + sprite.texture());
            for (int i = 0; i < sprite.variants(); i++) {
                int code = sprite.glyph(i);
                if (!used.add(code)) throw new IllegalStateException("Duplicate glyph " + code + " in " + sprite.texture());
                providers.add(always(new BitmapProvider.Definition(sprite.texture(), sprite.height(),
                        7 - sprite.offset() - i, new int[][]{{code}})));
            }
        }
        // Keep book text on the same vanilla metrics even with Force Unicode enabled.
        for (String name : List.of("include/space", "include/default", "include/unifont")) {
            providers.add(always(new ProviderReferenceDefinition(Identifier.withDefaultNamespace(name))));
        }
        return providers;
    }

    private static GlyphProviderDefinition.Conditional always(GlyphProviderDefinition provider) {
        return new GlyphProviderDefinition.Conditional(provider, FontOption.Filter.ALWAYS_PASS);
    }

    private static BufferedImage loadBitmap(Identifier texture, int width, int height) throws IOException {
        String path = "/assets/" + texture.getNamespace() + "/textures/" + texture.getPath();
        try (var stream = DialogFontProvider.class.getResourceAsStream(path)) {
            if (stream == null) throw new IOException("Missing " + path);
            var image = ImageIO.read(stream);
            if (image == null || image.getWidth() != width || image.getHeight() != height) {
                throw new IOException("Expected " + width + "x" + height + " for " + texture);
            }
            return image;
        }
    }

    @Override
    public String getName() {
        return "Guidebook dialog font";
    }
}
