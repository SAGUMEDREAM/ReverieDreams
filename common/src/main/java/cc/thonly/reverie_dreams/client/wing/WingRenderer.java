package cc.thonly.reverie_dreams.client.wing;

import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import com.google.common.base.Suppliers;
import com.mojang.blaze3d.vertex.PoseStack;
import eu.pb4.trinkets.api.TrinketsApi;
import eu.pb4.trinkets.api.client.TrinketRendererRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.WeakHashMap;

public final class WingRenderer {
    private WingRenderer() {}

    static Identifier texture(WingAccessory wing) {
        return wing.item().getId().withPath(path -> "textures/entity/wing/" + path + ".png");
    }

    public static void initialize() {
        for (var wing : WingAccessory.ALL) {
            var texture = texture(wing);
            TrinketRendererRegistry.registerRenderer(wing.item().asItem(), context -> {
                // Trinkets creates a layer for every entity type on reload. Bake only for actual wearers.
                var model = Suppliers.memoize(() -> WingModel.load(context.getResourceManager(), wing));
                Map<Player, Motion> motion = new WeakHashMap<>();
                return (stack, slot, parent, pose, submit, light, state, yaw, pitch) -> {
                    if (!(state instanceof AvatarRenderState avatar) || avatar.isInvisible || avatar.isSpectator
                            || avatar.chestEquipment.has(DataComponents.GLIDER) || !(parent instanceof HumanoidModel<?> body)
                            || !(slot.inventory().getAttachment().getEntity() instanceof Player player)) {
                        return;
                    }
                    var frame = motion.computeIfAbsent(player, ignored -> new Motion()).sample(player, avatar, wing);
                    withWingPose(pose, () -> {
                        body.body.translateAndRotate(pose);
                        if (!avatar.chestEquipment.isEmpty()) {
                            pose.translate(0, 0, 1f / 16);
                        }
                        var baked = model.get();
                        submit.submitModel(baked, frame, pose, texture, light, OverlayTexture.NO_OVERLAY, state.outlineColor, null);
                        WingParticles.emit(player, wing, baked, frame, pose,
                                (transform, particles) -> submit.submitCustomGeometry(transform, RenderTypes.debugQuads(), particles));
                    });
                };
            });
        }
    }

    static void withWingPose(PoseStack pose, Runnable render) {
        pose.pushPose();
        try {
            render.run();
        } finally {
            pose.popPose();
        }
    }

    public static boolean visible(LivingEntity entity) {
        var slot = TrinketsApi.getAttachment(entity).getInventory(WingAccessory.SLOT);
        return slot != null && slot.getContainerSize() > 0 && slot.isVisible(0) && slot.getItem(0).is(WingAccessory.ALLOWED);
    }

    // A player-local spring response, sampled in ticks rather than frames. No server animation packets.
    static final class Motion {
        private float lastTick = Float.NEGATIVE_INFINITY;
        private float spread;

        WingModel.Frame sample(Player player, AvatarRenderState state, WingAccessory wing) {
            return sample(player, wing, state.ageInTicks, state.walkAnimationPos, state.walkAnimationSpeed,
                    state.isPassenger || state.isVisuallySwimming || state.isInWater || state.isCrouching, state.isFallFlying);
        }

        WingModel.Frame sample(Player player, WingAccessory wing, float age, float walk, float speed, boolean folded, boolean gliding) {
            speed = Math.clamp(speed, 0f, 1f);
            float target;
            if (folded || player.onClimbable()) {
                target = -1;
            } else if (player.getAbilities().flying || gliding) {
                target = 1;
            } else if (!player.onGround()) {
                target = player.getDeltaMovement().y > 0 ? 1 : .72f;
            } else {
                target = -.48f * speed;
            }
            float elapsed = age - lastTick;
            lastTick = age;
            if (elapsed < 0 || elapsed > 10) spread = target;
            else {
                float rate = wing == WingAccessory.CLOWNPIECE ? (target > spread ? .8f : .22f) : .4f;
                spread = Mth.lerp(1 - (float)Math.exp(-elapsed * rate), spread, target);
            }
            return new WingModel.Frame(age, walk, speed, spread);
        }
    }
}
