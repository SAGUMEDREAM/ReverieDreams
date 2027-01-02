package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.advancement.JourneyGoal;
import cc.thonly.reverie_dreams.block.props.GensokyoAltarBlock;
import cc.thonly.reverie_dreams.data.accessory.AccessoryEffects;
import cc.thonly.reverie_dreams.data.accessory.KeepsakeCombat;
import cc.thonly.reverie_dreams.data.accessory.KeepsakeTimers;
import cc.thonly.reverie_dreams.data.accessory.KeepsakeTravel;
import cc.thonly.reverie_dreams.data.accessory.KeepsakeUtility;
import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import cc.thonly.reverie_dreams.recipe.type.GensokyoAltarRecipeType;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.item.Keepsake;
import cc.thonly.reverie_dreams.server.player.SpiritComponent;
import eu.pb4.trinkets.api.TrinketSlotUtils;
import eu.pb4.trinkets.api.TrinketsApi;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class ResidentBondGameTest {
    private static boolean inscribed(ItemStack stack) {
        var lore = stack.get(DataComponents.LORE);
        return lore != null && !lore.lines().isEmpty();
    }

    @GameTest
    public void keepsakeSlotsRecipesAndFriendshipGate(GameTestHelper h) {
        var player = connect(h.getLevel());
        try {
            var trinkets = TrinketsApi.getAttachment(player);
            var type = GensokyoAltarRecipeType.getInstance();
            var altar = (GensokyoAltarBlock) RDBlocks.GENSOKYO_ALTAR.asBlock();
            var book = ResidentPrototype.get(h.getLevel().getServer()).questBook();
            h.assertTrue(Keepsake.ALL.size() == 24 && Keepsake.NEW_SLOTS.size() == 3, "catalog");
            for (var piece : Keepsake.ALL) {
                var slot = trinkets.getSlotAccess(piece.slot.path, 0);
                var stack = piece.item.createStack();
                h.assertTrue(slot != null && TrinketSlotUtils.mayPlace(slot, stack), "slot for " + piece);
                h.assertTrue(slot.set(stack) && piece.wornBy(player), "equip " + piece);
                h.assertTrue(slot.set(ItemStack.EMPTY) && !piece.wornBy(player), "unequip " + piece);
                var recipe = type.stream().filter(r -> r.getOutput().is(piece.item.asItem())).findFirst().orElseThrow();
                var inv = new SimpleContainer(9);
                for (int i = 0; i < 8; i++) inv.setItem(i, recipe.getSlots().get(i).build());
                inv.setItem(8, recipe.getCore().build());
                var matches = type.getMatches(GensokyoAltarBlock.readIngredients(inv));
                h.assertTrue(matches.size() == 1 && matches.getFirst() == recipe, "unique altar layout " + piece);
                var social = ResidentBonds.profiles().stream().filter(p -> p.keepsake() == piece).findFirst();
                if (social.isPresent()) {
                    var role = social.get().role();
                    h.assertTrue(!altar.craftFor(player, inv, BlockPos.ZERO), "requires trust " + piece);
                    h.assertTrue(type.getMatches(GensokyoAltarBlock.readIngredients(inv)).contains(recipe), "locked recipe kept inputs");
                    h.assertTrue(book.changeBond(player, role, old -> Optional.of(new ResidentBond(120, -1, -1, -1, Set.of()))), "trust");
                    var ordinary = recipe.getOutput().build();
                    h.assertTrue(ResidentBonds.prepareAltarResult(player, ordinary) && !inscribed(ordinary), "plain trust version");
                    h.assertTrue(book.changeBond(player, role, old -> Optional.of(new ResidentBond(180, -1, -1, -1, Set.of()))), "friendship");
                }
                h.assertTrue(altar.craftFor(player, inv, BlockPos.ZERO) && inv.getItem(8).is(piece.item.asItem()), "craft " + piece);
                h.assertTrue(inscribed(inv.getItem(8)) == social.isPresent()
                        && !inscribed(recipe.getOutput().getLazyStack()), "inscription isolation " + piece);
                for (int i = 0; i < 8; i++) h.assertTrue(inv.getItem(i).isEmpty(), "consume once " + piece);
            }
        } finally { remove(player); }
        h.succeed();
    }

    @GameTest
    public void equippedProtectionHarvestAndMedicine(GameTestHelper h) {
        var player = connect(h.getLevel());
        try {
            var trinkets = TrinketsApi.getAttachment(player);
            var hair = trinkets.getSlotAccess(Keepsake.Slot.HAIR.path, 0);
            var neck = trinkets.getSlotAccess(Keepsake.Slot.NECK.path, 0);
            hair.set(Keepsake.MOKOU.item.createStack());
            h.assertTrue(KeepsakeCombat.immune(player, player.damageSources().hotFloor()), "magma block immunity");
            hair.set(Keepsake.MINORIKO.item.createStack());
            h.assertTrue(!KeepsakeCombat.immune(player, player.damageSources().hotFloor()), "no unequipped buff");
            var pos = h.absolutePos(new BlockPos(1, 2, 1));
            h.getLevel().setBlockAndUpdate(pos.below(), Blocks.FARMLAND.defaultBlockState());
            h.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            var seed = new ItemStack(Items.WHEAT_SEEDS, 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, seed);
            var wheat = (CropBlock) Blocks.WHEAT;
            KeepsakeUtility.replant(player, pos, wheat.getStateForAge(7));
            KeepsakeUtility.replant(player, pos, wheat.getStateForAge(7));
            h.assertTrue(seed.getCount() == 1 && h.getLevel().getBlockState(pos).equals(wheat.getStateForAge(0)), "exactly one seed");
            neck.set(Keepsake.REISEN.item.createStack());
            player.setHealth(4);
            var potion = new ItemStack(Items.POTION);
            potion.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.HEALING));
            player.setItemInHand(InteractionHand.OFF_HAND, potion);
            player.tickCount = 10;
            AccessoryEffects.tickPlayer(player);
            h.assertTrue(player.getHealth() > 4 && player.getOffhandItem().is(Items.GLASS_BOTTLE), "healing and bottle");
            neck.set(Keepsake.SAKUYA.item.createStack());
            var spirit = SpiritComponent.of(player);
            spirit.restore(100);
            h.assertTrue(KeepsakeCombat.preventDeath(player, player.damageSources().generic()) && spirit.current() == 0, "watch spent spirit");
            spirit.restore(100);
            h.assertTrue(!KeepsakeCombat.preventDeath(player, player.damageSources().generic()), "watch cooldown");
            h.assertTrue(KeepsakeCombat.immune(player, player.damageSources().generic()), "immunity");
            player.tickCount += 60;
            h.assertTrue(!KeepsakeCombat.immune(player, player.damageSources().generic()), "immunity ends");
        } finally { remove(player); }
        h.succeed();
    }

    @GameTest
    public void grazeEffectsSpareFriendlyFireAndExpire(GameTestHelper h) {
        var level = h.getLevel();
        var player = connect(level);
        var at = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 12, 1)));
        var owner = new ArmorStand(level, at.x, at.y, at.z);
        level.addFreshEntity(owner);
        var hostile = bullet(level, owner, at.add(1, 1, 0));
        var own = bullet(level, player, at.add(1, 1, 0));
        var rim = bullet(level, owner, at.add(2.5, 1, 0));
        try {
            player.snapTo(at.x, at.y, at.z, 0, 0);
            var trinkets = TrinketsApi.getAttachment(player);
            trinkets.getSlotAccess(Keepsake.Slot.NECK.path, 0).set(Keepsake.REIMU.item.createStack());
            trinkets.getSlotAccess(Keepsake.Slot.HAIR.path, 0).set(Keepsake.CIRNO.item.createStack());
            AccessoryEffects.tickPlayer(player);
            for (int i = 0; i < 4; i++) KeepsakeCombat.graze(player);
            AccessoryEffects.tickPlayer(player);
            h.assertTrue(hostile.isAlive(), "four grazes below threshold");
            KeepsakeCombat.graze(player);
            AccessoryEffects.tickPlayer(player);
            h.assertTrue(hostile.isRemoved() && own.isAlive() && rim.isAlive(), "only close hostile shot cleared");
            player.tickCount += 40;
            rim.setPos(at.add(1, 1, 0));
            AccessoryEffects.tickPlayer(player);
            h.assertTrue(rim.isAlive(), "expired ward");
            rim.setDeltaMovement(.2, 0, 0);
            own.setDeltaMovement(.3, 0, 0);
            for (int i = 0; i < 4; i++) KeepsakeCombat.graze(player);
            var frozen = rim.position();
            for (int i = 0; i < 5; i++) rim.tick();
            h.assertTrue(rim.isAlive() && rim.position().equals(frozen) && rim.getDeltaMovement().equals(Vec3.ZERO),
                    "ninth graze holds the shot still");
            rim.tick();
            h.assertTrue(rim.isRemoved() && own.isAlive() && own.getDeltaMovement().x > 0, "frost shatters hostile shot only");
        } finally {
            hostile.discard();
            own.discard();
            rim.discard();
            owner.discard();
            remove(player);
        }
        h.succeed();
    }

    private static DanmakuEntity bullet(ServerLevel level, Entity owner, Vec3 pos) {
        var shot = new DanmakuEntity(level);
        shot.setOwner(owner);
        shot.setPos(pos);
        level.addFreshEntity(shot);
        return shot;
    }

    @GameTest
    public void blinkDoorAndFerryCoinsUsePlayerState(GameTestHelper h) {
        var level = h.getLevel();
        var player = connect(level);
        var home = h.absolutePos(new BlockPos(1, 12, 1));
        var origin = Vec3.atBottomCenterOf(home);
        var east = new Vec3(1, 0, 0);
        var timers = KeepsakeTimers.of(player);
        try {
            for (int i = 0; i <= 3; i++) level.setBlockAndUpdate(home.east(i).below(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(home.below(), Blocks.LODESTONE.defaultBlockState());
            player.snapTo(origin.x, origin.y, origin.z, 0, 0);
            var trinkets = TrinketsApi.getAttachment(player);
            trinkets.getSlotAccess(Keepsake.Slot.CAPE.path, 0).set(Keepsake.YUKARI.item.createStack());
            trinkets.getSlotAccess(Keepsake.Slot.BACK.path, 0).set(Keepsake.OKINA.item.createStack());
            player.setOnGround(true);
            player.setShiftKeyDown(true);
            h.assertTrue(KeepsakeTravel.use(player, InteractionHand.MAIN_HAND, home.below(), Direction.UP)
                    == InteractionResult.SUCCESS_SERVER, "bind lodestone");
            h.assertTrue(!KeepsakeCombat.blink(player, east), "no free blink");
            KeepsakeCombat.precise(player);
            level.setBlockAndUpdate(home.east(), Blocks.STONE.defaultBlockState());
            h.assertTrue(!KeepsakeCombat.blink(player, east), "solid blocks stop blink");
            level.setBlockAndUpdate(home.east(), Blocks.AIR.defaultBlockState());
            h.assertTrue(KeepsakeCombat.blink(player, east) && player.position().distanceToSqr(origin.add(3, 0, 0)) < .001
                    && !KeepsakeCombat.blink(player, east), "one blink in the window");
            player.setOnGround(true);
            player.setShiftKeyDown(true);
            h.assertTrue(KeepsakeTravel.use(player, InteractionHand.MAIN_HAND, home.east(3).below(), Direction.UP)
                    == InteractionResult.SUCCESS_SERVER && player.position().distanceToSqr(origin) < .01, "returned to lodestone");
            player.setOnGround(true);
            player.setShiftKeyDown(true);
            h.assertTrue(KeepsakeTravel.use(player, InteractionHand.MAIN_HAND, home.east().below(), Direction.UP)
                    == InteractionResult.FAIL, "door cooldown");
            trinkets.getSlotAccess(Keepsake.Slot.NECK.path, 0).set(Keepsake.KOMACHI.item.createStack());
            player.giveExperiencePoints(100);
            timers.beforeDeath(player);
            h.assertTrue(timers.limitDrop(100) == 50, "drop capped at unprotected share");
            player.giveExperiencePoints(-100);
            timers.restore(player, false);
            timers.restore(player, false);
            h.assertTrue(player.totalExperience == 50, "return XP only once");
        } finally {
            for (int i = 0; i <= 3; i++) level.setBlockAndUpdate(home.east(i).below(), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(home.east(), Blocks.AIR.defaultBlockState());
            remove(player);
        }
        h.succeed();
    }

    private static final class Actor extends ServerPlayer {
        MultiActionDialog dialog;
        Actor(ServerLevel world, CommonListenerCookie cookie) { super(world.getServer(), world, cookie.gameProfile(), cookie.clientInformation()); }
        @Override public void openDialog(Holder<Dialog> value) { super.openDialog(value); dialog = (MultiActionDialog) value.value(); }
    }
    private static Actor connect(ServerLevel world) {
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "BondTest"), false);
        var connection = new Connection(PacketFlow.SERVERBOUND); new EmbeddedChannel(connection);
        var player = new Actor(world, cookie);
        world.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        return player;
    }
    private static void remove(Actor player) {
        ResidentPrototype.disconnect(player); player.level().getServer().getPlayerList().remove(player);
    }
    private static ResidentEntity resident(GameTestHelper h, ResidentBonds.Profile profile, BlockPos home) {
        var world = h.getLevel(); var site = profile.role().identifier().withPrefix("character/");
        for (int attempt = 0; ; attempt++) {
            var candidate = home;
            if (ResidentStation.sites(world).entrySet().stream().allMatch(e -> e.getKey().equals(site)
                    || !e.getValue().position().equals(candidate))) break;
            if (attempt >= 128) throw new IllegalStateException("No free fixture station");
            home = home.south(4);
        }
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) world.setBlockAndUpdate(home.offset(x, -1, z), Blocks.STONE.defaultBlockState());
        var previous = world.getEntity(ResidentStation.instanceId(world, site)); if (previous != null) previous.discard();
        ResidentStation.installCharacter(world, site, home);
        var npc = new ResidentEntity(RDEntityTypes.GENSOKYO_NPC.get(), world);
        npc.bindCharacter(ResidentStation.instanceId(world, site), site, ResidentCharacters.get(site));
        npc.setPos(Vec3.atBottomCenterOf(home)); world.addFreshEntity(npc); return npc;
    }
    private static ServerboundCustomClickActionPacket click(Actor actor, String key) {
        var button = actor.dialog.actions().stream().filter(b -> b.button().label().getContents() instanceof TranslatableContents t
                && t.getKey().equals("relationship.reverie_dreams." + key)).findFirst().orElseThrow();
        var action = (StaticAction) button.action().orElseThrow();
        var custom = (ClickEvent.Custom) action.createAction(Map.of()).orElseThrow();
        return new ServerboundCustomClickActionPacket(custom.id(), custom.payload());
    }
    private static void choose(Actor player, String key) { ResidentPrototype.handle(player, click(player, key)); }
    private static ResidentBond bond(Actor player, ResidentBonds.Profile profile) {
        return ResidentPrototype.get(player.level().getServer()).questProfile(player).journal().bond(profile.role());
    }
    private static void open(Actor player, ResidentEntity npc) {
        player.snapTo(npc.position().add(0, 0, -1));
        if (!ResidentPrototype.get(player.level().getServer()).bondDialog().open(player, npc)) throw new IllegalStateException("Relationship panel did not open");
    }

    @GameTest(maxTicks = 50)
    public void charactersOpenThroughExistingChatAndTrackIndependentDailyBonds(GameTestHelper h) {
        var player = connect(h.getLevel());
        try {
            for (var profile : ResidentBonds.profiles()) {
                var npc = resident(h, profile, h.absolutePos(new BlockPos(2, 3, 2)));
                player.snapTo(npc.position().add(0, 0, -1));
                npc.mobInteract(player, InteractionHand.MAIN_HAND);
                var first = player.dialog.actions().getFirst();
                var action = (StaticAction) first.action().orElseThrow();
                var custom = (ClickEvent.Custom) action.createAction(Map.of()).orElseThrow();
                ResidentPrototype.handle(player, new ServerboundCustomClickActionPacket(custom.id(), custom.payload()));
                h.assertTrue(player.dialog.common().title().getContents() instanceof TranslatableContents t
                        && t.getKey().equals("relationship.reverie_dreams.title"), "original chat leads to the relationship panel");
                var packet = click(player, "chat"); ResidentPrototype.handle(player, packet); ResidentPrototype.handle(player, packet);
                h.assertTrue(bond(player, profile).points() == 2, "one-use chat token grants only once");
                choose(player, "chat"); h.assertTrue(bond(player, profile).points() == 2, "reopening cannot reset daily talk");
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(profile.likes().getFirst(), 3));
                open(player, npc); var gift = click(player, "gift"); ResidentPrototype.handle(player, gift); ResidentPrototype.handle(player, gift);
                h.assertTrue(player.getMainHandItem().getCount() == 2 && bond(player, profile).points() == 6,
                        "one exact favorite gift costs one and credits four once");
                npc.discard();
            }
            var progress = ResidentPrototype.get(h.getLevel().getServer()).questProfile(player);
            h.assertTrue(progress.journal().bonds().size() == 8, "all eight identities are independent");
            var finish = h.getLevel().getServer().getAdvancements().get(JourneyGoal.FINISH_QUEST.key.identifier());
            h.assertTrue(finish == null || !player.getAdvancements().getOrStartProgress(finish).isDone(), "gifts do not count as completed quests");
        } finally { remove(player); }
        h.succeed();
    }

    @GameTest(maxTicks = 50)
    public void giftsSurviveDeliveredReceiptRecoveryWithoutASecondCharge(GameTestHelper h) throws Exception {
        var player = connect(h.getLevel()); var character = ResidentBonds.profiles().getFirst();
        var npc = resident(h, character, h.absolutePos(new BlockPos(2, 3, 2)));
        try {
            var held = new ItemStack(character.likes().getFirst(), 3); held.set(DataComponents.CUSTOM_NAME, Component.literal("Chosen gift"));
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            player.getInventory().setItem(8, new ItemStack(character.likes().getFirst(), 7));
            open(player, npc); choose(player, "gift");
            h.assertTrue(player.getMainHandItem().getCount() == 2 && player.getInventory().getItem(8).getCount() == 7,
                    "gift settlement consumes the selected components and slot, not another equal item");
            var receipt = UUID.fromString(((ResidentQuestReceipt) (Object) player).reverieDreams$questReceipt());
            var empty = new ResidentQuest("gift recovery", true, Optional.empty(), new ResidentQuest.Group(ResidentQuest.Kind.ALL, List.of()),
                    Optional.empty(), List.of(), List.of(), Map.of(), List.of());
            long day = Math.floorDiv(h.getLevel().getOverworldClockTime(), 24000L);
            var planned = ResidentQuestSettlement.plan(player, character.giftQuest(), empty,
                    new ResidentQuestProfile.Stamp(Optional.of(day), Optional.of(h.getLevel().getGameTime()), 1, 1, 1, Optional.of(ResidentBonds.preference(4))));
            var interrupted = new ResidentQuestSettlement(receipt, planned.quest(), planned.stamp(), planned.slots(), planned.origin(),
                    planned.position(), planned.drops(), planned.gains(), planned.merchant());
            // Simulate a crash after player inventory+receipt was durable but before the quest profile committed.
            ResidentFiles.write(ResidentFiles.progress(h.getLevel().getServer(), player.getUUID()), ResidentQuestProfile.CODEC,
                    ResidentQuestProfile.EMPTY.prepare(interrupted), h.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE));
            var recovered = new ResidentQuestBook(h.getLevel().getServer());
            h.assertTrue(recovered.recover(player) && recovered.recover(player), "cold book replays and acknowledges the delivered gift");
            h.assertTrue(recovered.load(player).journal().bond(character.role()).points() == 4 && player.getMainHandItem().getCount() == 2,
                    "receipt recovery neither consumes twice nor adds relationship twice");
            h.assertTrue(!recovered.bondGift(player, character, player.getMainHandItem().copyWithCount(1)), "persisted daily gift limit survives a cold book");
        } finally { npc.discard(); remove(player); }
        h.succeed();
    }

    @GameTest(maxTicks = 50)
    public void staleTokensSwappedGiftsAndUnsupportedItemsCannotMutateRelationships(GameTestHelper h) {
        var first = connect(h.getLevel()); var other = connect(h.getLevel()); var character = ResidentBonds.profiles().getFirst();
        var home = h.absolutePos(new BlockPos(2, 3, 2)); var npc = resident(h, character, home);
        try {
            first.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND, 3));
            open(first, npc); choose(first, "gift");
            h.assertTrue(first.getMainHandItem().getCount() == 3 && bond(first, character).giftDay() == Long.MIN_VALUE, "unsupported gift does not consume quota or goods");
            first.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(character.likes().getFirst(), 3)); open(first, npc);
            var packet = click(first, "gift");
            ResidentPrototype.handle(other, packet);
            first.getMainHandItem().set(DataComponents.CUSTOM_NAME, Component.literal("Changed after opening"));
            ResidentPrototype.handle(first, packet);
            h.assertTrue(first.getMainHandItem().getCount() == 3 && bond(first, character).points() == 0 && bond(other, character).points() == 0,
                    "another player and a component swap cannot redeem the offered gift");
            open(first, npc); var stale = click(first, "chat"); npc.discard();
            npc = resident(h, character, home); ResidentPrototype.handle(first, stale);
            h.assertTrue(bond(first, character).points() == 0, "recreated NPC rejects old entity session");
            open(first, npc); first.snapTo(home.getCenter().add(30, 0, 0)); choose(first, "chat");
            h.assertTrue(bond(first, character).points() == 0, "out-of-range packet cannot grant credit");
        } finally { npc.discard(); remove(first); remove(other); }
        h.succeed();
    }

    @GameTest(maxTicks = 50)
    public void memoriesAndServicesUnlockOnceAndPersistAcrossActorRecreation(GameTestHelper h) {
        var player = connect(h.getLevel()); var world = h.getLevel();
        try {
            for (var character : ResidentBonds.profiles()) {
                var npc = resident(h, character, h.absolutePos(new BlockPos(2, 3, 2)));
                var runtime = ResidentPrototype.get(world.getServer());
                h.assertTrue(runtime.questBook().changeBond(player, character.role(), ignored -> Optional.of(
                        new ResidentBond(60, Long.MIN_VALUE, Long.MIN_VALUE, Long.MIN_VALUE, Set.of()))), "seed familiar relationship");
                open(player, npc); var memory = click(player, "memory"); ResidentPrototype.handle(player, memory); ResidentPrototype.handle(player, memory);
                h.assertTrue(bond(player, character).points() == 65 && bond(player, character).memories().size() == 1, "first memory credits only once");
                var service = click(player, "service"); ResidentPrototype.handle(player, service);
                var effect = switch (character.keepsake()) {
                    case REIMU -> MobEffects.ABSORPTION;
                    case MARISA -> MobEffects.NIGHT_VISION;
                    case CIRNO -> MobEffects.FIRE_RESISTANCE;
                    case SAKUYA -> MobEffects.HASTE;
                    case YOUMU -> MobEffects.STRENGTH;
                    case ALICE -> MobEffects.RESISTANCE;
                    case SANAE -> MobEffects.LUCK;
                    case YUKARI -> MobEffects.SPEED;
                    default -> throw new IllegalStateException(character.name());
                };
                h.assertTrue(player.hasEffect(effect), "the character's actual service effect was applied");
                player.removeEffect(effect); ResidentPrototype.handle(player, service); choose(player, "service");
                h.assertTrue(!player.hasEffect(effect), "service token replay and reopened menu cannot refill today's favor");
                npc.discard(); npc = resident(h, character, h.absolutePos(new BlockPos(2, 3, 2)));
                open(player, npc);
                h.assertTrue(bond(player, character).memories().size() == 1 && bond(player, character).points() == 65,
                        "new actor with the same character key retains the relationship");
                npc.discard();
            }
        } finally { remove(player); }
        h.succeed();
    }
}
