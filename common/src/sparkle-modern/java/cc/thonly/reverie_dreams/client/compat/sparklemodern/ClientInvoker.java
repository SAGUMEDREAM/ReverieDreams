package cc.thonly.reverie_dreams.client.compat.sparklemodern;

import cc.thonly.reverie_dreams.client.compat.ysm.LunarGunAnimation;
import cc.thonly.reverie_dreams.client.compat.ysm.LunarGunPlacement;
import cc.thonly.reverie_dreams.client.renderer.entity.NPCModelRendering;
import cc.thonly.reverie_dreams.client.renderer.entity.state.NPCAvatarRenderState;
import cc.thonly.reverie_dreams.client.wing.SparkleWingRenderer;
import cc.thonly.reverie_dreams.client.gui.NPCActionWheelScreen;
import cc.thonly.reverie_dreams.compat.ysm.NPCAnimationActions;
import cc.thonly.reverie_dreams.compat.ysm.NPCModelSelection;
import cc.thonly.reverie_dreams.entity.npc.NPCSimpleEntity;
import cc.thonly.reverie_dreams.client.compat.sparklemodern.NPCActionCatalog;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentYsmModel;
import com.micaftic.morpher.client.ClientModelManager;
import com.micaftic.morpher.client.animation.IAnimationPredicate;
import com.micaftic.morpher.client.entity.CustomPlayerEntity;
import com.micaftic.morpher.client.model.ModelAssembly;
import com.micaftic.morpher.client.model.ModelAssemblyFactory;
import com.micaftic.morpher.client.render.ModelScenePose;
import com.micaftic.morpher.client.renderer.SpmRenderMath;
import com.micaftic.morpher.client.core.HostActionEvent;
import com.micaftic.morpher.client.gui.ModernPlayerModelScreen;
import com.micaftic.morpher.resource.MemoryModelParser;
import com.micaftic.morpher.resource.bundle.ClientModelBundleAssembler;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

public final class ClientInvoker {
    private ClientInvoker() {
    }

    public static void bootstrap() {
        SparkleWingRenderer.install(CustomPlayerEntity.class, CustomPlayerEntity::getEntity, CustomPlayerEntity::getCurrentModel,
                ModelScenePose::elytraBones, SpmRenderMath::prepMatrixForEquipmentLocator,
                ModelScenePose::headBones, bone -> bone.getName(), bone -> bone.getPivotY(), SpmRenderMath::prepMatrixForLocator);
        LunarGunPlacement.install(ModelScenePose.class, ModelScenePose::rightHandBones, ModelScenePose::leftHandBones,
                bone -> bone.getName(), SpmRenderMath::prepMatrixForLocator);
        LunarGunAnimation.install(raw -> {
            if (!(raw instanceof HostActionEvent<?> event) || event.isFirstPerson()
                    || !(event.getAnimatable() instanceof CustomPlayerEntity model)) return null;
            String name = LunarGunAnimation.select(model.getEntity(), event.getPartialTick(), key -> {
                var clip = model.getAnimation(key);
                return clip != null && !clip.isEmpty();
            });
            return name == null ? null : IAnimationPredicate.playContinuousAnimation(event, name);
        });

        NPCModelRendering.install(
                new NPCModelRendering.Backend() {
                    public boolean render(NPCAvatarRenderState state,
                            float yaw, float tick, PoseStack pose,
                            SubmitNodeCollector collector) {
                        return SparkleClient.render(state, yaw, tick, pose, collector);
                    }
                    public void remove(LivingEntity entity) {
                        SparkleClient.remove(entity);
                    }
                    public Object loadResourceModel(String id, byte[] data) throws Exception {
                        var raw = MemoryModelParser.parseLegacy(data, id + ".ysm");
                        var bundle = ClientModelBundleAssembler.buildParsedBundle(
                                raw, ResidentYsmModel.runtimeId(id));
                        return ModelAssemblyFactory.buildAssembly(bundle, false, false);
                    }
                    public void releaseResourceModel(Object model) {
                        ((ModelAssembly) model).close();
                    }
                    public void pruneResidents(boolean all) {
                        SparkleClient.pruneResidents(all);
                    }
                });
        boolean clientCatalog = NPCModelSelection.usesSparkleClientCatalog();
        NPCModelSelection.setClientPicker(target -> openScreen(target, clientCatalog), clientCatalog);
        NPCAnimationActions.setClientOpener(ClientInvoker::openActionWheel);
    }

    private static void openActionWheel(NPCAnimationActions.OpenWheel packet) {
        Minecraft client = Minecraft.getInstance();
        var target = packet.target();
        if (client.level == null || !(client.level.getEntity(target.entityId()) instanceof NPCSimpleEntity npc)
                || !target.entityUuid().equals(npc.getUUID())
                || !NetworkManager.canServerReceive(NPCAnimationActions.SelectAction.ID)) {
            NPCAnimationActions.reportWheel(packet, false);
            return;
        }
        String model = npc.reverie_dreams$getModelId();
        var assembly = ClientModelManager.getModelContext(model).orElse(null);
        if (assembly == null || assembly.getAnimationBundle() == null) {
            NPCAnimationActions.reportWheel(packet, false);
            client.gui.setOverlayMessage(Component.translatableWithFallback("gui.npc.actions.unavailable",
                    "This companion's model is unavailable or still loading."), false);
            return;
        }
        client.setScreen(new NPCActionWheelScreen(client.screen, npc.getName(), NPCActionCatalog.entries(assembly), packet, model));
    }

    private static void openScreen(NPCModelSelection.OpenPicker target, boolean clientCatalog) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null
                || !(client.level.getEntity(target.entityId()) instanceof NPCSimpleEntity npc)
                || !target.entityUuid().equals(npc.getUUID())
                || !NetworkManager.canServerReceive(NPCModelSelection.SelectModel.ID)) {
            return;
        }

        Screen parent = client.screen;
        ModernPlayerModelScreen screen = new ModernPlayerModelScreen(parent, (model, texture) -> {
            String textureId = texture == null ? "" : texture;
            if (!NPCModelSelection.isValidChoice(model, textureId) || (clientCatalog && !supportsClientModel(model))) {
                client.gui.setOverlayMessage(Component.translatableWithFallback(
                        "message.reverie_dreams.npc.model.local_required",
                        "Choose an available local YSM or Blockbench model for this companion."), false);
                client.setScreen(parent);
                return;
            }
            NetworkManager.sendToServer(new NPCModelSelection.SelectModel(target, model, textureId));
            if (clientCatalog) {
                client.setScreen(parent);
            }
        }, "reverie_dreams:npc");
        screen.setRememberPlayerSelection(false);
        client.setScreen(screen);
    }

    private static boolean supportsClientModel(String model) {
        return !ClientModelManager.hasCloudMemorySource(model) && !ClientModelManager.MODEL_LIBRARY.isPeer(model)
                && ClientModelManager.getModelContext(model).filter(assembly -> assembly.getAnimationBundle() != null).isPresent();
    }
}
