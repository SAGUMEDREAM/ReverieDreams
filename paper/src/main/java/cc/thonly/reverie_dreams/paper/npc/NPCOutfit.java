package cc.thonly.reverie_dreams.paper.npc;

import net.kyori.adventure.text.Component;

import java.util.Objects;

/** A server-declared choice. Its identity is independent of the role's registry key. */
public record NPCOutfit(String id, String model, String translationKey, String fallback) {
    public NPCOutfit {
        if (!validId(id))
            throw new IllegalArgumentException("Invalid NPC skin ID");
        if (!"slim".equals(model) && !"wide".equals(model)) throw new IllegalArgumentException("Unknown arm model");
        Objects.requireNonNull(translationKey);
        Objects.requireNonNull(fallback);
    }

    static boolean validId(String id) {
        return id != null && id.length() <= 256
                && id.matches("[a-z0-9_.-]+:[a-z0-9_.-]+(?:/[a-z0-9_.-]+)*")
                && !id.contains("..") && !id.startsWith(".:") && !id.contains(":./")
                && !id.contains("/./") && !id.endsWith("/.") && !id.endsWith(":.");
    }

    public Component name() { return Component.translatable(translationKey).fallback(fallback); }
    String variant() { return "wide".equals(model) ? "classic" : "slim"; }
}
