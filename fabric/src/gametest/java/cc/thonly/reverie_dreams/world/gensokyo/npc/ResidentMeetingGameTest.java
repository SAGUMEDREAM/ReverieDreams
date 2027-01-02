package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dialog.Dialog;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class ResidentMeetingGameTest {
    @GameTest(maxTicks = 500)
    public void allFiveWorldHostsOpenBoundMenusAndSavedExpiryRemovesOnlyTemporaryGuests(GameTestHelper h) {
        var level = h.getLevel().getServer().getLevel(RDBuiltinLevels.GENSOKYO);
        h.assertTrue(level != null, "actual Gensokyo dimension for the NPC menu and station lifecycle");
        var base = new BlockPos(176, level.getMaxY() - 16, 176);
        for (int x = -1; x <= 4; x++) for (int z = -1; z <= 2; z++) {
            int cx = (base.getX() >> 4) + x, cz = (base.getZ() >> 4) + z;
            level.getChunk(cx, cz); level.setChunkForced(cx, cz, true);
        }
        var hosts = new ArrayList<ResidentEntity>();
        var guestIds = new ArrayList<Identifier>();
        var player = new Actor[1];
        h.startSequence().thenWaitUntil(() -> {
                    for (int i = 0; i < 5; i++) for (var point : List.of(base.east(i * 12), base.east(i * 12).south(16)))
                        h.assertTrue(ResidentCharacters.loaded(level, point, 2) && level.isPositionEntityTicking(point),
                                "each host and guest chunk is entity-ready and ticking");
                })
                .thenExecute(() -> {
                    int index = 0;
                    for (var kind : ResidentMeetingEvents.Kind.values()) {
                        var hostHome = base.east(index++ * 12);
                        var guestHome = hostHome.south(16);
                        for (var home : List.of(hostHome, guestHome)) for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
                            level.setBlock(home.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
                            level.setBlock(home.offset(x, 0, z), Blocks.AIR.defaultBlockState(), 2);
                            level.setBlock(home.offset(x, 1, z), Blocks.AIR.defaultBlockState(), 2);
                            level.setBlock(home.offset(x, 2, z), Blocks.AIR.defaultBlockState(), 2);
                        }
                        var hostId = kind.host.identifier().withPrefix("character/");
                        var character = ResidentCharacters.get(hostId);
                        h.assertTrue(character != null, "existing typed host " + kind.host);
                        ResidentStation.installCharacter(level, hostId, hostHome);
                        var host = new ResidentEntity(RDEntityTypes.GENSOKYO_NPC.get(), level);
                        host.bindCharacter(ResidentStation.instanceId(level, hostId), hostId, character);
                        host.setPos(Vec3.atBottomCenterOf(hostHome));
                        h.assertTrue(level.addFreshEntity(host), "test world host created once");
                        hosts.add(host);
                        var guestId = kind.guest.identifier().withPrefix("character/");
                        guestIds.add(guestId);
                        ResidentStation.installCharacter(level, guestId, guestHome);
                        h.assertFalse(ResidentMeetingEvents.active(level, kind), "no spontaneous season/visitor window");
                    }
                    ResidentStation.ensureResident(level);
                    for (var id : guestIds) h.assertTrue(level.getEntity(ResidentStation.instanceId(level, id)) == null,
                            "closed invitations do not spawn a guest " + id);
                    player[0] = connect(level);
                    player[0].getInventory().setItem(0, new ItemStack(Items.APPLE, 7));
                    int indexHost = 0;
                    for (var kind : ResidentMeetingEvents.Kind.values()) {
                        var host = hosts.get(indexHost++);
                        var visitor = player[0];
                        var at = host.position().add(0, 0, 2);
                        h.assertTrue(visitor.teleportTo(level, at.x, at.y, at.z, EnumSet.noneOf(Relative.class), 180, 0, true), "approach host");
                        visitor.hasChangedDimension();
                        h.assertTrue(ResidentMeetingDialog.canOffer(visitor, host), "correct nearby world host has offer " + kind);
                        h.assertTrue(host.mobInteract(visitor, InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS, "real world NPC right click");
                        var menu = (MultiActionDialog) visitor.dialog;
                        if (kind == ResidentMeetingEvents.Kind.ROOF_STORY)
                            h.assertTrue(menu.actions().stream().noneMatch(b -> b.button().label().getString()
                                    .equals(ChallengeText.message("menu.challenge").getString())), "Rinnosuke remains a non-combat host");
                        var button = menu.actions().stream().filter(b -> b.button().label().getString().contains(kind.title)).findFirst().orElseThrow();
                        var click = (ClickEvent.Custom) ((StaticAction) button.action().orElseThrow()).createAction(Map.of()).orElseThrow();
                        var journal = ResidentPrototype.get(level.getServer()).questProfile(visitor).journal();
                        var other = ResidentMeetingEvents.Kind.values()[(kind.ordinal() + 1) % ResidentMeetingEvents.Kind.values().length];
                        var otherBefore = ResidentMeetingEvents.window(level, other);
                        var forged = ((CompoundTag) click.payload().orElseThrow()).copy();
                        forged.putString("action", "meeting_" + other.getSerializedName());
                        visitor.dialog = null;
                        ResidentPrototype.handle(visitor, new ServerboundCustomClickActionPacket(click.id(), Optional.of(forged)));
                        h.assertTrue(visitor.dialog == null && ResidentMeetingEvents.window(level, other).equals(otherBefore),
                                "a valid host token cannot request a different host's invitation");
                        h.assertTrue(BossMenu.openNpc(visitor, host, null), "new token after rejected cross-host action");
                        menu = (MultiActionDialog) visitor.dialog;
                        button = menu.actions().stream().filter(b -> b.button().label().getString().contains(kind.title)).findFirst().orElseThrow();
                        click = (ClickEvent.Custom) ((StaticAction) button.action().orElseThrow()).createAction(Map.of()).orElseThrow();
                        var request = new ServerboundCustomClickActionPacket(click.id(), click.payload());
                        ResidentPrototype.handle(visitor, request);
                        h.assertTrue(visitor.dialog instanceof NoticeDialog && ResidentMeetingEvents.active(level, kind), "real bound action opens an explicit window");
                        h.assertTrue(journal.equals(ResidentPrototype.get(level.getServer()).questProfile(visitor).journal()), "invitation grants no quest/journal progress");
                        var saved = ResidentMeetingEvents.window(level, kind);
                        visitor.dialog = null;
                        ResidentPrototype.handle(visitor, request);
                        h.assertTrue(visitor.dialog == null && ResidentMeetingEvents.window(level, kind).equals(saved), "one-use token cannot replay or extend invitation");
                        h.assertTrue(BossMenu.openNpc(visitor, host, null), "fresh host token");
                        menu = (MultiActionDialog) visitor.dialog;
                        button = menu.actions().stream().filter(b -> b.button().label().getString().contains(kind.title)).findFirst().orElseThrow();
                        click = (ClickEvent.Custom) ((StaticAction) button.action().orElseThrow()).createAction(Map.of()).orElseThrow();
                        visitor.setPos(visitor.position().add(12, 0, 0)); visitor.dialog = null;
                        ResidentPrototype.handle(visitor, new ServerboundCustomClickActionPacket(click.id(), click.payload()));
                        h.assertTrue(visitor.dialog == null && ResidentMeetingEvents.window(level, kind).equals(saved), "out-of-range request rejected");
                    }
                    ResidentStation.ensureResident(level);
                    for (var id : guestIds) {
                        var actor = level.getEntity(ResidentStation.instanceId(level, id));
                        h.assertTrue(actor instanceof ResidentEntity npc && npc.isCharacter(), "one ordinary world guest after invitation " + id);
                        ResidentStation.ensureResident(level);
                        h.assertTrue(level.getEntity(ResidentStation.instanceId(level, id)) == actor, "repeated ensure preserves one identity");
                    }
                    h.assertTrue(player[0].getInventory().getItem(0).is(Items.APPLE) && player[0].getInventory().getItem(0).getCount() == 7,
                            "requesting or reading meetings consumes/grants no items");
                    var windows = new EnumMap<ResidentMeetingEvents.Kind, ResidentMeetingEvents.Window>(ResidentMeetingEvents.Kind.class);
                    long now = level.getServer().overworld().getGameTime();
                    for (var kind : ResidentMeetingEvents.Kind.values()) windows.put(kind, new ResidentMeetingEvents.Window(now + 1, now + 24001));
                    var encoded = ResidentMeetingEvents.CODEC.encodeStart(NbtOps.INSTANCE, new ResidentMeetingEvents(windows)).getOrThrow();
                    var restored = ResidentMeetingEvents.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
                    level.getServer().overworld().getDataStorage().set(ResidentMeetingEvents.TYPE, restored);
                }).thenExecuteAfter(4, () -> {
                    for (var id : guestIds) {
                        h.assertTrue(level.getEntity(ResidentStation.instanceId(level, id)) == null, "restored near-expiry window removes guest " + id);
                        h.assertTrue(ResidentStation.site(level, id) != null, "expiry retains station identity and records");
                    }
                    for (var kind : ResidentMeetingEvents.Kind.values())
                        h.assertTrue(ResidentMeetingEvents.request(level, kind) == ResidentMeetingEvents.Result.COOLDOWN, "expiry cannot immediately reopen");
                    var visitor = player[0];
                    ResidentPrototype.disconnect(visitor);
                    level.getServer().getPlayerList().remove(visitor);
                    for (var host : hosts) ResidentStation.remove(level, host.stationId());
                    for (var id : guestIds) ResidentStation.remove(level, id);
                    h.succeed();
                });
    }

    @GameTest(padding = 96, maxTicks = 400)
    public void allFortyEightAuthoredMeetingSitesRemainValid(GameTestHelper h) {
        new ResidentStationExpansionGameTest().verifyAllMeetingScenes(h);
    }

    @GameTest
    public void archivePagesRemainReadOnly(GameTestHelper h) {
        new ResidentArchiveGameTest().allSixteenRecordsHaveSourcedPagesAndNoLivingSubjectStation(h);
    }

    @GameTest(maxTicks = 400)
    public void archiveWorldHostMenusKeepTheirTokenGuards(GameTestHelper h) {
        new ResidentArchiveGameTest().existingWorldHostsOfferReadOnlyArchivesWithOneUseNearbyTokens(h);
    }

    @GameTest(maxTicks = 400)
    public void ordinaryNonCombatResidentKeepsBoundTalkWithoutArchiveOrInvitation(GameTestHelper h) {
        var world = h.getLevel().getServer().getLevel(RDBuiltinLevels.GENSOKYO);
        var home = new BlockPos(352, world.getMaxY() - 16, 176);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            int cx = (home.getX() >> 4) + x, cz = (home.getZ() >> 4) + z;
            world.getChunk(cx, cz); world.setChunkForced(cx, cz, true);
        }
        h.startSequence().thenWaitUntil(() -> h.assertTrue(ResidentCharacters.loaded(world, home, 2)
                        && world.isPositionEntityTicking(home), "ordinary host entity chunk ready"))
                .thenExecute(() -> {
                    var id = Identifier.parse("reverie_dreams:character/tokiko");
                    var character = ResidentCharacters.get(id);
                    for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
                        world.setBlock(home.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
                        world.setBlock(home.offset(x, 0, z), Blocks.AIR.defaultBlockState(), 2);
                        world.setBlock(home.offset(x, 1, z), Blocks.AIR.defaultBlockState(), 2);
                    }
                    ResidentStation.installCharacter(world, id, home);
                    var npc = new ResidentEntity(RDEntityTypes.GENSOKYO_NPC.get(), world);
                    npc.bindCharacter(ResidentStation.instanceId(world, id), id, character);
                    npc.setPos(Vec3.atBottomCenterOf(home));
                    h.assertTrue(world.addFreshEntity(npc), "ordinary named world resident");
                    var player = connect(world);
                    try {
                        h.assertTrue(player.teleportTo(world, home.getX() + .5, home.getY(), home.getZ() + 2.5,
                                EnumSet.noneOf(Relative.class), 180, 0, true), "approach ordinary resident");
                        player.hasChangedDimension();
                        h.assertTrue(BossRoster.byRole(character.character().identifier()) == null
                                && !ResidentArchiveDialog.canOpen(player, npc) && !ResidentMeetingDialog.canOffer(player, npc), "no optional subsystem is needed");
                        boolean[] talked = {false};
                        h.assertTrue(BossMenu.openNpc(player, npc, () -> talked[0] = true), "ordinary talk menu opens");
                        var menu = (MultiActionDialog) player.dialog;
                        h.assertTrue(menu.actions().stream().noneMatch(b -> b.button().label().getString()
                                .equals(ChallengeText.message("menu.challenge").getString())), "ordinary resident gains no invented duel");
                        var button = menu.actions().stream().filter(b -> b.button().label().getString()
                                .equals(ChallengeText.message("menu.talk").getString())).findFirst().orElseThrow();
                        var click = (ClickEvent.Custom) ((StaticAction) button.action().orElseThrow()).createAction(Map.of()).orElseThrow();
                        ResidentPrototype.handle(player, new ServerboundCustomClickActionPacket(click.id(), click.payload()));
                        h.assertTrue(talked[0], "normal bound conversation callback runs");
                    } finally {
                        ResidentPrototype.disconnect(player);
                        world.getServer().getPlayerList().remove(player);
                        ResidentStation.remove(world, id);
                    }
                    h.succeed();
                });
    }

    private static final class Actor extends ServerPlayer {
        Dialog dialog;
        Actor(ServerLevel level, CommonListenerCookie cookie) {
            super(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        }
        @Override public void openDialog(Holder<Dialog> value) { super.openDialog(value); dialog = value.value(); }
    }

    private static Actor connect(ServerLevel level) {
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "MeetingTest"), false);
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        var player = new Actor(level, cookie);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        return player;
    }
}
