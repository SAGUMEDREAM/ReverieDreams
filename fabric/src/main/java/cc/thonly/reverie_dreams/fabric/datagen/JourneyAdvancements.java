package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.advancement.JourneyGoal;
import cc.thonly.reverie_dreams.advancement.SimpleTrigger;
import cc.thonly.reverie_dreams.fabric.datagen.lang.AdvancementLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.TranslationTable;
import cc.thonly.reverie_dreams.registry.content.advancement.RDBuiltInAdvancements;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.ItemLike;

import java.util.Optional;
import java.util.function.Consumer;

import static net.minecraft.advancements.AdvancementType.CHALLENGE;
import static net.minecraft.advancements.AdvancementType.GOAL;
import static net.minecraft.advancements.AdvancementType.TASK;

/** One declaration per node, used by both the advancement and language providers. */
final class JourneyAdvancements {
    private record Node(JourneyGoal goal, ResourceKey<Advancement> parent, ItemLike icon,
                        AdvancementType frame, boolean hidden) {}

    static void language(TranslationBuilder builder, TranslationTable text) {
        visit(node -> {
            var key = node.goal.key;
            var path = key.identifier().getPath();
            AdvancementLang.addAdvancement(builder, key, text.get(path + ".title"), text.get(path + ".description"));
        });
    }

    static void generate(Consumer<AdvancementHolder> output) {
        visit(node -> {
            var key = node.goal.key;
            var display = new DisplayInfo(new ItemStackTemplate(node.icon.asItem()),
                    RDBuiltInAdvancements.getTitleComponent(key), RDBuiltInAdvancements.getDescriptionComponent(key),
                    Optional.empty(), node.frame, true, true, node.hidden);
            var criterion = switch (node.goal) {
                case LUNAR_HIT, RELOAD, SPEED_UP, COUNT_UP, DAMAGE_UP, PRECISION_UP, RAPID_UP, MAX_POWER,
                     FINISH_QUEST, PERFORM -> AdvancementProvider.after(node.parent.identifier(), key.identifier());
                default -> SimpleTrigger.of(key.identifier());
            };
            AdvancementProvider.registerAdvancement(output, key, Advancement.Builder.advancement()
                    .parent(node.parent.identifier()).display(display).addCriterion("complete", criterion));
        });
    }

    private static void visit(Consumer<Node> add) {
        exploration(add);
        dimensions(add);
        danmaku(add);
        duels(add);
        flight(add);
        kitchen(add);
        residents(add);
        markets(add);
        collections(add);
        secrets(add);
    }

