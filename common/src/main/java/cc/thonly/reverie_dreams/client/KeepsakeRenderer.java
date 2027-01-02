package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.client.wing.WingRenderer;
import cc.thonly.reverie_dreams.registry.content.item.Keepsake;
import com.google.common.base.Suppliers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import eu.pb4.trinkets.api.TrinketsApi;
import eu.pb4.trinkets.api.client.TrinketRendererRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

public final class KeepsakeRenderer {
    private KeepsakeRenderer() {}

    public static void initialize() {
        for (var piece : Keepsake.ALL) {
            TrinketRendererRegistry.registerRenderer(piece.item.asItem(), context -> {
                // The registry recreates its renderers on resource reload. Only bake equipped designs.
                var model = Suppliers.memoize(() -> KeepsakeModel.load(context.getResourceManager(), piece, piece.item.getId()));
                Supplier<KeepsakeModel> companion = switch (piece) {
                    case ALICE -> Suppliers.memoize(() -> KeepsakeModel.load(context.getResourceManager(), piece, ReverieDreams.id("thread_doll")));
                    case RAN -> Suppliers.memoize(() -> KeepsakeModel.load(context.getResourceManager(), piece, ReverieDreams.id("paper_familiar")));
                    default -> null;
                };
                return (stack, slot, parent, pose, submit, light, state, yaw, pitch) -> {
                    if (!(state instanceof AvatarRenderState avatar) || avatar.isInvisible || avatar.isSpectator
                            || !(parent instanceof HumanoidModel<?> body)
                            || !(slot.inventory().getAttachment().getEntity() instanceof Player wearer)
                            || !piece.slot.path.equals(slot.slotType().getId())) return;
                    float speed = Mth.clamp(avatar.walkAnimationSpeed, 0, 1);
                    float swing = wearer.getAttackAnim(Mth.clamp(avatar.ageInTicks - wearer.tickCount, 0, 1));
                    var frame = new KeepsakeModel.Frame(avatar.ageInTicks, speed,
                            speed * Mth.sin(avatar.walkAnimationPos * .6662f),
                            body.leftLeg.xRot - body.body.xRot, body.rightLeg.xRot - body.body.xRot, Mth.sin(swing * Mth.PI));
                    var draw = new Draw(pose, submit, light, avatar.outlineColor);
                    pose.pushPose();
                    try {
                        (piece.slot == Keepsake.Slot.HAIR ? body.head : body.body).translateAndRotate(pose);
                        if (companion != null) draw.orbit(piece, stack, companion, frame);
                        if (fit(piece, pose, avatar, wearer, frame)) {
                            boolean bright = piece == Keepsake.YOUMU || piece == Keepsake.SHOU || piece == Keepsake.WRIGGLE;
                            draw.render(model.get(), frame, bright);
                        }
                    } finally {
                        pose.popPose();
                    }
                };
            });
        }
    }

    private static boolean fit(Keepsake piece, PoseStack pose, AvatarRenderState avatar, Player player, KeepsakeModel.Frame frame) {
        boolean glider = avatar.chestEquipment.has(DataComponents.GLIDER);
        boolean armor = !avatar.chestEquipment.isEmpty() && !glider;
        float chest = armor ? 3 : avatar.showJacket ? 2.25f : 2;
        switch (piece.slot) {
            case HAIR -> {
                float head = !avatar.headEquipment.isEmpty() ? 5 : avatar.showHat ? 4.5f : 4;
                mount(pose, head - .76, -6.15, -head, .86f);
            }
            case NECK -> mount(pose, 0, 0, -chest - (apronVisible(player) ? .65 : 0), 1);
            case CAPE -> {
                if (piece == Keepsake.MYSTIA) mount(pose, 0, 0, -chest, 1);
                else mount(pose, -3.02, 2.65, -chest, .82f);
            }
            case BACK -> {
                if (glider) return false;
                // With wings, buckle packs under the shoulder hinges. The halo floats behind the head.
                if (piece == Keepsake.SHOU) {
                    mount(pose, 0, 0, chest + 1.6, 1);
                } else if (WingRenderer.visible(player)) {
                    mount(pose, 0, 5.05, armor ? 3 : 2.13, .62f);
                } else {
                    mount(pose, 0, 0, chest, 1);
                }
            }
            case ORBIT -> {
                if (piece == Keepsake.ALICE) {
                    float belt = chest + (apronVisible(player) ? .95f : 0);
                    mount(pose, 2.72, 9.81, -belt, .88f);
                } else {
                    mount(pose, -12, 1.8 + 1.02 * Math.sin(frame.age() * .12), 3.6 - 13 * frame.attack(), .95f);
                    pose.mulPose(Axis.YP.rotation(.32f * Mth.sin(frame.age() * .075f)));
                }
            }
        }
        return true;
    }

    private static boolean apronVisible(Player player) {
        var slot = TrinketsApi.getAttachment(player).getInventory(Keepsake.Slot.CAPE.path);
        return slot != null && slot.getContainerSize() > 0 && slot.isVisible(0)
                && slot.getItem(0).is(Keepsake.MYSTIA.item.asItem());
    }

    // Offsets use vanilla player pixels. The authored geometry has four times that resolution.
    private static void mount(PoseStack pose, double x, double y, double z, float scale) {
        pose.translate(x / 16, y / 16, z / 16);
        float unit = scale * .25f;
        pose.scale(unit, unit, unit);
    }

    private record Draw(PoseStack pose, SubmitNodeCollector submit, int light, int outline) {
        void render(KeepsakeModel model, KeepsakeModel.Frame frame, boolean bright) {
            submit.submitModel(model, frame, pose, model.texture, bright ? LightCoordsUtil.FULL_BRIGHT : light,
                    OverlayTexture.NO_OVERLAY, outline, null);
        }

        void orbit(Keepsake piece, ItemStack stack, Supplier<KeepsakeModel> model, KeepsakeModel.Frame frame) {
            boolean dolls = piece == Keepsake.ALICE;
            int count = dolls ? Keepsake.dolls(stack) : 2;
            for (int i = 0; i < count; i++) {
                float phase = i * Mth.TWO_PI / count;
                float angle = frame.age() * (dolls ? .046f : -.056f) + phase;
                float depth = Mth.sin(angle);
                float bob = Mth.sin(angle * 2) * .86f;
                // Allow the doll to clear the face on the near half of the orbit.
                float y = dolls ? -3.8f - 10.8f * Math.max(0, -depth) : 9.25f;
                pose.pushPose();
                try {
                    mount(pose, 15 * Mth.cos(angle), y + bob, depth * 12.5, dolls ? .84f : 1);
                    pose.mulPose(Axis.YP.rotation(dolls ? -.62f * Mth.cos(angle) : -angle - Mth.HALF_PI));
                    pose.mulPose(Axis.ZP.rotation(.13f * bob));
                    render(model.get(), frame.shifted(phase * 8), false);
                } finally {
                    pose.popPose();
                }
            }
        }
    }
}
