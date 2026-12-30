package cc.thonly.reverie_dreams.paper.ofuda;

import cc.thonly.reverie_dreams.paper.util.Ids;
import net.kyori.adventure.text.Component;
import net.momirealms.craftengine.bukkit.item.behavior.BlockItemBehavior;
import net.momirealms.craftengine.core.entity.player.InteractionHand;
import net.momirealms.craftengine.core.entity.player.InteractionResult;
import net.momirealms.craftengine.core.util.Key;
import net.momirealms.craftengine.core.world.World;
import net.momirealms.craftengine.core.world.context.BlockPlaceContext;
import net.momirealms.craftengine.core.world.context.UseOnContext;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.UUID;

final class OfudaBlockItem extends BlockItemBehavior {
    private static final NamespacedKey ROUTE = Ids.namespacedKey("ofuda_route");
    private final Ofuda kind;

    OfudaBlockItem(Key id) {
        super(id);
        this.kind = Ofuda.of(id);
        if (!kind.placed()) throw new IllegalArgumentException("Invalid placed ofuda " + id);
    }

    private static UUID channel(ItemStack item, UUID fallback) {
        var tag = item.getPersistentDataContainer().get(ROUTE, PersistentDataType.STRING);
        if (tag == null) return fallback;
        try { return UUID.fromString(tag); }
        catch (IllegalArgumentException malformed) { return fallback; }
    }

    @Override public InteractionResult useOnBlock(UseOnContext context) {
        if (!OfudaModule.enabled() || context.getPlayer() == null) return InteractionResult.FAIL;
        var player = (Player) context.getPlayer().platformPlayer();
        var hand = OfudaItem.slot(context.getHand());
        var item = player.getInventory().getItem(hand);
        if (!kind.matches(item) || player.hasCooldown(item)) return InteractionResult.FAIL;
        if (kind == Ofuda.GUIDANCE && player.isSneaking()) {
            var pos = context.getClickedPos();
            var marker = OfudaController.at(player.getWorld().getBlockAt(pos.x(), pos.y(), pos.z()));
            if (marker != null && marker.kind().equals(kind.path)) {
                if (!marker.active()) return InteractionResult.FAIL;
                var bound = item.clone();
                bound.editPersistentDataContainer(data -> data.set(ROUTE, PersistentDataType.STRING, marker.channel().toString()));
                player.getInventory().setItem(hand, bound);
                player.sendActionBar(OfudaItem.message("bound", "已与这条引路符路线相连。"));
                return InteractionResult.SUCCESS_AND_CANCEL;
            }
        }
        return super.useOnBlock(context);
    }

    @Override public InteractionResult place(BlockPlaceContext context) {
        if (!OfudaModule.enabled() || context.getPlayer() == null) return InteractionResult.FAIL;
        var player = (Player) context.getPlayer().platformPlayer();
        var item = player.getInventory().getItem(OfudaItem.slot(context.getHand()));
        if (!kind.matches(item)) return InteractionResult.FAIL;
        var owner = player.getUniqueId();
        var route = kind == Ofuda.GUIDANCE ? channel(item, owner) : owner;
        var pos = context.getClickedPos();
        var block = player.getWorld().getBlockAt(pos.x(), pos.y(), pos.z());
        // Let CE perform the usual reach, protection, survival, event and inventory transaction.
        var result = super.place(context);
        if (result.success()) {
            var placed = OfudaController.at(block);
            if (placed != null && placed.kind().equals(kind.path) && placed.owner() == null)
                placed.initialize(owner, route);
        }
        return result;
    }

    @Override public InteractionResult use(World world, net.momirealms.craftengine.core.entity.player.Player user,
                                           InteractionHand hand) {
        if (kind != Ofuda.GUIDANCE || !OfudaModule.enabled() || user == null) return InteractionResult.PASS;
        var player = (Player) user.platformPlayer();
        var stack = player.getInventory().getItem(OfudaItem.slot(hand));
        if (!kind.matches(stack) || player.hasCooldown(stack)) return InteractionResult.FAIL;
        var origin = player.getLocation();
        var markers = OfudaController.markers(origin, channel(stack, player.getUniqueId()));
        var target = OfudaRoute.destination(markers, origin.getX(), origin.getY(), origin.getZ(), player.isSneaking());
        if (target == null) {
            player.sendActionBar(OfudaItem.message("no_route", "附近没有下一张有效路标，可潜行尝试反向指路。"));
            return InteractionResult.FAIL;
        }
        var start = player.getEyeLocation();
        var end = new Location(player.getWorld(), target.x() + .5, target.y() + .5, target.z() + .5);
        var delta = end.toVector().subtract(start.toVector());
        double length = delta.length();
        if (length > 0) {
            var step = delta.normalize().multiply(.5);
            for (int i = 1; i <= Math.min(32, (int) (length * 2)); i++)
                player.spawnParticle(Particle.END_ROD, start.add(step), 1, 0, 0, 0, 0);
        }
        player.sendActionBar(OfudaItem.message("route", "下一张引路符距此约 %s 格。", Component.text(Math.round(length))));
        player.setCooldown(stack, kind.cooldown);
        return InteractionResult.SUCCESS_AND_CANCEL;
    }
}
