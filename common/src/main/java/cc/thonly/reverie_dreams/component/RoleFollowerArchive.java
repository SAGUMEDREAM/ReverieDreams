package cc.thonly.reverie_dreams.component;

import cc.thonly.reverie_dreams.entity.npc.BaseNPCLikeEntity;
import cc.thonly.reverie_dreams.entity.npc.NPCCompanionEntity;
import cc.thonly.reverie_dreams.entity.npc.NPCSimpleEntity;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import org.jetbrains.annotations.Nullable;

@SuppressWarnings("UnusedReturnValue")
public record RoleFollowerArchive(Component name, float maxHealth, CompoundTag nbt) {
    public static final Codec<RoleFollowerArchive> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ComponentSerialization.CODEC.fieldOf("Name").forGetter(RoleFollowerArchive::name),
            Codec.FLOAT.fieldOf("MaxHealth").forGetter(RoleFollowerArchive::maxHealth),
            CompoundTag.CODEC.fieldOf("Nbt").forGetter(RoleFollowerArchive::nbt)
    ).apply(instance, RoleFollowerArchive::new));

    public enum Recovery { RELEASE, REVIVE }

    public boolean restoreFromCard(ServerLevel world, BlockPos pos, Player player, Recovery recovery) {
        if (!isOwnedBy(player)) {
            player.sendSystemMessage(Component.translatable("message.reverie_dreams.role_archive.not_owner"));
            return false;
        }
        BaseNPCLikeEntity restored = restore(world, pos, world.registryAccess(), recovery);
        if (restored == null) return false;
        // Older soul cards without an owner still belong to the player releasing them.
        if (recovery == Recovery.RELEASE && restored.getNPCOwner().isEmpty()) {
            restored.setOwner(player);
        }
        return true;
    }

    public @Nullable BaseNPCLikeEntity respawn(ServerLevel world, BlockPos pos, HolderLookup.Provider registries) {
        return restore(world, pos, registries, Recovery.REVIVE);
    }

    private @Nullable BaseNPCLikeEntity restore(ServerLevel world, BlockPos pos, HolderLookup.Provider registries,
                                               Recovery recovery) {
        if (!world.isInWorldBounds(pos) || !world.isLoaded(pos)) return null;
        NPCSimpleEntity npcLikeEntity = new NPCCompanionEntity(RDEntityTypes.NPC_SIMPLE_ENTITY.value(), world);
        npcLikeEntity.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        npcLikeEntity.setCustomName(this.name);
        npcLikeEntity.setOwner((LivingEntity) null);
        try (ProblemReporter.ScopedCollector logging = new ProblemReporter.ScopedCollector(npcLikeEntity.problemPath(), LogUtils.getLogger())) {
            ValueInput view = TagValueInput.create(logging, registries, this.nbt);
            npcLikeEntity.readAdditionalSaveData(view);
        }
        AttributeMap attributes = npcLikeEntity.getAttributes();
        AttributeInstance attributeInstance = attributes.getInstance(Attributes.MAX_HEALTH);
        if (attributeInstance != null) {
            attributeInstance.setBaseValue(this.maxHealth);
        }
        if (recovery == Recovery.REVIVE) {
            npcLikeEntity.setHealth(npcLikeEntity.getMaxHealth());
        }
        var box = npcLikeEntity.getBoundingBox();
        if (!npcLikeEntity.isAlive() || !world.getWorldBorder().isWithinBounds(box)
                || !world.noBlockCollision(npcLikeEntity, box)) return null;
        return world.addFreshEntity(npcLikeEntity) ? npcLikeEntity : null;
    }

    /**
     * 档案记录的是原主人 UUID；旧档案没有该字段时允许使用，避免旧存档失效。
     */
    public boolean isOwnedBy(Player player) {
        String owner = this.nbt.getStringOr("NPCOwner",
                this.nbt.getStringOr("NpcOwner", this.nbt.getStringOr("Owner", "")));
        return owner.isEmpty() || owner.equalsIgnoreCase(player.getStringUUID());
    }
}
