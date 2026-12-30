package cc.thonly.reverie_dreams.paper.ofuda;

import net.kyori.adventure.text.Component;
import net.momirealms.craftengine.bukkit.util.DirectionUtils;
import net.momirealms.craftengine.core.entity.player.InteractionHand;
import net.momirealms.craftengine.core.entity.player.InteractionResult;
import net.momirealms.craftengine.core.item.behavior.ItemBehavior;
import net.momirealms.craftengine.core.util.Key;
import net.momirealms.craftengine.core.world.World;
import net.momirealms.craftengine.core.world.context.InteractEntityContext;
import net.momirealms.craftengine.core.world.context.UseOnContext;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

final class OfudaItem extends ItemBehavior {
    private final Ofuda kind;

    OfudaItem(Key key) {
        kind = Ofuda.of(key);
        if (kind.placed()) throw new IllegalArgumentException("Expected a handheld ofuda");
    }

    static EquipmentSlot slot(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? EquipmentSlot.HAND : EquipmentSlot.OFF_HAND;
    }

    static Component message(String key, String fallback, Component... arguments) {
        return Component.translatable("message.reverie_dreams.ofuda." + key, arguments).fallback(fallback);
    }

    @Override public InteractionResult use(World world, net.momirealms.craftengine.core.entity.player.Player user,
                                           InteractionHand hand) {
        if (!OfudaModule.enabled() || user == null || kind == Ofuda.BOUNDARY) return InteractionResult.PASS;
        var player = (Player) user.platformPlayer();
        var item = held(player, hand);
        if (item == null) return InteractionResult.FAIL;
        boolean success = switch (kind) {
            case SEALING, EXORCISM -> OfudaModule.instance().projectiles.launch(player, item, kind);
            case PURIFYING -> OfudaEffects.purify(player);
            case REVEALING -> reveal(player);
            default -> false;
        };
        if (!success) return InteractionResult.FAIL;
        return finish(player, hand, item, true);
    }

    @Override public InteractionResult useOnBlock(UseOnContext context) {
        if (!OfudaModule.enabled() || context.getPlayer() == null) return InteractionResult.PASS;
        if (kind != Ofuda.BOUNDARY)
            return use(context.getLevel(), context.getPlayer(), context.getHand());
        var player = (Player) context.getPlayer().platformPlayer();
        var held = held(player, context.getHand());
        if (held == null) return InteractionResult.FAIL;
        var pos = context.getClickedPos();
        var block = player.getWorld().getBlockAt(pos.x(), pos.y(), pos.z());
        if (OfudaModule.instance().travel.open(player, block, DirectionUtils.toBlockFace(context.getClickedFace())))
            return finish(player, context.getHand(), held, false);
        return InteractionResult.SUCCESS_AND_CANCEL;
    }

    @Override public InteractionResult useOnEntity(InteractEntityContext context) {
        if (!OfudaModule.enabled() || context.getPlayer() == null || context.getTarget() == null
                || !(context.getTarget().platformEntity() instanceof LivingEntity target)
                || kind == Ofuda.BOUNDARY || kind == Ofuda.REVEALING) return InteractionResult.PASS;
        var player = (Player) context.getPlayer().platformPlayer();
        var item = held(player, context.getHand());
        if (item == null) return InteractionResult.FAIL;
        boolean success = switch (kind) {
            case SEALING -> OfudaEffects.seal(target, player);
            case PURIFYING -> OfudaEffects.canPurify(player, target) && OfudaEffects.purify(target);
            case EXORCISM -> OfudaEffects.exorcise(target, player, true);
            default -> false;
        };
        if (!success) return InteractionResult.PASS;
        return finish(player, context.getHand(), item, kind != Ofuda.EXORCISM);
    }

    private ItemStack held(Player player, InteractionHand hand) {
        var item = player.getInventory().getItem(slot(hand));
        return player.isOnline() && !player.isDead() && player.getGameMode() != GameMode.SPECTATOR
                && kind.matches(item) && !player.hasCooldown(item) ? item.clone() : null;
    }

    private InteractionResult finish(Player player, InteractionHand hand, ItemStack item, boolean sound) {
        var slot = slot(hand);
        if (kind.cooldown > 0) player.setCooldown(item, kind.cooldown);
        var current = player.getInventory().getItem(slot);
        if (player.getGameMode() != GameMode.CREATIVE && item.isSimilar(current))
            player.getInventory().setItem(slot, current.subtract());
        player.swingHand(slot);
        if (sound) player.getWorld().playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN,
                SoundCategory.PLAYERS, .8f, kind == Ofuda.EXORCISM ? 1.15f : 1.2f);
        return InteractionResult.SUCCESS_AND_CANCEL;
    }

    private static boolean reveal(Player player) {
        var center = player.getLocation();
        int count = 0;
        for (var target : player.getWorld().getNearbyLivingEntities(center, 16)) {
            if (OfudaEffects.hostile(target, player) && OfudaEffects.supernatural(target)
                    && center.distanceSquared(target.getLocation()) <= 256
                    && OfudaEffects.add(target, PotionEffectType.GLOWING, 200, 0)) count++;
        }
        player.sendActionBar(message("revealed", "照见 %s 个目标。", Component.text(count)));
        return count > 0;
    }
}
