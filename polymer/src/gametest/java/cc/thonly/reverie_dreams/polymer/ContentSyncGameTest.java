package cc.thonly.reverie_dreams.polymer;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.entity.PlateBlockEntity;
import cc.thonly.reverie_dreams.block.kitchen.PlateBlock;
import cc.thonly.reverie_dreams.component.tooltip.InitTooltips;
import cc.thonly.reverie_dreams.creative_tab.content.AccessoryCreativeTab;
import cc.thonly.reverie_dreams.entity.KappaProfession;
import cc.thonly.reverie_dreams.entity.LunarRabbit;
import cc.thonly.reverie_dreams.entity.Lunarian;
import cc.thonly.reverie_dreams.entity.misc.DreamCocoonEntity;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.polymer.block.PlateImpl;
import cc.thonly.reverie_dreams.polymer.entity.HeavenFaunaImpl;
import cc.thonly.reverie_dreams.polymer.entity.KappaImpl;
import cc.thonly.reverie_dreams.polymer.entity.LunarLanderImpl;
import cc.thonly.reverie_dreams.polymer.entity.RabbitUnitImpl;
import cc.thonly.reverie_dreams.polymer.entity.RopewayCabinImpl;
import cc.thonly.reverie_dreams.polymer.entity.RopewayCables;
import cc.thonly.reverie_dreams.polymer.entity.RopewayFloor;
import cc.thonly.reverie_dreams.polymer.entity.RopewayModels;
import cc.thonly.reverie_dreams.polymer.entity.RopewayWalk;
import cc.thonly.reverie_dreams.polymer.entity.WashiKiteImpl;
import cc.thonly.reverie_dreams.polymer.entity.bridge.PlayerPolymerEntity;
import cc.thonly.reverie_dreams.polymer.entity.bridge.TickHolderEntity;
import cc.thonly.reverie_dreams.polymer.helper.PolymerEntityHelper;
import cc.thonly.reverie_dreams.polymer.helper.PolymerItemHelper;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;
import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayCabin;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayPath;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayTestRide;
import cc.thonly.reverie_dreams.world.heaven.HeavenFauna;
import cc.thonly.reverie_dreams.world.heaven.HeavenSpecies;
import cc.thonly.reverie_dreams.world.settlement.MoonbowShop;
import com.mojang.authlib.properties.Property;
import eu.pb4.polymer.core.api.entity.PolymerEntity;
import eu.pb4.polymer.core.api.item.PolymerItemUtils;
import eu.pb4.polymer.core.api.utils.PolymerSyncedObject;
import eu.pb4.polymer.core.impl.interfaces.EntityAttachedPacket;
import eu.pb4.polymer.core.impl.interfaces.PossiblyInitialPacket;
import eu.pb4.polymer.virtualentity.api.attachment.BlockBoundAttachment;
import eu.pb4.polymer.virtualentity.api.data.DisplayEntityData;
import eu.pb4.polymer.virtualentity.api.data.EntityData;
import eu.pb4.polymer.virtualentity.api.data.InteractionEntityData;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import eu.pb4.polymer.virtualentity.api.elements.InteractionElement;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.fabricmc.fabric.impl.networking.context.PacketContextImpl;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityLinkPacket;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.protocol.game.GameProtocols;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public final class ContentSyncGameTest {
    @GameTest public void registeredContentHasOverlays(GameTestHelper helper) {
        var missing = new ArrayList<String>();
        int count = 0;
        for (var id : BuiltInRegistries.ENTITY_TYPE.keySet()) {
            if (!id.getNamespace().equals(ReverieDreams.MOD_ID)) continue;
            count++;
            if (!PolymerEntityHelper.ENTITY_TYPE_FUNCTION_MAP.containsKey(BuiltInRegistries.ENTITY_TYPE.getValue(id)))
                missing.add("entity " + id);
        }
        for (var id : BuiltInRegistries.ITEM.keySet()) {
            if (!id.getNamespace().equals(ReverieDreams.MOD_ID)) continue;
            if (PolymerSyncedObject.getSyncedObject(BuiltInRegistries.ITEM, BuiltInRegistries.ITEM.getValue(id)) == null)
                missing.add("item " + id);
        }
        for (var id : BuiltInRegistries.BLOCK.keySet()) {
            if (!id.getNamespace().equals(ReverieDreams.MOD_ID)) continue;
            if (PolymerSyncedObject.getSyncedObject(BuiltInRegistries.BLOCK, BuiltInRegistries.BLOCK.getValue(id)) == null)
                missing.add("block " + id);
        }
        for (var id : BuiltInRegistries.SOUND_EVENT.keySet()) {
            if (!id.getNamespace().equals(ReverieDreams.MOD_ID)) continue;
            if (PolymerSyncedObject.getSyncedObject(BuiltInRegistries.SOUND_EVENT, BuiltInRegistries.SOUND_EVENT.getValue(id)) == null)
                missing.add("sound " + id);
        }
        ReverieDreams.LOGGER.info("Polymer content check: {} entities, missing {}", count, missing);
        helper.assertTrue(count > 0 && missing.isEmpty(), "Missing overlays: " + missing);
        helper.succeed();
    }

    @GameTest public void outfitRefreshIsSharedByViewers(GameTestHelper helper) {
        var npc = helper.spawn(RDEntityTypes.HUMAN.value(), 2, 2, 2);
        var first = helper.makeMockServerPlayerInLevel();
        var second = helper.makeMockServerPlayerInLevel();
        // Exercise the player overlay without asking a remote skin service for a signature.
        var overlay = new PlayerPolymerEntity() {
            int refreshes;
            @Override public LivingEntity getEntity() { return npc; }
            @Override public Property getSkin() { return npc.getSkin(); }
            @Override public void sendRefreshPacket() { refreshes++; }
        };
        try {
            npc.setVariant(0);
            overlay.onCreated();
            var profiles = new ArrayList<Packet<?>>();
            overlay.onBeforeSpawnPacket(first, profiles::add);
            overlay.onBeforeSpawnPacket(second, profiles::add);
            helper.assertTrue(profiles.size() == 2, "initial profile for both viewers");
            overlay.onEntityTrackerTick(Set.of(first.connection, second.connection));
            helper.assertTrue(overlay.refreshes == 0, "stable skin");
            npc.setVariant(1);
            overlay.onEntityTrackerTick(Set.of(first.connection, second.connection));
            overlay.onEntityTrackerTick(Set.of(second.connection));
            helper.assertTrue(overlay.refreshes == 1, "one refresh for both viewers");
        } finally {
            PolymerEntityHelper.releasePlayerElement(npc);
            first.discard();
            second.discard();
        }
        helper.succeed();
    }

    @GameTest public void residentOutfitsSurviveVanillaMetadata(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        try {
            var moon = helper.spawn(RDEntityTypes.LUNARIAN.value(), 2, 2, 2);
            for (var job : Lunarian.Profession.values()) {
                moon.station(job, moon.blockPosition(), 3, 0);
                checkSkin(helper, player, moon, "entity/lunarian/" + job.key() + "_3");
            }
            var oni = helper.spawn(RDEntityTypes.OLD_CAPITAL_RESIDENT.value(), 3, 2, 3);
            oni.setKimono(0);
            checkSkin(helper, player, oni, "entity/old_capital/kimono_01");
            oni.setKimono(15);
            checkSkin(helper, player, oni, "entity/old_capital/kimono_16");
            var human = helper.spawn(RDEntityTypes.HUMAN.value(), 4, 2, 4);
            human.setVariant(2);
            checkSkin(helper, player, human, "entity/player/skin/human_03");
            var merchant = helper.spawn(RDEntityTypes.MOONBOW_MERCHANT.value(), 4, 2, 2);
            var outfits = new HashSet<String>();
            for (var stall : MoonbowShop.Stall.values()) {
                for (boolean bookseller : List.of(false, true)) {
                    merchant.bind(stall, merchant.blockPosition(), Direction.EAST, bookseller);
                    String path = merchant.getSkinType().getTexture().getPath();
                    helper.assertTrue(outfits.add(path), "distinct merchant outfit " + path);
                    checkSkin(helper, player, merchant, path);
                }
            }
            var walker = helper.spawn(RDEntityTypes.HEAVEN_DWELLER.value(), 3, 2, 4);
            checkSkin(helper, player, walker, walker.site().texture.getPath());
        } finally {
            player.discard();
        }
        helper.succeed();
    }

    @GameTest public void heavenFaunaUseAnimatedDisplays(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        try {
            for (var species : HeavenSpecies.values()) {
                var animal = helper.spawn(RDEntityTypes.HEAVEN_FAUNA.get(species).value(), 2, 2, 2);
                if (species == HeavenSpecies.HARE) animal.setBaby(true);
                var proxy = (HeavenFaunaImpl) PolymerEntity.get(animal);
                proxy.onCreated();
                var holder = proxy.getHolder();
                helper.assertTrue(proxy.getPolymerEntityType(null) == EntityType.BLOCK_DISPLAY
                        && holder.getElements().stream().anyMatch(ItemDisplayElement.class::isInstance),
                        "missing display bones for " + species);
                for (var clip : HeavenFauna.Clip.values()) {
                    var motion = holder.getModel().animations().get(clip.name);
                    helper.assertTrue(motion != null && motion.frames().length > 1, species + " " + clip.name);
                }
                helper.assertTrue(holder.getAnimator().isPlaying(animal.clip().name), "initial pose " + species);
                var data = initialData(helper, player, animal);
                helper.assertTrue(data.stream().anyMatch(entry -> entry.id() == DisplayEntityData.WIDTH.id()
                        && Float.valueOf(animal.getBbWidth()).equals(entry.value())), "display bounds " + species);
                if (species == HeavenSpecies.HARE) {
                    helper.assertTrue(holder.getScale() == .5F, "baby hare");
                    animal.setBaby(false);
                    proxy.onTick();
                    helper.assertTrue(holder.getScale() == 1F, "grown hare");
                }
                animal.discard();
                helper.assertTrue(!TickHolderEntity.ELEMENT_BINDS.containsKey(animal)
                        && !TickHolderEntity.LIST.contains(proxy), "release " + species);
            }
        } finally {
            player.discard();
        }
        helper.succeed();
    }

    @GameTest public void vanillaItemDetailsDoNotRequireShift(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        try {
            var items = new ArrayList<>(AccessoryCreativeTab.getItems());
            RDBlocks.REDSTONE_DEVICES.forEach(device -> items.add(device.asItem()));
            items.add(WingAccessory.BLANK.asItem());
            items.add(RDItems.KOGASA_UMBRELLA.asItem());
            PacketContext.runWithContext(player.connection, () -> {
                // GameTest calls placeNewPlayer directly, skipping Fabric's login context setup.
                var context = PacketContext.orElseThrow();
                context.set(PacketContextImpl.REGISTRY_ACCESS, helper.getLevel().registryAccess());
                context.set(PacketContextImpl.SERVER_INSTANCE, helper.getLevel().getServer());
                context.set(PacketContextImpl.GAME_PROFILE, player.getGameProfile());
                for (var item : items) {
                    var expected = InitTooltips.ITEM_DESCRIPTION_FOR_DETAIL_RENDER_DATA.get(item);
                    helper.assertTrue(expected != null && !expected.isEmpty(), "details registered for " + item);
                    var stack = PolymerItemUtils.getPolymerItemStack(item.getDefaultInstance(),
                            context, helper.getLevel().registryAccess());
                    var lore = stack.get(DataComponents.LORE);
                    helper.assertTrue(lore != null && stack.getItem() != item, "vanilla lore for " + item);
                    var keys = new ArrayList<String>();
                    lore.lines().forEach(line -> collectKeys(line, keys));
                    helper.assertTrue(!keys.contains(InitTooltips.DETAIL_HINT)
                            && keys.stream().filter(expected::contains).toList().equals(expected),
                            "ordered details for " + item + ": " + keys);
                }
            });
        } finally {
            player.discard();
        }
        helper.succeed();
    }

    private static void collectKeys(Component line, List<String> keys) {
        if (line.getContents() instanceof TranslatableContents text) keys.add(text.getKey());
        line.getSiblings().forEach(child -> collectKeys(child, keys));
    }

    private static void checkSkin(GameTestHelper helper, ServerPlayer player, Entity entity, String expected) {
        var overlay = PolymerEntity.get(entity);
        helper.assertTrue(overlay.getPolymerEntityType(null) == EntityType.MANNEQUIN, expected);
        var profile = initialData(helper, player, entity).stream().map(SynchedEntityData.DataValue::value)
                .filter(ResolvableProfile.class::isInstance).map(ResolvableProfile.class::cast).findFirst().orElseThrow();
        helper.assertTrue(profile.skinPatch().body().orElseThrow().texturePath().equals(
                ReverieDreams.id("textures/" + expected + ".png")), "vanilla profile " + expected);
    }

    private static List<SynchedEntityData.DataValue<?>> initialData(GameTestHelper helper, ServerPlayer player, Entity entity) {
        PolymerEntity.get(entity).onBeforeSpawnPacket(player, packet -> {});
        var values = entity.getEntityData().getNonDefaultValues();
        var packet = new ClientboundSetEntityDataPacket(entity.getId(), values == null ? List.of() : values);
        ((PossiblyInitialPacket) (Object) packet).polymer$setInitial();
        EntityAttachedPacket.set(packet, entity);
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        try {
            PacketContext.runWithContext(player.connection, () -> ClientboundSetEntityDataPacket.STREAM_CODEC.encode(buffer, packet));
            return ClientboundSetEntityDataPacket.STREAM_CODEC.decode(buffer).packedItems();
        } finally {
            buffer.release();
        }
    }

    @GameTest public void lunarDutyChangesAndCocoon(GameTestHelper helper) {
        var rabbit = helper.spawn(RDEntityTypes.LUNAR_RABBIT.value(), 3, 2, 3);
        var proxy = (RabbitUnitImpl) PolymerEntity.get(rabbit);
        proxy.onCreated();
        for (var duty : LunarRabbit.Duty.values()) {
            rabbit.station(duty, rabbit.blockPosition(), 0);
            proxy.onTick();
            helper.assertTrue(proxy.getHolder() != null && (rabbit.outfit() < 0) == duty.armed(), duty.key());
        }
        var pig = helper.spawn(EntityType.PIG, 5, 2, 5);
        helper.assertTrue(DreamCocoonEntity.wrap(helper.getLevel(), pig), "wrap");
        var shell = (DreamCocoonEntity) pig.getVehicle();
        var overlay = PolymerEntity.get(shell);
        helper.assertTrue(overlay.getPolymerEntityType(null) == EntityType.INTERACTION, "pickable shell");
        var data = new ArrayList<SynchedEntityData.DataValue<?>>();
        overlay.modifyRawTrackedData(data, null, true);
        helper.assertTrue(data.contains(SynchedEntityData.DataValue.create(InteractionEntityData.WIDTH, shell.getBbWidth()))
                && data.contains(SynchedEntityData.DataValue.create(InteractionEntityData.HEIGHT, shell.getBbHeight())), "shell size");
        shell.hurtServer(helper.getLevel(), shell.damageSources().generic(), 8);
        helper.assertTrue(shell.isRemoved() && !pig.isPassenger(), "shell releases target");
        helper.succeed();
    }

    @GameTest public void kappaProfessionAndStyle(GameTestHelper helper) {
        var kappa = helper.spawn(RDEntityTypes.KAPPA.value(), 2, 2, 2);
        var proxy = (KappaImpl) PolymerEntity.get(kappa);
        proxy.onCreated();
        for (var job : KappaProfession.values()) {
            for (int style = 0; style < 4; style++) {
                var previous = proxy.getHolder();
                kappa.station(job, kappa.blockPosition(), style);
                proxy.onTick();
                var holder = proxy.getHolder();
                var model = holder.getModel();
                String name = job.model(style);
                helper.assertTrue(model == PolymerEntityHelper.getKappaModel(name), name);
                helper.assertTrue(previous == holder || previous.getAttachment() == null, "retired " + name);
                for (String clip : List.of("idle", "walk", "swim", "rest", "extend")) {
                    var animation = model.animations().get("animation." + clip);
                    helper.assertTrue(animation != null && animation.frames().length > 1, name + " " + clip);
                }
            }
        }
        kappa.station(KappaProfession.OPTICAL, kappa.blockPosition(), 0);
        proxy.onTick();
        var parts = proxy.getHolder().getElements().stream().filter(ItemDisplayElement.class::isInstance)
                .map(ItemDisplayElement.class::cast).toList();
        kappa.setInvisible(true);
        proxy.onTick();
        helper.assertTrue(!parts.isEmpty() && parts.stream().allMatch(part -> part.getItem().isEmpty()), "optical cloak");
        kappa.setInvisible(false);
        proxy.onTick();
        helper.assertTrue(parts.stream().anyMatch(part -> !part.getItem().isEmpty()), "optical reveal");
        kappa.station(KappaProfession.ENGINEER, kappa.blockPosition(), 1);
        kappa.swinging = true;
        proxy.onTick();
        helper.assertTrue(proxy.getHolder().getAnimator().isPlaying("animation.extend"), "engineer arm");
        kappa.swinging = false;
        kappa.setDeltaMovement(.1, 0, 0);
        proxy.onTick();
        helper.assertTrue(proxy.getHolder().getAnimator().isPlaying("animation.walk"), "resume walk");
        kappa.discard();
        helper.assertTrue(!TickHolderEntity.ELEMENT_BINDS.containsKey(kappa) && !TickHolderEntity.LIST.contains(proxy), "release");
        helper.succeed();
    }

    @GameTest public void ropewayCabinAndSeats(GameTestHelper helper) {
        var cabin = helper.spawn(RDEntityTypes.ROPEWAY_CABIN.value(), 3, 2, 3);
        var proxy = (RopewayCabinImpl) PolymerEntity.get(cabin);
        var origin = cabin.blockPosition();
        var path = RopewayPath.custom(List.of(origin, origin.east(16).above(3), origin.east(32).south(8)));
        var riders = new ArrayList<ServerPlayer>();
        try {
            RopewayTestRide.align(cabin, path, 0, true);
            proxy.onCreated();
            proxy.onCreated();
            helper.assertTrue(proxy.getPolymerEntityType(null) == EntityType.INTERACTION, "clickable cabin");
            var seats = proxy.getElements().stream().filter(BlockDisplayElement.class::isInstance)
                    .map(BlockDisplayElement.class::cast).toList();
            var displays = proxy.getElements().stream().filter(ItemDisplayElement.class::isInstance)
                    .map(ItemDisplayElement.class::cast).toList();
            helper.assertTrue(seats.size() == RopewayCabin.CAPACITY && displays.size() == 6, "single set of cabin parts");
            helper.assertTrue(ReverieDreams.id("ropeway/body_teal").equals(
                    displays.getFirst().getItem().get(DataComponents.ITEM_MODEL)), "custom line livery");
            for (int seat : List.of(3, 0, 2, 1)) {
                var player = helper.makeMockServerPlayerInLevel();
                riders.add(player);
                player.setGameMode(GameType.SURVIVAL);
                player.setPos(cabin.position());
                helper.assertTrue(RopewayTestRide.board(cabin, player, seat), "board seat " + seat);
            }
            var data = initialData(helper, riders.getFirst(), cabin);
            helper.assertTrue(data.contains(SynchedEntityData.DataValue.create(InteractionEntityData.WIDTH, cabin.getBbWidth()))
                    && data.contains(SynchedEntityData.DataValue.create(InteractionEntityData.HEIGHT, cabin.getBbHeight()))
                    && data.stream().allMatch(v -> v.id() <= InteractionEntityData.RESPONSE.id()), "vanilla hitbox only");
            helper.assertTrue(new ClientboundSetPassengersPacket(cabin).getPassengers().length == 0
                    && cabin.getPassengers().size() == 4, "direct packet cannot mount riders at the hull center");
            RopewayTestRide.align(cabin, path, 1, false);
            proxy.tick();
            var packets = new ArrayList<Packet<?>>();
            proxy.startWatchingExtraPackets(riders.getFirst().connection, packets::add);
            helper.assertTrue(packets.size() == 4, "late viewer gets all four seat bindings");
            for (var player : riders) {
                int index = cabin.seatOf(player);
                var seat = seats.get(index);
                var mount = (ClientboundSetPassengersPacket) packets.get(index);
                helper.assertTrue(mount.getVehicle() == seat.getEntityId() && mount.getPassengers().length == 1
                        && mount.getPassengers()[0] == player.getId(), "seat identity " + index);
                var feet = seat.getCurrentPos().subtract(player.getVehicleAttachmentPoint(cabin));
                helper.assertTrue(feet.distanceTo(player.position()) < .001, "seat offset after motion " + index);
            }
            checkStandingRiders(helper, cabin, proxy, path, riders.getFirst(), riders.getLast());
            riders.getFirst().stopRiding();
            proxy.tick();
            packets.clear();
            proxy.startWatchingExtraPackets(riders.getLast().connection, packets::add);
            helper.assertTrue(packets.size() == 3, "released passenger removed");
        } finally {
            for (var rider : riders) {
                rider.stopRiding();
                rider.discard();
            }
            cabin.discard();
        }
        helper.assertTrue(proxy.getAttachment() == null && proxy.getWatchingPlayers().isEmpty(), "cabin released");
        helper.succeed();
    }

    private static void checkStandingRiders(GameTestHelper helper, RopewayCabin cabin, RopewayCabinImpl proxy,
                                            RopewayPath path, ServerPlayer first, ServerPlayer second) {
        int firstSeat = cabin.seatOf(first), secondSeat = cabin.seatOf(second);
        var a = (RopewayWalk.Connection) first.connection;
        var b = (RopewayWalk.Connection) second.connection;
        proxy.startWatching(first);
        proxy.startWatching(second);
        try {
            helper.assertTrue(RopewayTestRide.stand(cabin, first) && RopewayTestRide.stand(cabin, second),
                    "two riders can stand together");
            var otherWalk = b.reverie$getWalk();
            helper.assertTrue(cabin.hasStandingPlace(first) && cabin.hasStandingPlace(second)
                    && cabin.occupants() == 4 && cabin.getPassengers().size() == 2
                    && a.reverie$getWalk() != null && otherWalk != null && a.reverie$getWalk() != otherWalk,
                    "standing reserves seats and keeps independent connections");
            helper.assertTrue(!RopewayTestRide.board(cabin, first, secondSeat)
                    && RopewayTestRide.board(cabin, first, firstSeat) && first.getVehicle() == cabin
                    && a.reverie$getWalk() == null && b.reverie$getWalk() == otherWalk,
                    "immediate return to own seat leaves the other floor active");

            // Embedded clients never acknowledge a frame. Exercise the pending-frame bound
            // with short displacements, keeping the mock riders in the test structure.
            for (int frame = 1; frame <= 40; frame++) {
                RopewayTestRide.align(cabin, path, 1 + .01 * frame, false);
            }
            helper.assertTrue(cabin.hasStandingPlace(second) && b.reverie$getWalk() == otherWalk,
                    "the last permitted unacknowledged frame still carries the standing rider");
            RopewayTestRide.align(cabin, path, 1.41, false);
            helper.assertTrue(second.getVehicle() == cabin && cabin.seatOf(second) == secondSeat
                    && b.reverie$getWalk() == null, "stalled rider returns to the reserved seat");

            helper.assertTrue(RopewayTestRide.stand(cabin, first), "stand again after remount");
            proxy.stopWatching(first);
            helper.assertTrue(a.reverie$getWalk() == null, "tracking loss removes the floor");
            RopewayTestRide.align(cabin, path, 1.42, false);
            helper.assertTrue(first.getVehicle() == cabin && cabin.seatOf(first) == firstSeat
                    && cabin.getPassengers().size() == 4, "tracking loss restores only the missing seat");
        } finally {
            proxy.stopWatching(first);
            proxy.stopWatching(second);
        }
    }

    @GameTest public void ropewayFloorPackets(GameTestHelper helper) {
        var floor = new RopewayFloor();
        var origin = new Vec3(40.25, 90.125, -18.375);
        var next = origin.add(.25, -.125, .125);
        var codec = GameProtocols.CLIENTBOUND_TEMPLATE.bind(RegistryFriendlyByteBuf.decorator(helper.getLevel().registryAccess())).codec();
        var packets = new ArrayList<Packet<?>>();
        var viewer = helper.makeMockServerPlayerInLevel();
        try {
            Consumer<Packet<ClientGamePacketListener>> send = packet -> {
                var buffer = Unpooled.buffer();
                try {
                    PacketContext.runWithContext(viewer.connection, () -> codec.encode(buffer, packet));
                    packets.add(codec.decode(buffer));
                    helper.assertTrue(!buffer.isReadable(), "complete floor packet " + packet.type());
                } finally {
                    buffer.release();
                }
            };
            floor.spawn(origin, 0, send);
            helper.assertTrue(packets.size() == 40, "four floor and four ceiling supports");
            var initial = List.copyOf(packets);
            packets.clear();
            floor.move(next, 90, send);
            helper.assertTrue(packets.size() == 16, "only sync eight displays and their shells");
            var ids = new HashSet<Integer>();
            for (int i = 0; i < 8; i++) {
                int start = i * 5;
                var display = (ClientboundAddEntityPacket) initial.get(start);
                var shell = (ClientboundAddEntityPacket) initial.get(start + 1);
                var data = (ClientboundSetEntityDataPacket) initial.get(start + 2);
                var mount = (ClientboundSetPassengersPacket) initial.get(start + 3);
                var seated = (ClientboundEntityPositionSyncPacket) initial.get(start + 4);
                helper.assertTrue(display.getType() == EntityType.BLOCK_DISPLAY && shell.getType() == EntityType.SHULKER
                        && ids.add(display.getId()) && ids.add(shell.getId()), "distinct support pair " + i);
                var hidden = SynchedEntityData.DataValue.create(EntityData.FLAGS, (byte) (1 << EntityData.INVISIBLE_FLAG_INDEX));
                helper.assertTrue(data.id() == shell.getId() && data.packedItems().contains(hidden), "invisible shell " + i);
                helper.assertTrue(mount.getVehicle() == display.getId() && mount.getPassengers().length == 1
                        && mount.getPassengers()[0] == shell.getId(), "display carries shell " + i);
                int quadrant = i % 4;
                double x = quadrant % 2 == 0 ? -.385 : .385;
                double y = i < 4 ? -1 : 2.125;
                double z = quadrant < 2 ? -.510 : .510;
                var expected = origin.add(x, y, z);
                helper.assertTrue(new Vec3(display.getX(), display.getY(), display.getZ()).equals(expected)
                        && seated.id() == shell.getId() && seated.values().position().equals(expected), "mounted position " + i);
                var carrierMove = (ClientboundEntityPositionSyncPacket) packets.get(2 * i);
                var shellMove = (ClientboundEntityPositionSyncPacket) packets.get(2 * i + 1);
                helper.assertTrue(carrierMove.id() == display.getId() && shellMove.id() == shell.getId()
                        && carrierMove.values().equals(shellMove.values())
                        && shellMove.values().position().distanceTo(next.add(-z, y, x)) < 1e-8, "turn and descend " + i);
            }
            packets.clear();
            floor.remove(send);
            helper.assertTrue(packets.size() == 1 && packets.getFirst() instanceof ClientboundRemoveEntitiesPacket remove
                    && remove.getEntityIds().size() == 16 && ids.equals(new HashSet<>(remove.getEntityIds())), "release every support");
        } finally {
            viewer.discard();
        }
        helper.succeed();
    }

    @GameTest public void ropewayCablesAndModels(GameTestHelper helper) {
        var models = RopewayModels.parts();
        helper.assertTrue(models.size() == 9, "two liveries and shared hardware");
        int cubes = 0;
        for (String name : List.of("body_red", "door_red", "step", "trolley")) {
            cubes += models.get(ReverieDreams.id("ropeway/" + name)).model().elements().orElseThrow().size();
        }
        helper.assertTrue(cubes == 96, "all native cabin cuboids");
        models.forEach((id, part) -> {
            helper.assertTrue(part.item().toJson().contains(id.toString()), "item links " + id);
            helper.assertTrue(!part.model().toJson().isBlank(), "model encodes " + id);
        });
        for (int lane = 0; lane < 2; lane++) {
            var path = RopewayPath.of(lane);
            var fixed = new RopewayCables(path);
            var turn = path.cable((path.bendStart() + path.bendEnd()) * .5);
            var guide = fixed.createHolder(ChunkPos.containing(BlockPos.containing(turn)));
            helper.assertTrue(guide.getElements().stream().map(ItemDisplayElement.class::cast)
                    .anyMatch(part -> ReverieDreams.id("ropeway/guide").equals(part.getItem().get(DataComponents.ITEM_MODEL))),
                    "guide on fixed lane " + lane);
            guide.destroy();
        }
        var chunk = helper.getLevel().getChunkAt(helper.absolutePos(new BlockPos(3, 2, 3)));
        var start = new BlockPos(chunk.getPos().getMinBlockX() + 2, helper.absolutePos(BlockPos.ZERO).getY() + 4,
                chunk.getPos().getMinBlockZ() + 2);
        var line = new RopewayCables(RopewayPath.custom(List.of(start, start.east(8), start.east(16).south(3))));
        var holder = line.attach(chunk);
        try {
            helper.assertTrue(holder == line.attach(chunk) && holder.getAttachment() != null, "one holder per chunk");
            var parts = holder.getElements().stream().map(ItemDisplayElement.class::cast)
                    .map(part -> part.getItem().get(DataComponents.ITEM_MODEL)).toList();
            helper.assertTrue(parts.contains(ReverieDreams.id("ropeway/wire"))
                    && parts.contains(ReverieDreams.id("ropeway/saddle")), "cable and saddle on the custom route");
        } finally {
            line.close();
        }
        helper.assertTrue(holder.getAttachment() == null && holder.getWatchingPlayers().isEmpty(), "line removed");
        helper.succeed();
    }

    @GameTest public void landerHullAndPilot(GameTestHelper helper) {
        var lander = helper.spawn(RDEntityTypes.LUNAR_LANDER.value(), 3, 2, 3);
        var proxy = (LunarLanderImpl) PolymerEntity.get(lander);
        var player = helper.makeMockServerPlayerInLevel();
        try {
            proxy.onCreated();
            var data = initialData(helper, player, lander);
            float height = (float) data.stream().filter(v -> v.id() == InteractionEntityData.HEIGHT.id()).findFirst().orElseThrow().value();
            var hull = (InteractionElement) proxy.getElements().getFirst();
            helper.assertTrue(Math.abs(height + hull.getHeight() - lander.getBbHeight()) < .001
                    && hull.getWidth() == lander.getBbWidth(), "full hull");
            helper.assertTrue(((ItemDisplayElement) proxy.getElements().getLast()).getItem().is(RDItems.LUNAR_LANDER.asItem()), "lander model");
            player.setGameMode(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, Items.GUNPOWDER.getDefaultInstance());
            lander.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
            helper.assertTrue(player.getMainHandItem().isEmpty() && !lander.isVehicle(), "fuel once");
            lander.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
            helper.assertTrue(player.getVehicle() == lander && Math.abs(height - player.getVehicleAttachmentPoint(lander).y - .76) < .001, "cockpit");
        } finally {
            player.stopRiding();
            player.discard();
        }
        helper.succeed();
    }

    @GameTest public void kiteUseAndRelease(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        try {
            for (var stack : List.of(RDTenguItems.KITE.createStack(), RDItems.DREAM_SPOOL.createStack())) {
                var out = Items.TRIAL_KEY.getDefaultInstance();
                PolymerItemHelper.requestItemOverlay(stack.getItem()).modifyBasePolymerItemStack(out, stack, null, helper.getLevel().registryAccess());
                helper.assertTrue(out.has(DataComponents.CONSUMABLE), "hold and release " + stack);
            }
            player.setGameMode(GameType.SURVIVAL);
            player.setPos(Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 3, 2))));
            player.setItemInHand(InteractionHand.OFF_HAND, RDTenguItems.KITE.createStack());
            player.startUsingItem(InteractionHand.OFF_HAND);
            var kite = helper.spawn(RDEntityTypes.WASHI_KITE.value(), 2, 4, 2);
            helper.assertTrue(kite.launch(player), "kite launch");
            var proxy = (WashiKiteImpl) PolymerEntity.get(kite);
            proxy.onCreated();
            var packets = new ArrayList<Packet<?>>();
            var spawn = new ClientboundAddEntityPacket(kite, 0, kite.blockPosition());
            proxy.onEntityPacketSent(packets::add, spawn);
            helper.assertTrue(packets.size() == 2 && packets.getFirst() == spawn
                    && packets.getLast() instanceof ClientboundSetEntityLinkPacket link
                    && link.getSourceId() == kite.getId() && link.getDestId() == player.getId(), "spawn before leash");
            var data = initialData(helper, player, kite);
            helper.assertTrue(data.stream().allMatch(v -> v.id() <= EntityData.FROZEN_TICKS.id())
                    && data.contains(SynchedEntityData.DataValue.create(EntityData.FLAGS, (byte) 32)), "hide owner data");
            helper.assertTrue(((ItemDisplayElement) proxy.getElements().getFirst()).getItem().is(RDTenguItems.KITE.asItem()), "kite model");
            player.stopUsingItem();
            kite.tick();
            helper.assertTrue(kite.isRemoved(), "release discards kite");
        } finally {
            player.discard();
        }
        helper.succeed();
    }

    @GameTest public void pairedPlateClickAndSupport(GameTestHelper helper) {
        var world = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        try {
            player.setGameMode(GameType.SURVIVAL);
            var host = helper.absolutePos(new BlockPos(3, 3, 3));
            world.setBlock(host.below(), RDBlocks.DIRT_PATH_SLAB.value().defaultBlockState(), Block.UPDATE_ALL);
            var state = RDBlocks.PLATE.value().defaultBlockState().setValue(PlateBlock.SUPPORT, PlateBlock.Support.PATH);
            world.setBlock(host, state, Block.UPDATE_ALL);
            var plate = (PlateBlockEntity) world.getBlockEntity(host);
            plate.setItem(IngredientStack.of(Items.APPLE.getDefaultInstance()));
            plate.setDrink(IngredientStack.of(Items.MILK_BUCKET.getDefaultInstance()));
            var model = (PlateImpl.Model) BlockBoundAttachment.get(world, host).holder();
            for (var facing : Direction.Plane.HORIZONTAL) {
                world.setBlock(host, world.getBlockState(host).setValue(PlateBlock.FACING, facing), Block.UPDATE_ALL);
                model.updateItem(world.getBlockState(host));
                var right = facing.getCounterClockWise();
                var center = Vec3.atCenterOf(host).add(0, -.5 - 9.0 / 16, 0);
                var expected = center.relative(right, (PlateBlock.CUP_X - 8) / 16);
                helper.assertTrue(model.getCupTarget().getCurrentPos().distanceTo(expected) < 1e-6, "cup " + facing);
            }
            helper.assertTrue(ReverieDreams.id("plated_food/minecraft/apple").equals(model.getItem().getItem().get(DataComponents.ITEM_MODEL)), "apple");
            helper.assertTrue(ReverieDreams.id("plated_drink/minecraft/milk_bucket").equals(model.getDrink().getItem().get(DataComponents.ITEM_MODEL)), "milk");
            var area = model.getCupTarget();
            var cup = area.getCurrentPos();
            player.setPos(cup.x, host.getY() + .8, cup.z);
            player.setXRot(90);
            world.setBlock(host.above(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            area.getInteractionHandler(player).interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO, false);
            helper.assertTrue(!plate.getDrink().isEmpty(), "occluded cup");
            world.setBlock(host.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            var handler = area.getInteractionHandler(player);
            handler.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO, false);
            handler.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO, false);
            helper.assertTrue(plate.getDrink().isEmpty() && !plate.getItem().isEmpty(), "only cup removed");
            helper.assertTrue(model.getCupTarget() == null && model.getDrink().getHolder() == null, "cup display released");
            world.setBlock(host.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            model.updateItem(world.getBlockState(host));
            helper.assertTrue(model.getDishTarget() == null, "raised onto full block");
        } finally {
            player.discard();
        }
        helper.succeed();
    }
}
