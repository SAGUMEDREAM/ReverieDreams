package cc.thonly.reverie_dreams.client.renderer.entity;

import cc.thonly.reverie_dreams.client.renderer.entity.state.ItemHolderRenderState;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.moon.travel.LunarLander;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class LunarLanderRenderer extends EntityRenderer<LunarLander, ItemHolderRenderState> {
    private final ItemModelResolver models;

    public LunarLanderRenderer(EntityRendererProvider.Context context) {
        super(context);
        models = context.getItemModelResolver();
        shadowRadius = .7f;
    }

    @Override
    public ItemHolderRenderState createRenderState() { return new ItemHolderRenderState(); }

    @Override
    public void extractRenderState(LunarLander rocket, ItemHolderRenderState state, float partialTick) {
        super.extractRenderState(rocket, state, partialTick);
        state.itemStack = new ItemStack(RDItems.LUNAR_LANDER.asItem());
        models.updateForNonLiving(state.itemRenderState, state.itemStack, ItemDisplayContext.NONE, rocket);
    }

    @Override
    public void submit(ItemHolderRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0, 1, 0);
        pose.scale(2, 2, 2);
        state.itemRenderState.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }
}
