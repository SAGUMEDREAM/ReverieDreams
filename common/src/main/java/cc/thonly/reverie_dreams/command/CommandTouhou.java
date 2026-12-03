package cc.thonly.reverie_dreams.command;

import cc.thonly.reverie_dreams.command.service.AboutCommandService;
import cc.thonly.reverie_dreams.command.service.CacheSkinsCommandService;
import cc.thonly.reverie_dreams.command.service.CastPatternCommandService;
import cc.thonly.reverie_dreams.command.service.DreamGridCommandService;
import cc.thonly.reverie_dreams.command.service.GetPatternCardCommandService;
import cc.thonly.reverie_dreams.command.service.GetSpellcardWithConfigCommandService;
import cc.thonly.reverie_dreams.command.service.HelpCommandService;
import cc.thonly.reverie_dreams.command.service.LoadRootGuidePageCommandService;
import cc.thonly.reverie_dreams.command.service.LunarCityCommand;
import cc.thonly.reverie_dreams.command.service.ParseMidiCommandService;
import cc.thonly.reverie_dreams.command.service.RecipeCommandService;
import cc.thonly.reverie_dreams.command.service.RegistryCommandService;
import cc.thonly.reverie_dreams.command.service.RegistryTagCommandService;
import cc.thonly.reverie_dreams.command.service.ReloadConfigCommandService;
import cc.thonly.reverie_dreams.command.service.SetMusicCommandService;
import cc.thonly.reverie_dreams.command.service.SettlementCommandService;
import cc.thonly.reverie_dreams.command.service.TeleportLandmarkCommandService;
import cc.thonly.reverie_dreams.command.service.WithBeveragePropertyCommandService;
import cc.thonly.reverie_dreams.command.service.WithFoodPropertyCommandService;
import cc.thonly.reverie_dreams.command.service.debug.DebugCraftEngineCommandService;
import cc.thonly.reverie_dreams.command.service.debug.DebugLootChestCommandService;
import cc.thonly.reverie_dreams.command.service.debug.DebugRecipeBlockCommandService;
import cc.thonly.reverie_dreams.command.service.debug.DebugResetItemCooldownCommandService;
import cc.thonly.reverie_dreams.command.service.debug.DebugRestaurantCommandService;
import cc.thonly.reverie_dreams.command.service.debug.DebugTestCommandService;
import cc.thonly.reverie_dreams.command.service.settings.SettingsCommandService;
import cc.thonly.reverie_dreams.command.service.video.VideoCommandService;
import cc.thonly.reverie_dreams.util.PlatformContext;
import cc.thonly.reverie_dreams.util.command.PermissionPredicates;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoFeature;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoRegenerator;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.architectury.platform.Platform;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

public final class CommandTouhou {
    record Availability(boolean gensokyo, boolean polymer, boolean debug, boolean buildDebug, boolean devEnvironment) {
    }

    public LiteralArgumentBuilder<CommandSourceStack> makeInstance(
            CommandDispatcher<CommandSourceStack> dispatcher,
            CommandBuildContext registryAccess
    ) {
        return makeInstance(dispatcher, registryAccess, new Availability(
                GensokyoFeature.isEnabled(), PlatformContext.hasPolymer(), PlatformContext.isDevMode(),
                PlatformContext.isDevModeByIDEA(), Platform.isDevelopmentEnvironment()));
    }

