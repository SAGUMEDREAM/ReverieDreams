package cc.thonly.reverie_dreams.paper.npc;

import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.profile.PlayerTextures;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.HashSet;
import java.util.UUID;

/** The role ID, default skin and alternate skin IDs are separate registries. */
public record NPCRole(String id, String skinId, String textureKey, String model,
                      String translationKey, String fallbackName, List<NPCOutfit> outfits) {
    public NPCRole {
        outfits = List.copyOf(outfits);
        if (!outfits.getFirst().id().equals(skinId)) throw new IllegalArgumentException("Invalid default NPC skin");
        var ids = new HashSet<String>();
        for (var outfit : outfits) if (!ids.add(outfit.id())) throw new IllegalArgumentException("Duplicate NPC outfit");
    }

    public NPCOutfit outfit(String skin) {
        for (var option : outfits) if (option.id().equals(skin)) return option;
        throw new IllegalArgumentException("Outfit does not belong to " + id);
    }

    public Component displayName() {
        return Component.translatable(translationKey).fallback(fallbackName);
    }

    public ResolvableProfile profile() { return profile(null); }

    ResolvableProfile profile(SkinTexture signed) {
        var profile = ResolvableProfile.resolvableProfile()
                .uuid(UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8))).name("ReverieNPC");
        // ResourceTexture adds textures/ and .png. The key deliberately contains neither.
        if (signed != null) profile.addProperty(signed.property());
        else if (textureKey != null) {
            profile.skinPatch(patch -> patch.body(Key.key(textureKey)).model(
                    "wide".equals(model) ? PlayerTextures.SkinModel.CLASSIC : PlayerTextures.SkinModel.SLIM));
        }
        return profile.build();
    }
}