    private static void exploration(Consumer<Node> add) {
        add.accept(new Node(JourneyGoal.GENSOKYO, RDBuiltInAdvancements.ABANDONED_SHRINE,
                Items.ENDER_PEARL, GOAL, false));
        add.accept(new Node(JourneyGoal.SHRINE, JourneyGoal.GENSOKYO.key, Items.RED_BANNER, TASK, false));
        add.accept(new Node(JourneyGoal.VILLAGE, JourneyGoal.GENSOKYO.key, Items.OAK_DOOR, TASK, false));
        add.accept(new Node(JourneyGoal.SHOPPING_STREET, JourneyGoal.VILLAGE.key, Items.EMERALD, TASK, false));
        add.accept(new Node(JourneyGoal.HOMECOMING, JourneyGoal.GENSOKYO.key, Items.COMPASS, TASK, false));
        add.accept(new Node(JourneyGoal.MISTY_LAKE, JourneyGoal.GENSOKYO.key, Items.ICE, TASK, false));
        add.accept(new Node(JourneyGoal.SCARLET_MANSION, JourneyGoal.MISTY_LAKE.key,
                Items.RED_NETHER_BRICKS, GOAL, false));
        add.accept(new Node(JourneyGoal.INTRUDER, JourneyGoal.SCARLET_MANSION.key, Items.IRON_DOOR, TASK, false));
        add.accept(new Node(JourneyGoal.RESCUE, JourneyGoal.SCARLET_MANSION.key, Items.LEAD, GOAL, false));
        add.accept(new Node(JourneyGoal.SCARLET_TREASURE, JourneyGoal.SCARLET_MANSION.key, Items.CHEST, GOAL, false));
        add.accept(new Node(JourneyGoal.MAGIC_FOREST, JourneyGoal.GENSOKYO.key, Items.RED_MUSHROOM, TASK, false));
        add.accept(new Node(JourneyGoal.KIRISAME, JourneyGoal.MAGIC_FOREST.key, Items.BREWING_STAND, TASK, false));
        add.accept(new Node(JourneyGoal.LOST_BAMBOO, JourneyGoal.GENSOKYO.key, Items.BAMBOO, TASK, false));
        add.accept(new Node(JourneyGoal.EIENTEI, JourneyGoal.LOST_BAMBOO.key, Items.RABBIT_FOOT, GOAL, false));
        add.accept(new Node(JourneyGoal.SUNFLOWERS, JourneyGoal.GENSOKYO.key, Items.SUNFLOWER, TASK, false));
        add.accept(new Node(JourneyGoal.YOUKAI_MOUNTAIN, JourneyGoal.GENSOKYO.key, Items.STONE, TASK, false));
        add.accept(new Node(JourneyGoal.MORIYA, JourneyGoal.YOUKAI_MOUNTAIN.key, Items.BELL, GOAL, false));
        add.accept(new Node(JourneyGoal.MOONBOW, JourneyGoal.YOUKAI_MOUNTAIN.key, Items.AMETHYST_SHARD, TASK, false));
        add.accept(new Node(JourneyGoal.TENGU_VILLAGE, JourneyGoal.YOUKAI_MOUNTAIN.key, Items.FEATHER, TASK, false));
        add.accept(new Node(JourneyGoal.GENBU, JourneyGoal.YOUKAI_MOUNTAIN.key, Items.WATER_BUCKET, TASK, false));
        add.accept(new Node(JourneyGoal.MUENZUKA, JourneyGoal.GENSOKYO.key, Items.LILY_OF_THE_VALLEY, TASK, false));
        add.accept(new Node(JourneyGoal.RETHINKING, JourneyGoal.MUENZUKA.key, Items.POPPY, TASK, false));
        add.accept(new Node(JourneyGoal.PALANQUIN, JourneyGoal.GENSOKYO.key, Items.OAK_BOAT, TASK, false));
        add.accept(new Node(JourneyGoal.HIGAN, JourneyGoal.GENSOKYO.key, Items.SOUL_LANTERN, TASK, false));
        add.accept(new Node(JourneyGoal.UNDERGROUND, JourneyGoal.GENSOKYO.key, Items.DEEPSLATE, TASK, false));
        add.accept(new Node(JourneyGoal.OLD_CAPITAL, JourneyGoal.UNDERGROUND.key, Items.LANTERN, GOAL, false));
        add.accept(new Node(JourneyGoal.CHIREIDEN, JourneyGoal.OLD_CAPITAL.key, Items.ENDER_EYE, GOAL, false));
        add.accept(new Node(JourneyGoal.FURNACE, JourneyGoal.CHIREIDEN.key, Items.MAGMA_BLOCK, TASK, false));
        add.accept(new Node(JourneyGoal.TRAVELLER, JourneyGoal.GENSOKYO.key, Items.MAP, GOAL, false));
        add.accept(new Node(JourneyGoal.ATLAS, JourneyGoal.TRAVELLER.key, Items.FILLED_MAP, CHALLENGE, false));
    }

    private static void dimensions(Consumer<Node> add) {
        add.accept(new Node(JourneyGoal.WAKE_UP, RDBuiltInAdvancements.ENTER_DREAM, Items.WHITE_BED, TASK, false));
        add.accept(new Node(JourneyGoal.NETHERWORLD, RDBuiltInAdvancements.JOURNEY, Items.SOUL_TORCH, GOAL, false));
        add.accept(new Node(JourneyGoal.APPROACH, JourneyGoal.NETHERWORLD.key, Items.STONE_BRICK_STAIRS, TASK, false));
        add.accept(new Node(JourneyGoal.HAKUGYOKUROU, JourneyGoal.NETHERWORLD.key, Items.CHERRY_SAPLING, GOAL, false));
        add.accept(new Node(JourneyGoal.LUNAR_MATERIAL, RDBuiltInAdvancements.WELCOME_TO_THE_MOON_TOUR,
                RDItems.LUNAR_SIGNAL_CRYSTAL, TASK, false));
        add.accept(new Node(JourneyGoal.LUNAR_GUN, JourneyGoal.LUNAR_MATERIAL.key,
                RDItems.LUNAR_TYPE_1_RIFLE, GOAL, false));
        add.accept(new Node(JourneyGoal.LUNAR_HIT, JourneyGoal.LUNAR_GUN.key, Items.TARGET, TASK, false));
        add.accept(new Node(JourneyGoal.RELOAD, JourneyGoal.LUNAR_GUN.key, RDItems.LUNAR_TYPE_1_MAGAZINE, TASK, false));
        add.accept(new Node(JourneyGoal.WORLDS, JourneyGoal.GENSOKYO.key, Items.END_CRYSTAL, CHALLENGE, false));
    }

