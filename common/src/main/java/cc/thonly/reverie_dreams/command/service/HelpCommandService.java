package cc.thonly.reverie_dreams.command.service;

import cc.thonly.reverie_dreams.command.CommandService;
import cc.thonly.reverie_dreams.util.command.FilteredSuggestions;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** The registered tree owns syntax and permissions; language providers own descriptions. */
public final class HelpCommandService implements CommandService {
    public static final int PAGE_SIZE = 8;
    private static final String KEY = "command.touhou.help.";
    private final CommandDispatcher<CommandSourceStack> dispatcher;

    public HelpCommandService(CommandDispatcher<CommandSourceStack> dispatcher) { this.dispatcher = dispatcher; }

    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("help").executes(this::showOverview)
                .then(Commands.argument("page", IntegerArgumentType.integer())
                        .executes(c -> show(c.getSource(), "", "", IntegerArgumentType.getInteger(c, "page"))))
                .then(Commands.literal("search").then(Commands.argument("query", StringArgumentType.string())
                        .executes(c -> search(c, 1))
                        .then(Commands.argument("page", IntegerArgumentType.integer())
                                .executes(c -> search(c, IntegerArgumentType.getInteger(c, "page"))))))
                .then(Commands.argument("topic", StringArgumentType.word())
                        .suggests((c, b) -> {
                            FilteredSuggestions.value(b, "all");
                            topics(root(), c.getSource(), "").forEach(t -> FilteredSuggestions.value(b, t));
                            return b.buildFuture();
                        })
                        .executes(c -> show(c.getSource(), StringArgumentType.getString(c, "topic"), "", 1))
                        .then(Commands.argument("page", IntegerArgumentType.integer())
                                .executes(c -> show(c.getSource(), StringArgumentType.getString(c, "topic"), "",
                                        IntegerArgumentType.getInteger(c, "page")))));
    }

    public int showOverview(CommandContext<CommandSourceStack> context) {
        return show(context.getSource(), "", "", 1);
    }

    private int search(CommandContext<CommandSourceStack> context, int page) {
        String query = StringArgumentType.getString(context, "query").strip();
        if (query.isEmpty()) {
            context.getSource().sendFailure(Component.translatable(KEY + "empty_query"));
            return 0;
        }
        return show(context.getSource(), "all", query, page);
    }

    private CommandNode<CommandSourceStack> root() { return dispatcher.getRoot().getChild("touhou"); }

    private int show(CommandSourceStack source, String topic, String query, int page) {
        List<Entry> entries = new ArrayList<>();
        if (topic.isEmpty()) {
            for (var child : sorted(root())) {
                if (visible(child, source)) entries.add(new Entry(child.getName(), child.getName(), true));
            }
        } else {
            CommandNode<CommandSourceStack> node = root();
            String prefix = "";
            if (!topic.equals("all")) {
                for (String part : topic.split("\\.", -1)) {
                    node = node.getChild(part);
                    if (!(node instanceof LiteralCommandNode<?>) || !node.canUse(source)) {
                        source.sendFailure(Component.translatable(KEY + "unknown", topic));
                        return 0;
                    }
                    prefix = prefix.isEmpty() ? part : prefix + " " + part;
                }
            }
            collect(node, source, prefix, prefix.replace(' ', '.'), entries);
        }
        String filter = query.strip().toLowerCase(Locale.ROOT);
        if (!filter.isEmpty()) entries.removeIf(e -> !e.syntax().toLowerCase(Locale.ROOT).contains(filter));
        int pages = Math.max(1, (entries.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        if (page < 1 || page > pages) {
            source.sendFailure(Component.translatable(KEY + "invalid_page", page, pages));
            return 0;
        }
        Component title = !query.isEmpty() ? Component.translatable(KEY + "search_title", query)
                : topic.isEmpty() ? Component.translatable(KEY + "overview")
                : topic.equals("all") ? Component.translatable(KEY + "all") : Component.literal(topic);
        source.sendSuccess(() -> Component.translatable(KEY + "title", title, page, pages, entries.size())
                .withStyle(ChatFormatting.GOLD), false);
        if (entries.isEmpty()) source.sendSuccess(() -> Component.translatable(KEY + "empty"), false);
        for (Entry entry : entries.subList(Math.min((page - 1) * PAGE_SIZE, entries.size()), Math.min(page * PAGE_SIZE, entries.size()))) {
            String action = entry.group() ? "/touhou help " + entry.key() : suggest(entry.syntax());
            var command = Component.literal("/touhou " + entry.syntax()).withStyle(s -> s.withColor(ChatFormatting.AQUA)
                    .withClickEvent(entry.group() ? new ClickEvent.RunCommand(action) : new ClickEvent.SuggestCommand(action))
                    .withHoverEvent(new HoverEvent.ShowText(Component.translatable(KEY + (entry.group() ? "browse" : "suggest")))));
            source.sendSuccess(() -> command.append(Component.literal(" — ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(description(entry.key()).copy().withStyle(ChatFormatting.GRAY)), false);
        }
        String base = !query.isEmpty() ? "/touhou help search " + StringArgumentType.escapeIfRequired(query)
                : "/touhou help" + (topic.isEmpty() ? "" : " " + topic);
        var navigation = Component.empty();
        if (page > 1) navigation.append(button("previous", base + " " + (page - 1)));
        navigation.append(button("home", "/touhou help"));
        if (page < pages) navigation.append(button("next", base + " " + (page + 1)));
        source.sendSuccess(() -> navigation, false);
        source.sendSuccess(() -> Component.translatable(KEY + "hint").withStyle(ChatFormatting.DARK_GRAY), false);
        return 1;
    }

    private static Component button(String key, String command) {
        return Component.translatable(KEY + key).withStyle(s -> s.withColor(ChatFormatting.YELLOW)
                .withClickEvent(new ClickEvent.RunCommand(command)));
    }

    private static Component description(String path) {
        Component fallback = Component.translatable(KEY + "description.default");
        String prefix = "";
        for (String part : path.split("\\.")) {
            prefix = prefix.isEmpty() ? part : prefix + "." + part;
            fallback = Component.translatableWithFallback(KEY + "description." + prefix, "%s", fallback);
        }
        return fallback;
    }

    private static String suggest(String syntax) {
        int argument = syntax.indexOf('<');
        return "/touhou " + (argument < 0 ? syntax : syntax.substring(0, argument));
    }

    private static void collect(CommandNode<CommandSourceStack> node, CommandSourceStack source,
                                String syntax, String key, List<Entry> entries) {
        if (!node.canUse(source)) return;
        if (node.getCommand() != null && !syntax.isEmpty()) entries.add(new Entry(syntax, key, false));
        for (var child : sorted(node)) {
            String nextKey = child instanceof LiteralCommandNode<?> ? (key.isEmpty() ? child.getName() : key + "." + child.getName()) : key;
            collect(child, source, syntax.isEmpty() ? child.getUsageText() : syntax + " " + child.getUsageText(), nextKey, entries);
        }
    }

    private static boolean visible(CommandNode<CommandSourceStack> node, CommandSourceStack source) {
        return node.canUse(source) && (node.getCommand() != null || node.getChildren().stream().anyMatch(c -> visible(c, source)));
    }

    private static List<CommandNode<CommandSourceStack>> sorted(CommandNode<CommandSourceStack> node) {
        return node.getChildren().stream().sorted(Comparator.comparing(CommandNode::getName)).toList();
    }

    private static List<String> topics(CommandNode<CommandSourceStack> node, CommandSourceStack source, String prefix) {
        List<String> result = new ArrayList<>();
        for (var child : sorted(node)) {
            if (child instanceof LiteralCommandNode<?> && visible(child, source)) {
                String path = prefix.isEmpty() ? child.getName() : prefix + "." + child.getName();
                result.add(path);
                result.addAll(topics(child, source, path));
            }
        }
        return result;
    }

    private record Entry(String syntax, String key, boolean group) {}
}
