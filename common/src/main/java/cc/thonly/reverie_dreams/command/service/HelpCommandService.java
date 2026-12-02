package cc.thonly.reverie_dreams.command.service;

import cc.thonly.reverie_dreams.command.CommandService;
import cc.thonly.reverie_dreams.util.command.FilteredSuggestions;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;

public final class HelpCommandService implements CommandService {
    private static final String PREFIX = "/touhou ";
    private final CommandDispatcher<CommandSourceStack> dispatcher;
    private final CommandNode<CommandSourceStack> commands;

    public HelpCommandService(CommandDispatcher<CommandSourceStack> dispatcher, CommandNode<CommandSourceStack> commands) {
        this.dispatcher = dispatcher;
        this.commands = commands;
    }

    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("help")
                .executes(this::showOverview)
                .then(Commands.argument("category", StringArgumentType.word())
                        .suggests((context, builder) -> {
                            for (var node : commands.getChildren()) {
                                if (usage(node, context.getSource()).length > 0) {
                                    FilteredSuggestions.value(builder, node.getName());
                                }
                            }
                            return builder.buildFuture();
                        })
                        .executes(this::showCategory));
    }

    public int showOverview(CommandContext<CommandSourceStack> context) {
        var source = context.getSource();
        sendHeader(source);
        for (var node : commands.getChildren()) {
            if (usage(node, source).length == 0) {
                continue;
            }
            String path = PREFIX + node.getName();
            String link = node.getCommand() == null ? PREFIX + "help " + node.getName() : path;
            source.sendSuccess(() -> Component.literal(link)
                    .withStyle(style -> style.withColor(ChatFormatting.AQUA)
                            .withClickEvent(new ClickEvent.SuggestCommand(link))), false);
        }
        source.sendSuccess(() -> Component.translatable("command.touhou.help.footer"), false);
        return 1;
    }

    private int showCategory(CommandContext<CommandSourceStack> context) {
        var source = context.getSource();
        String category = StringArgumentType.getString(context, "category");
        String[] lines = usage(commands.getChild(category), source);
        if (lines.length == 0) {
            source.sendFailure(Component.translatable("command.unknown.command"));
            return 0;
        }
        sendHeader(source);
        for (String line : lines) {
            String path = PREFIX + category + (line.isEmpty() ? "" : " " + line);
            source.sendSuccess(() -> Component.literal(path).withStyle(ChatFormatting.AQUA), false);
        }
        return 1;
    }

    private String[] usage(CommandNode<CommandSourceStack> node, CommandSourceStack source) {
        return node == null ? new String[0] : dispatcher.getAllUsage(node, source, true);
    }

    private static void sendHeader(CommandSourceStack source) {
        source.sendSuccess(() -> Component.translatable("command.touhou.help.header"), false);
    }
}
