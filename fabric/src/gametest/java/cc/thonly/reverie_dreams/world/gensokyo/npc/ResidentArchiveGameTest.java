package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.DialogListDialog;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.NoticeDialog;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ResidentArchiveGameTest {
    private static final List<String> HOSTS = List.of("youmu", "lunasa_prismriver", "hijiri_byakuren", "hata_no_kokoro", "motoori_kosuzu");
    @GameTest
    public void allSixteenRecordsHaveSourcedPagesAndNoLivingSubjectStation(GameTestHelper h) {
        h.assertTrue(ResidentArchives.all().size() == 16, "all five records and eleven references loaded");
        for (var entry : ResidentArchives.all()) {
            h.assertTrue(ResidentCharacters.all().values().stream().noneMatch(c -> c.character().equals(entry.subject())),
                    "archive subject is not declared a living resident: " + entry.subject());
            var page = ResidentArchiveDialog.page(entry);
            h.assertTrue(page.value() instanceof NoticeDialog notice && notice.action().action().isEmpty(), "read-only close button");
            var json = Dialog.CODEC.encodeStart(JsonOps.INSTANCE, page).getOrThrow();
            Dialog.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
            h.assertTrue(json.toString().contains("open_url") && !json.toString().contains("run_command")
                    && !json.toString().contains("custom"), "source URL only, no server-side action");
        }
        var youki = ResidentArchives.all().stream().filter(e -> e.subject().identifier().getPath().equals("youki")).findFirst().orElseThrow();
        h.assertTrue(youki.kind().contains("去向未明") && youki.caution().contains("不能把失踪当死亡"), "missing is not deceased");
        h.succeed();
    }

    @GameTest(maxTicks = 400)
    public void existingWorldHostsOfferReadOnlyArchivesWithOneUseNearbyTokens(GameTestHelper h) {
        int index = 0;
        for (String role : HOSTS) {
            var character = ResidentCharacters.get(Identifier.parse("reverie_dreams:character/" + role));
            var world = h.getLevel().getServer().getLevel(character.dimension());
            h.assertTrue(world != null, "host dimension exists: " + role);
            var home = new BlockPos(128 + index++ * 8, world.getMaxY() - 16, 128);
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                int cx = (home.getX() >> 4) + x, cz = (home.getZ() >> 4) + z;
                world.getChunk(cx, cz);
                world.setChunkForced(cx, cz, true);
            }
        }
        // Wait for actual entity readiness; cold chunk I/O can outlast a fixed ten-tick delay.
        h.startSequence().thenWaitUntil(() -> {
            int hostIndex = 0;
            for (String role : HOSTS) {
                var character = ResidentCharacters.get(Identifier.parse("reverie_dreams:character/" + role));
                var world = h.getLevel().getServer().getLevel(character.dimension());
                var home = new BlockPos(128 + hostIndex++ * 8, world.getMaxY() - 16, 128);
                h.assertTrue(world.areEntitiesLoaded(ChunkPos.containing(home).pack()) && world.isPositionEntityTicking(home),
                        "host fixture entity section ready: " + role);
            }
        }).thenExecute(() -> exerciseHosts(h));
    }

    private static void exerciseHosts(GameTestHelper h) {
        var player = connect(h.getLevel());
        try {
            player.getInventory().setItem(0, new ItemStack(Items.APPLE, 7));
            int hostIndex = 0;
            for (String role : HOSTS) {
                var id = Identifier.parse("reverie_dreams:character/" + role);
                var character = ResidentCharacters.get(id);
                var world = player.level().getServer().getLevel(character.dimension());
                h.assertTrue(world != null, "real target dimension exists");
                var home = new BlockPos(128 + hostIndex++ * 8, world.getMaxY() - 16, 128);
                world.getChunk(home.getX() >> 4, home.getZ() >> 4);
                for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                    world.setBlockAndUpdate(home.offset(x, -1, z), Blocks.STONE.defaultBlockState());
                    for (int y = 0; y <= 3; y++) world.setBlockAndUpdate(home.offset(x, y, z), Blocks.AIR.defaultBlockState());
                }
                h.assertTrue(player.teleportTo(world, home.getX() + .5, home.getY(), home.getZ() - .5,
                        EnumSet.noneOf(Relative.class), 0, 0, true), "enter host dimension");
                player.hasChangedDimension();
                player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
                var previous = world.getEntity(ResidentStation.instanceId(world, id));
                if (previous != null) previous.discard();
                ResidentStation.installCharacter(world, id, home);
                var npc = new ResidentEntity(RDEntityTypes.GENSOKYO_NPC.get(), world);
                npc.bindCharacter(ResidentStation.instanceId(world, id), id, character);
                npc.setPos(Vec3.atBottomCenterOf(home));
                h.assertTrue(world.addFreshEntity(npc), "world host created in temporary test fixture");
                try {
                    int expected = role.equals("motoori_kosuzu") ? 12 : 1;
                    h.assertTrue(ResidentArchives.forHost(npc).size() == expected, "host/catalogue routing: " + role + " role=" + npc.roleId());
                    h.assertTrue(ResidentCharacters.belongsTo(player.level(), character), "host dimension: " + role + " actual=" + player.level().dimension());
                    h.assertTrue(ResidentPrototype.canInteract(player, npc), "host interaction: " + role + " player=" + player.position()
                            + " npc=" + npc.position() + " entityVisible=" + (world.getEntity(npc.getUUID()) == npc)
                            + " site=" + ResidentStation.site(world, id));
                    h.assertTrue(player.hasLineOfSight(npc), "host line of sight: " + role);
                    h.assertTrue(ResidentArchiveDialog.canOpen(player, npc), "archive access guard: " + role);
                    h.assertTrue(npc.mobInteract(player, InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS,
                            "real world NPC right-click reaches its normal menu");
                    var menu = (MultiActionDialog) player.dialog;
                    var journal = ResidentPrototype.get(player.level().getServer()).questProfile(player).journal();
                    if (role.equals("motoori_kosuzu") || role.equals("hata_no_kokoro"))
                        h.assertTrue(menu.actions().stream().noneMatch(b -> b.button().label().getString()
                                .equals(ChallengeText.message("menu.challenge").getString())),
                                "non-combat host offers archives without inventing a duel");
                    var button = menu.actions().stream().filter(b -> b.button().label().getString().equals("人物档案与参考图录")).findFirst().orElseThrow();
                    var custom = (ClickEvent.Custom) ((StaticAction) button.action().orElseThrow()).createAction(Map.of()).orElseThrow();
                    var click = new ServerboundCustomClickActionPacket(custom.id(), custom.payload());
                    ResidentPrototype.handle(player, click);
                    h.assertTrue(player.dialog instanceof DialogListDialog list && list.dialogs().size() == expected, "archive list opened through real action handler");
                    var ops = RegistryOps.create(JsonOps.INSTANCE, world.registryAccess());
                    var encoded = Dialog.DIRECT_CODEC.encodeStart(ops, player.dialog).getOrThrow();
                    Dialog.DIRECT_CODEC.parse(ops, encoded).getOrThrow();
                    var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), world.registryAccess());
                    try {
                        Dialog.STREAM_CODEC.encode(buffer, Holder.direct(player.dialog));
                        var decoded = Dialog.STREAM_CODEC.decode(buffer).value();
                        h.assertTrue(decoded instanceof DialogListDialog list && list.dialogs().size() == expected,
                                "real registry-aware network round-trip preserves one-page and twelve-page lists");
                    } finally { buffer.release(); }
                    player.dialog = null;
                    ResidentPrototype.handle(player, click);
                    h.assertTrue(player.dialog == null, "one-use menu token cannot be replayed");
                    h.assertTrue(BossMenu.openNpc(player, npc, null), "new menu token");
                    menu = (MultiActionDialog) player.dialog;
                    button = menu.actions().stream().filter(b -> b.button().label().getString().equals("人物档案与参考图录")).findFirst().orElseThrow();
                    custom = (ClickEvent.Custom) ((StaticAction) button.action().orElseThrow()).createAction(Map.of()).orElseThrow();
                    player.setPos(player.position().add(12, 0, 0));
                    player.dialog = null;
                    ResidentPrototype.handle(player, new ServerboundCustomClickActionPacket(custom.id(), custom.payload()));
                    h.assertTrue(player.dialog == null && !ResidentArchiveDialog.open(player, npc), "out-of-range open denied");
                    h.assertTrue(journal.equals(ResidentPrototype.get(player.level().getServer()).questProfile(player).journal()),
                            "reading does not grant relationship, quest or fact progress");
                } finally { npc.discard(); }
            }
            h.assertTrue(player.getInventory().getItem(0).is(Items.APPLE) && player.getInventory().getItem(0).getCount() == 7,
                    "reading does not consume or grant items");
        } finally {
            ResidentPrototype.disconnect(player);
            player.level().getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    @GameTest(padding = 96, maxTicks = 400)
    public void stationSitesRemainCompatibleWithCurrentWorld(GameTestHelper h) {
        new ResidentStationExpansionGameTest().actualScenerySupportsWorldResidentsWithoutCompanionStateOrDuplicateIdentity(h);
    }

    private static final class Actor extends ServerPlayer {
        Dialog dialog;
        Actor(ServerLevel level, CommonListenerCookie cookie) {
            super(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        }
        @Override public void openDialog(Holder<Dialog> value) { super.openDialog(value); dialog = value.value(); }
    }
    private static Actor connect(ServerLevel world) {
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "ArchiveTest"), false);
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        var player = new Actor(world, cookie);
        world.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        return player;
    }
}
