package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.resources.Identifier;

/** Developer filename IDs; safe to load on a dedicated server without any model library. */
public final class ResidentYsmModel {
    public static final Codec<String> CODEC = Codec.STRING.validate(value -> isValid(value)
            ? DataResult.success(value) : DataResult.error(() -> "ysm_model must be a lowercase filename ID without extension"));
    private ResidentYsmModel() {}
    public static boolean isValid(String value) {
        return value != null && (value.isEmpty() || value.length() <= 128 && !value.endsWith(".ysm") && value.matches("[a-z0-9_-][a-z0-9_.-]*"));
    }
    public static Identifier resource(String id) {
        if (!isValid(id) || id.isEmpty()) throw new IllegalArgumentException("Invalid YSM filename ID: " + id);
        return ReverieDreams.id("ysm_model/" + id + ".ysm");
    }
    public static String runtimeId(String id) {
        resource(id);
        return "reverie_dreams:resident_ysm/" + id;
    }
}
