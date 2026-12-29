package cc.thonly.reverie_dreams.data.skin;

import cc.thonly.reverie_dreams.data.npc.NPCRoleType;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/** A role's ordered wardrobe. Skin IDs are already stored and synchronized by the entity. */
public record NPCSkinSet(NPCRoleType role, List<Choice> choices) {
    public static final Codec<NPCSkinSet> BY_REGISTRY_CODEC = Codec.lazyInitialized(() ->
            BuiltInRegistryProviders.NPC_SKIN_SET.byNameCodec());

    public NPCSkinSet {
        Objects.requireNonNull(role);
        choices = List.copyOf(choices);
        if (choices.isEmpty() || choices.getFirst().skin() != role.getSkinType()) {
            throw new IllegalArgumentException("First skin must be the default for " + role.getId());
        }
        var seen = new HashSet<Identifier>();
        for (Choice choice : choices) {
            if (!seen.add(choice.skin().getId())) {
                throw new IllegalArgumentException("Duplicate skin for " + role.getId() + ": " + choice.skin().getId());
            }
        }
    }

    public record Choice(SkinType skin, String translationKey) {
        public Choice {
            Objects.requireNonNull(skin);
            Objects.requireNonNull(translationKey);
        }

        public Component name() {
            return Component.translatable(translationKey);
        }
    }

    public @Nullable Choice find(SkinType skin) {
        for (Choice choice : choices) {
            if (choice.skin() == skin) return choice;
        }
        return null;
    }
}
