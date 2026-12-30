package cc.thonly.reverie_dreams.paper.command;

import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuDefaults;
import cc.thonly.reverie_dreams.item.danmaku.PatternItems;
import cc.thonly.reverie_dreams.paper.spellcard.PatternLibrary;
import cc.thonly.reverie_dreams.util.command.FilteredSuggestions;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.Permissions;
import org.bukkit.NamespacedKey;
import org.bukkit.craftbukkit.entity.CraftPlayer;

/** The registered factory keys include techniques and practice but exclude catalogue-only art. */
final class PatternCommand {
    private PatternCommand() {}

    static boolean allowed(CommandSourceStack source) {
        return source instanceof net.minecraft.commands.CommandSourceStack nativeSource
                && nativeSource.hasPermission(Permissions.COMMANDS_GAMEMASTER, "reverie_dreams.admin.pattern");
    }

    static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("pattern").requires(PatternCommand::allowed)
                .then(Commands.argument("id", ArgumentTypes.namespacedKey())
                        .suggests((context, builder) -> {
                            PatternLibrary.builtins().keySet().forEach(id -> FilteredSuggestions.resource(builder, id));
                            return builder.buildFuture();
                        })
                        .executes(context -> give(context.getSource(), context.getArgument("id", NamespacedKey.class))));
    }

    private static int give(CommandSourceStack source, NamespacedKey key) {
        if (!(source.getExecutor() instanceof CraftPlayer player)) {
            source.getSender().sendMessage("请指定玩家作为执行者。");
            return 0;
        }
        var id = Identifier.fromNamespaceAndPath(key.getNamespace(), key.getKey());
        if (PatternLibrary.find(id).isEmpty()) {
            source.getSender().sendMessage("未注册的弹幕图案 " + id);
            return 0;
        }
        if (!player.getInventory().addItem(PatternItems.create(id)).isEmpty()) {
            source.getSender().sendMessage("背包已满，未发放物品。");
            return 0;
        }
        player.getHandle().sendSystemMessage(Component.translatableWithFallback(
                "command.touhou.pattern_card.given", "Received %s", DanmakuDefaults.itemName(id)));
        return 1;
    }
}
