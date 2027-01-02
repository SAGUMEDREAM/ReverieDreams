package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.renderer.entity.NPCFishingHookRenderer;
import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.entity.npc.BaseNPCLikeEntity;
import cc.thonly.reverie_dreams.world.heaven.HeavenDweller;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.FishingRodCast;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FishingRodCast.class)
public class FishingRodCastMixin {
    @Inject(method = "get", at = @At("HEAD"), cancellable = true)
    public void reverie_dreams$getNPCRodCast(ItemStack itemStack, ClientLevel level, LivingEntity owner, int seed, ItemDisplayContext displayContext, CallbackInfoReturnable<Boolean> cir) {
        if (owner instanceof HeavenDweller walker) {
            ItemStack rod = walker.getMainHandItem();
            cir.setReturnValue(walker.activity() == HeavenDweller.Activity.FISH && rod.is(Items.FISHING_ROD)
                    && ItemStack.isSameItemSameComponents(rod, itemStack));
            return;
        }
        if (owner instanceof HumanEntity human) {
            ItemStack held = human.workTool().is(Items.FISHING_ROD)
                    ? human.workTool() : human.getItemHeldByArm(NPCFishingHookRenderer.getHoldingArm(human));
            cir.setReturnValue(human.fishing != null && held.is(Items.FISHING_ROD)
                    && ItemStack.isSameItemSameComponents(held, itemStack));
            return;
        }
        if (!(owner instanceof BaseNPCLikeEntity npc && npc.fishing == null)) {
            return;
        }
        HumanoidArm holdingArm = NPCFishingHookRenderer.getHoldingArm(npc);
        cir.setReturnValue(npc.getItemHeldByArm(holdingArm) == itemStack);
    }
}
