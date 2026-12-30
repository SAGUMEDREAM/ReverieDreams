package cc.thonly.reverie_dreams.paper.ofuda;

import net.kyori.adventure.text.Component;
import net.momirealms.craftengine.bukkit.util.DirectionUtils;
import net.momirealms.craftengine.core.entity.player.InteractionHand;
import net.momirealms.craftengine.core.entity.player.InteractionResult;
import net.momirealms.craftengine.core.item.behavior.ItemBehavior;
import net.momirealms.craftengine.core.world.World;
import net.momirealms.craftengine.core.world.context.UseOnContext;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;

final class GapBall extends ItemBehavior {
    @Override public InteractionResult use(World world, net.momirealms.craftengine.core.entity.player.Player user,
                                           InteractionHand hand) {
        return user == null ? InteractionResult.PASS : use((Player) user.platformPlayer(), hand, null);
    }

    @Override public InteractionResult useOnBlock(UseOnContext context) {
        if (context.getPlayer() == null) return InteractionResult.PASS;
        var player = (Player) context.getPlayer().platformPlayer();
        var pos = context.getClickedPos();
        var space = player.getWorld().getBlockAt(pos.x(), pos.y(), pos.z())
                .getRelative(DirectionUtils.toBlockFace(context.getClickedFace()));
        return use(player, context.getHand(), space);
    }

    private InteractionResult use(Player player, InteractionHand hand, Block space) {
        if (!OfudaModule.enabled() || !player.isOnline() || player.isDead() || player.getGameMode() == GameMode.SPECTATOR)
            return InteractionResult.PASS;
        var module = OfudaModule.instance();
        var slot = OfudaItem.slot(hand);
        var held = player.getInventory().getItem(slot);
        if (!GapStorage.ball(held) || player.hasCooldown(held)) return InteractionResult.FAIL;
        if (space == null || player.isSneaking()) {
            module.gapDialog.open(player, slot, false);
            return InteractionResult.SUCCESS_AND_CANCEL;
        }
        GapMemory memory;
        try { memory = GapStorage.read(held); }
        catch (IllegalArgumentException invalid) {
            return reject(player, "invalid_data", Component.text("gap_recorder"));
        }
        var point = memory.target();
        if (point == null) {
            player.sendMessage(GapDialog.message("no_target"));
            module.gapDialog.open(player, slot, false);
            return InteractionResult.SUCCESS_AND_CANCEL;
        }
        var key = NamespacedKey.fromString(point.world());
        if (key == null) return reject(player, "invalid_data", Component.text(point.world()));
        var target = Bukkit.getWorld(key);
        if (target == null) return reject(player, "dimension_missing", Component.text(point.world()));
        if (!BoundaryTravel.visited(player, target)) {
            player.sendActionBar(GapDialog.message("visit_first"));
            return InteractionResult.SUCCESS_AND_CANCEL;
        }
        if (!BoundaryTravel.valid(target, point.x(), point.y(), point.z()))
            return reject(player, "invalid_data", Component.text(point.position()));
        if (space.getY() < space.getWorld().getMinHeight() || space.getY() + 1 >= space.getWorld().getMaxHeight()
                || !space.isReplaceable() || !space.getRelative(BlockFace.UP).isReplaceable()
                || !space.getWorld().getWorldBorder().isInside(space.getLocation()))
            return reject(player, "no_space");
        var destination = target.getBlockAt(point.x(), point.y(), point.z());
        if (!module.travel.single(space, destination, point.name())) return reject(player, "no_space");
        player.setCooldown(held, 100);
        player.sendMessage(GapDialog.message("opened", Component.text(point.name())));
        return InteractionResult.SUCCESS_AND_CANCEL;
    }

    private static InteractionResult reject(Player player, String key, Component... args) {
        player.sendMessage(GapDialog.message(key, args));
        return InteractionResult.SUCCESS_AND_CANCEL;
    }
}
