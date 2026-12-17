package cc.thonly.reverie_dreams.command.service.settings;

import cc.thonly.reverie_dreams.command.CommandService;
import cc.thonly.reverie_dreams.server.PlayerSettings;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class SettingsSetCommandService implements CommandService {
    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        var root = Commands.literal("set");
        PlayerSettings.DEFINES.forEach((name, initial) -> {
            var type = PlayerSettings.ValueType.from(initial);
            var argument = switch (type) {
                case BOOL -> Commands.argument("value", BoolArgumentType.bool());
                case NUMBER -> Commands.argument("value", DoubleArgumentType.doubleArg());
                case STRING -> Commands.argument("value", StringArgumentType.greedyString());
            };
            root.then(Commands.literal(name).then(argument.executes(context -> {
                var player = context.getSource().getPlayerOrException();
                Object value = switch (type) {
                    case BOOL -> BoolArgumentType.getBool(context, "value");
                    case NUMBER -> DoubleArgumentType.getDouble(context, "value");
                    case STRING -> StringArgumentType.getString(context, "value");
                };
                PlayerSettings.get(player).set(name, value);
                context.getSource().sendSuccess(() -> Component.translatable(
                        "command.touhou.player_setting.set", name, value), false);
                return 1;
            })));
        });
        return root;
    }
}
