package cc.thonly.reverie_dreams.command;

import cc.thonly.reverie_dreams.block.entity.BrewingBarrelBlockEntity;
import cc.thonly.reverie_dreams.recipe.RecipeWorkbenchRegistry;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.entity.RDBlockEntityTypes;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class CommandTouhouGameTest {
    @GameTest
    public void canonicalCommandsParseAndLegacyCommandsAreRemoved(GameTestHelper helper) {
        var dispatcher = dispatcher(helper, new CommandTouhou.Availability(true, true, true, true, true));
        var admin = source(PermissionSet.ALL_PERMISSIONS, new ArrayList<>());
        var paths = List.of(
                "guidebook", "admin guidebook open reverie_dreams",
                "media music set \"Night Bird.nbs\"",
                "admin media music convert_midi \"Night Bird.mid\"",
                "admin media video play Steve sample minecraft:block.note_block.harp",
                "danmaku give pattern reverie_dreams:sample", "danmaku give spellcard reverie_dreams:sample",
                "danmaku cast reverie_dreams:sample", "admin item property food reverie_dreams:sample",
                "admin item property beverage reverie_dreams:sample",
                "admin registry entry reverie_dreams:food_property reverie_dreams:sample",
                "admin registry tag reverie_dreams:food_property reverie_dreams:sample",
                "world dream grid preview 4", "world moon city teleport",
                "world gensokyo teleport reverie_dreams:scarlet",
                "world gensokyo settlement status reverie_dreams:scarlet",
                "world gensokyo settlement resident enroll trader reverie_dreams:scarlet @s",
                "world gensokyo settlement site add reverie_dreams:scarlet reverie_dreams:site 0 0 0",
                "world gensokyo pregenerate start reverie_dreams:scarlet 1",
                "world gensokyo pregenerate status", "world gensokyo pregenerate cancel",
                "admin config reload", "admin polymer skins cache", "debug loot chest minecraft:empty",
                "debug item reset_cooldown", "debug craftengine generate", "debug test effect_holders",
                "debug restaurant setup", "debug npc place", "debug npc remove", "challenge leave");
        for (var path : paths) parsedHandler(dispatcher, admin, path);
        var legacy = List.of("set_music", "parse_nbs_midi", "video", "get_pattern_card",
                "get_spellcard_with_config", "cast_pattern", "with_food_property", "with_beverage_property",
                "registry", "registry_tag", "load_root_guide_page", "dream_grid", "teleport", "settlement",
                "pregenerate", "gensokyo", "reload_config", "start_cached_skins", "debug_get_loot_with_chest",
                "debug_get_recipe_with_block", "debug_reset_item_using_time", "debug_generate_craft_engine",
                "test", "debug_restaurant", "npc_prototype", "item");
        for (var name : legacy) require(dispatcher.getRoot().getChild("touhou").getChild(name) == null,
                "Legacy root still registered: " + name);
        for (var path : List.of("debug dyeItem reset_cooldown", "world moon city tp",
                "world gensokyo blockstate check minecraft:stone", "guidebook open reverie_dreams",
                "media music convert_midi sample.mid", "media video reload",
                "world gensokyo settlement enroll reverie_dreams:scarlet @s",
                "world gensokyo settlement enroll_trader reverie_dreams:scarlet @s",
                "world gensokyo settlement add_site reverie_dreams:scarlet reverie_dreams:site 0 0 0",
                "world gensokyo settlement connect reverie_dreams:scarlet reverie_dreams:a reverie_dreams:b",
                "world gensokyo pregenerate reverie_dreams:scarlet 1",
                "world gensokyo structure cancel job-id", "world gensokyo structure job job-id")) {
            var parse = dispatcher.parse("touhou " + path, admin);
            require(parse.getReader().canRead() || parse.getContext().getCommand() == null,
                    "Removed path still parses: " + path);
        }
        helper.succeed();
    }

    @GameTest
    public void registrationConditionsKeepDevelopmentToolsOutOfRelease(GameTestHelper helper) {
        var operator = source(PermissionSet.ALL_PERMISSIONS, new ArrayList<>());
        var release = dispatcher(helper, new CommandTouhou.Availability(false, false, false, false, false));
        var releaseRoot = release.getRoot().getChild("touhou");
        require(releaseRoot.getChild("debug") == null, "Unexpected command node");
        require(releaseRoot.getChild("debug_restaurant") == null, "Unexpected command node");
        require(releaseRoot.getChild("gensokyo") == null, "Unexpected command node");
        require(releaseRoot.getChild("world").getChild("gensokyo") == null, "Unexpected command node");
        require(releaseRoot.getChild("admin").getChild("polymer") == null, "Unexpected command node");

        require(releaseRoot.getChild("challenge") == null, "Prototype challenge leaked into release");
        var configured = dispatcher(helper, new CommandTouhou.Availability(true, false, true, false, false));
        parsedHandler(configured, operator, "debug craftengine generate");
        var configuredRoot = configured.getRoot().getChild("touhou");
        var debug = configuredRoot.getChild("debug");
        require(debug.getChild("recipe").getChild("block") != null, "Expected command node");
        require(debug.getChild("test") == null, "Unexpected command node");
        require(debug.getChild("restaurant") == null, "Unexpected command node");
        require(configuredRoot.getChild("debug_restaurant") == null, "Unexpected command node");

        var preview = dispatcher(helper, new CommandTouhou.Availability(true, false, true, true, false));
        parsedHandler(preview, operator, "debug test effect_holders");
        require(preview.getRoot().getChild("touhou").getChild("debug").getChild("restaurant") == null, "Unexpected command node");
        helper.succeed();
    }

    @GameTest
    public void helpAndCompletionsRespectPermissionsAndPreferNewPaths(GameTestHelper helper) throws CommandSyntaxException {
        var dispatcher = dispatcher(helper, new CommandTouhou.Availability(true, false, true, true, true));
        var messages = new ArrayList<String>();
        var rich = new ArrayList<Component>();
        var player = source(PermissionSet.NO_PERMISSIONS, messages, rich);
        var admin = source(PermissionSet.ALL_PERMISSIONS, messages, rich);
        assertEquals(1, dispatcher.execute("touhou", player));
        require(messages.stream().noneMatch(t -> t.contains("command.touhou.help.")), "Untranslated help text");
        require(messages.stream().anyMatch(t -> t.startsWith("/touhou help — ")), "Help must describe itself");
        require(messages.stream().anyMatch(t -> t.startsWith("/touhou recipe — ")), "Player recipe missing");
        require(messages.stream().noneMatch(t -> t.startsWith("/touhou admin — ")), "Admin category leaked");
        require(rich.stream().filter(t -> t.getString().contains(" — ")).allMatch(t ->
                t.getStyle().getClickEvent() instanceof net.minecraft.network.chat.ClickEvent.RunCommand click
                        && click.command().startsWith("/touhou help ")), "Category actions must only browse help");
        messages.clear(); rich.clear();
        assertEquals(1, dispatcher.execute("touhou help media", player));
        require(messages.stream().anyMatch(t -> t.startsWith("/touhou media music set <file_name> — ")), "Missing usage");
        require(rich.stream().filter(t -> t.getString().contains(" — ")).allMatch(t ->
                t.getStyle().getClickEvent() instanceof net.minecraft.network.chat.ClickEvent.SuggestCommand),
                "Executable entries must suggest, never run");
        assertEquals(0, dispatcher.execute("touhou help admin", player));
        assertEquals(0, dispatcher.execute("touhou help world.gensokyo", player));
        assertDenied(dispatcher, player, "touhou admin config reload");
        var clientCommands = commandsSentToPlayer(dispatcher, player);
        var completions = clientCommands.getCompletionSuggestions(clientCommands.parse("touhou ", player)).join()
                .getList().stream().map(item -> item.getText()).toList();
        require(!completions.contains("admin") && !completions.contains("world")
                && !completions.contains("debug") && !completions.contains("danmaku"), "Admin groups visible");
        require(dispatcher.getCompletionSuggestions(dispatcher.parse("touhou help de", player)).join().isEmpty(),
                "Hidden help topic completion leaked");

        messages.clear(); rich.clear();
        assertEquals(1, dispatcher.execute("touhou help", admin));
        assertEquals(8L, messages.stream().filter(t -> t.contains(" — ")).count());
        var first = messages.stream().filter(t -> t.contains(" — ")).toList();
        require(rich.stream().flatMap(t -> t.getSiblings().stream()).anyMatch(t ->
                t.getStyle().getClickEvent() instanceof net.minecraft.network.chat.ClickEvent.RunCommand click
                        && click.command().equals("/touhou help 2")), "Next-page action missing");
        messages.clear();
        assertEquals(1, dispatcher.execute("touhou help 2", admin));
        require(messages.stream().filter(t -> t.contains(" — ")).noneMatch(first::contains), "Overview repeated entries");
        assertEquals(0, dispatcher.execute("touhou help 999999", admin));
        assertEquals(0, dispatcher.execute("touhou help unknown_topic", admin));
        assertEquals(0, dispatcher.execute("touhou help 0", admin));
        assertEquals(0, dispatcher.execute("touhou help -1", admin));
        messages.clear();
        assertEquals(1, dispatcher.execute("touhou help world.gensokyo.structure.job", admin));
        assertEquals(4L, messages.stream().filter(t -> t.contains(" — ")).count());
        messages.clear();
        assertEquals(1, dispatcher.execute("touhou help search \"structure job\"", admin));
        assertEquals(4L, messages.stream().filter(t -> t.contains(" — ")).count());
        messages.clear();
        assertEquals(1, dispatcher.execute("touhou help search missing_probe", admin));
        require(messages.stream().noneMatch(t -> t.contains(" — ")), "Empty search returned commands");

        // All registered executable paths must be reachable exactly once across pages.
        var listed = new java.util.HashSet<String>();
        int page = 1;
        while (true) {
            messages.clear();
            if (dispatcher.execute("touhou help all " + page, admin) == 0) break;
            var lines = messages.stream().filter(t -> t.contains(" — ")).toList();
            require(lines.size() <= 8, "Page exceeds page size");
            for (String line : lines) require(listed.add(line.substring(0, line.indexOf(" — "))), "Duplicate usage");
            require(++page < 100, "Pagination did not terminate");
        }
        assertEquals(0, dispatcher.execute("touhou help search \"   \"", admin));
        dispatcher.getRoot().getChild("touhou").addChild(net.minecraft.commands.Commands.literal("dynamic_probe")
                .executes(c -> 1).build());
        messages.clear();
        assertEquals(1, dispatcher.execute("touhou help search dynamic_probe", player));
        require(messages.stream().anyMatch(t -> t.startsWith("/touhou dynamic_probe — ")), "New commands need no help list edit");
        require(messages.stream().noneMatch(t -> t.contains("command.touhou.help.")), "Missing localized fallback");
        listed.add("/touhou dynamic_probe");
        var expected = dispatcher.getAllUsage(dispatcher.getRoot().getChild("touhou"), admin, true);
        assertEquals((int) java.util.Arrays.stream(expected).filter(t -> !t.isEmpty()).count(), listed.size());
        require(listed.contains("/touhou help"), "Self documentation missing");
        helper.succeed();
    }

    @GameTest
    public void gensokyoHasSeparateDimensionAndStructureOperations(GameTestHelper helper) throws CommandSyntaxException {
        var dispatcher = dispatcher(helper, new CommandTouhou.Availability(true, false, false, false, false));
        var messages = new ArrayList<String>();
        var admin = source(PermissionSet.ALL_PERMISSIONS, messages);
        var operations = List.of(
                "world gensokyo regenerate status", "world gensokyo regenerate cancel", "world gensokyo regenerate confirm",
                "world gensokyo structure job status job-id", "world gensokyo structure job cancel job-id",
                "world gensokyo structure job rollback job-id", "world gensokyo structure job resume job-id",
                "world gensokyo structure update reverie_dreams:scarlet",
                "world gensokyo structure rebuild reverie_dreams:scarlet");
        for (String operation : operations) parsedHandler(dispatcher, admin, operation);
        assertEquals(1, dispatcher.execute("touhou admin diagnostics blockstate check minecraft:oak_stairs[facing=east,half=top]", admin));
        var noGensokyo = dispatcher(helper, new CommandTouhou.Availability(false, false, false, false, false));
        parsedHandler(noGensokyo, admin, "admin diagnostics blockstate check minecraft:stone");
        helper.succeed();
    }

    @GameTest
    public void brewing_barrel_debug_commands_give_placeable_affgado_ingredients(GameTestHelper helper) throws CommandSyntaxException {
        var dispatcher = helper.getLevel().getServer().getCommands().getDispatcher();
        var player = helper.makeMockServerPlayerInLevel();
        var source = player.createCommandSourceStack().withPermission(PermissionSet.ALL_PERMISSIONS);
        var paths = List.of("debug recipe block");
        for (int index = 0; index < paths.size(); index++) {
            String path = "touhou " + paths.get(index) + " brewing_barrel reverie_dreams:beverage-affgado";
            assertEquals(1, dispatcher.execute(path, source));
            var hand = InteractionHand.MAIN_HAND;
            var stack = player.getMainHandItem();
            helper.assertTrue(stack.is(RDBlocks.BREWING_BARREL.asBlock().asItem()), path + " must give the brewing barrel");
            var data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
            helper.assertTrue(data != null && data.type() == RDBlockEntityTypes.BREWING_BARREL.value(),
                    path + " must attach brewing barrel block entity data");

            var base = new BlockPos(index + 1, 1, 1);
            helper.setBlock(base, Blocks.STONE);
            helper.setBlock(base.above(), Blocks.AIR);
            var absolute = helper.absolutePos(base);
            var hit = new BlockHitResult(Vec3.atCenterOf(absolute).add(0, 0.5, 0), Direction.UP, absolute, false);
            helper.assertTrue(stack.useOn(new UseOnContext(player, hand, hit)).consumesAction(),
                    "The barrel from " + path + " must place");
            var barrel = helper.getBlockEntity(base.above(), BrewingBarrelBlockEntity.class);
            var inventory = barrel.getInventory();
            var ingredients = List.of(Items.ICE, Items.SNOWBALL, Items.COCOA_BEANS);
            for (int slot = 0; slot < ingredients.size(); slot++) {
                var input = inventory.getItem(slot);
                helper.assertTrue(input.is(ingredients.get(slot)) && input.getCount() == 1,
                        path + " must load one recipe ingredient in slot " + slot);
            }
            helper.assertTrue(barrel.startMatchesBrewing(), "The placed ingredients must match an actual brewing recipe");
            player.getInventory().clearContent();
        }
        helper.succeed();
    }

    @GameTest
    public void settingsUseTypedArgumentsAndChangeTheActualPreference(GameTestHelper helper) throws CommandSyntaxException {
        var dispatcher = dispatcher(helper, new CommandTouhou.Availability(false, false, false, false, false));
        var player = helper.makeMockServerPlayerInLevel();
        var source = player.createCommandSourceStack();
        var settings = cc.thonly.reverie_dreams.server.PlayerSettings.get(player);
        assertEquals(1, dispatcher.execute("touhou settings set DisableChatAI true", source));
        assertEquals(true, settings.get("DisableChatAI"));
        assertDenied(dispatcher, source, "touhou settings set DisableChatAI invalid");
        assertEquals(true, settings.get("DisableChatAI"));
        assertDenied(dispatcher, source, "touhou settings set Unknown true");
        assertEquals(0, dispatcher.execute("touhou settings get Unknown", source));
        assertEquals(1, dispatcher.execute("touhou settings set DisableChatAI false", source));
        assertEquals(false, settings.get("DisableChatAI"));
        assertDenied(dispatcher, source(PermissionSet.ALL_PERMISSIONS, new ArrayList<>()), "touhou settings get DisableChatAI");
        assertDenied(dispatcher, source(PermissionSet.ALL_PERMISSIONS, new ArrayList<>()), "touhou recipe");
        helper.succeed();
    }

    @GameTest
    public void musicSelectionRejectsPathsAndUsesSharedDistanceAndRedstoneRules(GameTestHelper helper) throws Exception {
        var player = helper.makeMockServerPlayerInLevel();
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlockAndUpdate(pos, RDBlocks.MUSIC_BLOCK.defaultBlockState());
        player.teleportTo(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
        var file = java.nio.file.Path.of("config/reverie_dreams/nota/command-probe.nbs");
        java.nio.file.Files.createDirectories(file.getParent());
        java.nio.file.Files.write(file, new byte[0]);
        try {
            assertEquals(0, cc.thonly.reverie_dreams.server.dialog.music.MusicSelectionDialog.selectBlock(player, pos, "../outside.nbs"));
            assertEquals(0, cc.thonly.reverie_dreams.server.dialog.music.MusicSelectionDialog.selectBlock(player, pos, file.toAbsolutePath().toString()));
            player.setXRot(90.0F);
            var dispatcher = dispatcher(helper, new CommandTouhou.Availability(false, false, false, false, false));
            assertEquals(1, dispatcher.execute("touhou media music set command-probe.nbs",
                    player.createCommandSourceStack().withPermission(PermissionSet.NO_PERMISSIONS)));
            var block = (cc.thonly.reverie_dreams.block.entity.MusicBlockEntity) helper.getLevel().getBlockEntity(pos);
            assertEquals("command-probe.nbs", block.getSelect());
            assertEquals(0, block.getPlayCooldown());
            require(block.getSelfPlayer() == null, "Unpowered selection must not start playback");
            player.teleportTo(pos.getX() + 32.5, pos.getY() + 1, pos.getZ() + 0.5);
            assertEquals(0, cc.thonly.reverie_dreams.server.dialog.music.MusicSelectionDialog.selectBlock(player, pos, "command-probe.nbs"));
        } finally {
            java.nio.file.Files.deleteIfExists(file);
        }
        require(!cc.thonly.reverie_dreams.util.nbs.NotaUtils.isAvailableSong("command-probe.nbs"), "Deleted songs must not pass cached validation");
        helper.succeed();
    }

    @GameTest
    public void itemPropertyToolsShareValidationWithoutMixingComponents(GameTestHelper helper) throws CommandSyntaxException {
        var dispatcher = dispatcher(helper, new CommandTouhou.Availability(false, false, false, false, false));
        var player = helper.makeMockServerPlayerInLevel();
        var source = player.createCommandSourceStack().withPermission(PermissionSet.ALL_PERMISSIONS);
        player.setItemInHand(InteractionHand.MAIN_HAND, Items.APPLE.getDefaultInstance());
        var registry = cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders.FOOD_PROPERTY;
        var id = registry.keys().stream().findFirst().orElseThrow();
        String command = "touhou admin item property food " + id;
        assertEquals(1, dispatcher.execute(command, source));
        assertEquals(1, dispatcher.execute(command, source));
        var components = cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes.FOOD_PROPERTIES.value();
        assertEquals(1, player.getMainHandItem().get(components).size());
        require(!player.getMainHandItem().has(cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes.BEVERAGE_PROPERTIES.value()),
                "Food properties must not write beverage components");
        assertEquals(0, dispatcher.execute("touhou admin item property food reverie_dreams:missing_probe", source));
        player.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        assertEquals(0, dispatcher.execute(command, source));
        assertEquals(0, dispatcher.execute("touhou admin media video play @s missing_command_probe", source));
        helper.succeed();
    }

    private static CommandDispatcher<CommandSourceStack> commandsSentToPlayer(
            CommandDispatcher<CommandSourceStack> dispatcher, CommandSourceStack player) {
        var root = new com.mojang.brigadier.tree.RootCommandNode<CommandSourceStack>();
        var converted = new java.util.HashMap<com.mojang.brigadier.tree.CommandNode<CommandSourceStack>,
                com.mojang.brigadier.tree.CommandNode<CommandSourceStack>>();
        converted.put(dispatcher.getRoot(), root);
        try {
            // Exercise the same permission pruning that Commands.sendCommands uses for the client packet.
            var fill = net.minecraft.commands.Commands.class.getDeclaredMethod("fillUsableCommands",
                    com.mojang.brigadier.tree.CommandNode.class, com.mojang.brigadier.tree.CommandNode.class,
                    Object.class, java.util.Map.class);
            fill.setAccessible(true);
            fill.invoke(null, dispatcher.getRoot(), root, player, converted);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot exercise vanilla command-tree pruning", failure);
        }
        return new CommandDispatcher<>(root);
    }

    private static Object parsedHandler(CommandDispatcher<CommandSourceStack> dispatcher, CommandSourceStack source, String path) {
        var parse = dispatcher.parse("touhou " + path, source);
        require(!parse.getReader().canRead(), path + " " + parse.getExceptions());
        var handler = parse.getContext().getCommand();
        require(handler != null, path + " had no executable handler");
        return handler;
    }

    private static CommandDispatcher<CommandSourceStack> dispatcher(
            GameTestHelper helper, CommandTouhou.Availability availability
    ) {
        var dispatcher = new CommandDispatcher<CommandSourceStack>();
        var registries = CommandBuildContext.simple(helper.getLevel().registryAccess(), FeatureFlags.DEFAULT_FLAGS);
        dispatcher.register(new CommandTouhou().makeInstance(dispatcher, registries, availability));
        return dispatcher;
    }

    private static void assertDenied(CommandDispatcher<CommandSourceStack> dispatcher, CommandSourceStack source, String path) {
        try {
            dispatcher.execute(path, source);
        } catch (CommandSyntaxException expected) {
            return;
        }
        throw new IllegalStateException("Non-operator executed " + path);
    }

    private static void assertEquals(Object expected, Object actual) {
        require(expected.equals(actual), "Expected " + expected + ", got " + actual);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }


    private static CommandSourceStack source(PermissionSet permissions, List<String> messages) {
        return source(permissions, messages, new ArrayList<>());
    }

    private static CommandSourceStack source(PermissionSet permissions, List<String> messages, List<Component> rich) {
        var output = new CommandSource() {
            @Override public void sendSystemMessage(Component component) { messages.add(component.getString()); rich.add(component.copy()); }
            @Override public boolean acceptsSuccess() { return true; }
            @Override public boolean acceptsFailure() { return true; }
            @Override public boolean shouldInformAdmins() { return false; }
        };
        return new CommandSourceStack(output, Vec3.ZERO, Vec2.ZERO, null, permissions,
                "test", Component.literal("test"), null, null);
    }
}
