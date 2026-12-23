package cc.thonly.reverie_dreams.neoforge.compat.sparkle;

import cc.thonly.reverie_dreams.entity.npc.BaseNPCLikeEntity;
import com.micaftic.morpher.client.entity.LivingAnimatable;
import com.micaftic.morpher.client.model.ModelAssembly;
import com.micaftic.morpher.geckolib3.core.event.predicate.AnimationEvent;
import com.micaftic.morpher.molang.runtime.Struct;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public abstract class NPCAnimatable extends LivingAnimatable<net.minecraft.world.entity.LivingEntity> {

    public NPCAnimatable(net.minecraft.world.entity.LivingEntity entity) {
        super(entity, !(entity instanceof cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentEntity));
    }

    @Override
    public void registerAnimationControllers() {

    }

    @Override
    public boolean shouldSkipAnimation(AnimationEvent<?> event) {
        return false;
    }

    public @Nullable Struct getServerVarContainer() {
        return null;
    }

    @Override
    public boolean hasCustomTexture() {
        return true;
    }

    @Override
    public @NotNull TexturedModelWrapper buildRenderShape(ModelAssembly modelAssembly, boolean isActive) {
        return new TexturedModelWrapper(
                modelAssembly,
                isActive,
                false,
                true,
                300
        );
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