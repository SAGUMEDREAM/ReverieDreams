package cc.thonly.reverie_dreams.client.wing;

import cc.thonly.reverie_dreams.client.adornment.AdornmentRenderer;
import cc.thonly.reverie_dreams.registry.content.item.Adornment;
import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import eu.pb4.trinkets.api.TrinketsApi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/** Sparkle draws its own layers instead of submitting the vanilla Trinkets layer. */
public final class SparkleWingRenderer {
    private static Function<Object, Entity> entity = ignored -> null;
    private static BiPredicate<Object, PoseStack> attach = (ignored, poses) -> false;
    private static AdornmentRenderer.Mount mount = (raw, poses, slot) -> false;
    private final AdornmentRenderer adornments = new AdornmentRenderer();

    // Owned by the provider's equipment layer, which is recreated on resource reload.
    private final Map<WingAccessory, WingModel> models = new EnumMap<>(WingAccessory.class);
    private final Map<Player, WingRenderer.Motion> motion = new WeakHashMap<>();

    public static <T, M, B> void install(Class<T> type, Function<T, Entity> owner, Function<T, M> current,
                                         Function<M, List<B>> locator, BiPredicate<PoseStack, List<B>> equipmentHidden,
                                         Function<M, List<B>> head, Function<B, String> name, ToDoubleFunction<B> pivotY,
                                         BiPredicate<PoseStack, List<B>> boneHidden) {
        entity = raw -> type.isInstance(raw) ? owner.apply(type.cast(raw)) : null;
        mount = (raw, poses, slot) -> {
            M model = current.apply(type.cast(raw));
            if (model == null) return false;
            var chain = head.apply(model);
            if (chain == null || chain.isEmpty()) return false;
            if (slot == Adornment.Slot.HORNS) {
                if (boneHidden.test(poses, chain)) return false;
            } else {
                // Follow the waist through its parents, never through neck rotations or a wing locator.
                int torso = torsoIndex(chain, name);
                if (torso < 0 || boneHidden.test(poses, chain.subList(0, torso + 1))) return false;
                double neck = pivotY.applyAsDouble(chain.get(torso + 1)) - pivotY.applyAsDouble(chain.get(torso));
                poses.translate(0, Math.clamp(neck, 0, 12) / 16, 0);
            }
            poses.mulPose(Axis.ZP.rotationDegrees(180));
            return poses.last().pose().isFinite();
        };
        attach = (raw, poses) -> {
            M model = current.apply(type.cast(raw));
            if (model == null) return false;
            var chain = locator.apply(model);
            if (chain == null || chain.isEmpty()) {
                if (!attachToBody(poses, head.apply(model), name, pivotY, boneHidden)) return false;
            } else {
                if (equipmentHidden.test(poses, chain)) return false;
                // The equipment locator is on the back. Our model already includes the torso depth.
                poses.translate(0, 0, -2 / 16f);
            }
            poses.mulPose(Axis.ZP.rotationDegrees(180));
            return poses.last().pose().isFinite();
        };
    }

    private static <B> int torsoIndex(List<B> chain, Function<B, String> name) {
        for (int i = chain.size() - 2; i >= 0; --i) {
            String joint = name.apply(chain.get(i));
            if ("UpperBody".equalsIgnoreCase(joint) || "Body".equalsIgnoreCase(joint)
                    || "Chest".equalsIgnoreCase(joint)) return i;
        }
        return -1;
    }

    // The built-in model has no ElytraLocator. Follow the last torso joint below
    // the neck, including its animated parent scales, without inheriting head turns.
    static <B> boolean attachToBody(PoseStack poses, List<B> chain, Function<B, String> name,
                                     ToDoubleFunction<B> pivotY, BiPredicate<PoseStack, List<B>> hidden) {
        if (chain != null) {
            int i = torsoIndex(chain, name);
            if (i >= 0) {
                if (hidden.test(poses, chain.subList(0, i + 1))) return false;
                double neck = pivotY.applyAsDouble(chain.get(i + 1)) - pivotY.applyAsDouble(chain.get(i));
                poses.translate(0, Math.clamp(neck - 2, 0, 10) / 16, 0);
                return true;
            }
        }
        // Unknown skeletons use the provider's standard 24-pixel shoulder height.
        poses.translate(0, 1.5f, 0);
        return true;
    }

    public boolean render(Object raw, PoseStack poses, MultiBufferSource buffers, int light, float partialTick) {
        if (!(entity.apply(raw) instanceof Player player) || player.isInvisible() || player.isSpectator()) return false;
        adornments.renderSparkle(player, raw, mount, poses, buffers, light, partialTick);
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.has(DataComponents.GLIDER) || !WingRenderer.visible(player)) return false;
        var stack = TrinketsApi.getAttachment(player).getInventory(WingAccessory.SLOT).getItem(0);
        for (var wing : WingAccessory.ALL) {
            if (!stack.is(wing.item().asItem())) continue;
            poses.pushPose();
            try {
                if (!attach.test(raw, poses)) return false;
                if (!chest.isEmpty()) poses.translate(0, 0, 1f / 16);
                var model = models.computeIfAbsent(wing, w -> WingModel.load(Minecraft.getInstance().getResourceManager(), w));
                boolean folded = player.isPassenger() || player.isVisuallySwimming() || player.isInWater() || player.isCrouching();
                var frame = motion.computeIfAbsent(player, ignored -> new WingRenderer.Motion()).sample(player, wing,
                        player.tickCount + partialTick, player.walkAnimation.position(partialTick),
                        player.walkAnimation.speed(partialTick), folded, player.isFallFlying());
                model.setupAnim(frame);
                model.renderToBuffer(poses, buffers.getBuffer(model.renderType(WingRenderer.texture(wing))),
                        light, OverlayTexture.NO_OVERLAY);
                WingParticles.emit(player, wing, model, frame, poses,
                        (transform, particles) -> particles.render(transform.last(), buffers.getBuffer(RenderTypes.debugQuads())));
                return true;
            } finally {
                poses.popPose();
            }
        }
        return false;
    }
}
