package cc.thonly.reverie_dreams.paper.item.prop;

import cc.thonly.reverie_dreams.paper.util.Ids;
import cc.thonly.reverie_dreams.server.dialog.video.BundledBadApple;
import io.papermc.paper.connection.PlayerGameConnection;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.event.player.PlayerCustomClickEvent;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.nbt.api.BinaryTagHolder;
import net.kyori.adventure.text.Component;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/** The edible Bad Apple. Only the packed video is shared, each viewer has their own cursor. */
public final class BadAppleItemBehaviour implements Listener {
    private static final String SOUND = Ids.MOD_ID + ":records/badapple";
    private static final String STOP = "stop/dialog_video";
    private final Map<UUID, Playback> active = new HashMap<>();
    private volatile List<? extends List<String>> frames;
    private BukkitTask ticker;

    public void enable(JavaPlugin plugin) {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                frames = BundledBadApple.load();
            } catch (IOException error) {
                plugin.getLogger().log(Level.SEVERE, "Cannot load Bad Apple. Consumption disabled.", error);
            }
        });
        ticker = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1, 1);
    }

    public void disable() {
        if (ticker != null) ticker.cancel();
        for (var playback : active.values()) playback.stop();
        active.clear();
        frames = null;
    }

    private static boolean apple(ItemStack stack) {
        return stack != null && !stack.isEmpty() && Ids.key("bad_apple").equals(CraftEngineItems.getCustomItemId(stack));
    }

    public boolean playing(Player player) {
        var playback = active.get(player.getUniqueId());
        return playback != null && playback.player == player;
    }

    public boolean canStart(Player player) {
        return frames != null && !playing(player);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void use(PlayerInteractEvent event) {
        if (event.getAction().isRightClick() && apple(event.getItem()) && !canStart(event.getPlayer()))
            event.setUseItemInHand(Event.Result.DENY);
    }

    // Recheck at the end of the 32-tick eating animation. A failed start must never consume the stack.
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void check(PlayerItemConsumeEvent event) {
        if (apple(event.getItem()) && !canStart(event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void consume(PlayerItemConsumeEvent event) {
        var player = event.getPlayer();
        if (!apple(event.getItem()) || !canStart(player)) return;
        active.put(player.getUniqueId(), new Playback(player));
        // Like DialogPlayer.start, begin sound at the supporting block and delay only the picture.
        var pos = ((CraftPlayer) player).getHandle().getOnPos();
        player.getWorld().playSound(new Location(player.getWorld(), pos.getX() + .5, pos.getY() + .5,
                pos.getZ() + .5), SOUND, SoundCategory.PLAYERS, 1, 1);
        // The vanilla use_cooldown component applies 15 ticks when this event succeeds.
    }

    @EventHandler
    public void click(PlayerCustomClickEvent event) {
        if (!Bukkit.isPrimaryThread() || !(event.getCommonConnection() instanceof PlayerGameConnection connection)
                || !event.getIdentifier().asString().equals(Ids.MOD_ID + ":" + STOP)) return;
        var player = connection.getPlayer();
        var response = event.getDialogResponseView();
        if (response != null && playing(player) && player.getUniqueId().toString().equals(response.getText("uid")))
            active.remove(player.getUniqueId()).stop();
    }

    @EventHandler
    public void quit(PlayerQuitEvent event) {
        if (playing(event.getPlayer())) active.remove(event.getPlayer().getUniqueId());
    }

    private void tick() {
        if (active.isEmpty() || Bukkit.getServer().getServerTickManager().isFrozen()) return;
        active.values().removeIf(playback -> !playback.advance(frames));
    }

    private static final class Playback {
        final Player player;
        final ActionButton back;
        int index = -15;

        Playback(Player player) {
            this.player = player;
            var payload = BinaryTagHolder.binaryTagHolder("{uid:\"" + player.getUniqueId() + "\"}");
            back = ActionButton.builder(Component.translatable("dialog.text.back")).width(200)
                    .action(DialogAction.customClick(Ids.namespacedKey(STOP), payload)).build();
        }

        boolean advance(List<? extends List<String>> video) {
            if (!player.isOnline() || ++index >= video.size()) return false;
            if (index < 0) return true;
            // Preserve the source's literal legacy colors and newline after every row.
            var text = Component.text();
            for (String line : video.get(index)) text.append(Component.text(line + "\n"));
            var dialog = Dialog.create(factory -> factory.empty()
                    .base(DialogBase.builder(Component.empty()).externalTitle(Component.empty())
                            .canCloseWithEscape(true).pause(false).afterAction(DialogBase.DialogAfterAction.CLOSE)
                            .body(List.of(DialogBody.plainMessage(text.build(), 512))).build())
                    .type(DialogType.notice(back)));
            player.showDialog(dialog);
            return true;
        }

        void stop() {
            player.stopSound(SOUND, SoundCategory.PLAYERS);
        }
    }
}
