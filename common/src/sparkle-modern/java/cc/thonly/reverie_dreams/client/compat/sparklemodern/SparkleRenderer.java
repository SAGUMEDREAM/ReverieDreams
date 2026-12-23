package cc.thonly.reverie_dreams.client.compat.sparklemodern;

import cc.thonly.reverie_dreams.entity.npc.BaseNPCLikeEntity;

import com.micaftic.morpher.client.renderer.SpmReplacedEntityRenderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;

public class SparkleRenderer extends SpmReplacedEntityRenderer<LivingEntity, NPCAnimatable> {

    public SparkleRenderer(
            EntityRendererProvider.Context context
    ) {
        super(context);
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new AvatarRenderState();
    }

    @Override
    public void preRenderCallback(
            LivingEntity entity,
            PoseStack poseStack,
            float partialTick
    ) {
        /*
         * 和你的 BaseNPCLikeEntityRenderer
         * 原本的 0.9375 缩放保持一致。
         */
        poseStack.scale(
                0.9375F,
                0.9375F,
                0.9375F
        );
    }

    @Override
    public boolean shouldShowName(LivingEntity entity, double distanceToCameraSq) {
        return !(entity instanceof cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentEntity) && entity.hasCustomName() && entity == Minecraft.getInstance().crosshairPickEntity;
    }

    @Override
    public Identifier getTextureLocation(
            LivingEntityRenderState state
    ) {
        return MissingTextureAtlasSprite.getLocation();
    }

}
