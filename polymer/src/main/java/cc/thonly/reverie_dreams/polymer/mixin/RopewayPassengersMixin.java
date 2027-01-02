package cc.thonly.reverie_dreams.polymer.mixin;

import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayCabin;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** Direct ServerPlayer mount packets and late rider pairing bypass the cabin's tracker callback. */
@Mixin(ClientboundSetPassengersPacket.class)
public abstract class RopewayPassengersMixin {
    @ModifyExpressionValue(method = "<init>(Lnet/minecraft/world/entity/Entity;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getPassengers()Ljava/util/List;"))
    private List<Entity> ropewaySeats(List<Entity> passengers, Entity vehicle) {
        return vehicle instanceof RopewayCabin ? List.of() : passengers;
    }
}
