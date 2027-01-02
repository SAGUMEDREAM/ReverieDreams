package cc.thonly.reverie_dreams.client.compat.sparklemodern;
import net.minecraft.world.entity.LivingEntity;
public final class NPCCapability extends NPCAnimatable {
    public NPCCapability(LivingEntity entity) { super(entity); }
    @Override public void registerAnimationControllers() {
        var assembly = getModelAssembly();
        if (assembly != null) NPCPlayerAnimationController.register(this, assembly);
    }
}
