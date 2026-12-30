package cc.thonly.reverie_dreams.polymer;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.entity.PlateBlockEntity;
import cc.thonly.reverie_dreams.block.kitchen.PlateBlock;
import cc.thonly.reverie_dreams.entity.KappaProfession;
import cc.thonly.reverie_dreams.entity.LunarRabbit;
import cc.thonly.reverie_dreams.entity.Lunarian;
import cc.thonly.reverie_dreams.entity.misc.DreamCocoonEntity;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.polymer.block.PlateImpl;
import cc.thonly.reverie_dreams.polymer.entity.KappaImpl;
import cc.thonly.reverie_dreams.polymer.entity.LunarLanderImpl;
import cc.thonly.reverie_dreams.polymer.entity.RabbitUnitImpl;
import cc.thonly.reverie_dreams.polymer.entity.WashiKiteImpl;
import cc.thonly.reverie_dreams.polymer.entity.bridge.PlayerPolymerEntity;
import cc.thonly.reverie_dreams.polymer.entity.bridge.TickHolderEntity;
import cc.thonly.reverie_dreams.polymer.helper.PolymerEntityHelper;
import cc.thonly.reverie_dreams.polymer.helper.PolymerItemHelper;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;
import eu.pb4.polymer.core.api.entity.PolymerEntity;
import eu.pb4.polymer.core.api.utils.PolymerSyncedObject;
import eu.pb4.polymer.core.impl.interfaces.EntityAttachedPacket;
import eu.pb4.polymer.core.impl.interfaces.PossiblyInitialPacket;
import eu.pb4.polymer.virtualentity.api.attachment.BlockBoundAttachment;
import eu.pb4.polymer.virtualentity.api.data.EntityData;
import eu.pb4.polymer.virtualentity.api.data.InteractionEntityData;
import eu.pb4.polymer.virtualentity.api.elements.InteractionElement;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityLinkPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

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
            @Override public net.minecraft.world.entity.LivingEntity getEntity() { return npc; }
            @Override public com.mojang.authlib.properties.Property getSkin() { throw new AssertionError(); }
            @Override public void sendRefreshPacket() { refreshes++; }
        };
        try {
            npc.setVariant(0);
            overlay.onCreated();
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
        } finally {
            player.discard();
        }
        helper.succeed();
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
