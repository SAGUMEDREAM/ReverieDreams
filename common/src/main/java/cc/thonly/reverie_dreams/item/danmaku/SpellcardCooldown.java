package cc.thonly.reverie_dreams.item.danmaku;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.UseCooldown;

import java.util.Optional;


/**
 * Uses the vanilla cooldown component so the server check and slot overlay read the same group.
 */
final class SpellcardCooldown {
    private static final String PREFIX = "cooldown/spellcard/";

    private SpellcardCooldown() {
    }

    static void ensureGroup(ItemStack stack, Identifier pattern) {
        Identifier group = ReverieDreams.id(PREFIX + pattern.getNamespace() + "/" + pattern.getPath());
        UseCooldown existing = stack.get(DataComponents.USE_COOLDOWN);
        if (existing == null || !existing.cooldownGroup().equals(Optional.of(group))) {
            stack.set(DataComponents.USE_COOLDOWN, new UseCooldown(2f, Optional.of(group)));
        }
    }
}