    LiteralArgumentBuilder<CommandSourceStack> makeInstance(
            CommandDispatcher<CommandSourceStack> dispatcher,
            CommandBuildContext registryAccess,
            Availability availability
    ) {
        var commands = Commands.literal("touhou");
        var legacy = Commands.literal("touhou");
        commands.then(new AboutCommandService().build());
        commands.then(new RecipeCommandService().build());
        commands.then(new SettingsCommandService().build());

        commands.then(Commands.literal("guidebook")
                .then(migrate(legacy, "open", new LoadRootGuidePageCommandService())));
        commands.then(Commands.literal("media")
                .then(Commands.literal("music")
                        .then(migrate(legacy, "set", new SetMusicCommandService()))
                        .then(migrate(legacy, "convert_midi", new ParseMidiCommandService())))
                .then(migrate(legacy, "video", new VideoCommandService())));
        commands.then(Commands.literal("danmaku")
                .then(Commands.literal("give")
                        .then(migrate(legacy, "pattern", new GetPatternCardCommandService()))
                        .then(migrate(legacy, "spellcard", new GetSpellcardWithConfigCommandService())))
                .then(migrate(legacy, "cast", new CastPatternCommandService())));
        commands.then(Commands.literal("item")
                .then(Commands.literal("property")
                        .then(migrate(legacy, "food", new WithFoodPropertyCommandService()))
                        .then(migrate(legacy, "beverage", new WithBeveragePropertyCommandService()))));
        commands.then(Commands.literal("registry").requires(PermissionPredicates.isGameMasters())
                .then(migrate(legacy, "entry", new RegistryCommandService()))
                .then(migrate(legacy, "tag", new RegistryTagCommandService())));

        var world = Commands.literal("world")
                .then(LunarCityCommand.build())
                .then(Commands.literal("dream")
                        .then(migrate(legacy, "grid", new DreamGridCommandService())));
        if (availability.gensokyo()) {
            var gensokyo = GensokyoRegenerator.command()
                    .then(migrate(legacy, "settlement", new SettlementCommandService(registryAccess)))
                    .then(migrate(legacy, "teleport", new TeleportLandmarkCommandService()))
                    .then(migrate(legacy, "pregenerate", new cc.thonly.reverie_dreams.command.service.GensokyoPregenerateCommandService()));
            legacy.then(GensokyoRegenerator.legacyCommand());
            world.then(gensokyo);
        }
        commands.then(world);

        var admin = Commands.literal("admin")
                .then(Commands.literal("config")
                        .then(migrate(legacy, "reload", new ReloadConfigCommandService())));
        if (availability.polymer()) {
            admin.then(Commands.literal("polymer")
                    .then(Commands.literal("skins")
                            .then(migrate(legacy, "cache", new CacheSkinsCommandService()))));
        }
        commands.then(admin);

        var debug = Commands.literal("debug").requires(PermissionPredicates.isGameMasters());
        if (availability.debug()) {
            debug.then(Commands.literal("loot")
                    .then(migrate(legacy, "chest", new DebugLootChestCommandService(registryAccess))));
            debug.then(Commands.literal("recipe")
                    .then(migrate(legacy, "block", new DebugRecipeBlockCommandService())));
            debug.then(Commands.literal("dyeItem")
                    .then(migrate(legacy, "reset_cooldown", new DebugResetItemCooldownCommandService())));
            debug.then(Commands.literal("craftengine")
                    .then(migrate(legacy, "generate", new DebugCraftEngineCommandService())));
            if (availability.buildDebug()) {
                debug.then(Commands.literal("test")
                        .then(migrate(legacy, "effect_holders", new DebugTestCommandService())));
            }
        }
        if (availability.devEnvironment()) {
            debug.then(Commands.literal("restaurant")
                    .then(migrate(legacy, "setup", new DebugRestaurantCommandService())));
        }
        if (!debug.getArguments().isEmpty()) {
            commands.then(debug);
        }

        var help = new HelpCommandService(dispatcher, commands.build());
        var root = Commands.literal("touhou").executes(help::showOverview).then(help.build());
        for (var child : commands.getArguments()) {
            // The legacy registry argument is merged below. Keep it out of the help tree.
            root.then(named(child.getName(), (LiteralCommandNode<CommandSourceStack>) child));
        }
        for (var child : legacy.getArguments()) {
            root.then(child);
        }
        return root;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> migrate(
            LiteralArgumentBuilder<CommandSourceStack> legacy, String name, CommandService service
    ) {
        var original = service.build().build();
        legacy.then(original);
        return named(name, original);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> named(
            String name, LiteralCommandNode<CommandSourceStack> original
    ) {
        var builder = Commands.literal(name).requires(original.getRequirement()).executes(original.getCommand());
        original.getChildren().forEach(builder::then);
        return builder;
    }
}