    private static void danmaku(Consumer<Node> add) {
        add.accept(new Node(JourneyGoal.COLORS, RDBuiltInAdvancements.DANMAKU_WARS, Items.RED_DYE, TASK, false));
        add.accept(new Node(JourneyGoal.SHAPES, RDBuiltInAdvancements.DANMAKU_WARS, Items.FIREWORK_STAR, TASK, false));
        add.accept(new Node(JourneyGoal.BULLET_ART, RDBuiltInAdvancements.DANMAKU_WARS, RDItems.DANMAKU, GOAL, false));
        add.accept(new Node(JourneyGoal.SPEED_UP, RDBuiltInAdvancements.DANMAKU_UPGRADE, Items.SUGAR, TASK, false));
        add.accept(new Node(JourneyGoal.COUNT_UP, RDBuiltInAdvancements.DANMAKU_UPGRADE, Items.ARROW, TASK, false));
        add.accept(new Node(JourneyGoal.DAMAGE_UP, RDBuiltInAdvancements.DANMAKU_UPGRADE,
                Items.IRON_SWORD, TASK, false));
        add.accept(new Node(JourneyGoal.PRECISION_UP, RDBuiltInAdvancements.DANMAKU_UPGRADE,
                Items.TARGET, TASK, false));
        add.accept(new Node(JourneyGoal.RAPID_UP, RDBuiltInAdvancements.DANMAKU_UPGRADE, Items.CROSSBOW, GOAL, false));
        add.accept(new Node(JourneyGoal.MAX_POWER, RDBuiltInAdvancements.DANMAKU_UPGRADE,
                Items.NETHER_STAR, CHALLENGE, false));
    }

