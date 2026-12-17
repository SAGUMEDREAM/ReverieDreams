package cc.thonly.reverie_dreams.mixin.accessor;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityPersistentStorage;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.function.Consumer;

@Mixin(PersistentEntitySectionManager.class)
public interface ResidentQuestStorageAccessor {
    @Invoker("ensureChunkQueuedForLoad")
    void reverieDreams$loadQuestChunk(long chunk);

    @Invoker("storeChunkSections")
    boolean reverieDreams$storeQuestChunk(long chunk, Consumer<Entity> saved);

    @Accessor("permanentStorage")
    EntityPersistentStorage<Entity> reverieDreams$questStorage();

    @Accessor("sectionStorage")
    EntitySectionStorage<Entity> reverieDreams$questSections();
}
