package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.album.AlbumRegistry;
import cc.thonly.reverie_dreams.paper.album.AlbumRegistry.Album;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Jukebox;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

import static cc.thonly.reverie_dreams.smoke.SmokeProbe.matches;

@SuppressWarnings("UnstableApiUsage")
final class AlbumPlayerChecks {
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final ProbeActions actions;
    private final Runnable done;
    private final Block box;
    private final BlockPos pos;
    private final List<Album> albums = AlbumRegistry.albums();

    AlbumPlayerChecks(PlayerSmokeChecks tests, Player player, ProbeActions actions, Runnable done) {
        this.tests = tests;
        this.player = player;
        this.actions = actions;
        this.done = done;
        this.box = player.getWorld().getBlockAt(9, 142, 7);
        this.pos = new BlockPos(box.getX(), box.getY(), box.getZ());
    }

    void start(boolean restart) {
        check(albums.size() == 10, "all registered records");
        player.getInventory().setHeldItemSlot(0);
        if (restart) {
            var album = albums.getLast();
            playing(album);
            eject(album, done);
        } else {
            box.setType(Material.JUKEBOX);
            var apple = CraftEngineItems.byId("reverie_dreams:bad_apple").buildBukkitItem();
            check(!entity().canPlaceItem(0, CraftItemStack.asNMSCopy(apple)), "edible apple is not a record");
            insert(0);
        }
    }

    private void insert(int index) {
        var album = albums.get(index);
        var built = CraftEngineItems.byId(album.item()).buildBukkitItem();
        var stack = ItemStack.deserializeBytes(built.serializeAsBytes());
        var playable = stack.getData(DataComponentTypes.JUKEBOX_PLAYABLE);
        check(matches(stack, album.item(), 1) && stack.getMaxStackSize() == 1 && playable != null
                        && playable.jukeboxSong().key().equals(album.song())
                        && playable.jukeboxSong().getDescription().equals(Component.translatable(album.description()))
                        && entity().canPlaceItem(0, CraftItemStack.asNMSCopy(stack)),
                "component, name and hopper acceptance " + album.item() + " playable=" + playable);
        actions.click(stack, box, 4, 5, () -> {
            check(player.getInventory().getItemInMainHand().isEmpty(), "consumed " + album.item());
            playing(album);
            if (index + 1 == albums.size()) done.run();
            else eject(album, () -> insert(index + 1));
        });
    }

    private JukeboxBlockEntity entity() {
        return (JukeboxBlockEntity) ((CraftWorld) box.getWorld()).getHandle().getBlockEntity(pos);
    }

    private void playing(Album album) {
        var level = ((CraftWorld) box.getWorld()).getHandle();
        var state = level.getBlockState(pos);
        var playback = entity().getSongPlayer();
        var song = playback.getSong();
        check(playback.isPlaying() && playback.getTicksSinceSongStarted() > 0
                        && matches(((Jukebox) box.getState()).getRecord(), album.item(), 1)
                        && song.soundEvent().value().location().toString().equals(album.song().asString())
                        && song.lengthInSeconds() == album.seconds()
                        && state.getAnalogOutputSignal(level, pos, Direction.NORTH) == album.output()
                        && state.getSignal(level, pos, Direction.NORTH) == 15,
                "playing " + album.item() + " ticks=" + playback.getTicksSinceSongStarted()
                        + " length=" + album.seconds() + " comparator=" + entity().getComparatorOutput());
    }

    private void eject(Album album, Runnable after) {
        actions.click(ItemStack.empty(), box, 4, 4, () -> {
            var items = box.getWorld().getNearbyEntitiesByType(Item.class, box.getLocation().toCenterLocation(), 3.0)
                    .stream().filter(item -> matches(item.getItemStack(), album.item(), 1)).toList();
            check(!entity().getSongPlayer().isPlaying() && entity().getComparatorOutput() == 0
                    && !((Jukebox) box.getState()).hasRecord() && items.size() == 1, "ejected once " + album.item());
            items.getFirst().remove();
            after.run();
        });
    }

    private void check(boolean ok, String label) { tests.check(ok, "Jukebox " + label); }
}
