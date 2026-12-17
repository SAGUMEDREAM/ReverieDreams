package cc.thonly.reverie_dreams.polymer.entity;

import cc.thonly.reverie_dreams.polymer.entity.bridge.PlayerPolymerEntity;
import cc.thonly.reverie_dreams.polymer.helper.PolymerEntityHelper;
import cc.thonly.reverie_dreams.entity.npc.AbstractNPCEntity;
import com.mojang.authlib.properties.Property;
import net.minecraft.world.entity.LivingEntity;

public record RoleImpl(AbstractNPCEntity source) implements PlayerPolymerEntity {

    public RoleImpl {
        if (!source.level().isClientSide()) {
            PolymerEntityHelper.addEntityHolderModel(this, source);
        }
    }

    @Override
    public LivingEntity getEntity() {
        return this.source;
    }

    @Override
    public Property getSkin() {
        return this.source.getSkin();
    }
}
