package cc.thonly.reverie_dreams.registry.content;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.api.registry.BookPageManager;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.server.page.GuidebookCanvas;
import cc.thonly.reverie_dreams.server.page.BookPage;
import cc.thonly.reverie_dreams.server.page.BookPageBuilder;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

@Slf4j
public class DefaultBookPages {
    private static boolean INIT = false;
    public static final Identifier BASIC_GETTING_STARTED = key("basic/getting_started");
    public static final Identifier BASIC_GENSOKYO_ALTAR = key("basic/gensokyo_altar");
    public static final Identifier BASIC_DANMAKU_TUTORIAL = key("basic/danmaku_tutorial");
    public static final Identifier BASIC_FUMO_TUTORIAL = key("basic/fumo_tutorial");
    public static final Identifier BASIC_ROLE_AND_PARTNER = key("basic/role_and_partner");
    public static final Identifier BASIC_TOUHOU_MYSTIA = key("basic/touhou_mystia");
    public static final Identifier BASIC_BEVERAGE = key("basic/beverage");
    public static final Identifier OTHER_COMPAT = key("other/compat");
    public static final Identifier ALTAR_CRAFTING = key("basic/altar_crafting");
    public static final Identifier SUPPLIES = key("basic/supplies");
    public static final Identifier ACCESSORIES = key("basic/accessories");
    public static final Identifier DANMAKU_STRENGTHENING = key("basic/danmaku_strengthening");
    public static final Identifier COMBAT = key("basic/combat");
    public static final Identifier WEAPONS = key("basic/weapons");
    public static final Identifier CHALLENGES = key("basic/challenges");
    public static final Identifier BONDS = key("basic/bonds");
    public static final Identifier NPC_WORK = key("basic/npc_work");
    public static final Identifier NPC_LOGISTICS = key("basic/npc_logistics");
    public static final Identifier NPC_STORAGE = key("basic/npc_storage");
    public static final Identifier CROPS = key("basic/crops");
    public static final Identifier COUNTERS = key("basic/counters");
    public static final Identifier RESTAURANT = key("basic/restaurant");
    public static final Identifier RESTAURANT_ORDERS = key("basic/restaurant_orders");
    public static final Identifier EXPLORATION = key("basic/exploration");
    public static final Identifier DREAM_ROUTE = key("basic/dream_route");
    public static final Identifier MOON = key("basic/moon");
    public static final Identifier TROUBLESHOOTING = key("other/troubleshooting");
    public static final Identifier WORKSHOP = key("basic/workshop");
    public static final Identifier RESTAURANT_STAFF = key("basic/restaurant_staff");
    public static final Identifier GENSOKYO_ROUTE = key("basic/gensokyo_route");
    public static final Identifier MOUNTAIN = key("basic/mountain");
    public static final Identifier ROPEWAY = key("basic/ropeway");
    public static final Identifier HEAVEN = key("basic/heaven");
    public static final Identifier NETHERWORLD = key("basic/netherworld");
    public static final Identifier PHOTOGRAPHY = key("basic/photography");
    public static final Identifier NEWSPAPER = key("basic/newspaper");
    public static final Identifier DECOR = key("basic/decor");
    public static final Identifier AUTHORIZED = key("other/authorized");

    // Keep existing IDs valid for guide items, addons and saved clickable links.
    public static final List<Chapter> CHAPTERS = List.of(
            new Chapter(BASIC_GETTING_STARTED, List.of()),
            new Chapter(BASIC_GENSOKYO_ALTAR, List.of(ALTAR_CRAFTING, SUPPLIES, ACCESSORIES)),
            new Chapter(BASIC_DANMAKU_TUTORIAL, List.of(DANMAKU_STRENGTHENING, COMBAT, WEAPONS, CHALLENGES)),
            new Chapter(BASIC_ROLE_AND_PARTNER, List.of(BONDS, NPC_WORK, NPC_LOGISTICS, NPC_STORAGE)),
            new Chapter(BASIC_TOUHOU_MYSTIA, List.of(CROPS, BASIC_BEVERAGE, COUNTERS, WORKSHOP)),
            new Chapter(RESTAURANT, List.of(RESTAURANT_ORDERS, RESTAURANT_STAFF)),
            new Chapter(EXPLORATION, List.of(GENSOKYO_ROUTE, MOUNTAIN, ROPEWAY, HEAVEN, NETHERWORLD, DREAM_ROUTE, MOON)),
            new Chapter(BASIC_FUMO_TUTORIAL, List.of(PHOTOGRAPHY, NEWSPAPER, DECOR, OTHER_COMPAT, TROUBLESHOOTING)),
            new Chapter(AUTHORIZED, List.of())
    );