    private static void duels(Consumer<Node> add) {
        add.accept(new Node(JourneyGoal.EXORCIST, RDBuiltInAdvancements.REHABILITATION_EXPERT,
                Items.DIAMOND_SWORD, GOAL, false));
        add.accept(new Node(JourneyGoal.SPELL_RULES, RDBuiltInAdvancements.REHABILITATION_EXPERT,
                Items.PAPER, TASK, false));
        add.accept(new Node(JourneyGoal.FIRST_WIN, JourneyGoal.SPELL_RULES.key, Items.GOLDEN_SWORD, GOAL, false));
        add.accept(new Node(JourneyGoal.REMATCH, JourneyGoal.FIRST_WIN.key, Items.CLOCK, TASK, false));
        add.accept(new Node(JourneyGoal.THREE_WINS, JourneyGoal.FIRST_WIN.key, Items.IRON_SWORD, TASK, false));
        add.accept(new Node(JourneyGoal.TEN_WINS, JourneyGoal.THREE_WINS.key, Items.DIAMOND_SWORD, GOAL, false));
        add.accept(new Node(JourneyGoal.CHAMPION, JourneyGoal.TEN_WINS.key, Items.NETHERITE_SWORD, CHALLENGE, false));
        add.accept(new Node(JourneyGoal.CAPTURE, JourneyGoal.SPELL_RULES.key, Items.PAPER, TASK, false));
        add.accept(new Node(JourneyGoal.TEN_CARDS, JourneyGoal.CAPTURE.key, Items.BOOK, TASK, false));
        add.accept(new Node(JourneyGoal.FIFTY_CARDS, JourneyGoal.TEN_CARDS.key, Items.WRITABLE_BOOK, GOAL, false));
        add.accept(new Node(JourneyGoal.CARD_ALBUM, JourneyGoal.FIFTY_CARDS.key,
                Items.ENCHANTED_BOOK, CHALLENGE, false));
        add.accept(new Node(JourneyGoal.NO_BOMB, JourneyGoal.FIRST_WIN.key, RDItems.BOMB, GOAL, false));
        add.accept(new Node(JourneyGoal.ONE_LIFE, JourneyGoal.FIRST_WIN.key, RDItems.UPGRADED_HEALTH, GOAL, false));
        add.accept(new Node(JourneyGoal.NO_HIT, JourneyGoal.FIRST_WIN.key, Items.SHIELD, CHALLENGE, false));
        add.accept(new Node(JourneyGoal.HARD_WIN, JourneyGoal.FIRST_WIN.key, Items.DIAMOND, GOAL, false));
        add.accept(new Node(JourneyGoal.LUNATIC, JourneyGoal.HARD_WIN.key, Items.NETHER_STAR, CHALLENGE, false));
        add.accept(new Node(JourneyGoal.PERFECT, JourneyGoal.LUNATIC.key, Items.DRAGON_EGG, CHALLENGE, false));
        add.accept(new Node(JourneyGoal.BEAT_REIMU, JourneyGoal.FIRST_WIN.key, Items.RED_BANNER, GOAL, false));
        add.accept(new Node(JourneyGoal.BEAT_MARISA, JourneyGoal.FIRST_WIN.key, Items.BLAZE_ROD, GOAL, false));
        add.accept(new Node(JourneyGoal.BEAT_SAKUYA, JourneyGoal.FIRST_WIN.key, Items.CLOCK, GOAL, false));
        add.accept(new Node(JourneyGoal.BEAT_REMILIA, JourneyGoal.BEAT_SAKUYA.key, Items.REDSTONE, GOAL, false));
        add.accept(new Node(JourneyGoal.BEAT_FLANDRE, JourneyGoal.BEAT_REMILIA.key,
                Items.AMETHYST_CLUSTER, CHALLENGE, false));
        add.accept(new Node(JourneyGoal.BEAT_SATORI, JourneyGoal.FIRST_WIN.key, RDItems.SATORI_EYE, GOAL, false));
        add.accept(new Node(JourneyGoal.BEAT_KOISHI, JourneyGoal.BEAT_SATORI.key,
                Items.CLOSED_EYEBLOSSOM, CHALLENGE, false));
        add.accept(new Node(JourneyGoal.BEAT_CIRNO, JourneyGoal.FIRST_WIN.key, Items.PACKED_ICE, TASK, false));
    }

    private static void flight(Consumer<Node> add) {
        add.accept(new Node(JourneyGoal.BROOM_MILE, RDBuiltInAdvancements.TOUHOU_PEOPLE_CAN_FLY,
                Items.FEATHER, GOAL, false));
    }

    private static void kitchen(Consumer<Node> add) {
        add.accept(new Node(JourneyGoal.TWO_TOOLS, RDBuiltInAdvancements.COOKING_BY_MYSELF, Items.BOWL, TASK, false));
        add.accept(new Node(JourneyGoal.ALL_TOOLS, JourneyGoal.TWO_TOOLS.key, Items.CAULDRON, GOAL, false));
        add.accept(new Node(JourneyGoal.MENU, RDBuiltInAdvancements.COOKING_BY_MYSELF, Items.BREAD, TASK, false));
        add.accept(new Node(JourneyGoal.BANQUET, JourneyGoal.MENU.key, Items.COOKED_BEEF, GOAL, false));
        add.accept(new Node(JourneyGoal.CHEF, JourneyGoal.BANQUET.key, Items.CAKE, CHALLENGE, false));
        add.accept(new Node(JourneyGoal.BREWER, RDBuiltInAdvancements.YOUKAI_SECRET_BREW, Items.BARREL, GOAL, false));
        add.accept(new Node(JourneyGoal.DRINKER, RDBuiltInAdvancements.FINE_WINE, Items.GLASS_BOTTLE, GOAL, false));
        add.accept(new Node(JourneyGoal.DELIGHTED, RDBuiltInAdvancements.WAITER, Items.EMERALD, TASK, false));
        add.accept(new Node(JourneyGoal.REGULAR, RDBuiltInAdvancements.WAITER, Items.COOKIE, TASK, false));
        add.accept(new Node(JourneyGoal.BUSY, RDBuiltInAdvancements.WAITER, RDItems.COPPER_COIN, GOAL, false));
        add.accept(new Node(JourneyGoal.CROWDED, JourneyGoal.BUSY.key, RDItems.SILVER_COIN, GOAL, false));
        add.accept(new Node(JourneyGoal.IZAKAYA_LEGEND, JourneyGoal.CROWDED.key, RDItems.GOLD_COIN, CHALLENGE, false));
        add.accept(new Node(JourneyGoal.EAT_DARK, RDBuiltInAdvancements.DARK_CUISINE, Items.ROTTEN_FLESH, TASK, true));
        add.accept(new Node(JourneyGoal.DRUNK_FLIGHT, RDBuiltInAdvancements.FINE_WINE,
                RDItems.MAGIC_BROOM, TASK, true));
    }

