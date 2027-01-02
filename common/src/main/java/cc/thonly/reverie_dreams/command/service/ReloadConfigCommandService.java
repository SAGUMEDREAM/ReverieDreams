package cc.thonly.reverie_dreams.command.service;

import cc.thonly.reverie_dreams.ReverieDreamsConfiguration;
import cc.thonly.reverie_dreams.command.CommandService;
import cc.thonly.reverie_dreams.util.command.PermissionPredicates;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import me.shedaniel.autoconfig.AutoConfig;
import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.config.ConfigFiles;
import cc.thonly.reverie_dreams.config.ConfigFiles.Scope;
import cc.thonly.reverie_dreams.world.region.NaturalSpawnRegions;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.util.Locale;

public final class ReloadConfigCommandService implements CommandService {
    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        var reload = Commands.literal("reload").executes(ctx -> reload(ctx.getSource(), Scope.ALL));
        for (var scope : Scope.values()) {
            if (scope != Scope.ALL) reload.then(Commands.literal(scope.name().toLowerCase(Locale.ROOT))
                    .executes(ctx -> reload(ctx.getSource(), scope)));
        }
        return Commands.literal("config").requires(PermissionPredicates.isGameMasters())
                .then(reload).then(Commands.literal("status").executes(ctx -> status(ctx.getSource())));
    }

    private int reload(CommandSourceStack source, Scope scope) {
        var files = ReverieDreams.configFiles();
        try {
            var next = scope == Scope.REGIONS ? null : files.candidate(scope, ReverieDreams.config());
            if (scope == Scope.ALL || scope == Scope.REGIONS) NaturalSpawnRegions.reload(source.getServer());
            if (next != null) AutoConfig.getConfigHolder(ReverieDreamsConfiguration.class).setConfig(next);
            files.reloaded(scope);
            source.sendSystemMessage(Component.translatable("command.touhou.reload_config.success"));
            return 1;
        } catch (RuntimeException e) {
            source.sendFailure(Component.translatable("reverie_dreams.config.failed",
                    e instanceof ConfigFiles.Invalid ? e.getMessage() : scope.name()));
            return 0;
        }
    }

    private int status(CommandSourceStack source) {
        var config = ReverieDreams.config();
        var files = ReverieDreams.configFiles();
        int count;
        try { count = NaturalSpawnRegions.count(source.getServer()); }
        catch (RuntimeException e) { count = -1; }
        source.sendSystemMessage(Component.translatable("reverie_dreams.config.status", config.configVersion,
                files.badAI() ? "!" : Component.translatable(config.enableAIReplacesGeneralChat ? "options.on" : "options.off"),
                count < 0 ? "!" : count, Component.translatable(files.pendingRestart() ? "gui.yes" : "gui.no")));
        return 1;
    }
}