    public record Chapter(Identifier id, List<Identifier> sections) {
        public Chapter {
            sections = List.copyOf(sections);
        }
    }

    public static synchronized void initialize() {
        if (INIT) {
            return;
        }
        BookPageManager.addInitializer(DefaultBookPages::bootstrap);
        INIT = true;
    }

    private static final Identifier ROOT_ID = ReverieDreams.id("root/reverie_dreams");

    private static void bootstrap(BookPageManager manager) {
        registerPages(manager);

        manager.bindItem(BASIC_GETTING_STARTED, new ItemStackTemplate(Items.PLAYER_HEAD));
        manager.bindItem(BASIC_GENSOKYO_ALTAR, new ItemStackTemplate(RDBlocks.GENSOKYO_ALTAR.asItem()));
        manager.bindItem(BASIC_DANMAKU_TUTORIAL, new ItemStackTemplate(RDItems.DANMAKU.asItem()));
        manager.bindItem(BASIC_FUMO_TUTORIAL, new ItemStackTemplate(RDItems.FUMO_ICON.asItem()));
        manager.bindItem(BASIC_ROLE_AND_PARTNER, RoleCards.KOUMAKYOU.getTemplate());
        manager.bindItem(BASIC_TOUHOU_MYSTIA, new ItemStackTemplate(RDItems.MYSTIA_ICON.asItem()));
        manager.bindItem(RESTAURANT, new ItemStackTemplate(RDBlocks.MYSTIA_BELL.asItem()));
        manager.bindItem(EXPLORATION, new ItemStackTemplate(RDItems.BOUNDARY_OFUDA.asItem()));
        manager.bindItem(AUTHORIZED, new ItemStackTemplate(Items.WRITABLE_BOOK));
    }

    /** Register text and navigation independently of the optional dyeItem icons. */
    public static void registerPages(BookPageManager manager) {
        List<Identifier> readingOrder = CHAPTERS.stream()
                .flatMap(chapter -> Stream.concat(Stream.of(chapter.id()), chapter.sections().stream()))
                .toList();
        for (Chapter chapter : CHAPTERS) {
            List<Identifier> pages = Stream.concat(Stream.of(chapter.id()), chapter.sections().stream()).toList();
            for (Identifier id : pages) {
                int index = readingOrder.indexOf(id);
                manager.register(id, access -> buildPage(access, id, chapter, readingOrder, index));
            }
        }
    }

    private static BookPageBuilder buildPage(RegistryAccess access, Identifier id, Chapter chapter,
                                             List<Identifier> readingOrder, int index) {
        boolean isChapter = id.equals(chapter.id());
        return BookPage.builder(access).key(id).prev(isChapter ? ROOT_ID : chapter.id()).rootEntry(isChapter)
                .sheets((language, sheet) -> GuidebookCanvas.article(ROOT_ID, chapter.id(), readingOrder, index,
                        language, sheet, links(id, chapter)));
    }

    private static List<GuidebookCanvas.Link> links(Identifier id, Chapter chapter) {
        var links = new ArrayList<GuidebookCanvas.Link>();
        if (id.equals(BASIC_GETTING_STARTED)) {
            for (Identifier target : List.of(BASIC_GENSOKYO_ALTAR, CHALLENGES, BASIC_ROLE_AND_PARTNER, BASIC_TOUHOU_MYSTIA,
                    RESTAURANT, EXPLORATION, TROUBLESHOOTING)) {
                links.add(readLink(target, "read"));
            }
        }
        if (id.equals(AUTHORIZED)) {
            links.add(sourceLink("大猫凌霜 · Bilibili", "https://space.bilibili.com/7039204/"));
            links.add(sourceLink("guidebook.reverie_dreams.map_source", "https://www.bilibili.com/video/BV1adYF66Ehj/"));
        }
        if (id.equals(chapter.id())) {
            for (Identifier section : chapter.sections()) links.add(readLink(section, "read"));
        } else {
            links.add(readLink(chapter.id(), "chapter"));
        }
        return links;
    }

    private static GuidebookCanvas.Link readLink(Identifier target, String action) {
        String title = target.toLanguageKey() + ".title";
        return new GuidebookCanvas.Link(title, GuidebookCanvas.gotoPage(target),
                Component.translatable("guidebook.reverie_dreams." + action, Component.translatable(title)));
    }

    private static GuidebookCanvas.Link sourceLink(String label, String url) {
        return new GuidebookCanvas.Link(label, new ClickEvent.OpenUrl(URI.create(url)), Component.literal(url));
    }

    public static Identifier key(String name) {
        return ReverieDreams.id("page/" + name);
    }
}