    private static void residents(Consumer<Node> add) {
        add.accept(new Node(JourneyGoal.HELLO, RDBuiltInAdvancements.JOURNEY, Items.OAK_SIGN, TASK, false));
        add.accept(new Node(JourneyGoal.NEIGHBOURS, JourneyGoal.HELLO.key, Items.OAK_HANGING_SIGN, TASK, false));
        add.accept(new Node(JourneyGoal.ACCEPT_QUEST, JourneyGoal.HELLO.key, Items.PAPER, TASK, false));
        add.accept(new Node(JourneyGoal.FINISH_QUEST, JourneyGoal.ACCEPT_QUEST.key, RDItems.COPPER_COIN, TASK, false));
        add.accept(new Node(JourneyGoal.HELPER, JourneyGoal.FINISH_QUEST.key, Items.BOOK, GOAL, false));
        add.accept(new Node(JourneyGoal.HANDYMAN, JourneyGoal.HELPER.key, Items.WRITABLE_BOOK, CHALLENGE, false));
        add.accept(new Node(JourneyGoal.BUSY_DAY, JourneyGoal.FINISH_QUEST.key, Items.CLOCK, GOAL, false));
        add.accept(new Node(JourneyGoal.HUMAN_FRIEND, JourneyGoal.HELLO.key, Items.WHEAT, GOAL, false));
        add.accept(new Node(JourneyGoal.YOUKAI_FRIEND, JourneyGoal.HELLO.key, Items.ENDER_PEARL, GOAL, false));
        add.accept(new Node(JourneyGoal.FAIRY_FRIEND, JourneyGoal.HELLO.key, Items.DANDELION, GOAL, false));
        add.accept(new Node(JourneyGoal.DEITY_FRIEND, JourneyGoal.HELLO.key, Items.BELL, GOAL, false));
        add.accept(new Node(JourneyGoal.ONI_FRIEND, JourneyGoal.HELLO.key, Items.GLASS_BOTTLE, GOAL, false));
        add.accept(new Node(JourneyGoal.DIPLOMAT, JourneyGoal.HELLO.key, Items.EMERALD_BLOCK, CHALLENGE, false));
        add.accept(new Node(JourneyGoal.TEAMWORK, RDBuiltInAdvancements.MAKE_FRIEND, Items.IRON_SWORD, TASK, false));
        add.accept(new Node(JourneyGoal.FIVE_FRIENDS, RDBuiltInAdvancements.MAKE_FRIEND, Items.CAKE, GOAL, false));
        add.accept(new Node(JourneyGoal.CITIZEN, JourneyGoal.HANDYMAN.key, Items.OAK_DOOR, CHALLENGE, false));
    }

    private static void markets(Consumer<Node> add) {
        add.accept(new Node(JourneyGoal.TRADE, RDBuiltInAdvancements.SHINY_COINS, RDItems.COPPER_COIN, TASK, false));
        add.accept(new Node(JourneyGoal.SELL, JourneyGoal.TRADE.key, RDItems.SILVER_COIN, TASK, false));
        add.accept(new Node(JourneyGoal.SHOPPING, JourneyGoal.TRADE.key, Items.CHEST, TASK, false));
        add.accept(new Node(JourneyGoal.BOOKSHOP, JourneyGoal.SHOPPING.key, Items.ENCHANTED_BOOK, TASK, false));
        add.accept(new Node(JourneyGoal.COMPARE, JourneyGoal.SHOPPING.key, RDItems.GOLD_COIN, GOAL, false));
        add.accept(new Node(JourneyGoal.MARKET_REGULAR, JourneyGoal.COMPARE.key,
                Items.EMERALD_BLOCK, CHALLENGE, false));
        add.accept(new Node(JourneyGoal.SPLURGE, JourneyGoal.TRADE.key, Items.GOLD_BLOCK, TASK, true));
    }

