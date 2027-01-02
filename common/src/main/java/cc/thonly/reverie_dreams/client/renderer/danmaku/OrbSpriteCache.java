package cc.thonly.reverie_dreams.client.renderer.danmaku;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.HashMap;

/**
 * Captures known generated projectile models. A new baked identity invalidates the cache on reload.
 */
public final class OrbSpriteCache {
    private static final int TEST_DYE = 0x5ABCEF;
    private static final int WHITE = 0xFFFFFFFF;
    private static final Identifier GENERATED = Identifier.withDefaultNamespace("models/item/generated.json");
    private final Map<Item, Entry> entries = Map.of(
            DanmakuTypes.BALL.getItemHolder().asItem(), new Entry("ball"),
            DanmakuTypes.MEDIUM_ORB.getItemHolder().asItem(), new Entry("medium_orb"),
            DanmakuTypes.HIGHLIGHT_ORB.getItemHolder().asItem(), new Entry("highlight_orb"),
            DanmakuTypes.LIGHT_ORB.getItemHolder().asItem(), new Entry("light_orb")
    );
    private final Map<Item, Entry> billboards = new HashMap<>();
    private final Map<Item, Entry> flatSprites = new HashMap<>();

    /** Keeps the complete baked mesh, including extrusion visible near the edge of the screen. */
    @Nullable
    public Sprite resolveBillboard(ItemStack stack, ItemModelResolver resolver) {
        return resolveProjectile(stack, resolver, billboards, ItemDisplayContext.FIXED);
    }

    @Nullable
    public Sprite resolveFlat(ItemStack stack, ItemModelResolver resolver) {
        return resolveProjectile(stack, resolver, flatSprites, ItemDisplayContext.GUI);
    }

    @Nullable
    private Sprite resolveProjectile(ItemStack stack, ItemModelResolver resolver, Map<Item, Entry> sprites,
                                     ItemDisplayContext context) {
        if (sprites.isEmpty()) {
            for (var type : BuiltInRegistryProviders.DANMAKU_TYPE.values()) {
                if (ReverieDreams.MOD_ID.equals(type.getId().getNamespace())) {
                    sprites.put(type.getItemHolder().asItem(), new Entry(type.getId().getPath(), false, context));
                }
            }
        }
        return resolve(stack, resolver, sprites.get(stack.getItem()));
    }

    @Nullable
    public Sprite resolve(ItemStack stack, ItemModelResolver resolver) {
        return resolve(stack, resolver, entries.get(stack.getItem()));
    }

    @Nullable
    private Sprite resolve(ItemStack stack, ItemModelResolver resolver, Entry entry) {
        if (entry == null || !entry.id.equals(stack.get(DataComponents.ITEM_MODEL)) || stack.hasFoil()) {
            return null;
        }
        Minecraft client = Minecraft.getInstance();
        ItemModel model = client.getModelManager().getItemModel(entry.id);
        if (entry.baked != model) {
            entry.baked = model;
            entry.plain = null;
            entry.dyed = null;
            if (!entry.isOverridden(client.getResourceManager())) {
                ItemStack sample = stack.getItem().getDefaultInstance();
                sample.remove(DataComponents.DYED_COLOR);
                entry.plain = capture(resolver, sample, entry, false);
                sample.set(DataComponents.DYED_COLOR, new DyedItemColor(TEST_DYE));
                entry.dyed = capture(resolver, sample, entry, true);
            }
        }
        return stack.has(DataComponents.DYED_COLOR) ? entry.dyed : entry.plain;
    }

