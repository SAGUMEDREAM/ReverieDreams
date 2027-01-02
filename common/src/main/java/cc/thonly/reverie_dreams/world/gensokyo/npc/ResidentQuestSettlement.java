package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.mixin.accessor.PlayerListSaveInvoker;
import cc.thonly.reverie_dreams.mixin.accessor.ResidentQuestLevelAccessor;
import cc.thonly.reverie_dreams.mixin.accessor.ResidentQuestStorageAccessor;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.Optional;

record ResidentQuestSettlement(UUID id, Identifier quest, ResidentQuestProfile.Stamp stamp, List<ItemStack> slots,
                               GlobalPos origin, Vec3 position, List<Drop> drops, List<ResidentQuest.Reward> gains,
                               Optional<UUID> merchant) {
    static final String DROP_TAG = "reverie_quest_delivery/";
    static final Codec<ResidentQuestSettlement> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(ResidentQuestSettlement::id),
            Identifier.CODEC.fieldOf("quest").forGetter(ResidentQuestSettlement::quest),
            ResidentQuestProfile.Stamp.CODEC.fieldOf("stamp").forGetter(ResidentQuestSettlement::stamp),
            ItemStack.OPTIONAL_CODEC.listOf(1, 64).fieldOf("slots").forGetter(ResidentQuestSettlement::slots),
            GlobalPos.CODEC.fieldOf("origin").forGetter(ResidentQuestSettlement::origin),
            Vec3.CODEC.fieldOf("position").forGetter(ResidentQuestSettlement::position),
            Drop.CODEC.listOf(0, 1024).fieldOf("drops").forGetter(ResidentQuestSettlement::drops),
            ResidentQuest.Reward.CODEC.listOf(0, 16).fieldOf("gains").forGetter(ResidentQuestSettlement::gains),
            UUIDUtil.STRING_CODEC.optionalFieldOf("merchant").forGetter(ResidentQuestSettlement::merchant)
    ).apply(instance, ResidentQuestSettlement::new));

    record Drop(UUID id, ItemStack stack) {
        static final Codec<Drop> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(Drop::id),
                ItemStack.CODEC.fieldOf("stack").forGetter(Drop::stack)
        ).apply(instance, Drop::new));
    }

    static ResidentQuestSettlement plan(ServerPlayer player, Identifier id, ResidentQuest quest, ResidentQuestProfile.Stamp stamp) {
        var inventory = player.getInventory();
        var slots = new ArrayList<ItemStack>();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) slots.add(inventory.getItem(slot).copy());
        for (var cost : quest.costs()) {
            int left = cost.amount();
            var item = BuiltInRegistries.ITEM.getValue(cost.item());
            for (int slot = 0; slot < 36 && left > 0; slot++) {
                var stack = slots.get(slot);
                if (!stack.is(item)) continue;
                int take = Math.min(left, stack.getCount());
                stack.shrink(take);
                left -= take;
            }
            if (left > 0) throw new IllegalStateException("Missing turn-in materials");
        }
        var drops = new ArrayList<Drop>();
        var gains = new ArrayList<ResidentQuest.Reward>();
        for (var reward : quest.rewards()) {
            var item = BuiltInRegistries.ITEM.getValue(reward.item());
            var remaining = new ItemStack(item, reward.amount());
            for (int slot = 0; slot < 36 && !remaining.isEmpty(); slot++) {
                var stack = slots.get(slot);
                if (!ItemStack.isSameItemSameComponents(stack, remaining)) continue;
                int add = Math.min(remaining.getCount(), Math.max(0, stack.getMaxStackSize() - stack.getCount()));
                stack.grow(add);
                remaining.shrink(add);
            }
            for (int slot = 0; slot < 36 && !remaining.isEmpty(); slot++) {
                if (slots.get(slot).isEmpty()) slots.set(slot, remaining.split(remaining.getMaxStackSize()));
            }
            int inserted = reward.amount() - remaining.getCount();
            if (inserted > 0) gains.add(new ResidentQuest.Reward(reward.item(), inserted));
            while (!remaining.isEmpty()) drops.add(new Drop(UUID.randomUUID(), remaining.split(remaining.getMaxStackSize())));
        }
        if (drops.size() > 1024) throw new IllegalArgumentException("Too many overflow reward stacks");
        return new ResidentQuestSettlement(UUID.randomUUID(), id, stamp, List.copyOf(slots),
                GlobalPos.of(player.level().dimension(), player.blockPosition()), player.position(), List.copyOf(drops), List.copyOf(gains), Optional.empty());
    }

    ResidentQuestSettlement atMerchant(UUID resident) {
        return new ResidentQuestSettlement(id, quest, stamp, slots, origin, position, drops, gains, Optional.of(resident));
    }

    /** Freeze one exact selected stack in the existing durable inventory-delivery transaction. */
    ResidentQuestSettlement consumingSlot(int slot, ItemStack expected) {
        if (slot < 0 || slot >= 36 || expected.isEmpty()) throw new IllegalArgumentException("Invalid gift slot");
        var stack = slots.get(slot);
        if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, expected))
            throw new IllegalStateException("Gift changed before settlement");
        var changed = new ArrayList<>(slots);
        var remaining = stack.copy(); remaining.shrink(1); changed.set(slot, remaining);
        return new ResidentQuestSettlement(id, quest, stamp, List.copyOf(changed), origin, position, drops, gains, merchant);
    }

    boolean deliver(ServerPlayer player) throws IOException {
        var receipt = (ResidentQuestReceipt) player;
        if (!receipt.reverieDreams$questReceipt().equals(id.toString())) {
            if (slots.size() != player.getInventory().getContainerSize()) throw new IOException("Inventory layout changed during quest settlement");
            for (int slot = 0; slot < slots.size(); slot++) player.getInventory().setItem(slot, slots.get(slot).copy());
            receipt.reverieDreams$questReceipt(id.toString());
        }
        if (!savePlayer(player, id.toString())) throw new IOException("Could not verify inventory delivery receipt");
        if (drops.isEmpty()) return true;
        var level = player.level().getServer().getLevel(origin.dimension());
        if (level == null) throw new IOException("Missing reward dimension " + origin.dimension());
        var chunk = ChunkPos.containing(origin.pos());
        level.getChunk(chunk.x(), chunk.z());
        var manager = ((ResidentQuestLevelAccessor) level).reverieDreams$questEntityManager();
        var storage = (ResidentQuestStorageAccessor) manager;
        // A freshly loaded block chunk need not have entered entity visibility yet.
        storage.reverieDreams$loadQuestChunk(chunk.pack());
        storage.reverieDreams$questStorage().flush(true);
        manager.processPendingLoads();
        if (!level.areEntitiesLoaded(chunk.pack())) return false;
        for (var drop : drops) {
            var existing = findDrop(level, chunk, drop.id());
            if (existing != null) continue;
            var entity = new ItemEntity(level, position.x, position.y, position.z, drop.stack().copy(), 0, 0, 0);
            entity.setUUID(drop.id());
            entity.addTag(DROP_TAG + player.getUUID() + "/" + id);
            entity.setInvulnerable(true);
            entity.setNeverPickUp();
            entity.setUnlimitedLifetime();
            if (!level.addFreshEntity(entity)) throw new IOException("Could not spawn quest reward " + drop.id());
        }
        if (!storage.reverieDreams$storeQuestChunk(chunk.pack(), entity -> {})) return false;
        var entityStorage = storage.reverieDreams$questStorage();
        entityStorage.flush(true);
        var readback = entityStorage.loadEntities(chunk);
        // Entity deserialization uses the server executor; flush drains that queue before joining.
        entityStorage.flush(true);
        var persisted = new HashMap<UUID, ItemEntity>();
        readback.join().getEntities().forEach(entity -> {
            if (entity instanceof ItemEntity item) persisted.put(item.getUUID(), item);
        });
        for (var drop : drops) {
            var entity = persisted.get(drop.id());
            if (entity == null || !ItemStack.matches(entity.getItem(), drop.stack())
                    || !entity.entityTags().contains(DROP_TAG + player.getUUID() + "/" + id)) {
                throw new IOException("Could not verify durable quest reward " + drop.id());
            }
        }
        return true;
    }

    static Entity findDrop(ServerLevel level, ChunkPos chunk, UUID id) {
        var manager = ((ResidentQuestLevelAccessor) level).reverieDreams$questEntityManager();
        // Hidden sections are loaded before player tracking exposes them through ServerLevel.getEntity.
        return ((ResidentQuestStorageAccessor) manager).reverieDreams$questSections().getExistingSectionsInChunk(chunk.pack())
                .flatMap(EntitySection::getEntities)
                .filter(entity -> entity.getUUID().equals(id)).findFirst().orElse(null);
    }

    static boolean savePlayer(ServerPlayer player, String expectedReceipt) throws IOException {
        return savePlayer(player, ResidentQuestReceipt.KEY, expectedReceipt);
    }

    static boolean savePlayer(ServerPlayer player, String key, String expectedReceipt) throws IOException {
        ((PlayerListSaveInvoker) player.level().getServer().getPlayerList()).reverie_dreams$savePlayer(player);
        var path = player.level().getServer().getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(player.getStringUUID() + ".dat");
        return NbtIo.readCompressed(path, NbtAccounter.unlimitedHeap()).getStringOr(key, "")
                .equals(expectedReceipt);
    }

    static boolean locked(ItemEntity entity) {
        return entity.entityTags().stream().anyMatch(tag -> tag.startsWith(DROP_TAG));
    }

    static void release(ItemEntity entity) {
        if (entity.level().isClientSide()) return;
        var delivery = entity.entityTags().stream().filter(tag -> tag.startsWith(DROP_TAG)).findFirst();
        if (delivery.isEmpty()) return;
        String[] ids = delivery.get().substring(DROP_TAG.length()).split("/");
        if (ids.length != 2) return;
        try {
            if (ResidentPrototype.pendingReward(entity.level().getServer(), UUID.fromString(ids[0]), UUID.fromString(ids[1]))) return;
            entity.removeTag(delivery.get());
            entity.setInvulnerable(false);
            entity.setDefaultPickUpDelay();
            entity.setExtendedLifetime();
        } catch (IllegalArgumentException ignored) {
            // Preserve a malformed recovery tag for diagnosis instead of duplicating its delivery.
        }
    }
}
