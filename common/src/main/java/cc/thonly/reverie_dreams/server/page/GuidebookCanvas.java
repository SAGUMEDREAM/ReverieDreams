package cc.thonly.reverie_dreams.server.page;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.DefaultBookPages;
import cc.thonly.reverie_dreams.server.BookPageManagerImpl;
import cc.thonly.reverie_dreams.server.CustomClickActionRegistry;
import cc.thonly.reverie_dreams.server.dialog.DialogBuilder;
import cc.thonly.reverie_dreams.server.dialog.DialogEntry;
import cc.thonly.reverie_dreams.server.dialog.canvas.CanvasSprite;
import cc.thonly.reverie_dreams.server.dialog.canvas.DialogCanvas;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.DialogListDialog;
import net.minecraft.server.dialog.body.PlainMessage;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** The art and layout belong to the book, not to the shared canvas renderer. */
public final class GuidebookCanvas {
    public static final Identifier FONT = ReverieDreams.id("dialog/canvas");
    private static final CanvasSprite LEFT = sprite("left", 104, 180, 0xE100, 0);
    private static final CanvasSprite RIGHT = sprite("right", 192, 180, 0xE110, 0);
    private static final CanvasSprite ILLUSTRATION = sprite("shrine", 92, 103, 0xE111, 0);
    public static final int PAGE_WIDTH = LEFT.width() + RIGHT.width();
    private static final CanvasSprite TAB = sprite("tab", 174, 16, 0xE120, 5);
    // Draw from row 135 so the left-hand caption can use row 153 on its own.
    private static final CanvasSprite LAST_TAB = sprite("tab", 174, 16, 0xE121, 23);
    private static final CanvasSprite START = sprite("start", 92, 20, 0xE130, 12);
    private static final CanvasSprite CLOSE = sprite("close", 13, 13, 0xE140, 0);
    private static final CanvasSprite PAPER_LEFT = sprite("bar", 148, 180, 0xE150, 0);
    private static final CanvasSprite PAPER_RIGHT = sprite("bar_end", 148, 180, 0xE151, 0);
    private static final CanvasSprite SECTION = sprite("section", 7, 9, 0xE152, 0);
    private static final CanvasSprite LINK = sprite("link", 7, 9, 0xE153, 0);
    private static final CanvasSprite PREVIOUS = sprite("previous", 23, 17, 0xE160, 5);
    private static final CanvasSprite NEXT = sprite("next", 23, 17, 0xE170, 5);
    private static final CanvasSprite GOLD_TRIM = sprite("bookmark_active", 29, 34, 0xE180, 0);
    private static final int DROP = 5;
    private static final List<Bookmark> BOOKMARKS = List.of(
            bookmark(DefaultBookPages.BASIC_GETTING_STARTED, "book", 0xE190),
            bookmark(DefaultBookPages.BASIC_GENSOKYO_ALTAR, "gate", 0xE192),
            bookmark(DefaultBookPages.BASIC_DANMAKU_TUTORIAL, "star", 0xE194),
            bookmark(DefaultBookPages.BASIC_ROLE_AND_PARTNER, "heart", 0xE196),
            bookmark(DefaultBookPages.BASIC_TOUHOU_MYSTIA, "sprout", 0xE198),
            bookmark(DefaultBookPages.RESTAURANT, "bowl", 0xE19A),
            bookmark(DefaultBookPages.EXPLORATION, "compass", 0xE19C),
            bookmark(DefaultBookPages.BASIC_FUMO_TUTORIAL, "bunny", 0xE19E),
            bookmark(DefaultBookPages.AUTHORIZED, "scroll", 0xE1A0));
    public static final List<CanvasSprite> SPRITES = Stream.concat(
            Stream.of(LEFT, RIGHT, ILLUSTRATION, TAB, LAST_TAB, START, CLOSE, PAPER_LEFT, PAPER_RIGHT,
                    SECTION, LINK, PREVIOUS, NEXT, GOLD_TRIM),
            BOOKMARKS.stream().flatMap(tab -> Stream.of(tab.idle(), tab.selected()))).toList();
    private static final int INK = 0x483432;
    private static final int PAPER = 0xFFF9E8;

