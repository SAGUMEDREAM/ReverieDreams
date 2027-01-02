package cc.thonly.reverie_dreams.command;

import cc.thonly.reverie_dreams.command.service.AboutCommandService;
import cc.thonly.reverie_dreams.command.service.CacheSkinsCommandService;
import cc.thonly.reverie_dreams.command.service.CastPatternCommandService;
import cc.thonly.reverie_dreams.command.service.DreamGridCommandService;
import cc.thonly.reverie_dreams.command.service.GensokyoPregenerateCommandService;
import cc.thonly.reverie_dreams.command.service.GetPatternCardCommandService;
import cc.thonly.reverie_dreams.command.service.GetSpellcardWithConfigCommandService;
import cc.thonly.reverie_dreams.command.service.HelpCommandService;
import cc.thonly.reverie_dreams.command.service.LoadRootGuidePageCommandService;
import cc.thonly.reverie_dreams.command.service.LunarCityCommand;
import cc.thonly.reverie_dreams.command.service.NetherworldCommand;
import cc.thonly.reverie_dreams.command.service.ParseMidiCommandService;
import cc.thonly.reverie_dreams.command.service.RecipeCommandService;
import cc.thonly.reverie_dreams.command.service.RegistryCommandService;
import cc.thonly.reverie_dreams.command.service.RegistryTagCommandService;
import cc.thonly.reverie_dreams.command.service.ReloadConfigCommandService;
import cc.thonly.reverie_dreams.command.service.SetMusicCommandService;
import cc.thonly.reverie_dreams.command.service.SettlementCommandService;
import cc.thonly.reverie_dreams.command.service.TeleportLandmarkCommandService;
import cc.thonly.reverie_dreams.command.service.ItemPropertyCommandService;
import cc.thonly.reverie_dreams.command.service.YoukaiSpawnCommandService;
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
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentPrototype;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuestCommands;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.architectury.platform.Platform;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

public final class CommandTouhou {
    protected record Availability(boolean gensokyo, boolean polymer, boolean debug, boolean buildDebug, boolean devEnvironment) {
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
        commands.then(new AboutCommandService().build());
        commands.then(new RecipeCommandService().build());
        commands.then(new SettingsCommandService().build());
        commands.then(new ReloadConfigCommandService().build());
        commands.then(new LoadRootGuidePageCommandService().playerCommand());
        commands.then(Commands.literal("media")
                .then(Commands.literal("music").then(new SetMusicCommandService().build())));
        commands.then(Commands.literal("danmaku").requires(PermissionPredicates.isGameMasters())
                .then(Commands.literal("give")
                        .then(new GetPatternCardCommandService().build())
                        .then(new GetSpellcardWithConfigCommandService().build()))
                .then(new CastPatternCommandService().build()));

        var world = Commands.literal("world").requires(PermissionPredicates.isGameMasters())
                .then(LunarCityCommand.build())
                .then(NetherworldCommand.build())
                .then(Commands.literal("dream").then(new DreamGridCommandService().build()));
        if (availability.gensokyo()) {
            world.then(GensokyoRegenerator.command()
                    .then(new SettlementCommandService(registryAccess).build())
                    .then(new TeleportLandmarkCommandService().build())
                    .then(new GensokyoPregenerateCommandService().build()));
        }
        commands.then(world);
        if (availability.gensokyo()) {
            commands.then(ResidentPrototype.challengeCommand());
            commands.then(ResidentQuestCommands.playerCommand());
        }

        var admin = Commands.literal("admin").requires(PermissionPredicates.isGameMasters())
                .then(new ReloadConfigCommandService().build())
                .then(Commands.literal("media")
                        .then(Commands.literal("music").then(new ParseMidiCommandService().build()))
                        .then(new VideoCommandService().build()))
                .then(Commands.literal("item").then(new ItemPropertyCommandService().build()))
                .then(Commands.literal("registry")
                        .then(new RegistryCommandService().build())
                        .then(new RegistryTagCommandService().build()))
                .then(Commands.literal("guidebook").then(new LoadRootGuidePageCommandService().build()))
                .then(Commands.literal("diagnostics")
                        .then(new YoukaiSpawnCommandService().build())
                        .then(Commands.literal("blockstate").then(GensokyoRegenerator.blockStateCheck())));
        if (availability.polymer()) {
            admin.then(Commands.literal("polymer").then(Commands.literal("skins")
                    .then(new CacheSkinsCommandService().build())));
        }
        commands.then(admin);

        var debug = Commands.literal("debug").requires(PermissionPredicates.isGameMasters());
        if (availability.debug()) {
            debug.then(Commands.literal("loot").then(new DebugLootChestCommandService(registryAccess).build()));
            debug.then(Commands.literal("recipe").then(new DebugRecipeBlockCommandService().build()));
            debug.then(Commands.literal("item").then(new DebugResetItemCooldownCommandService().build()));
            debug.then(Commands.literal("craftengine").then(new DebugCraftEngineCommandService().build()));
            if (availability.buildDebug()) {
                debug.then(Commands.literal("test").then(new DebugTestCommandService().build()));
            }
        }
        if (availability.devEnvironment()) {
            debug.then(Commands.literal("restaurant").then(new DebugRestaurantCommandService().build()));

        }
        if (availability.gensokyo()) debug.then(ResidentPrototype.command());
        if (!debug.getArguments().isEmpty()) commands.then(debug);

        var help = new HelpCommandService(dispatcher);
        var root = Commands.literal("touhou").executes(help::showOverview).then(help.build());
        commands.getArguments().forEach(root::then);
        return root;
    }
}
