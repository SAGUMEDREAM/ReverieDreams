package cc.thonly.reverie_dreams.client.compat.sparklemodern;
import cc.thonly.reverie_dreams.entity.npc.BaseNPCLikeEntity;
public final class NPCCapability extends NPCAnimatable {
    public NPCCapability(net.minecraft.world.entity.LivingEntity entity) { super(entity); }
    @Override public void registerAnimationControllers() {
        var assembly = getModelAssembly();
        if (assembly != null) NPCPlayerAnimationController.register(this, assembly);
    }
}
