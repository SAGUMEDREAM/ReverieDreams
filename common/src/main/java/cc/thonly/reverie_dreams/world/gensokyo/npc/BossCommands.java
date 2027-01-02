package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuDefaults;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static cc.thonly.reverie_dreams.util.command.PermissionPredicates.isGameMasters;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossPlan.Difficulty;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.ChallengeText.message;

/** Shared by the character interaction, the challenge list and the text commands. */
final class BossCommands {
    static LiteralArgumentBuilder<CommandSourceStack> versus() {
        return Commands.literal("versus")
                .executes(c -> {
                    c.getSource().getPlayerOrException().sendSystemMessage(Component.literal(
                            "斗蛐蛐  /touhou challenge versus <场地> <Boss甲> <Boss乙>\n"
                            + "场地可填 default、场地主人的角色 ID 或已发布的地图 ID。按 Tab 选择。\n")
                            .append(ChallengeText.command(Component.literal("试一局 · 灵梦对魔理沙"), "versus default reimu marisa")));
                    return 1;
                })
                .then(Commands.argument("arena", IdentifierArgument.id()).suggests((c, b) ->
                        SharedSuggestionProvider.suggest(Stream.concat(
                                Stream.concat(Stream.of("default"), BossRoster.entries().keySet().stream()),
                                ResidentDefinition.arenas().entrySet().stream()
                                        .filter(e -> e.getValue().access() == ChallengeArenaMap.Access.RELEASED)
                                        .map(e -> e.getKey().toString())), b))
                        .then(role().then(Commands.argument("rival", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(BossRoster.entries().keySet().stream()
                                        .filter(id -> !id.equals(StringArgumentType.getString(c, "character"))), b))
                                .executes(c -> {
                                    var player = c.getSource().getPlayerOrException();
                                    return ResidentPrototype.get(c.getSource().getServer()).arena().startMatch(player,
                                            IdentifierArgument.getId(c, "arena"), StringArgumentType.getString(c, "character"),
                                            StringArgumentType.getString(c, "rival")) ? 1 : 0;
                                }))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> role() {
        return Commands.argument("character", StringArgumentType.word()).suggests((ctx, b) ->
                SharedSuggestionProvider.suggest(BossRoster.entries().keySet(), b));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> tier() {
        return Commands.argument("difficulty", StringArgumentType.word()).suggests((ctx, b) ->
                SharedSuggestionProvider.suggest(Arrays.stream(Difficulty.values()).map(d -> d.id), b));
    }

    static RequiredArgumentBuilder<CommandSourceStack, String> difficulty() {
        return tier().executes(c -> run(c, true, false, null, 0))
                .then(Commands.argument("arena", IdentifierArgument.id()).suggests((c, b) ->
                        SharedSuggestionProvider.suggestResource(ResidentDefinition.arenas().entrySet().stream()
                                .filter(e -> e.getValue().access() == ChallengeArenaMap.Access.RELEASED)
                                .map(Map.Entry::getKey), b))
                        .executes(c -> run(c, true, true, null, 0)));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> partyAction(String action) {
        return Commands.literal(action).then(Commands.argument("invitation", UuidArgument.uuid())
                .executes(ctx -> {
                    var player = ctx.getSource().getPlayerOrException();
                    var parties = ResidentPrototype.get(ctx.getSource().getServer()).arena().parties;
                    var token = UuidArgument.getUuid(ctx, "invitation");
                    if (action.equals("leave")) return parties.leave(player.getUUID(), token) ? 1 : 0;
                    return parties.respond(player, token, action.equals("start"));
                }));
    }

    static LiteralArgumentBuilder<CommandSourceStack> stage() {
        return Commands.literal("stage")
                .then(Commands.literal("party").then(partyAction("join")).then(partyAction("start")).then(partyAction("leave")))
                .then(Commands.literal("menu").requires(isGameMasters())
                        .executes(c -> BossMenu.show(c.getSource().getPlayerOrException(), null, 0))
                        .then(role().executes(c -> BossMenu.show(c.getSource().getPlayerOrException(),
                                StringArgumentType.getString(c, "character"), 0))))
                .then(Commands.literal("report")
                        .executes(c -> BossMenu.show(c.getSource().getPlayerOrException(), null, 1))
                        .then(Commands.argument("index", IntegerArgumentType.integer(1, 10))
                                .executes(c -> BossMenu.show(c.getSource().getPlayerOrException(), null,
                                        IntegerArgumentType.getInteger(c, "index")))))
                .then(Commands.literal("inspect").requires(isGameMasters()).then(role().then(tier().executes(c -> run(c, true, false, "field", 0)))))
                .then(role().requires(isGameMasters())
                .executes(c -> run(c, false, false, "stage", 0))
                .then(Commands.literal("preview").executes(c -> run(c, false, false, "preview", 0)))
                .then(tier().executes(c -> run(c, true, false, "stage", 0))));
    }

    static LiteralArgumentBuilder<CommandSourceStack> balance() {
        return Commands.literal("balance")
                .then(Commands.literal("inspect").then(role().executes(c -> run(c, false, false, "inspect", 0))
                        .then(tier().executes(c -> run(c, true, false, "inspect", 0)))))
                .then(Commands.literal("simulate").then(role().executes(c -> run(c, false, false, "simulate", 4))
                        .then(tier().executes(c -> run(c, true, false, "simulate", 4))
                                .then(Commands.argument("dps", DoubleArgumentType.doubleArg(.01, 100000))
                                        .executes(c -> run(c, true, false, "simulate", DoubleArgumentType.getDouble(c, "dps")))))))
                .then(pages("report", true));
    }

    static LiteralArgumentBuilder<CommandSourceStack> book() { return pages("book", false); }

    private static LiteralArgumentBuilder<CommandSourceStack> pages(String name, boolean report) {
        return Commands.literal(name).executes(c -> show(c.getSource().getPlayerOrException(), report, 1, null))
                .then(Commands.literal("page").then(Commands.argument("page", IntegerArgumentType.integer(1))
                        .executes(c -> show(c.getSource().getPlayerOrException(), report, IntegerArgumentType.getInteger(c, "page"), null))))
                .then(role().executes(c -> show(c.getSource().getPlayerOrException(), report, 1, StringArgumentType.getString(c, "character"))));
    }

    private static int run(CommandContext<CommandSourceStack> c, boolean difficulty, boolean arena,
                           String tool, double dps) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        var entry = BossRoster.entries().get(StringArgumentType.getString(c, "character"));
        boolean field = "stage".equals(tool) || "preview".equals(tool);
        var selected = difficulty ? Difficulty.parse(StringArgumentType.getString(c, "difficulty"))
                : Optional.of(field ? Difficulty.fromWorld(player.level().getDifficulty()) : Difficulty.NORMAL);
        if (entry == null || selected.isEmpty() || !Double.isFinite(dps)) {
            player.sendSystemMessage(message("book.args"));
            return 0;
        }
        if (field) {
            return ResidentPrototype.get(c.getSource().getServer()).arena()
                    .stage(player, entry, selected.get(), "preview".equals(tool)) ? 1 : 0;
        }
        if ("field".equals(tool)) {
            if (!BossMenu.canManage(player)) return 0;
            BossBalance.field(player, BossTuning.field(entry, selected.get()));
            return 1;
        }
        if (tool != null) {
            BossBalance.describe(player, BossPlan.build(entry, selected.get()), dps);
            return 1;
        }
        var map = arena ? Optional.of(IdentifierArgument.getId(c, "arena")) : Optional.<Identifier>empty();
        return ResidentPrototype.get(c.getSource().getServer()).arena().startDuel(player, entry, selected.get(), map) ? 1 : 0;
    }

    private static void offerStage(ServerPlayer player, String id) {
        if (!BossMenu.canManage(player)) return;
        var site = BossSite.of(id);
        var menu = message("book.site", site.title()).append(ChallengeText.command(message("book.open"), "stage menu " + id))
                .append(ChallengeText.command(message("book.preview"), "stage " + id + " preview"));
        for (var d : Difficulty.values()) menu.append(ChallengeText.command(Component.literal(d.id), "stage " + id + " " + d.id));
        player.sendSystemMessage(menu);
    }

    private static int show(ServerPlayer player, boolean report, int page, String id) {
        Map<String, BossJournal.Page> journal;
        try {
            journal = BossJournal.read(player.level().getServer(), player.getUUID());
        } catch (IOException | RuntimeException ex) {
            LogUtils.getLogger().error("Reading boss journal for {}", player.getUUID(), ex);
            player.sendSystemMessage(message("book.error"));
            return 0;
        }
        if (id != null && !BossRoster.entries().containsKey(id)) {
            player.sendSystemMessage(message("book.unknown").append(ChallengeText.command(message("book.list"), "boss list")));
            return 0;
        }
        String path = report ? "balance report " : "book ";
        var rows = journal.entrySet().stream().filter(e -> id == null || e.getKey().startsWith(id + "/"))
                .sorted(Map.Entry.comparingByKey()).toList();
        int pages = Math.max(1, Math.ceilDiv(rows.size(), 6));
        if (page > pages) {
            player.sendSystemMessage(message("book.pages", pages));
            return 0;
        }
        long clears = journal.values().stream().filter(p -> p.wins() > 0).count();
        var heading = report ? message("book.balance") : message("book.title");
        player.sendSystemMessage(message("book.progress",
                        heading, page, pages, clears, BossRoster.entries().size() * Difficulty.values().length)
                .withStyle(ChatFormatting.GOLD));
        if (rows.isEmpty()) {
            player.sendSystemMessage(message("book.empty"));
        }
        rows.stream().skip((page - 1L) * 6).limit(6).forEach(row -> {
            var key = row.getKey().split("/", 2);
            if (key.length != 2 || !BossRoster.entries().containsKey(key[0])) {
                return;
            }
            var p = row.getValue();
            var title = Component.empty().append(BossRoster.entries().get(key[0]).name()).append(" " + key[1] + "  ");
            Component stats;
            if (report) {
                stats = BossBalance.report(p);
            } else {
                var time = p.wins() == 0 ? message("book.no_win")
                        : message("book.fastest", String.format(Locale.ROOT, "%.1f", p.bestTicks() / 20.0));
                stats = message("book.row", time, p.score(), p.cards().size());
            }
            player.sendSystemMessage(title.append(stats)
                    .append(id == null ? ChallengeText.command(message("book.detail"), path + key[0])
                            : ChallengeText.command(message("menu.challenge"), "boss " + key[0] + " " + key[1])));
            if (id != null && !report) {
                for (var card : p.cards()) player.sendSystemMessage(Component.literal("  ✦ ").append(BossRoster.require(key[0]).deck().repertoire().stream()
                        .filter(s -> s.id().equals(card)).findFirst().map(BossDeck::title)
                        .orElseGet(() -> DanmakuDefaults.displayName(card))));
            }
        });
        var nav = Component.empty().append(ChallengeText.command(message("book.list"), "boss list"));
        if (page > 1) nav.append(ChallengeText.command(message("menu.previous"), path + "page " + (page - 1)));
        if (page < pages) nav.append(ChallengeText.command(message("menu.next"), path + "page " + (page + 1)));
        if (id != null) {
            for (var d : Difficulty.values()) nav.append(ChallengeText.command(Component.literal(d.id), "boss " + id + " " + d.id));
            nav.append(ChallengeText.command(message("book.analysis"), "balance inspect " + id));
        }
        player.sendSystemMessage(nav);
        if (id != null && !report) offerStage(player, id);
        return 1;
    }

    private BossCommands() {}
}
