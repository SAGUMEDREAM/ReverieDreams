package cc.thonly.reverie_dreams.mixin.accessor;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerLevel.class)
public interface ResidentQuestLevelAccessor {
    @Accessor("entityManager")
    PersistentEntitySectionManager<Entity> reverieDreams$questEntityManager();
}
