package cc.thonly.reverie_dreams.neoforge.compat.sparkle;

import cc.thonly.reverie_dreams.client.renderer.entity.NPCModelRendering;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentEntity;
import com.micaftic.morpher.client.entity.LivingAnimatable;
import com.micaftic.morpher.client.model.ModelAssembly;
import com.micaftic.morpher.geckolib3.core.event.predicate.AnimationEvent;
import com.micaftic.morpher.molang.runtime.Struct;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public abstract class NPCAnimatable extends LivingAnimatable<LivingEntity> {

    public NPCAnimatable(LivingEntity entity) {
        super(entity, !(entity instanceof ResidentEntity));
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
        if (!(getEntity() instanceof ResidentEntity resident)) {
            super.refreshModel();
            return;
        }
        ModelAssembly assembly = (ModelAssembly) NPCModelRendering.resourceModel(resident.ysmModel());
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