    private GuidebookCanvas() {}

    private record Bookmark(Identifier chapter, CanvasSprite idle, CanvasSprite selected) {}

    private static Bookmark bookmark(Identifier chapter, String icon, int glyph) {
        String path = "bookmark_" + icon;
        return new Bookmark(chapter, sprite(path, 25, 27, glyph, 0), sprite(path, 25, 27, glyph + 1, DROP));
    }

    private static CanvasSprite sprite(String name, int w, int h, int code, int offset) {
        return new CanvasSprite(ReverieDreams.id("gui/guidebook/" + name + ".png"), w, h, code, offset, 1);
    }

    public static ClickEvent.Custom gotoPage(Identifier id) {
        return gotoPage(id, 0);
    }

    private static ClickEvent.Custom gotoPage(Identifier id, int sheet) {
        CompoundTag payload = new CompoundTag();
        if (sheet != 0) payload.putInt("sheet", sheet);
        payload.putString("id", id.toString());
        return new ClickEvent.Custom(CustomClickActionRegistry.PAGE_GOTO_KEY, Optional.of(payload));
    }

    private static Component title(Identifier id) {
        return Component.translatable(id.toLanguageKey() + ".title");
    }

    public static boolean supports(List<Identifier> chapters) {
        return chapters.equals(BOOKMARKS.stream().map(Bookmark::chapter).toList());
    }

    /** Direct dialogs have no registry ID on the client. Match the title key and first painted sprite. */
    public static boolean isGuidebook(Dialog dialog) {
        if (!(dialog instanceof DialogListDialog list) || list.dialogs().size() != 0 || list.exitAction().isPresent()
                || !list.common().inputs().isEmpty() || list.common().body().size() != 1
                || !(list.common().body().getFirst() instanceof PlainMessage message)
                || !(list.common().title().getContents() instanceof TranslatableContents title)) return false;

        boolean contents = title.getKey().equals(BookPageManagerImpl.getRootId(ReverieDreams.MOD_ID));
        if (!contents && DefaultBookPages.CHAPTERS.stream()
                .flatMap(ch -> Stream.concat(Stream.of(ch.id()), ch.sections().stream()))
                .noneMatch(id -> title.getKey().equals(id.toLanguageKey() + ".title"))) return false;
        char background = (contents ? LEFT : PAPER_LEFT).glyph(0);
        return message.contents().<Boolean>visit((style, text) -> text.isEmpty() ? Optional.empty()
                : Optional.of(text.charAt(0) == background && style.getFont() instanceof FontDescription.Resource font
                        && FONT.equals(font.id())), Style.EMPTY).orElse(false);
    }

    private static void bookmarks(DialogCanvas canvas, Optional<Identifier> active) {
        for (int i = 0; i < BOOKMARKS.size(); i++) {
            Bookmark mark = BOOKMARKS.get(i);
            int x = 9 + 30 * i;
            var click = gotoPage(mark.chapter());
            var hint = Component.translatable("guidebook.reverie_dreams.read", title(mark.chapter()));
            // Bitmap clicks include the 1px advance after the ink. Give the narrow
            // gaps their own exact boundaries and reserve four rows for the lowered tab.
            if (active.filter(mark.chapter()::equals).isPresent()) {
                canvas.image(x - 2, 0, GOLD_TRIM)
                        .image(x, DROP, mark.selected())
                        .hotspot(x - 2, 0, GOLD_TRIM.width(), 36, click, hint);
            } else {
                canvas.image(x, 0, mark.idle())
                        .hotspot(x, 0, mark.idle().width(), mark.idle().height(), click, hint);
            }
        }
        // The vanilla CLOSE after-action dismisses the dialog; no server-side work is needed.
        canvas.button(PAGE_WIDTH - CLOSE.width() - 5, 9, CLOSE,
                new ClickEvent.Custom(ReverieDreams.id("page/close"), Optional.empty()),
                Component.translatable("gui.reverie_dreams.close"));
    }