    private static void collections(Consumer<Node> add) {
        add.accept(new Node(JourneyGoal.PLUSHIES, RDBuiltInAdvancements.FUMOFUMO, Items.WHITE_WOOL, TASK, false));
        add.accept(new Node(JourneyGoal.PLUSH_TOWN, JourneyGoal.PLUSHIES.key, Items.PINK_WOOL, GOAL, false));
        add.accept(new Node(JourneyGoal.SCARLET_FAMILY, RDBuiltInAdvancements.FUMOFUMO, Items.RED_WOOL, GOAL, false));
        add.accept(new Node(JourneyGoal.EARTH_FAMILY, RDBuiltInAdvancements.FUMOFUMO, Items.GREEN_WOOL, GOAL, false));
        add.accept(new Node(JourneyGoal.HEROINES, RDBuiltInAdvancements.FUMOFUMO, Items.BLACK_WOOL, TASK, false));
        add.accept(new Node(JourneyGoal.PLUSH_FAMILY, JourneyGoal.PLUSH_TOWN.key, Items.CHEST, CHALLENGE, false));
        add.accept(new Node(JourneyGoal.PERFORM, RDBuiltInAdvancements.LAYLA_PRISMRIVER,
                Items.NOTE_BLOCK, TASK, false));
        add.accept(new Node(JourneyGoal.CONCERT, JourneyGoal.PERFORM.key, Items.JUKEBOX, GOAL, false));
        add.accept(new Node(JourneyGoal.INSTRUMENTS, RDBuiltInAdvancements.LAYLA_PRISMRIVER,
                Items.MUSIC_DISC_CAT, CHALLENGE, false));
        add.accept(new Node(JourneyGoal.PHOTOGRAPHER, RDBuiltInAdvancements.TAKING_PHOTO,
                RDItems.TENGU_CAMERA, TASK, false));
        add.accept(new Node(JourneyGoal.PORTRAITS, RDBuiltInAdvancements.TAKING_PHOTO, Items.ITEM_FRAME, GOAL, false));
        add.accept(new Node(JourneyGoal.POSTCARDS, RDBuiltInAdvancements.TAKING_PHOTO, Items.FILLED_MAP, GOAL, false));
        add.accept(new Node(JourneyGoal.NEWSPAPER, JourneyGoal.PORTRAITS.key, Items.PAPER, CHALLENGE, false));
    }

    private static void secrets(Consumer<Node> add) {
        add.accept(new Node(JourneyGoal.NINE, JourneyGoal.BEAT_CIRNO.key, Items.BLUE_ICE, TASK, true));
        add.accept(new Node(JourneyGoal.WRONG_TURN, JourneyGoal.GENSOKYO.key, Items.SKELETON_SKULL, TASK, true));
        add.accept(new Node(JourneyGoal.OFFERING, JourneyGoal.SHRINE.key, RDItems.COPPER_COIN, TASK, true));
        add.accept(new Node(JourneyGoal.LOST, JourneyGoal.LOST_BAMBOO.key, Items.BAMBOO, TASK, true));
        add.accept(new Node(JourneyGoal.SELFIE, RDBuiltInAdvancements.TAKING_PHOTO, RDItems.TENGU_CAMERA, TASK, true));
        add.accept(new Node(JourneyGoal.RECRUIT_RIVAL, RDBuiltInAdvancements.MAKE_FRIEND, Items.CAKE, TASK, true));
        add.accept(new Node(JourneyGoal.CRASH, RDBuiltInAdvancements.TOUHOU_PEOPLE_CAN_FLY,
                RDItems.MAGIC_BROOM, TASK, true));
        add.accept(new Node(JourneyGoal.MANSION_BLAST, JourneyGoal.SCARLET_MANSION.key, Items.TNT, TASK, true));
        add.accept(new Node(JourneyGoal.PLUSH_CIRCLE, RDBuiltInAdvancements.FUMOFUMO, Items.WHITE_WOOL, TASK, true));
        add.accept(new Node(JourneyGoal.UNARMORED, JourneyGoal.SPELL_RULES.key, Items.LEATHER_CHESTPLATE, TASK, true));
    }
}
