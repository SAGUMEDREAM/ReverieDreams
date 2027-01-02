package cc.thonly.reverie_dreams.item.danmaku;

import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuDefaults;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.DanmakuPatternRuntime;
import cc.thonly.reverie_dreams.paper.spellcard.PatternLibrary;
import cc.thonly.reverie_dreams.paper.util.Ids;
import cc.thonly.reverie_dreams.registry.content.danmaku.soku.SokuMoves;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.DyedItemColor;
import net.momirealms.craftengine.core.entity.player.InteractionResult;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.NamespacedKey;
import org.bukkit.SoundCategory;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;

/** The server holds the pattern ID. Vanilla only sees the selected item model, colour and cooldown. */
public final class PatternItems {
    public static final String CARD = "reverie_dreams:spellcard";
    public static final String TECHNIQUE = "reverie_dreams:combat_technique";
    private static final NamespacedKey PATTERN = Ids.namespacedKey("danmaku_pattern");

    private PatternItems() {}

    public static ItemStack create(Identifier id) {
        if (PatternLibrary.find(id).isEmpty()) throw new IllegalArgumentException("Unregistered pattern " + id);
        var move = SokuMoves.find(id);
        String itemId = move == null ? CARD : TECHNIQUE;
        var definition = CraftEngineItems.byId(itemId);
        if (definition == null) throw new IllegalStateException("Missing CE item " + itemId);
        var stack = definition.buildBukkitItem();
        stack.editPersistentDataContainer(data -> data.set(PATTERN, PersistentDataType.STRING, id.toString()));
        var server = CraftItemStack.asNMSCopy(stack);
        SpellcardCooldown.ensureGroup(server, id);
        if (move != null) {
            server.set(DataComponents.ITEM_NAME, Component.translatableWithFallback(
                    "item.reverie_dreams.combat_technique.named", "%s · %s",
                    Component.translatable(move.characterKey()), DanmakuDefaults.displayName(id)));
        } else {
            server.set(DataComponents.ITEM_NAME, DanmakuDefaults.itemName(id));
            server.set(DataComponents.DYED_COLOR, new DyedItemColor(DanmakuDefaults.difficultyColor(id)));
            var model = SpellcardArt.itemModel(id);
            if (model != null) server.set(DataComponents.ITEM_MODEL, model);
        }
        return CraftItemStack.asCraftMirror(server);
    }

    public static boolean armed(ItemStack stack) {
        var id = pattern(stack);
        if (id == null) return false;
        if (SokuMoves.find(id) != null) return true;
        var source = CraftItemStack.asNMSCopy(stack);
        return source.getDamageValue() < source.getMaxDamage();
    }

    /** Resolve the current server hand for every use. The client never names a pattern or its cooldown. */
    public static InteractionResult cast(ServerPlayer player, InteractionHand hand) {
        if (!player.isAlive() || player.isSpectator()) return InteractionResult.FAIL;
        var source = player.getItemInHand(hand);
        var held = CraftItemStack.asCraftMirror(source);
        var id = pattern(held);
        if (id == null) return held.getPersistentDataContainer().has(PATTERN)
                ? InteractionResult.FAIL : InteractionResult.PASS;
        boolean technique = SokuMoves.find(id) != null;
        if (!technique && source.getDamageValue() >= source.getMaxDamage()) return InteractionResult.FAIL;
        SpellcardCooldown.ensureGroup(source, id);
        var cooldowns = player.getCooldowns();
        if (cooldowns.isOnCooldown(source)) return InteractionResult.FAIL;
        var world = player.level();
        var runtime = technique ? DanmakuPatternRuntime.castFromFacing(world, player, id)
                : DanmakuPatternRuntime.cast(world, player, id);
        if (runtime == null) return InteractionResult.FAIL;
        cooldowns.addCooldown(source, Math.max(technique ? 10 : 40, runtime.getPattern().timing().duration()));
        if (technique) {
            world.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, player.getSoundSource(), .6f, 1);
        } else {
            if (!player.hasInfiniteMaterials()) source.setDamageValue(source.getDamageValue() + 1);
            var owner = player.getBukkitEntity();
            owner.getWorld().playSound(owner.getEyeLocation(), "reverie_dreams:spell_card",
                    SoundCategory.PLAYERS, 1, 1);
        }
        return InteractionResult.SUCCESS_AND_CANCEL;
    }

    public static @Nullable Identifier pattern(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        var ce = CraftEngineItems.getCustomItemId(stack);
        if (ce == null || !(ce.asString().equals(CARD) || ce.asString().equals(TECHNIQUE))) return null;
        var data = stack.getPersistentDataContainer();
        if (!data.has(PATTERN, PersistentDataType.STRING)) return null;
        String value = data.get(PATTERN, PersistentDataType.STRING);
        if (value == null || !value.contains(":")) return null;
        var id = Identifier.tryParse(value);
        if (id == null || PatternLibrary.find(id).isEmpty()) return null;
        return (SokuMoves.find(id) != null) == ce.asString().equals(TECHNIQUE) ? id : null;
    }
}
