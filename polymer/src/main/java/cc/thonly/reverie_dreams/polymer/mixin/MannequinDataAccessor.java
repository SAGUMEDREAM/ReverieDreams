package cc.thonly.reverie_dreams.polymer.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.component.ResolvableProfile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Optional;

@Mixin(Mannequin.class)
public interface MannequinDataAccessor {
    @Accessor("DATA_PROFILE")
    static EntityDataAccessor<ResolvableProfile> profile() { throw new AssertionError(); }

    @Accessor("DATA_DESCRIPTION")
    static EntityDataAccessor<Optional<Component>> description() { throw new AssertionError(); }
}
