package cc.thonly.reverie_dreams.client.renderer.entity;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.client.renderer.entity.state.NPCAvatarRenderState;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentYsmModel;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.architectury.event.events.client.ClientLifecycleEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.registry.ReloadListenerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.entity.LivingEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/** Client boundary: optional model implementations never link into server NPC definitions. */
public final class NPCModelRendering {
    private static final Logger LOG = LoggerFactory.getLogger(NPCModelRendering.class);
    private static final Map<String, Optional<Object>> RESIDENT_MODELS = new HashMap<>();
    private static final Set<String> RENDER_FAILURES = new HashSet<>();
    private static Backend backend;
    private static boolean registered;
    private NPCModelRendering() {}
    public static void install(Backend value) {
        backend = value;
        if (registered) return;
        registered = true;
        ReloadListenerRegistry.register(PackType.CLIENT_RESOURCES, (state, prepare, barrier, apply) ->
                CompletableFuture.completedFuture(state.resourceManager()).thenCompose(barrier::wait)
                        .thenRunAsync(NPCModelRendering::clearResources, apply), ReverieDreams.id("npc_ysm_models"));
        ClientTickEvent.CLIENT_POST.register(client -> backend.pruneResidents(false));
        ClientLifecycleEvent.CLIENT_STOPPING.register(client -> clearResources());
    }
    /** Private assemblies never enter the provider's player model catalog. Client thread only. */
    public static Object resourceModel(String id) {
        if (backend == null || !ResidentYsmModel.isValid(id) || id.isEmpty()) return null;
        return RESIDENT_MODELS.computeIfAbsent(id, key -> {
            var path = ResidentYsmModel.resource(key);
            try {
                var resource = Minecraft.getInstance().getResourceManager().getResource(path);
                if (resource.isEmpty()) {
                    LOG.warn("NPC YSM resource missing: {}", path);
                    return Optional.empty();
                }
                try (var input = resource.get().open()) {
                    return Optional.ofNullable(backend.loadResourceModel(key, input.readAllBytes()));
                }
            } catch (Exception failure) {
                LOG.warn("Cannot load NPC YSM resource {}", path, failure);
                return Optional.empty();
            }
        }).orElse(null);
    }
    private static void clearResources() {
        if (backend == null) return;
        backend.pruneResidents(true);
        for (var model : RESIDENT_MODELS.values()) model.ifPresent(value -> {
            try { backend.releaseResourceModel(value); }
            catch (RuntimeException failure) { LOG.warn("Cannot release NPC YSM resource", failure); }
        });
        RESIDENT_MODELS.clear();
        RENDER_FAILURES.clear();
    }
    public static boolean render(NPCAvatarRenderState state, float yaw, float partialTick,
                                 PoseStack pose, SubmitNodeCollector collector) {
        if (backend == null || RENDER_FAILURES.contains(state.modelId)) return false;
        try {
            return backend.render(state, yaw, partialTick, pose, collector);
        } catch (RuntimeException failure) {
            RENDER_FAILURES.add(state.modelId);
            LOG.warn("NPC model rendering failed for {}", state.modelId, failure);
            return false;
        }
    }
    public static void remove(LivingEntity entity) {
        if (backend != null) backend.remove(entity);
    }
    public interface Backend {
        boolean render(NPCAvatarRenderState state, float yaw, float partialTick, PoseStack pose, SubmitNodeCollector collector);
        void remove(LivingEntity entity);
        Object loadResourceModel(String id, byte[] data) throws Exception;
        void releaseResourceModel(Object model);
        void pruneResidents(boolean all);
    }
}
