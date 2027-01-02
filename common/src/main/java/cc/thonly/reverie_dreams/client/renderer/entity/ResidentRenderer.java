package cc.thonly.reverie_dreams.client.renderer.entity;

import cc.thonly.reverie_dreams.client.renderer.entity.state.NPCAvatarRenderState;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentEntity;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentYsmModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.npc.VillagerModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

/** Preserves prototypes while displaying characters with their registered local skins. */
public final class ResidentRenderer extends EntityRenderer<ResidentEntity, ResidentRenderer.State> {
    private final PrototypeRenderer prototype;
    private final CharacterRenderer slim;
    private final CharacterRenderer wide;

    public ResidentRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = .5F;
        prototype = new PrototypeRenderer(context);
        slim = new CharacterRenderer(context, true);
        wide = new CharacterRenderer(context, false);
    }

    public static final class State extends EntityRenderState {
        private AvatarRenderState character;
        private VillagerRenderState prototype;
        private boolean slim;
        private NPCAvatarRenderState ysm;
    }

    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(ResidentEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.ysm = null;
        if (!entity.ysmModel().isEmpty()) {
            var model = (NPCAvatarRenderState) slim.createRenderState(entity, partialTick);
            model.dimension = entity.level().dimension();
            model.partialTick = partialTick;
            model.modelId = ResidentYsmModel.runtimeId(entity.ysmModel());
            model.modelTexture = null;
            state.ysm = model;
        }
        if (entity.isCharacter()) {
            state.slim = entity.characterSkin().isSlim();
            state.character = (state.slim ? slim : wide).createRenderState(entity, partialTick);
            state.prototype = null;
        } else {
            state.prototype = prototype.createRenderState(entity, partialTick);
            state.character = null;
        }
    }

    @Override public void submit(State state, PoseStack poses, SubmitNodeCollector nodes, CameraRenderState camera) {
        if (state.ysm != null && NPCModelRendering.render(state.ysm, state.ysm.bodyRot, state.ysm.partialTick, poses, nodes)) {
            ResidentNameTag.submit(state.ysm, state.ysm.nameTag == null ? 0 : getFont().width(state.ysm.nameTag),
                    Minecraft.getInstance().options.getBackgroundOpacity(0.25F), poses, nodes, camera);
            return;
        }
        if (state.character != null) (state.slim ? slim : wide).submit(state.character, poses, nodes, camera);
        else if (state.prototype != null) prototype.submit(state.prototype, poses, nodes, camera);
    }

    private static final class PrototypeRenderer extends MobRenderer<ResidentEntity, VillagerRenderState, VillagerModel> {
        private PrototypeRenderer(EntityRendererProvider.Context context) {
            super(context, new VillagerModel(context.bakeLayer(ModelLayers.VILLAGER)), .5F);
        }
        @Override public VillagerRenderState createRenderState() { return new VillagerRenderState(); }
        @Override protected void submitNameDisplay(VillagerRenderState state, PoseStack poses, SubmitNodeCollector nodes, CameraRenderState camera) {
            ResidentNameTag.submit(state, state.nameTag == null ? 0 : getFont().width(state.nameTag),
                    Minecraft.getInstance().options.getBackgroundOpacity(0.25F), poses, nodes, camera);
        }
        @Override public Identifier getTextureLocation(VillagerRenderState state) {
            return Identifier.withDefaultNamespace("textures/entity/villager/villager.png");
        }
    }

    private static final class CharacterRenderer extends MobRenderer<ResidentEntity, AvatarRenderState, PlayerModel> {
        private final NpcSkinTextures textures;

        private CharacterRenderer(EntityRendererProvider.Context context, boolean slim) {
            super(context, new PlayerModel(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim), .5F);
            textures = new NpcSkinTextures(context.getResourceManager());
        }
        @Override public AvatarRenderState createRenderState() { return new NPCAvatarRenderState(); }
        @Override public void extractRenderState(ResidentEntity entity, AvatarRenderState state, float partialTick) {
            super.extractRenderState(entity, state, partialTick);
            HumanoidMobRenderer.extractHumanoidRenderState(entity, state, partialTick, itemModelResolver);
            var skin = entity.characterSkin();
            state.skin = new PlayerSkin(new ClientAsset.ResourceTexture(textures.resolve(skin.getTexture())), null, null,
                    skin.isSlim() ? PlayerModelType.SLIM : PlayerModelType.WIDE, false);
            state.showHat = state.showJacket = state.showLeftSleeve = state.showRightSleeve = true;
            state.showLeftPants = state.showRightPants = true;
        }
        @Override protected void scale(AvatarRenderState state, PoseStack poses) {
            // Match vanilla players and HumanEntityRenderer, including clothing layers.
            poses.scale(0.9375F, 0.9375F, 0.9375F);
        }
        @Override protected void submitNameDisplay(AvatarRenderState state, PoseStack poses, SubmitNodeCollector nodes, CameraRenderState camera) {
            ResidentNameTag.submit(state, state.nameTag == null ? 0 : getFont().width(state.nameTag),
                    Minecraft.getInstance().options.getBackgroundOpacity(0.25F), poses, nodes, camera);
        }
        @Override public Identifier getTextureLocation(AvatarRenderState state) { return state.skin.body().texturePath(); }
    }
}
