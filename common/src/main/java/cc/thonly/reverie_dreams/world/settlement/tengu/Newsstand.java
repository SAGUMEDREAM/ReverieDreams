package cc.thonly.reverie_dreams.world.settlement.tengu;

import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.LecternMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.ValueInput;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** The first real slot is the front page. Each issue behind it remains an ordinary, recoverable item. */
public final class Newsstand {
    private final Set<UUID> viewers = new HashSet<>();
    private int photo = -1;
    private long number = -1;

    public int photo() { return photo; }
    public long number() { return number; }

    static boolean readable(ItemStack issue) {
        return issue.is(RDTenguItems.NEWSPAPER.asItem()) && issue.has(DataComponents.WRITTEN_BOOK_CONTENT);
    }

    static boolean file(TenguStationEntity rack, ItemStack issue) {
        if (!readable(issue)) return false;
        int free = 0;
        while (free < rack.getContainerSize() && !rack.getItem(free).isEmpty()) free++;
        if (free == rack.getContainerSize()) return false;
        for (int i = free; i > 0; i--) rack.setItem(i, rack.removeItemNoUpdate(i - 1));
        rack.setItem(0, issue.copyWithCount(1));
        rack.setChanged();
        return true;
    }

    static void post(TenguStationEntity rack, ServerPlayer player, ItemStack issue) {
        if (!player.mayBuild() || player.isSpectator()) return;
        if (!file(rack, issue)) {
            player.sendOverlayMessage(Component.translatable("tengu.reverie_dreams.archive_full"));
            return;
        }
        issue.consume(1, player);
        player.level().playSound(null, rack.getBlockPos(), SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, .7F, .9F);
    }

    static void open(TenguStationEntity rack, ServerPlayer reader) {
        var book = rack.getItem(0).get(DataComponents.WRITTEN_BOOK_CONTENT);
        if (reader.isShiftKeyDown() || book == null) {
            reader.sendOverlayMessage(Component.translatable("tengu.reverie_dreams.newsstand"));
            reader.openMenu(rack);
            return;
        }
        // One page cursor per reader. The lectern's take button operates directly on slot zero.
        reader.openMenu(new SimpleMenuProvider((id, inventory, player) ->
                new LecternMenu(id, rack, new SimpleContainerData(1)) {
                    @Override public boolean stillValid(net.minecraft.world.entity.player.Player p) {
                        return super.stillValid(p) && book.equals(rack.getItem(0).get(DataComponents.WRITTEN_BOOK_CONTENT));
                    }
                    @Override public void setData(int slot, int page) {
                        super.setData(slot, Math.clamp(page, 0, Math.max(0, book.pages().size() - 1)));
                    }
                }, rack.getDisplayName()));
    }

    static void update(ServerLevel level, TenguStationEntity rack) {
        var cover = rack.stand;
        long old = cover.number;
        int oldMap = cover.photo;
        var front = rack.getItem(0);
        var map = front.get(DataComponents.MAP_ID);
        var image = map == null ? null : level.getMapData(map);
        cover.photo = image != null && image.locked ? map.id() : -1;
        var book = front.get(DataComponents.WRITTEN_BOOK_CONTENT);
        cover.number = -1;
        if (book != null) {
            String title = book.title().raw();
            if (title.matches("Bunbunmaru [0-9]{1,16}")) cover.number = Long.parseLong(title.substring("Bunbunmaru ".length()));
        }
        var pos = rack.getBlockPos();
        if (old != cover.number || oldMap != cover.photo) {
            var state = rack.getBlockState();
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
            cover.viewers.clear();
        }
        if (cover.photo < 0) return;
        // Locked photographs are immutable. Send the pixels once on entering view,
        // without adding fake carried-map holders or leaking private inventory slots.
        cover.viewers.removeIf(id -> {
            var viewer = level.getPlayerByUUID(id);
            return viewer == null || !pos.closerToCenterThan(viewer.position(), 32);
        });
        for (var player : level.players()) {
            if (pos.closerToCenterThan(player.position(), 32) && cover.viewers.add(player.getUUID())) {
                player.connection.send(new ClientboundMapItemDataPacket(map, image.scale, true, java.util.List.of(),
                        new MapItemSavedData.MapPatch(0, 0, 128, 128, image.colors.clone())));
            }
        }
    }

    CompoundTag tag() {
        var tag = new CompoundTag();
        tag.putInt("Photo", photo);
        tag.putLong("Number", number);
        return tag;
    }

    void load(ValueInput input) {
        photo = input.getIntOr("Photo", -1);
        number = input.getLongOr("Number", -1);
    }
}