    public static DialogEntry contents(Component title, List<Identifier> chapters) {
        DialogCanvas canvas = new DialogCanvas(FONT, PAGE_WIDTH, LEFT.height())
                .image(0, 0, LEFT).image(LEFT.width(), 0, RIGHT);
        bookmarks(canvas, Optional.empty());
        for (int i = 0; i < chapters.size(); i++) {
            var id = chapters.get(i);
            var event = gotoPage(id);
            var label = title(id);
            var hint = Component.translatable("guidebook.reverie_dreams.read", label);
            if (i == 0) {
                canvas.button(10, 27, ILLUSTRATION, event, hint)
                        .button(11, 147, START, event, hint)
                        .link(57, 153, label, PAPER, event, hint);
            } else {
                int y = 18 * (i + 1);
                canvas.button(112, y - 4, i == chapters.size() - 1 ? LAST_TAB : TAB, event, hint)
                        .link(112 + TAB.width() / 2, y, label, INK, event, hint);
            }
        }
        return DialogBuilder.builder(b -> b.common(common -> {
            common.title(title);
            canvas.appendTo(common);
        })).get().buildTextOnlyOrThrow();
    }

    public record Link(String label, ClickEvent click, Component hint) {}

    public static DialogEntry article(Identifier root, Identifier chapter, List<Identifier> order, int index,
                                      String language, int requested, List<Link> links) {
        Identifier id = order.get(index);
        var sheets = GuidebookLayout.sheets(id, language, links);
        int last = sheets.size() - 1;
        // A backward turn across an article boundary lands on its last sheet in the reader's language.
        int sheet = requested == -1 ? last : Math.clamp(requested, 0, last);
        DialogCanvas canvas = new DialogCanvas(FONT, PAGE_WIDTH, PAPER_LEFT.height())
                .image(0, 0, PAPER_LEFT).image(PAPER_LEFT.width(), 0, PAPER_RIGHT);
        bookmarks(canvas, Optional.of(chapter));
        int y = 36;
        for (var line : sheets.get(sheet)) {
            drawLine(canvas, y, line);
            y += DialogCanvas.LINE_HEIGHT;
        }

        Component home = Component.translatable("guidebook.reverie_dreams.contents");
        Component label = last == 0 ? home : home.copy().append("   ·   " + (sheet + 1) + " / " + sheets.size());
        canvas.link(PAGE_WIDTH / 2, 153, label, INK, gotoPage(root), home);
        if (sheet > 0 || index > 0) {
            Identifier previous = sheet > 0 ? id : order.get(index - 1);
            canvas.button(12, 149, PREVIOUS, gotoPage(previous, sheet - 1),
                    Component.translatable("guidebook.reverie_dreams.previous", title(previous)));
        }
        if (sheet < last || index + 1 < order.size()) {
            Identifier next = sheet < last ? id : order.get(index + 1);
            canvas.button(PAGE_WIDTH - NEXT.width() - 12, 149, NEXT, gotoPage(next, sheet < last ? sheet + 1 : 0),
                    Component.translatable("guidebook.reverie_dreams.next", title(next)));
        }
        return DialogBuilder.builder(b -> {
            b.key(id);
            b.common(common -> {
                common.title(title(id));
                canvas.appendTo(common);
            });
        }).get().buildTextOnlyOrThrow();
    }

    private static void drawLine(DialogCanvas canvas, int y, GuidebookLayout.Line line) {
        var style = Style.EMPTY.withFont(new FontDescription.Resource(FONT)).withShadowColor(0).withColor(INK);
        switch (line.kind()) {
            case GAP -> { return; }
            case HEADING -> {
                canvas.image(16, y, SECTION);
                style = style.withColor(0x9C3034);
            }
            case LINK -> {
                Link link = line.link();
                canvas.button(16, y, LINK, link.click(), link.hint());
                style = style.withColor(0x226660).withClickEvent(link.click())
                        .withHoverEvent(new HoverEvent.ShowText(link.hint()));
            }
        }
        canvas.text(27, y, Component.literal(line.text()).setStyle(style), GuidebookLayout.width(line.text()));
    }
}
