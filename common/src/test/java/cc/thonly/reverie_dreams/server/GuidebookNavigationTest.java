package cc.thonly.reverie_dreams.server;

import cc.thonly.reverie_dreams.registry.content.DefaultBookPages;
import cc.thonly.reverie_dreams.server.dialog.DialogBuilder;
import cc.thonly.reverie_dreams.server.dialog.canvas.CanvasSprite;
import cc.thonly.reverie_dreams.server.dialog.canvas.DialogCanvas;
import cc.thonly.reverie_dreams.server.page.BookPage;
import cc.thonly.reverie_dreams.server.page.GuidebookCanvas;
import cc.thonly.reverie_dreams.util.BundledLanguage;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.DialogListDialog;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.body.ItemBody;
import net.minecraft.server.dialog.body.PlainMessage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class GuidebookNavigationTest {
    private static final Identifier ROOT = Identifier.parse("reverie_dreams:root/reverie_dreams");
    private BookPageManagerImpl manager;

    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @BeforeEach void registerPages() {
        manager = new BookPageManagerImpl();
        DefaultBookPages.registerPages(manager);
    }

    @Test void rootListsNineChaptersInGameplayOrderAndSurvivesTheWireCodec() {
        var dialog = assertInstanceOf(DialogListDialog.class,
                decode(manager.createRootDialog("reverie_dreams", RegistryAccess.EMPTY).get().value()));
        var expected = DefaultBookPages.CHAPTERS.stream().map(DefaultBookPages.Chapter::id).toList();
        assertEquals(1, dialog.common().body().size());
        var index = assertInstanceOf(PlainMessage.class, dialog.common().body().getFirst());
        var actions = descendants(index.contents())
                .filter(t -> t.getStyle().getClickEvent() instanceof ClickEvent.Custom).toList();
        assertTrue(actions.stream().allMatch(t -> t.getStyle().getHoverEvent() instanceof HoverEvent.ShowText));
        assertEquals(1, actions.stream().filter(t -> ((ClickEvent.Custom) t.getStyle().getClickEvent())
                .id().equals(Identifier.parse("reverie_dreams:page/close"))).count());
        var actual = actions.stream().filter(t -> t.getContents() instanceof TranslatableContents)
                .map(GuidebookNavigationTest::target).collect(Collectors.toSet());
        assertEquals(9, actual.size());
        assertEquals(DefaultBookPages.AUTHORIZED, expected.getLast());
        assertEquals(new HashSet<>(expected), actual);
        assertEquals(expected, manager.getRootPages("reverie_dreams", RegistryAccess.EMPTY));
        assertEquals(0, dialog.dialogs().size());
    }

    @Test void aSharedTitleOrCanvasAloneDoesNotSuppressTheVanillaHeader() {
        var book = manager.createRootDialog("reverie_dreams", RegistryAccess.EMPTY).get().value();
        var index = (PlainMessage) book.common().body().getFirst();
        var sameTitle = DialogBuilder.builder(b -> b.common(common ->
                common.title(book.common().title()).addTextBody("Ordinary dialog"))).get().buildTextOnlyOrThrow();
        var sameArt = DialogBuilder.builder(b -> b.common(common ->
                common.title("Other dialog").addTextBody(index.contents(), index.width()))).get().buildTextOnlyOrThrow();
        assertFalse(GuidebookCanvas.isGuidebook(decode(sameTitle.get().value())));
        assertFalse(GuidebookCanvas.isGuidebook(decode(sameArt.get().value())));
    }

    @Test void everySheetPreservesTheOriginalProseAndHasItsOwnNavigation() throws Exception {
        for (var locale : BundledLanguage.values()) {
            String language = locale.code();
            var translations = new HashMap<String, String>();
            try (var stream = getClass().getResourceAsStream("/assets/reverie_dreams/lang/" + language + ".json")) {
                assertNotNull(stream);
                Language.loadFromJson(stream, translations::put);
            }
            var pageKeys = new HashSet<String>();
            for (var chapter : DefaultBookPages.CHAPTERS) {
                for (var id : Stream.concat(Stream.of(chapter.id()), chapter.sections().stream()).toList()) {
                    String context = id + " " + language;
                    for (String suffix : List.of(".title", ".content")) {
                        String key = id.toLanguageKey() + suffix;
                        assertTrue(pageKeys.add(key), "Duplicate guide page " + context);
                        assertFalse(translations.getOrDefault(key, "").isBlank(), key + " " + language);
                    }
                    var sheets = article(id, language);
                    if (id.equals(DefaultBookPages.DREAM_ROUTE)) assertTrue(sheets.size() >= 3);
                    var actual = new StringBuilder();
                    for (Dialog dialog : sheets) {
                        assertBookmarks(dialog, Optional.of(chapter.id()));
                        assertEquals(1, dialog.common().body().size());
                        var page = assertInstanceOf(PlainMessage.class, dialog.common().body().getFirst());
                        assertEquals(20, page.contents().getString().lines().count(), context);
                        var text = descendants(page.contents()).toList();
                        assertTrue(text.stream().anyMatch(t -> t.getContents() instanceof TranslatableContents label
                                && label.getKey().equals("guidebook.reverie_dreams.contents")
                                && ROOT.equals(target(t))), context);
                        for (var line : text) {
                            if (line.getStyle().getClickEvent() != null || line.getStyle().getColor() == null
                                    || line.getStyle().getColor().getValue() == 0xFFFFFF) continue;
                            String value = line.getString();
                            assertFalse(value.isBlank(), context);
                            assertFalse("，。！？、：；」』）】.,!?;:".contains(value.substring(0, 1)), context + " " + value);
                            actual.append(value);
                        }
                    }
                    var expected = translations.get(id.toLanguageKey() + ".content").replace("§6", "").replace("§r", "");
                    assertEquals(expected.replaceAll("\\s", ""), actual.toString().replaceAll("\\s", ""), context);
                    var links = articleLinks(sheets).filter(t -> t.getStyle().getClickEvent() instanceof ClickEvent.Custom)
                            .map(GuidebookNavigationTest::target).toList();
                    if (!id.equals(chapter.id())) {
                        assertEquals(List.of(chapter.id()), links, context);
                    } else if (!id.equals(DefaultBookPages.BASIC_GETTING_STARTED)) {
                        assertEquals(chapter.sections(), links, context);
                    }
                    links.forEach(link -> assertNotNull(manager.getPage(link, RegistryAccess.EMPTY), link.toString()));
                }
            }
            assertEquals(38 * 2, pageKeys.size(), language);
            assertEquals(pageKeys, translations.keySet().stream()
                    .filter(key -> key.startsWith("reverie_dreams.page/")).collect(Collectors.toSet()), language);
        }
    }

    @Test void bookmarksAndOutOfRangeRequestsUseTheCorrectSheet() {
        var root = decode(manager.createRootDialog("reverie_dreams", RegistryAccess.EMPTY).get().value());
        assertBookmarks(root, Optional.empty());
        var page = manager.getPage(DefaultBookPages.DREAM_ROUTE, RegistryAccess.EMPTY);
        var first = page.createDialog("en_us", 0).get().value().common().body();
        assertEquals(first, page.createDialog("../../invalid", Integer.MIN_VALUE).get().value().common().body());
        assertEquals(first, page.createDialog().get().value().common().body());
        var last = page.createDialog("en_us", -1).get().value().common().body();
        assertNotEquals(first, last);
        assertEquals(last, page.createDialog("en_us", Integer.MAX_VALUE).get().value().common().body());
    }

    private static void assertBookmarks(Dialog dialog, Optional<Identifier> active) {
        assertTrue(GuidebookCanvas.isGuidebook(dialog));
        var header = assertInstanceOf(PlainMessage.class, dialog.common().body().getFirst());
        Map<String, CanvasSprite> sprites = GuidebookCanvas.SPRITES.stream()
                .filter(sprite -> sprite.texture().getPath().contains("/bookmark_"))
                .collect(Collectors.toMap(sprite -> String.valueOf(sprite.glyph(0)), sprite -> sprite));
        List<Identifier> chapters = DefaultBookPages.CHAPTERS.stream().map(DefaultBookPages.Chapter::id).toList();
        List<Identifier> hits = new ArrayList<>();
        int icons = 0;
        int trims = 0;
        for (var text : descendants(header.contents()).filter(t -> t.getSiblings().isEmpty()).toList()) {
            String value = text.getString();
            CanvasSprite sprite = sprites.get(value);
            if (sprite != null) {
                boolean current = active.equals(Optional.of(chapters.get(icons)));
                if (sprite.texture().getPath().endsWith("/bookmark_active.png")) {
                    assertTrue(current);
                    trims++;
                } else {
                    assertEquals(current, sprite.offset() > 0);
                    icons++;
                }
            }
            if (value.indexOf(DialogCanvas.HIT_PIXEL) < 0) continue;
            Identifier id = target(text);
            hits.add(id);
            var hint = assertInstanceOf(HoverEvent.ShowText.class, text.getStyle().getHoverEvent());
            assertEquals(Component.translatable("guidebook.reverie_dreams.read",
                    Component.translatable(id.toLanguageKey() + ".title")), hint.value());
        }
        assertEquals(chapters.size(), icons);
        assertEquals(active.isPresent() ? 1 : 0, trims);
        List<Identifier> expected = new ArrayList<>();
        for (int line = 0; line < 3; line++) expected.addAll(chapters);
        active.ifPresent(expected::add);
        assertEquals(expected, hits);
    }

    private record Turn(Identifier id, int sheet) {}

    private List<Dialog> article(Identifier id, String language) {
        var page = manager.getPage(id, RegistryAccess.EMPTY);
        var sheets = new ArrayList<Dialog>();
        while (true) {
            assertTrue(sheets.size() < 32, "Navigation cycle at " + id);
            var dialog = decode(page.createDialog(language, sheets.size()).get().value());
            assertInstanceOf(DialogListDialog.class, dialog);
            sheets.add(dialog);
            Turn next = navigation(dialog, "next");
            if (next == null || !next.id().equals(id)) return sheets;
            assertEquals(sheets.size(), next.sheet(), id.toString());
        }
    }

    @Test void nextAndPreviousWalkAllPagesExactlyOnceInBothDirections() {
        var order = DefaultBookPages.CHAPTERS.stream()
                .flatMap(chapter -> Stream.concat(Stream.of(chapter.id()), chapter.sections().stream())).toList();
        for (int i = 0; i < order.size(); i++) {
            var id = order.get(i);
            var sheets = article(id, "zh_cn");
            for (int s = 0; s < sheets.size(); s++) {
                Turn back = s > 0 ? new Turn(id, s - 1) : i > 0 ? new Turn(order.get(i - 1), -1) : null;
                Turn ahead = s + 1 < sheets.size() ? new Turn(id, s + 1)
                        : i + 1 < order.size() ? new Turn(order.get(i + 1), 0) : null;
                assertEquals(back, navigation(sheets.get(s), "previous"));
                assertEquals(ahead, navigation(sheets.get(s), "next"));
            }
            var tail = manager.getPage(id, RegistryAccess.EMPTY).createDialog("zh_cn", -1);
            assertEquals(sheets.getLast().common().body(), decode(tail.get().value()).common().body());
        }
    }

    @Test void oldPageIdsRemainAddressableAndAddonPagesStayVisibleByDefault() {
        assertNotNull(manager.getPage(DefaultBookPages.BASIC_BEVERAGE, RegistryAccess.EMPTY));
        assertNotNull(manager.getPage(DefaultBookPages.OTHER_COMPAT, RegistryAccess.EMPTY));
        assertFalse(manager.getRootPages("reverie_dreams", RegistryAccess.EMPTY).contains(DefaultBookPages.BASIC_BEVERAGE));
        var addon = Identifier.parse("test:page/addon");
        manager.register(addon, access -> BookPage.builder(access).key(addon)
                .common(common -> common.title("Addon").addTextBody("Text")));
        assertEquals(List.of(addon), manager.getRootPages("test", RegistryAccess.EMPTY));
        assertEquals(9, manager.getRootPages("reverie_dreams", RegistryAccess.EMPTY).size());
        var extra = Identifier.parse("reverie_dreams:page/addon");
        manager.register(extra, access -> BookPage.builder(access).key(extra));
        var expanded = roundTrip(manager.createRootDialog("reverie_dreams", RegistryAccess.EMPTY).get().value());
        var items = expanded.common().body().stream().filter(ItemBody.class::isInstance)
                .map(ItemBody.class::cast).map(item -> target(item.description().orElseThrow().contents())).toList();
        assertEquals(10, items.size());
        assertEquals(extra, items.getLast());
    }

    @Test void quickStartLinksToPlayerGoalsAndPermissionsLinksToOriginalSources() {
        var shortcuts = articleLinks(article(DefaultBookPages.BASIC_GETTING_STARTED, "en_us"))
                .map(GuidebookNavigationTest::target).toList();
        assertEquals(List.of(DefaultBookPages.BASIC_GENSOKYO_ALTAR, DefaultBookPages.CHALLENGES, DefaultBookPages.BASIC_ROLE_AND_PARTNER,
                DefaultBookPages.BASIC_TOUHOU_MYSTIA, DefaultBookPages.RESTAURANT, DefaultBookPages.EXPLORATION,
                DefaultBookPages.TROUBLESHOOTING), shortcuts);

        var urls = articleLinks(article(DefaultBookPages.AUTHORIZED, "en_us"))
                .map(text -> text.getStyle().getClickEvent())
                .filter(ClickEvent.OpenUrl.class::isInstance).map(ClickEvent.OpenUrl.class::cast)
                .map(event -> event.uri().toString()).toList();
        assertEquals(List.of("https://space.bilibili.com/7039204/", "https://www.bilibili.com/video/BV1adYF66Ehj/"), urls);
    }

    private static Stream<Component> articleLinks(List<Dialog> sheets) {
        return sheets.stream().map(d -> (PlainMessage) d.common().body().getFirst())
                .flatMap(page -> descendants(page.contents()))
                .filter(t -> t.getStyle().getClickEvent() != null && t.getStyle().getColor() != null
                        && t.getStyle().getColor().getValue() == 0x226660);
    }

    private static Stream<Component> descendants(Component text) {
        return Stream.concat(Stream.of(text), text.getSiblings().stream().flatMap(GuidebookNavigationTest::descendants));
    }

    private static Turn navigation(Dialog dialog, String direction) {
        return dialog.common().body().stream().filter(PlainMessage.class::isInstance).map(PlainMessage.class::cast)
                .map(PlainMessage::contents)
                .flatMap(GuidebookNavigationTest::descendants)
                .filter(text -> text.getStyle().getHoverEvent() instanceof HoverEvent.ShowText hint
                        && hint.value().getContents() instanceof TranslatableContents contents
                        && contents.getKey().equals("guidebook.reverie_dreams." + direction))
                .map(text -> new Turn(target(text), payload(text).getIntOr("sheet", 0))).findFirst().orElse(null);
    }

    private static Identifier target(Component text) {
        return Identifier.parse(payload(text).getString("id").orElseThrow());
    }

    private static CompoundTag payload(Component text) {
        var click = assertInstanceOf(ClickEvent.Custom.class, text.getStyle().getClickEvent());
        assertEquals(Identifier.parse("reverie_dreams:page/goto"), click.id());
        return assertInstanceOf(CompoundTag.class, click.payload().orElseThrow());
    }

    private static MultiActionDialog roundTrip(Dialog dialog) {
        return assertInstanceOf(MultiActionDialog.class, decode(dialog));
    }

    private static Dialog decode(Dialog dialog) {
        var encoded = Dialog.DIRECT_CODEC.encodeStart(JsonOps.INSTANCE, dialog).getOrThrow();
        return Dialog.DIRECT_CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
    }
}
