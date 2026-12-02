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
    public void movedCommandsAndAliasesParseAndShareTheSameHandler(GameTestHelper helper) {
        var dispatcher = dispatcher(helper, new CommandTouhou.Availability(true, true, true, true, true));
        var admin = source(PermissionSet.ALL_PERMISSIONS, new ArrayList<>());
        var paths = List.of(
                List.of("media music set \"Night Bird.nbs\"", "set_music \"Night Bird.nbs\""),
                List.of("media music convert_midi \"Night Bird.mid\"", "parse_nbs_midi \"Night Bird.mid\""),
                List.of("media video play Steve sample minecraft:block.note_block.harp", "video play Steve sample minecraft:block.note_block.harp"),
                List.of("danmaku give pattern reverie_dreams:sample", "get_pattern_card reverie_dreams:sample"),
                List.of("danmaku give spellcard reverie_dreams:sample", "get_spellcard_with_config reverie_dreams:sample"),
                List.of("danmaku cast reverie_dreams:sample", "cast_pattern reverie_dreams:sample"),
                List.of("item property food reverie_dreams:sample", "with_food_property reverie_dreams:sample"),
                List.of("item property beverage reverie_dreams:sample", "with_beverage_property reverie_dreams:sample"),
                List.of("registry entry reverie_dreams:food_property reverie_dreams:sample", "registry reverie_dreams:food_property reverie_dreams:sample"),
                List.of("registry tag reverie_dreams:food_property reverie_dreams:sample", "registry_tag reverie_dreams:food_property reverie_dreams:sample"),
                List.of("guidebook open reverie_dreams", "load_root_guide_page reverie_dreams"),
                List.of("world dream grid preview 4", "dream_grid preview 4"),
                List.of("world gensokyo teleport reverie_dreams:scarlet", "teleport reverie_dreams:scarlet"),
                List.of("world gensokyo settlement status reverie_dreams:scarlet", "settlement status reverie_dreams:scarlet"),
                List.of("admin config reload", "reload_config"),
                List.of("admin polymer skins cache", "start_cached_skins"),
                List.of("debug loot chest minecraft:empty", "debug_get_loot_with_chest minecraft:empty"),
                List.of("debug item reset_cooldown", "debug_reset_item_using_time"),
                List.of("debug craftengine generate", "debug_generate_craft_engine"),
                List.of("debug test effect_holders", "test"),
                List.of("debug restaurant setup", "debug_restaurant")
        );
        for (var pair : paths) {
            require(parsedHandler(dispatcher, admin, pair.get(0)) == parsedHandler(dispatcher, admin, pair.get(1)), pair + " should share a handler");
        }
        var registered = helper.getLevel().getServer().getCommands().getDispatcher();
        parsedHandler(registered, admin, "debug restaurant setup");
        String recipeKind = RecipeWorkbenchRegistry.entries().iterator().next().getKey();
        String recipe = recipeKind + " reverie_dreams:sample";
        require(parsedHandler(registered, admin, "debug recipe block " + recipe)
                        == parsedHandler(registered, admin, "debug_get_recipe_with_block " + recipe),
                "Recipe workbench subcommands must share their registered handler");
        helper.succeed();
    }

    @GameTest
    public void debugAndCompatibilityPathsUseTheirOwnRegistrationConditions(GameTestHelper helper) {
        var operator = source(PermissionSet.ALL_PERMISSIONS, new ArrayList<>());
        var release = dispatcher(helper, new CommandTouhou.Availability(false, false, false, false, false));
        var releaseRoot = release.getRoot().getChild("touhou");
        require(releaseRoot.getChild("debug") == null, "Unexpected command node");
        require(releaseRoot.getChild("debug_restaurant") == null, "Unexpected command node");
        require(releaseRoot.getChild("gensokyo") == null, "Unexpected command node");
        require(releaseRoot.getChild("world").getChild("gensokyo") == null, "Unexpected command node");
        require(releaseRoot.getChild("admin").getChild("polymer") == null, "Unexpected command node");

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
        var player = source(PermissionSet.NO_PERMISSIONS, messages);
        var admin = source(PermissionSet.ALL_PERMISSIONS, messages);

        assertEquals(1, dispatcher.execute("touhou", player));
        require(messages.contains("/touhou recipe"), "Expected command output or suggestion");
        require(messages.contains("/touhou help media"), "Expected command output or suggestion");
        require(!(messages.contains("/touhou help debug")), "Unexpected command output or suggestion");
        require(!(messages.contains("/touhou help world")), "Unexpected command output or suggestion");

        messages.clear();
        assertEquals(1, dispatcher.execute("touhou help media", player));
        assertEquals(List.of("/touhou media music set <file_name>"),
                messages.stream().filter(line -> line.startsWith("/touhou ")).toList());
        assertEquals(0, dispatcher.execute("touhou help debug", player));
        assertDenied(dispatcher, player, "touhou debug_generate_craft_engine");
        assertDenied(dispatcher, player, "touhou test");

        messages.clear();
        assertEquals(1, dispatcher.execute("touhou help debug", admin));
        require(messages.contains("/touhou debug restaurant setup"), "Expected command output or suggestion");
        require(!(messages.stream().anyMatch(line -> line.startsWith("/touhou debug_"))), "Unexpected command output or suggestion");
        messages.clear();
        assertEquals(1, dispatcher.execute("touhou help registry", admin));
        long registryUsages = messages.stream().filter(line -> line.startsWith("/touhou registry ")).count();
        assertEquals(2L, registryUsages);
        assertEquals(List.of("debug"), dispatcher.getCompletionSuggestions(dispatcher.parse("touhou help de", admin))
                .join().getList().stream().map(suggestion -> suggestion.getText()).toList());
        require(dispatcher.getCompletionSuggestions(dispatcher.parse("touhou help de", player)).join().isEmpty(), "Expected command output or suggestion");
        helper.succeed();
    }

    @GameTest
    public void gensokyoHasSeparateDimensionAndStructureOperations(GameTestHelper helper) throws CommandSyntaxException {
        var dispatcher = dispatcher(helper, new CommandTouhou.Availability(true, false, false, false, false));
        var messages = new ArrayList<String>();
        var admin = source(PermissionSet.ALL_PERMISSIONS, messages);
        var operations = List.of(
                "world gensokyo regenerate status", "world gensokyo regenerate cancel",
                "world gensokyo regenerate confirm", "world gensokyo structure cancel job-id",
                "world gensokyo structure rebuild reverie_dreams:scarlet", "gensokyo repair reverie_dreams:scarlet",
                "gensokyo regenerate confirm", "gensokyo status", "gensokyo cancel"
        );
        for (String operation : operations) {
            parsedHandler(dispatcher, admin, operation);
        }
        require(dispatcher.getRoot().getChild("touhou").getChild("world").getChild("gensokyo").getChild("repair") == null, "Unexpected command node");

        String state = "minecraft:oak_stairs[facing=east,half=top]";
        assertEquals(1, dispatcher.execute("touhou world gensokyo blockstate check " + state, admin));
        assertEquals(1, dispatcher.execute("touhou gensokyo blockstate " + state, admin));
        assertEquals(messages.get(0), messages.get(1));
        helper.succeed();
    }

    @GameTest
    public void brewing_barrel_debug_commands_give_placeable_affgado_ingredients(GameTestHelper helper) throws CommandSyntaxException {
        var dispatcher = helper.getLevel().getServer().getCommands().getDispatcher();
        var player = helper.makeMockServerPlayerInLevel();
        var source = player.createCommandSourceStack().withPermission(PermissionSet.ALL_PERMISSIONS);
        var paths = List.of("debug recipe block", "debug_get_recipe_with_block");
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
        var output = new CommandSource() {
            @Override public void sendSystemMessage(Component component) { messages.add(component.getString()); }
            @Override public boolean acceptsSuccess() { return true; }
            @Override public boolean acceptsFailure() { return true; }
            @Override public boolean shouldInformAdmins() { return false; }
        };
        return new CommandSourceStack(output, Vec3.ZERO, Vec2.ZERO, null, permissions,
                "test", Component.literal("test"), null, null);
    }
}
