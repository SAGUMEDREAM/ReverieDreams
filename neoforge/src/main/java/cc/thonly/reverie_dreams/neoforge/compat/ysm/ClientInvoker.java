package cc.thonly.reverie_dreams.neoforge.compat.ysm;

import cc.thonly.reverie_dreams.client.compat.ysm.LunarGunAnimation;
import cc.thonly.reverie_dreams.client.compat.ysm.LunarGunPlacement;
import cc.thonly.reverie_dreams.client.wing.SparkleWingRenderer;
import cc.thonly.reverie_dreams.client.gui.NPCActionWheelScreen;
import cc.thonly.reverie_dreams.compat.ysm.NPCAnimationActions;
import cc.thonly.reverie_dreams.compat.ysm.NPCModelSelection;
import cc.thonly.reverie_dreams.entity.npc.NPCSimpleEntity;
import cc.thonly.reverie_dreams.neoforge.compat.sparkle.NPCActionCatalog;
import com.micaftic.morpher.client.ClientModelManager;
import com.micaftic.morpher.client.animation.IAnimationPredicate;
import com.micaftic.morpher.client.entity.CustomPlayerEntity;
import com.micaftic.morpher.geckolib3.geo.animated.AnimatedGeoModel;
import com.micaftic.morpher.geckolib3.util.RenderUtils;
import com.micaftic.morpher.geckolib3.core.event.predicate.AnimationEvent;
import com.micaftic.morpher.client.gui.ModernPlayerModelScreen;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ClientInvoker {
    private ClientInvoker() {
    }

    public static void bootstrap() {
        SparkleWingRenderer.install(CustomPlayerEntity.class, CustomPlayerEntity::getEntity, CustomPlayerEntity::getCurrentModel,
                AnimatedGeoModel::elytraBones, RenderUtils::prepMatrixForEquipmentLocator,
                AnimatedGeoModel::headBones, bone -> bone.getName(), bone -> bone.getPivotY(), RenderUtils::prepMatrixForLocator);
        LunarGunPlacement.install(AnimatedGeoModel.class, AnimatedGeoModel::rightHandBones, AnimatedGeoModel::leftHandBones,
                bone -> bone.getName(), RenderUtils::prepMatrixForLocator);
        LunarGunAnimation.install(raw -> {
            if (!(raw instanceof AnimationEvent<?> event) || event.isFirstPerson()
                    || !(event.getAnimatable() instanceof CustomPlayerEntity model)) return null;
            String name = LunarGunAnimation.select(model.getEntity(), event.getPartialTick(), key -> {
                var clip = model.getAnimation(key);
                return clip != null && !clip.isEmpty();
            });
            return name == null ? null : IAnimationPredicate.predicate(event, name);
        });
        cc.thonly.reverie_dreams.client.renderer.entity.NPCModelRendering.install(
                new cc.thonly.reverie_dreams.client.renderer.entity.NPCModelRendering.Backend() {
                    public boolean render(cc.thonly.reverie_dreams.client.renderer.entity.state.NPCAvatarRenderState state,
                            float yaw, float tick, com.mojang.blaze3d.vertex.PoseStack pose,
                            net.minecraft.client.renderer.SubmitNodeCollector collector) {
                        return cc.thonly.reverie_dreams.neoforge.compat.sparkle.SparkleClient.render(state, yaw, tick, pose, collector);
                    }
                    public void remove(net.minecraft.world.entity.LivingEntity entity) {
                        cc.thonly.reverie_dreams.neoforge.compat.sparkle.SparkleClient.remove(entity);
                    }
                    public Object loadResourceModel(String id, byte[] data) throws Exception {
                        com.micaftic.morpher.resource.pojo.RawYsmModel raw;
                        int version = com.micaftic.morpher.legacy.compat.LegacyCompatModelFormat.detectCryptoVersion(data);
                        if (version == 1 || version == 2) {
                            try (var reader = new com.micaftic.morpher.resource.YSMFolderDeserializer(
                                    com.micaftic.morpher.legacy.compat.LegacyCompatModelFormat.read(data))) {
                                raw = reader.deserialize();
                            }
                        } else {
                            try (var reader = new com.micaftic.morpher.resource.YSMBinaryDeserializer(
                                    com.micaftic.morpher.core.security.YsmCrypt.decryptYsmFile(data))) {
                                raw = reader.deserializeKeepOpen();
                                reader.parseYSMFooter(raw);
                            }
                        }
                        var bundle = com.micaftic.morpher.resource.bundle.ClientModelBundleAssembler.buildParsedBundle(
                                raw, cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentYsmModel.runtimeId(id));
                        return com.micaftic.morpher.client.model.ModelAssemblyFactory.buildAssembly(bundle, false, false);
                    }
                    public void releaseResourceModel(Object model) {
                        ((com.micaftic.morpher.client.model.ModelAssembly) model).close();
                    }
                    public void pruneResidents(boolean all) {
                        cc.thonly.reverie_dreams.neoforge.compat.sparkle.SparkleClient.pruneResidents(all);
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