    @Nullable
    private static Sprite capture(ItemModelResolver resolver, ItemStack sample, Entry entry, boolean dyed) {
        Identifier id = entry.id;
        boolean frontOnly = entry.frontOnly;
        CapturedItem output = new CapturedItem();
        resolver.updateForTopItem(output, sample, entry.context, null, null, 0);
        // Atlas animation changes texels; the baked geometry and UVs remain fixed.
        if (output.layerCount != 1 || output.special) {
            return null;
        }
        var layer = output.layer;
        var tints = layer.tintLayers();
        if (dyed ? tints.size() != 2 || tints.getInt(0) != WHITE || tints.getInt(1) != (0xFF000000 | TEST_DYE)
                : !tints.isEmpty()) {
            return null;
        }
        PoseStack local = new PoseStack();
        output.itemTransform.apply(false, local.last());
        local.last().mulPose(output.localTransform);
        var faces = new ArrayList<Face>(dyed ? 2 : 1);
        var textures = new ArrayList<TextureAtlasSprite>();
        int frontFaces = 0;
        for (var quad : layer.prepareQuadList()) {
            var material = quad.materialInfo();
            if (material.lightEmission() != 0 || (material.itemRenderType() != Sheets.cutoutItemSheet()
                    && (frontOnly || material.itemRenderType() != Sheets.translucentItemSheet()))) {
                return null;
            }
            Vector3f normal = local.last().transformNormal(quad.direction().getUnitVec3f(), new Vector3f());
            // The existing renderer turns fixed-context models 180 degrees about the camera's up axis.
            boolean front = normal.z() <= -0.999f;
            if (frontOnly && !front) continue;
            if (front) frontFaces++;
            int tint = material.tintIndex();
            boolean overlay = dyed && tint == 1;
            Identifier expected = id.withPath("item/" + id.getPath() + (overlay ? "_overlay" : ""));
            if ((tint != 0 && tint != -1 && !overlay) || !material.sprite().contents().name().equals(expected)) {
                return null;
            }
            float[] vertices = new float[4 * Face.STRIDE];
            if (!textures.contains(material.sprite())) textures.add(material.sprite());
            for (int i = 0; i < 4; i++) {
                Vector3f point = local.last().pose().transformPosition(quad.position(i), new Vector3f());
                int vertex = i * Face.STRIDE;
                vertices[vertex] = point.x;
                vertices[vertex + 1] = point.y;
                vertices[vertex + 2] = point.z;
                vertices[vertex + 3] = UVPair.unpackU(quad.packedUV(i));
                vertices[vertex + 4] = UVPair.unpackV(quad.packedUV(i));
            }
            normal.normalize();
            faces.add(new Face(vertices, overlay, normal.x, normal.y, normal.z, material.itemRenderType()));
        }
        if (frontFaces != (dyed ? 2 : 1) || faces.getFirst().dyed || (dyed && !faces.getLast().dyed)) {
            return null;
        }
        var groups = new LinkedHashMap<RenderType, ArrayList<Face>>();
        for (Face face : faces) groups.computeIfAbsent(face.renderType(), ignored -> new ArrayList<>()).add(face);
        Part[] parts = groups.entrySet().stream().map(e -> new Part(e.getKey(), e.getValue().toArray(Face[]::new))).toArray(Part[]::new);
        return new Sprite(faces.toArray(Face[]::new), textures.toArray(TextureAtlasSprite[]::new), parts);
    }

    public record Sprite(Face[] faces, TextureAtlasSprite[] textures, Part[] parts, Face[] glowFaces) {
        public Sprite(Face[] faces, TextureAtlasSprite[] textures, Part[] parts) {
            // Only replay the two textured sides. Extruded pixel edges stay on the original mesh.
            this(faces, textures, parts, Arrays.stream(faces)
                    .filter(face -> Math.abs(face.normalZ()) >= .999f).toArray(Face[]::new));
        }

        public boolean supportsInstancing() {
            return parts.length == 1 && parts[0].renderType() == Sheets.cutoutItemSheet();
        }
    }

    public record Part(RenderType renderType, Face[] faces) {
    }

    public record Face(float[] vertices, boolean dyed, float normalX, float normalY, float normalZ, RenderType renderType) {
        static final int STRIDE = 5;
    }

    private static final class Entry {
        final Identifier id;
        final boolean frontOnly;
        final ItemDisplayContext context;
        ItemModel baked;
        Sprite plain;
        Sprite dyed;

        Entry(String path) {
            this(path, true, ItemDisplayContext.FIXED);
        }

        Entry(String path, boolean frontOnly, ItemDisplayContext context) {
            this.id = ReverieDreams.id("danmaku/" + path);
            this.frontOnly = frontOnly;
            this.context = context;
        }

        boolean isOverridden(ResourceManager resources) {
            return resources.getResourceStack(id.withPath("items/" + id.getPath() + ".json")).size() != 1
                    || resources.getResourceStack(id.withPath("models/item/" + id.getPath() + ".json")).size() != 1
                    || resources.getResourceStack(id.withPath("models/item/" + id.getPath() + "_dyed.json")).size() != 1
                    || resources.getResourceStack(GENERATED).size() > 1;
        }
    }

    private static final class CapturedItem extends ItemStackRenderState {
        private final LayerRenderState layer = new LayerRenderState() {
            @Override
            public void setItemTransform(ItemTransform transform) {
                CapturedItem.this.itemTransform = transform;
            }

            @Override
            public void setLocalTransform(Matrix4fc transform) {
                CapturedItem.this.localTransform = transform;
            }

            @Override
            public <T> void setupSpecialModel(SpecialModelRenderer<T> renderer, @Nullable T argument) {
                CapturedItem.this.special = true;
            }
        };
        private ItemTransform itemTransform = ItemTransform.NO_TRANSFORM;
        private Matrix4fc localTransform = new Matrix4f();
        private int layerCount;
        private boolean special;

        @Override
        public LayerRenderState newLayer() {
            layerCount++;
            return layer;
        }
    }
}
