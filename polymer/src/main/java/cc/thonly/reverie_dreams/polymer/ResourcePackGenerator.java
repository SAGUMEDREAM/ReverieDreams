package cc.thonly.reverie_dreams.polymer;

import cc.thonly.reverie_dreams.ReverieDreams;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import eu.pb4.factorytools.api.block.model.generic.BlockStateModelManager;
import eu.pb4.factorytools.api.resourcepack.ModelModifiers;
import eu.pb4.polymer.resourcepack.api.AssetPaths;
import eu.pb4.polymer.resourcepack.api.PackResource;
import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import eu.pb4.polymer.resourcepack.api.ResourcePackBuilder;
import eu.pb4.polymer.resourcepack.extras.api.format.atlas.AtlasAsset;
import eu.pb4.polymer.resourcepack.extras.api.format.blockstate.StateModelVariant;
import eu.pb4.polymer.resourcepack.extras.api.format.item.ItemAsset;
import eu.pb4.polymer.resourcepack.extras.api.format.item.model.BasicItemModel;
import eu.pb4.polymer.resourcepack.extras.api.format.model.ModelAsset;
import eu.pb4.polymer.resourcepack.extras.api.format.model.ModelElement;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.phys.Vec3;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Slf4j
public class ResourcePackGenerator {
    // Keep pack utilities independent of ReverieDreams' block bootstrap.
    public static final Identifier CAST_ROD = Identifier.fromNamespaceAndPath(ReverieDreams.MOD_ID, "heaven/fishing_rod_cast");
    private static final List<String> EXPANDABLE = List.of(
            "wall", "fence", "slab", "stairs", "pressure_plate", "button",
            "glass_pane", "lattice", "bars", "carpet", "chain", "lantern",
            "gensokyo_altar", "chair", "table", "ice_making_machine"
    );
    private static final Vec3 EXPANSION = new Vec3(0.08, 0.08, 0.08);
    public static final Set<String> NAMESPACES = new LinkedHashSet<>();
    public static final Set<HolderResource> HOLDER_RESOURCES_SET = new LinkedHashSet<>();
    public static final List<SignBlock> SIGN_MODELS = new ArrayList<>();

    static {
        NAMESPACES.add(ReverieDreams.MOD_ID);
    }

    public static void registerEvent() {
        PolymerResourcePackUtils.RESOURCE_PACK_AFTER_INITIAL_CREATION_EVENT.register(builder -> {
            builder.addResourceConverter(ResourcePackGenerator::convertSpellcardItemDefinition);
            builder.addResourceConverter(ResourcePackGenerator::fixBilFrameTime);
            builder.addResourceConverter(VanillaPackResources::convert);
            if (!builder.addData(AssetPaths.itemAsset(CAST_ROD),
                    new ItemAsset(new BasicItemModel(Identifier.withDefaultNamespace("item/fishing_rod_cast"))))) {
                throw new IllegalStateException("Cannot register fishing rod display " + CAST_ROD);
            }
            buildVanillaLike(builder);
            buildCustomHolder(builder);
            try (InputStream inputStream = ReverieDreams.class.getResourceAsStream("/assets/minecraft/font/default.json")) {
                byte[] bytes;
                if (inputStream != null) {
                    bytes = inputStream.readAllBytes();
                    builder.addData("assets/minecraft/font/default.json", bytes);
                }
            } catch (Exception e) {
                log.error("Error: ", e);
            }

        });
    }

    static PackResource fixBilFrameTime(String path, PackResource resource) {
        if (!path.startsWith("assets/bil/textures/item/") || !path.endsWith(".png.mcmeta")) {
            return resource;
        }
        // BIL writes zero when a Blockbench texture omits frame_time, even for a
        // single square frame. Vanilla rejects the entire sprite. Use its default.
        String json = resource.asString();
        if (json == null) return resource;
        var metadata = JsonParser.parseString(json);
        if (metadata instanceof JsonObject root && root.get("animation") instanceof JsonObject animation
                && animation.get("frametime") instanceof JsonPrimitive time
                && time.isNumber() && time.getAsBigDecimal().signum() == 0) {
            animation.remove("frametime");
            return PackResource.fromJson(root);
        }
        return resource;
    }

