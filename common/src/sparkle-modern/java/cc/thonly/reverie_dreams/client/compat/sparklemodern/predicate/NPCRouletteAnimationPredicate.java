package cc.thonly.reverie_dreams.client.compat.sparklemodern.predicate;

import cc.thonly.reverie_dreams.entity.npc.NPCSimpleEntity;
import cc.thonly.reverie_dreams.client.compat.sparklemodern.NPCCapability;
import cc.thonly.reverie_dreams.client.compat.sparklemodern.NPCActionCatalog;
import com.micaftic.morpher.client.animation.IAnimationPredicate;
import com.micaftic.morpher.client.core.HostAnimationAssets.ClipSpec;
import dev.spm.core.scene.CodedLoopMode;
import com.micaftic.morpher.client.core.HostPlayState.Decision;
import com.micaftic.morpher.client.core.HostActionEvent;

import org.jetbrains.annotations.Nullable;

public final class NPCRouletteAnimationPredicate implements IAnimationPredicate<NPCCapability> {
    private int revision = Integer.MIN_VALUE;
    private String action = "";
    private @Nullable ClipSpec clip;

    @Override
    public Decision predicate(HostActionEvent<NPCCapability> event) {
        var animatable = event.getAnimatable();
        if (!(animatable.getEntity() instanceof NPCSimpleEntity npc)
                || !npc.reverie_dreams$getModelId().equals(animatable.getModelId())) {
            return Decision.STOP;
        }
        var controller = event.getController();
        if (revision != npc.getYsmActionRevision()) {
            revision = npc.getYsmActionRevision();
            action = npc.getYsmAction();
            clip = NPCActionCatalog.declaredClip(animatable.getModelAssembly(), action);
            // Cancel playback while keeping the model's registered bone queues.
            controller.clearAnimation();
        }
        if (clip == null) {
            return Decision.STOP;
        }
        float elapsed = Math.max(0L, npc.level().getGameTime() - npc.getYsmActionStart()) + event.getPartialTick();
        if (clip.loopMode() == CodedLoopMode.PLAY_ONCE && elapsed > clip.lengthSeconds() * 20.0 + 1.0) {
            clip = null;
            controller.clearAnimation();
            return Decision.STOP;
        }
        controller.setAnimation(action);
        // NPCActionClock supplies authoritative time at the core sample point, without changing speed.
        return Decision.CONTINUE;
    }
}
