package cc.thonly.reverie_dreams.world.gensokyo.update;

import cc.thonly.reverie_dreams.util.command.FilteredSuggestions;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoMapInstaller;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.minecraft.commands.*;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.*;

/**
 * Operator commands; wildcard expands registered structure landmarks, never the entire dimension.
 */
public final class StructureUpdateCommands {
    private StructureUpdateCommands() {
    }

    private static StructureUpdateService service(CommandSourceStack source) {
        var level = source.getServer().getLevel(RDBuiltinLevels.getGensokyo());
        if (level == null || !(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator))
            throw new IllegalStateException("Gensokyo dimension is unavailable");
        return generator.authoredStructures(level).updates();
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        var root = Commands.literal("structure").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        for (String operation : List.of("status", "preview", "update", "rebuild")) {
            var action = Commands.literal(operation);
            action.then(Commands.literal("*").executes(context -> run(context.getSource(), operation, "*")));
            action.then(landmark(operation, "landmark"));
            if (operation.equals("status"))
                action.executes(context -> run(context.getSource(), operation, "*"));
            root.then(action);
        }
        for (String operation : List.of("job", "cancel", "rollback", "resume"))
            root.then(Commands.literal(operation).then(Commands.argument("job", StringArgumentType.word()).executes(context -> runJob(context.getSource(), operation, StringArgumentType.getString(context, "job")))));
        return root;
    }

    public static LiteralArgumentBuilder<CommandSourceStack> legacyRepair() {
        return Commands.literal("repair").then(landmark("rebuild", "anchor"));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Identifier> landmark(String operation, String name) {
        return Commands.argument(name, IdentifierArgument.id())
                .suggests((context, builder) -> {
                    for (String id : service(context.getSource()).landmarkIds()) {
                        FilteredSuggestions.resource(builder, Identifier.parse(id));
                    }
                    return builder.buildFuture();
                })
                .executes(context -> run(context.getSource(), operation, IdentifierArgument.getId(context, name).toString()));
    }

    private static int run(CommandSourceStack source, String operation, String selector) {
        try {
            var service = service(source);
            List<String> ids = selector.equals("*") ? service.landmarkIds() : List.of(Identifier.parse(selector).toString());
            if (ids.stream().anyMatch(id -> !service.landmarkIds().contains(id)))
                throw new IllegalArgumentException("Unknown template landmark: " + selector);
            if (operation.equals("status") || operation.equals("preview")) {
                for (String line : operation.equals("preview") ? service.preview(selector) : service.status(selector))
                    source.sendSuccess(() -> Component.literal(line), false);
                if (operation.equals("preview"))
                    source.sendSuccess(() -> Component.literal("预览说明：upgrade 会保留玩家改动，rebuild 将恢复默认结构（均会保护容器与 NPC）。"), false);
            } else {
                boolean rebuild = operation.equals("rebuild");
                for (String id : ids) {
                    UUID job = service.enqueue(id, rebuild, false);
                    source.sendSuccess(() -> Component.literal("已加入任务队列 " + operation + " " + id + "：" + job + "（附近有玩家或区块占用时会自动延后）。"), true);
                }
                if (rebuild && !ids.isEmpty()) {
                    GensokyoMapInstaller.refresh(source.getServer());
                }
            }
            return ids.size();
        } catch (Exception error) {
            source.sendFailure(Component.literal(error.getMessage() == null ? error.toString() : error.getMessage()));
            return 0;
        }
    }

    private static int runJob(CommandSourceStack source, String operation, String value) {
        try {
            var service = service(source);
            UUID id = UUID.fromString(value);
            if (operation.equals("cancel"))
                service.cancel(id);
            else if (operation.equals("rollback"))
                service.rollback(id);
            else if (operation.equals("resume"))
                service.resume(id);
            source.sendSuccess(() -> Component.literal(service.jobStatus(id)), true);
            return 1;
        } catch (Exception error) {
            source.sendFailure(Component.literal(error.getMessage() == null ? error.toString() : error.getMessage()));
            return 0;
        }
    }
}
