package cc.thonly.reverie_dreams.registry;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.api.registry.BookPageManager;
import cc.thonly.reverie_dreams.api.registry.callback.RegistryProviderReloadCallback;
import cc.thonly.reverie_dreams.api.registry.callback.RegistryProviderTagReloadCallback;
import cc.thonly.reverie_dreams.recipe.RecipeManager;
import cc.thonly.reverie_dreams.registry.impl.RegistryProvider;
import cc.thonly.reverie_dreams.server.CookingInputRecipeManager;
import cc.thonly.reverie_dreams.server.ItemCateManager;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import dev.architectury.registry.ReloadListenerRegistry;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.stream.Stream;
import cc.thonly.reverie_dreams.ai.npc.NPCItemNames;
import cc.thonly.reverie_dreams.ai.npc.NPCPersonas;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentDefinition;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentCharacters;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentArchives;

@SuppressWarnings({"rawtypes", "unchecked"})
@Slf4j
public class ResourceReloadManager {
    public static void initialize() {
        ReloadListenerRegistry.register(PackType.SERVER_DATA, ResourceReloadManager::reload, ReverieDreams.id("data_reload"));
    }

    public static CompletableFuture<Void> reload(PreparableReloadListener.SharedState sharedState, Executor prepareExecutor, PreparableReloadListener.PreparationBarrier barrier, Executor applyExecutor) {
        ResourceManager manager = sharedState.resourceManager();

        return CompletableFuture.completedFuture(manager).thenCompose(barrier::wait).thenAccept((rm) -> {
            RecipeManager.onReload(rm);
            NPCPersonas.reload(rm);
            NPCItemNames.reload(rm);
            for (var entry : BuiltInRegistryProviders.ROOT.entrySet()) {
                RegistryProvider<?> registry = entry.getValue();

                if (registry.isReloadable()) {
                    registry.reload(rm);
                    RegistryProviderReloadCallback.EVENT.invoker().onLoad(registry);
                }
                registry.unboundTag();
                reloadTag(registry, rm);
                Stream<? extends HolderSet.Named<?>> namedStream = registry.listTags();
                namedStream.forEach((Consumer<HolderSet.Named>) holders -> {
                    RegistryProviderTagReloadCallback.EVENT.invoker().onLoad((RegistryProvider) registry, holders);
                });
                registry.validate();
            }
            ResidentDefinition.reload(rm);
            ResidentCharacters.reload(rm);
            ResidentArchives.reload(rm);
            CookingInputRecipeManager.getInstance().clearItems();
            ItemCateManager.getInstance().clearTags();
            BookPageManager.getInstance().reload();
        });
    }

    public static <T> void reloadTag(RegistryProvider<T> registry, ResourceManager manager) {
        String directory = "tags/" + registry.key().identifier().getPath();
        var converter = FileToIdConverter.json(directory);
        Map<Identifier, List<TagLoader.EntryWithSource>> entries = new LinkedHashMap<>();
        converter.listMatchingResourceStacks(manager).entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            Identifier id = converter.fileToId(entry.getKey());
            List<TagLoader.EntryWithSource> values = entries.computeIfAbsent(id, ignored -> new ArrayList<>());
            for (Resource resource : entry.getValue()) {
                try (var reader = resource.openAsReader()) {
                    RegistryTagSet parsed = RegistryTagSet.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
                    if (parsed.replace()) values.clear();
                    parsed.entries().forEach(value -> values.add(new TagLoader.EntryWithSource(value, resource.sourcePackId())));
                } catch (IOException | RuntimeException failure) {
                    log.error("Failed to load tag {} from {}", id, resource.sourcePackId(), failure);
                }
            }
        });
        var loader = new TagLoader<Holder<T>>((id, required) -> registry.get(ResourceKey.create(registry.key(), id)), directory);
        Map<TagKey<T>, List<Holder<T>>> resolved = new LinkedHashMap<>();
        loader.build(entries).entrySet().stream().sorted(Map.Entry.comparingByKey())
                .forEach(entry -> resolved.put(TagKey.create(registry.key(), entry.getKey()), entry.getValue()));
        registry.bindTags(resolved);
    }
}