    private static PackResource convertSpellcardItemDefinition(String path, PackResource resource) {
        if (!path.equals("assets/" + ReverieDreams.MOD_ID + "/items/spellcard.json")) {
            return resource;
        }
        String json = resource.asString();
        if (json == null) {
            return resource;
        }
        var definition = JsonParser.parseString(json).getAsJsonObject();
        if (!(definition.get("model") instanceof JsonObject selector)
                || !selector.has("component")
                || !selector.get("component").getAsString().equals(ReverieDreams.MOD_ID + ":danmaku_pattern")
                || !selector.has("fallback")) {
            return resource;
        }
        // The original client has no modded component registry entry. The generated
        // vanilla-compatible fallback is the same generic model it used before.
        definition.add("model", selector.get("fallback"));
        return PackResource.of(definition.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static void buildVanillaLike(ResourcePackBuilder builder) {
        var atlas = AtlasAsset.builder();
        var namespaces = NAMESPACES.stream().map(ModelNamespace::new).toList();

        builder.forEachResource((path, resource) -> {
            for (var namespace : namespaces) {
                if (!namespace.expands(path)) continue;
                // Do not read PNG/audio/font payloads, or parse the same model once
                // for every matching keyword (for example a wall with a lantern).
                var asset = ModelAsset.fromJson(resource.asString());
                if (asset.parent().isPresent()) {
                    var parentId = asset.parent().get();
                    var parent = parentAssetOrReference(builder, parentId);
                    builder.addData(AssetPaths.model(namespace.polymerNamespace(), parentId.getPath()) + ".json",
                            expandedModel(parent));
                }
                if (asset.elements().isPresent()) {
                    builder.addData(path, expandedModel(asset));
                }
                break;
            }
        });
        for (var namespace : namespaces) {
            var polymerify_namespace = namespace.polymerNamespace();
            Map<String, List<StateModelVariant>> map = BlockStateModelManager.UV_LOCKED_MODELS.get(namespace.namespace());
            if (map == null) {
                continue;
            }
            for (var entry : map.entrySet()) {
                var expand = entry.getKey().startsWith("block/") && hasExpandableName(entry.getKey()) ? EXPANSION : Vec3.ZERO;
                for (var v : entry.getValue()) {
                    var suffix = "_uvlock_" + v.x() + "_" + v.y();
                    var modelId = v.model().withSuffix(suffix);
                    var modelBytes = builder.getDataOrSource(AssetPaths.model(v.model()) + ".json");
                    if (modelBytes == null) {
                        log.warn("Missing source model {} for UV-locked variant {}", v.model(), modelId);
                        continue;
                    }
                    var asset = ModelAsset.fromJson(new String(modelBytes, StandardCharsets.UTF_8));

                    if (asset.parent().isPresent()) {
                        var parentId = asset.parent().get();
                        var parentAsset = parentAssetOrReference(builder, parentId);
                        ModelAsset modelAssetExpanded = ModelModifiers.expandModelAndRotateUVLocked(parentAsset, expand, v.x(), v.y());
                        ModelAsset finalModelAsset = isModelWithinBounds(modelAssetExpanded) ? modelAssetExpanded : parentAsset;

                        builder.addData(AssetPaths.model(polymerify_namespace, parentId.getPath() + suffix) + ".json",
                                finalModelAsset);
                        ModelAsset modelAsset = new ModelAsset(
                                Optional.of(Identifier.fromNamespaceAndPath(polymerify_namespace, parentId.getPath() + suffix)), asset.elements(),
                                asset.textures(),
                                asset.display(),
                                asset.guiLight(),
                                asset.ambientOcclusion());
                        builder.addData(AssetPaths.model(modelId) + ".json",
                                modelAsset.toBytes());
                    }
                }
            }

            builder.addResourceConverter(((string, bytes) -> {
                if (!string.contains("_uvlock_") && namespace.expands(string)) {
                    String modelJsonStr = bytes.asString();
                    if (modelJsonStr == null) {
                        return bytes;
                    }
                    var asset = ModelAsset.fromJson(modelJsonStr);
                    return PackResource.of(new ModelAsset(
                            asset.parent().map(x -> Identifier.fromNamespaceAndPath(polymerify_namespace, x.getPath())),
                            asset.elements(), asset.textures(), asset.display(), asset.guiLight(), asset.ambientOcclusion()).toBytes());
                }
                return bytes;
            }));
        }

        for (SignBlock signModel : SIGN_MODELS) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(signModel);
            try {
                String namespace = id.getNamespace();
                Identifier signId = Identifier.parse(signModel.type().name().toLowerCase());
                ModelModifiers.createSignModel(builder, namespace, signId.getPath(), atlas);
            } catch (Exception err) {
                log.error("Can't read model namespace and id {}", id, err);
            }
        }

        builder.addData("assets/minecraft/atlases/blocks.json", atlas.build());
    }

    private static void buildCustomHolder(ResourcePackBuilder builder) {
        if (HOLDER_RESOURCES_SET.isEmpty()) {
            return;
        }
        builder.forEachResource(((path, bytes) -> {
            for (HolderResource holderResource : HOLDER_RESOURCES_SET) {
                var namespace = holderResource.namespace();
                var modelPath = holderResource.modelPath();
                var polymerify_namespace = namespace + "_polymerify";
                if (path.startsWith(modelPath)) {
                    double size = 0.08;
                    final var expansion = new Vec3(size, size, size);
                    String modelJsonStr = bytes.asString();
                    if (modelJsonStr == null) {
                        continue;
                    }
                    var asset = ModelAsset.fromJson(modelJsonStr);
                    if (asset.parent().isPresent()) {
                        var parentId = asset.parent().get();
                        var parentAsset = parentAssetOrReference(builder, parentId);

                        builder.addData(AssetPaths.model(polymerify_namespace, parentId.getPath()) + ".json", new ModelAsset(parentAsset.parent(), parentAsset.elements().map(x -> x.stream()
                                                                                                                                                                                    .map(element -> new ModelElement(element.from().subtract(expansion), element.to().add(expansion),
                                                                                                                                                                                            element.faces(), element.rotation(), element.shade(), element.lightEmission())
                                                                                                                                                                                    ).toList()), parentAsset.textures(), parentAsset.display(), parentAsset.guiLight(), parentAsset.ambientOcclusion()).toBytes());
                    }

                    if (asset.elements().isPresent()) {
                        builder.addData(path, new ModelAsset(asset.parent(), asset.elements().map(x -> x.stream()
                                                                                                        .map(element -> new ModelElement(element.from().subtract(expansion), element.to().add(expansion),
                                                                                                                element.faces(), element.rotation(), element.shade(), element.lightEmission())
                                                                                                        ).toList()), asset.textures(), asset.display(), asset.guiLight(), asset.ambientOcclusion()).toBytes());
                    }
                }
            }
        }));
        for (HolderResource holderResource : HOLDER_RESOURCES_SET) {
            var namespace = holderResource.namespace();
            var modelPath = holderResource.modelPath();
            var polymerify_namespace = namespace + "_polymerify";
            Map<String, List<StateModelVariant>> map = BlockStateModelManager.UV_LOCKED_MODELS.get(namespace);
            if (map == null) {
                continue;
            }

            for (var entry : map.entrySet()) {
                var modelKey = entry.getKey();

                if (!modelKey.contains(modelPath.substring(modelPath.lastIndexOf("/") + 1))) {
                    continue;
                }

                double size = 0.08;
                final var expand = new Vec3(size, size, size);
                for (var v : entry.getValue()) {
                    var suffix = "_uvlock_" + v.x() + "_" + v.y();
                    var modelId = v.model().withSuffix(suffix);

                    var modelData = builder.getData(AssetPaths.model(v.model()) + ".json");
                    if (modelData == null) {
                        continue;
                    }

                    var asset = ModelAsset.fromJson(new String(modelData, StandardCharsets.UTF_8));
                    if (asset.parent().isPresent()) {
                        var parentId = asset.parent().get();
                        var parentBytes = builder.getDataOrSource(AssetPaths.model(parentId) + ".json");
                        if (parentBytes == null) {
                            continue;
                        }
                        var parentAsset = ModelAsset.fromJson(new String(parentBytes, StandardCharsets.UTF_8));

                        ModelAsset modelAsset = ModelModifiers.expandModelAndRotateUVLocked(parentAsset, expand, v.x(), v.y());
                        ModelAsset assetCompare = null;
                        boolean modelWithinBounds = isModelWithinBounds(modelAsset);

                        if (modelWithinBounds) {
                            assetCompare = modelAsset;
                        } else {
                            assetCompare = parentAsset;
                        }

                        builder.addData(
                                AssetPaths.model(polymerify_namespace, parentId.getPath() + suffix) + ".json",
                                assetCompare
                        );

                        builder.addData(
                                AssetPaths.model(modelId) + ".json",
                                new ModelAsset(
                                        Optional.of(Identifier.fromNamespaceAndPath(polymerify_namespace, parentId.getPath() + suffix)),
                                        asset.elements(),
                                        asset.textures(),
                                        asset.display(),
                                        asset.guiLight(),
                                        asset.ambientOcclusion()
                                ).toBytes()
                        );
                    }
                }
            }

            builder.addResourceConverter(((string, bytes) -> {
                if (!string.contains("_uvlock_") && string.startsWith(modelPath)) {
                    String modelJsonStr = bytes.asString();
                    if (modelJsonStr == null) {
                        return bytes;
                    }
                    var asset = ModelAsset.fromJson(modelJsonStr);
                    return PackResource.of(new ModelAsset(
                            asset.parent().map(x -> Identifier.fromNamespaceAndPath(polymerify_namespace, x.getPath())),
                            asset.elements(),
                            asset.textures(),
                            asset.display(),
                            asset.guiLight(),
                            asset.ambientOcclusion()
                    ).toBytes());
                }
                return bytes;
            }));
        }
    }

    private static boolean hasExpandableName(String path) {
        for (String name : EXPANDABLE) {
            if (path.contains(name)) return true;
        }
        return false;
    }

    private static ModelAsset expandedModel(ModelAsset asset) {
        return new ModelAsset(asset.parent(), asset.elements().map(elements -> elements.stream()
                .map(element -> new ModelElement(element.from().subtract(EXPANSION), element.to().add(EXPANSION),
                        element.faces(), element.rotation(), element.shade(), element.lightEmission())).toList()),
                asset.textures(), asset.display(), asset.guiLight(), asset.ambientOcclusion());
    }

    private record ModelNamespace(String namespace, String blockPrefix, String cuisinePrefix, String polymerNamespace) {
        ModelNamespace(String namespace) {
            this(namespace, "assets/" + namespace + "/models/block/",
                    "assets/" + namespace + "/models/block/cuisine/", namespace + "_polymerify");
        }

        boolean expands(String path) {
            return path.startsWith(blockPrefix) && !path.startsWith(cuisinePrefix) && hasExpandableName(path);
        }
    }

    private static ModelAsset parentAssetOrReference(ResourcePackBuilder builder, Identifier parentId) {
        byte[] data = builder.getDataOrSource(AssetPaths.model(parentId) + ".json");
        if (data != null) {
            return ModelAsset.fromJson(new String(data, StandardCharsets.UTF_8));
        }
        // Vanilla/builtin parents need not be bundled: the client already provides them.
        // Keep the reference in the generated alias instead of aborting the whole pack.
        if (!parentId.getNamespace().equals("minecraft")) {
            log.warn("Parent model {} is not bundled; retaining its external reference", parentId);
        }
        return ModelAsset.fromJson("{\"parent\":\"" + parentId + "\"}");
    }

    private static boolean isModelWithinBounds(ModelAsset asset) {
        if (asset.elements().isEmpty()) {
            return true;
        }

        for (ModelElement element : asset.elements().get()) {
            Vec3 from = element.from();
            Vec3 to = element.to();
//            System.out.println("From: " + element.from() + " To: " + element.to());

            // 四舍五入到 3 位小数后比较
            double fx = Math.round(from.x * 1000) / 1000.0;
            double fy = Math.round(from.y * 1000) / 1000.0;
            double fz = Math.round(from.z * 1000) / 1000.0;
            double tx = Math.round(to.x * 1000) / 1000.0;
            double ty = Math.round(to.y * 1000) / 1000.0;
            double tz = Math.round(to.z * 1000) / 1000.0;

            if (fx < -16 || fy < -16 || fz < -16 || tx > 32 || ty > 32 || tz > 32) {
                return false;
            }
        }
        return true;
    }

    public record HolderResource(Block block, String namespace, String modelPath) {
        public static HolderResource of(Block block) {
            Identifier blockId = BuiltInRegistries.BLOCK.getKey(block);
            String namespace = blockId.getNamespace();
            String path = blockId.getPath();
            String modelPath = "assets/%s/models/block/%s".formatted(namespace, path);
            return new HolderResource(block, namespace, modelPath);
        }
    }
}
