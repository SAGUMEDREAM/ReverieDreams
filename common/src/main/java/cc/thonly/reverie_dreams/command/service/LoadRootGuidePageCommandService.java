package cc.thonly.reverie_dreams.command.service;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.api.registry.BookPageManager;
import cc.thonly.reverie_dreams.command.CommandService;
import cc.thonly.reverie_dreams.util.command.PermissionPredicates;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class LoadRootGuidePageCommandService implements CommandService {
    public LiteralArgumentBuilder<CommandSourceStack> playerCommand() {
        return Commands.literal("guidebook").executes(context -> open(context.getSource(), ReverieDreams.MOD_ID));
    }

    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("open").requires(PermissionPredicates.isGameMasters())
                .then(Commands.argument("namespace", StringArgumentType.word()).executes(context ->
                        open(context.getSource(), StringArgumentType.getString(context, "namespace"))));
    }

    private static int open(CommandSourceStack source, String namespace) throws CommandSyntaxException {
        var player = source.getPlayerOrException();
        try {
            BookPageManager.getInstance().openRoot(namespace, player);
            return 1;
        } catch (RuntimeException failure) {
            source.sendFailure(Component.translatableWithFallback("command.touhou.guidebook.failed", "Unable to open guidebook: %s", namespace));
            return 0;
        }
    }
}
