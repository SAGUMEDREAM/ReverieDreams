package cc.thonly.reverie_dreams.item.prop;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import java.util.ArrayList;

/** The album stores actual map stacks, including their original IDs and custom names. */
public final class PhotoAlbum extends Item {
    private static final int CAPACITY = 27;
    public PhotoAlbum(Properties properties) {
        super(properties.component(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
    }

    @Override public boolean canFitInsideContainerItems() { return false; }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        var album = player.getItemInHand(hand);
        var other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        var photos = new ArrayList<>(album.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                .nonEmptyItemCopyStream().toList());
        if (player.isShiftKeyDown() && !photos.isEmpty()) {
            var taken = photos.getFirst();
            if (player.getInventory().getFreeSlot() < 0) return InteractionResult.FAIL;
            player.getInventory().placeItemBackInInventory(taken);
            photos.removeFirst();
        } else if (other.is(Items.FILLED_MAP) && other.has(DataComponents.MAP_ID) && photos.size() < CAPACITY) {
            photos.add(other.split(1));
        } else if (!photos.isEmpty()) {
            photos.add(photos.removeFirst());
        }
        album.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(photos));
        var status = Component.translatable("tengu.reverie_dreams.album", photos.size(), CAPACITY);
        if (!photos.isEmpty()) status.append(" · ").append(photos.getFirst().getHoverName())
                .append(" #" + photos.getFirst().get(DataComponents.MAP_ID).id());
        player.sendOverlayMessage(status);
        return InteractionResult.SUCCESS_SERVER;
    }
}
