package cc.thonly.reverie_dreams.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;
import java.util.List;
import java.util.Set;

/** Avoid touching any version of spm-core used by the classic provider. */
public final class RDOptionalCoreMixinPlugin implements IMixinConfigPlugin {
    @Override public boolean shouldApplyMixin(String target, String mixin) {
        boolean optionalTarget = mixin.endsWith(".HagoromoElytraMixin") || mixin.endsWith(".SparkleLunarGunMixin")
                || mixin.endsWith(".SparkleLunarItemMixin") || mixin.endsWith(".SparkleWingMixin");
        if (!optionalTarget && !mixin.endsWith(".SparkleActionClockMixin")) return true;
        try {
            return MixinService.getService().getBytecodeProvider()
                    .getClassNode(optionalTarget ? target : "com.micaftic.morpher.client.core.HostAnimatable") != null;
        } catch (Exception e) {
            return false;
        }
    }
    @Override public void onLoad(String name) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> own, Set<String> others) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
