package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.FallingLeavesParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FallingLeavesParticle.TintedLeavesProvider.class)
abstract class MapleBreezeMixin {
    // The vanilla leaf factory ignores packet velocity. Only our directed gusts opt in.
    @Inject(method = "createParticle(Lnet/minecraft/core/particles/ColorParticleOption;Lnet/minecraft/client/multiplayer/ClientLevel;DDDDDDLnet/minecraft/util/RandomSource;)Lnet/minecraft/client/particle/Particle;",
            at = @At("RETURN"))
    private void reverieDreams$carryLeaf(ColorParticleOption color, ClientLevel world, double x, double y, double z,
            double dx, double dy, double dz, RandomSource rng, CallbackInfoReturnable<Particle> cir) {
        if (world.dimension().equals(RDBuiltinLevels.GENSOKYO) && Math.round(color.getAlpha()*255) == 254
                && (dx != 0 || dz != 0) && cir.getReturnValue() != null)
            cir.getReturnValue().setParticleSpeed(dx, dy, dz);
    }
}
