package cc.thonly.reverie_dreams.client.renderer.entity;

import cc.thonly.reverie_dreams.data.skin.SkinType;
import cc.thonly.reverie_dreams.registry.content.skin.MobSkinTypes;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ArenaOpponent;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

public final class ArenaOpponentRenderer extends EntityRenderer<ArenaOpponent, ArenaOpponentRenderer.State> {
    private final Avatar slim;
    private final Avatar wide;

    public ArenaOpponentRenderer(EntityRendererProvider.Context context) {
        super(context);
        slim = new Avatar(context, true);
        wide = new Avatar(context, false);
        shadowRadius = .4F;
    }

    public static final class State extends EntityRenderState {
        private AvatarRenderState avatar;
        private boolean slim;
        private boolean veiled;
    }

    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(ArenaOpponent entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.veiled = entity.veiled();
        state.slim = skinFor(entity).isSlim();
        state.avatar = (state.slim ? slim : wide).createRenderState(entity, partialTick);
    }

    @Override public void submit(State state, PoseStack poses, SubmitNodeCollector nodes, CameraRenderState camera) {
        if (state.veiled) return;
        (state.slim ? slim : wide).submit(state.avatar, poses, nodes, camera);
    }

    private static SkinType skinFor(ArenaOpponent entity) {
        return entity.isDuel() ? entity.skin() : MobSkinTypes.GHOST;
    }

    private static final class Avatar extends LivingEntityRenderer<ArenaOpponent, AvatarRenderState, PlayerModel> {
        private final NpcSkinTextures textures;

        Avatar(EntityRendererProvider.Context context, boolean slim) {
            super(context, new PlayerModel(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim), .4F);
            textures = new NpcSkinTextures(context.getResourceManager());
        }

        @Override public AvatarRenderState createRenderState() { return new AvatarRenderState(); }
        @Override public Identifier getTextureLocation(AvatarRenderState state) { return state.skin.body().texturePath(); }

        @Override public void extractRenderState(ArenaOpponent boss, AvatarRenderState state, float tick) {
            super.extractRenderState(boss, state, tick);
            HumanoidMobRenderer.extractHumanoidRenderState(boss, state, tick, itemModelResolver);
            var skin = skinFor(boss);
            state.skin = new PlayerSkin(new ClientAsset.ResourceTexture(textures.resolve(skin.getTexture())), null, null,
                    skin.isSlim() ? PlayerModelType.SLIM : PlayerModelType.WIDE, false);
            state.showHat = state.showJacket = state.showLeftSleeve = state.showRightSleeve = true;
            state.showLeftPants = state.showRightPants = true;
        }

        @Override protected void scale(AvatarRenderState state, PoseStack poses) {
            poses.scale(.9375F, .9375F, .9375F);
        }
    }
}
