package cc.thonly.reverie_dreams.fabric.datagen.model;

import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

import java.io.StringReader;
import java.util.Arrays;

/** I/O boundary for editor-authored geometry; never allocates UVs or edits model fields. */
public final class AuthoredModels {
    private static final Codec<JsonElement> MODEL = Codec.PASSTHROUGH.xmap(
            value -> value.convert(JsonOps.INSTANCE).getValue(), value -> new Dynamic<>(JsonOps.INSTANCE, value));

    private AuthoredModels() {}

    public static Identifier block(BlockModelGenerators generator, Block block, String suffix) {
        return upload(generator, ModelLocationUtils.getModelLocation(block).withSuffix(suffix));
    }

    public static void item(BlockModelGenerators generator, Block block) {
        Identifier model = upload(generator, ModelLocationUtils.getModelLocation(block.asItem()));
        generator.registerSimpleItemModel(block, model);
    }

    public static Identifier upload(BlockModelGenerators generator, Identifier id) {
        if ((!id.getPath().startsWith("block/") && !id.getPath().startsWith("item/"))
                || Arrays.asList(id.getPath().split("/")).contains("..")) {
            throw new IllegalArgumentException("Invalid authored model " + id);
        }
        String source = "/" + id.getNamespace() + "/datagen/authored_models/" + id.getPath() + ".json";
        JsonElement model = DataProviderHelper.readResource(AuthoredModels.class, source, MODEL);
        if (!model.isJsonObject() || (!model.getAsJsonObject().has("elements") && !model.getAsJsonObject().has("parent"))) {
            throw new IllegalArgumentException("Expected editor-authored geometry or parent model at " + source);
        }
        try {
            CuboidModel.fromStream(new StringReader(model.toString()));
        } catch (RuntimeException error) {
            throw new IllegalArgumentException("Invalid authored model " + id + " from " + source, error);
        }
        generator.modelOutput.accept(id, () -> model);
        return id;
    }
}
