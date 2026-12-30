package cc.thonly.reverie_dreams.paper.photography;

import net.kyori.adventure.text.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import org.bukkit.craftbukkit.inventory.CraftItemStack;

import java.util.ArrayList;

/** Native container data travels with the album, not with its current holder. */
final class PhotoAlbum {
    private static final int CAPACITY = 27;

    private PhotoAlbum() {}

    static boolean use(ServerPlayer user, InteractionHand hand) {
        var album = user.getItemInHand(hand);
        var other = user.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        var photos = new ArrayList<>(album.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                .nonEmptyItemCopyStream().toList());
        if (photos.size() > CAPACITY || photos.stream().anyMatch(item -> !photo(item) || item.getCount() != 1))
            return false;
        if (user.isShiftKeyDown() && !photos.isEmpty()) {
            var inventory = user.getInventory();
            if (inventory.getFreeSlot() < 0) return false;
            inventory.placeItemBackInInventory(photos.removeFirst());
        } else if (photo(other) && photos.size() < CAPACITY) {
            photos.add(other.split(1));
        } else if (!photos.isEmpty()) {
            photos.add(photos.removeFirst());
        }
        album.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(photos));
        Component status = Component.translatable("tengu.reverie_dreams.album",
                Component.text(photos.size()), Component.text(CAPACITY));
        if (!photos.isEmpty()) {
            var first = photos.getFirst();
            status = status.append(Component.text(" · ")).append(CraftItemStack.asBukkitCopy(first).effectiveName())
                    .append(Component.text(" #" + first.get(DataComponents.MAP_ID).id()));
        }
        user.getBukkitEntity().sendActionBar(status);
        return true;
    }

    private static boolean photo(ItemStack item) {
        return item.is(Items.FILLED_MAP) && item.has(DataComponents.MAP_ID);
    }
}
