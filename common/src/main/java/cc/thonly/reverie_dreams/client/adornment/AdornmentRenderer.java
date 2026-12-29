package cc.thonly.reverie_dreams.client.adornment;

import cc.thonly.reverie_dreams.client.wing.WingRenderer;
import cc.thonly.reverie_dreams.registry.content.item.Adornment;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import com.google.common.base.Suppliers;
import com.mojang.blaze3d.vertex.PoseStack;
import eu.pb4.trinkets.api.TrinketsApi;
import eu.pb4.trinkets.api.client.TrinketRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;

public final class AdornmentRenderer {
    private final Map<Adornment, AdornmentModel> models = new EnumMap<>(Adornment.class);
    private final Map<Player, EnumMap<Adornment.Slot, AdornmentMotion>> animation = new WeakHashMap<>();

    public static void initialize() {
        for (var piece : Adornment.ALL) {
            var texture = texture(piece);
            TrinketRendererRegistry.registerRenderer(piece.item.asItem(), context -> {
                var model = Suppliers.memoize(() -> AdornmentModel.load(context.getResourceManager(), piece));
                Map<Player, AdornmentMotion> motions = new WeakHashMap<>();
                return (stack, slot, parent, pose, submit, light, state, yaw, pitch) -> {
                    if (!(state instanceof AvatarRenderState avatar) || avatar.isInvisible || avatar.isSpectator
                            || !(parent instanceof HumanoidModel<?> body)
                            || !(slot.inventory().getAttachment().getEntity() instanceof Player player)
                            || !piece.slot.path.equals(slot.slotType().getId()) || blocked(player, piece)) return;
                    var motion = motions.computeIfAbsent(player, ignored -> new AdornmentMotion());
                    var frame = motion.sample(player, piece, avatar.ageInTicks - player.tickCount, fold(player, piece));
                    pose.pushPose();
                    try {
                        (piece.slot == Adornment.Slot.HORNS ? body.head : body.body).translateAndRotate(pose);
                        fitArmor(pose, player, piece);
                        submit.submitModel(model.get(), frame, pose, texture, light, OverlayTexture.NO_OVERLAY, state.outlineColor, null);
                    } finally {
                        pose.popPose();
                    }
                };
            });
        }
    }

    private static Identifier texture(Adornment piece) {
        return piece.item.getId().withPath(path -> "textures/entity/adornment/" + path + ".png");
    }

    private static boolean blocked(Player player, Adornment piece) {
        if (piece.slot != Adornment.Slot.HORNS) return false;
        var hat = player.getItemBySlot(EquipmentSlot.HEAD);
        return hat.is(RDItems.ONI_MASK.asItem()) || hat.is(RDItems.KOISHI_HAT.asItem());
    }

    private static boolean fold(Player player, Adornment piece) {
        if (piece.slot == Adornment.Slot.HORNS) return false;
        return WingRenderer.visible(player) || player.getItemBySlot(EquipmentSlot.CHEST).has(DataComponents.GLIDER);
    }

    private static void fitArmor(PoseStack pose, Player player, Adornment piece) {
        if (piece.slot == Adornment.Slot.HORNS) {
            if (!player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) pose.scale(1.14f, 1.1f, 1.14f);
        } else if (!player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                || !player.getItemBySlot(EquipmentSlot.LEGS).isEmpty()) {
            pose.translate(0, 0, .65f / 16);
        }
    }

    public interface Mount {
        boolean position(Object avatar, PoseStack poses, Adornment.Slot slot);
    }

    /** Sparkle replaces the vanilla player layers. Never consume its elytra pass for a horn or tail. */
    public void renderSparkle(Player player, Object avatar, Mount mount, PoseStack poses, MultiBufferSource buffers,
                              int light, float partialTick) {
        var attachment = TrinketsApi.getAttachment(player);
        for (var slot : Adornment.Slot.values()) {
            var inventory = attachment.getInventory(slot.path);
            if (inventory == null || inventory.getContainerSize() == 0 || !inventory.isVisible(0)) continue;
            ItemStack stack = inventory.getItem(0);
            if (stack.isEmpty()) continue;
            for (var piece : Adornment.ALL) {
                if (piece.slot != slot || !stack.is(piece.item.asItem()) || blocked(player, piece)) continue;
                poses.pushPose();
                try {
                    if (!mount.position(avatar, poses, slot)) continue;
                    var model = models.computeIfAbsent(piece, id -> AdornmentModel.load(Minecraft.getInstance().getResourceManager(), id));
                    var motion = animation.computeIfAbsent(player, ignored -> new EnumMap<>(Adornment.Slot.class))
                            .computeIfAbsent(slot, ignored -> new AdornmentMotion());
                    model.setupAnim(motion.sample(player, piece, partialTick, fold(player, piece)));
                    model.renderToBuffer(poses, buffers.getBuffer(model.renderType(texture(piece))), light, OverlayTexture.NO_OVERLAY);
                } finally {
                    poses.popPose();
                }
                break;
            }
        }
    }
}
