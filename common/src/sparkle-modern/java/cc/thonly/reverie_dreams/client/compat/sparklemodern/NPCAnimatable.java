package cc.thonly.reverie_dreams.client.compat.sparklemodern;
import cc.thonly.reverie_dreams.entity.npc.BaseNPCLikeEntity;
import com.micaftic.morpher.client.entity.LivingAnimatable;
import com.micaftic.morpher.client.model.ModelAssembly;
import com.micaftic.morpher.client.core.HostActionEvent;
public abstract class NPCAnimatable extends LivingAnimatable<net.minecraft.world.entity.LivingEntity> {
    protected NPCAnimatable(net.minecraft.world.entity.LivingEntity entity) { super(entity, false); }
    @Override public boolean shouldSkipAnimation(HostActionEvent<?> event) { return false; }
    @Override public boolean hasCustomTexture() { return true; }
    @Override public HostActionEvent<?> processAnimationImpl(float partialTick, int capturedTickCount, boolean firstPerson) {
        String action = "";
        double elapsed = 0;
        if (getEntity() instanceof cc.thonly.reverie_dreams.entity.npc.NPCSimpleEntity companion) {
            action = companion.getYsmAction();
            var library = resolveAnimationLibrary();
            if (!action.isEmpty() && library != null && !library.hasClip(action)) {
                var clip = getAnimation(action);
                if (clip != null && library.hasClip(clip.name())) action = clip.name();
            }
            elapsed = (Math.max(0L, companion.level().getGameTime() - companion.getYsmActionStart()) + partialTick) / 20.0;
        }
        try (var clock = cc.thonly.reverie_dreams.client.compat.ysm.NPCActionClock.open(action, elapsed)) {
            return super.processAnimationImpl(partialTick, capturedTickCount, firstPerson);
        }
    }
    @Override public TexturedModelWrapper buildRenderShape(ModelAssembly assembly, boolean active) {
        return new TexturedModelWrapper(assembly, active, false, true, 300);
    }
    @Override protected void refreshModel() {
        if (!(getEntity() instanceof cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentEntity resident)) {
            super.refreshModel();
            return;
        }
        ModelAssembly assembly = (ModelAssembly) cc.thonly.reverie_dreams.client.renderer.entity.NPCModelRendering.resourceModel(resident.ysmModel());
        if (assembly == null) {
            if (modelAssembly != null) clearModel();
            return;
        }
        if (modelAssembly != assembly) {
            clearModel();
            modelAssembly = assembly;
            loaded = false;
            renderShape = buildRenderShape(assembly, false);
            onModelLoaded(assembly);
            initAnimationControllers(getAnimationProcessor(), assembly.getExpressionCache().getEvents());
        }
    }

}
