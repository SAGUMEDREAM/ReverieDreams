package cc.thonly.reverie_dreams.mixin.client;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.LevelEntityGetterAdapter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LevelEntityGetterAdapter.class)
public interface DanmakuCollisionGetterAccessor {
    @Accessor("sectionStorage")
    EntitySectionStorage<Entity> reverieDreams$sections();
}
