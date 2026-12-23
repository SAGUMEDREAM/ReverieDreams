package cc.thonly.reverie_dreams.server.dialog.video;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerTickRateManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class DialogPlayerManager {
    public static final Map<String, DialogPlayer> PLAYER_INSTANCES = new Object2ObjectOpenHashMap<>();
    public static final Map<String, String> FILENAME2UID = new Object2ObjectOpenHashMap<>();
    public static final Map<String, Boolean> LOADED = new Object2ObjectOpenHashMap<>();

    public static void handleStopVideoDialog(ServerPlayer player, ServerboundCustomClickActionPacket packet) {
        Optional<Tag> payload = packet.payload();
        if (payload.isEmpty()) {
            return;
        }
        Tag element = payload.get();
        if (!(element instanceof CompoundTag compound)) {
            return;
        }
        Optional<String> uidOptional = compound.getString("uid");
        if (uidOptional.isEmpty()) {
            return;
        }
        String uid = uidOptional.get();
        // remove() 会修改 PLAYER_INSTANCES，必须先复制一份再遍历。
        for (DialogPlayer dialogPlayer : new ArrayList<>(DialogPlayerManager.PLAYER_INSTANCES.values())) {
            ServerPlayer serverPlayer = dialogPlayer.getPlayer();
            if (!player.equals(serverPlayer)) {
                continue;
            }
            if (player.getStringUUID().equals(uid)) {
                dialogPlayer.remove();
                SoundEvent soundEvent = dialogPlayer.getSoundEvent();
                if (soundEvent != null) {
                    ClientboundStopSoundPacket stopSoundS2CPacket = new ClientboundStopSoundPacket(soundEvent.location(), SoundSource.PLAYERS);
                    player.connection.send(stopSoundS2CPacket);
                }
            }
        }
    }

    public static boolean canStartBadApple(ServerPlayer player) {
        if (!DialogFiles.badAppleReady()) return false;
        DialogPlayer current = getPlayerInstance(player.getUUID().toString());
        return current == null || current.getPlayer() != player || !current.isPlayingBadApple();
    }

    public static synchronized DialogPlayer play(ServerPlayer player, String filename, @Nullable SoundEvent soundEvent) {
        if (BadAppleVideo.NAME.equals(filename) && !canStartBadApple(player)) return null;
        if (DialogFiles.contain(filename)) {
            DialogFiles.Entry entry = DialogFiles.getEntry(filename);
            if (entry == null) {
                String uid = UUID.randomUUID().toString();
                entry = DialogFiles.add(new DialogFiles.Entry(filename, uid));
                if (entry == null) return null;
                LOADED.put(filename, true);
                FILENAME2UID.put(filename, uid);
            }
            DialogPlayer dialogPlayer = new DialogPlayer(player, entry, soundEvent);
            dialogPlayer.start();
            return dialogPlayer;
        }
        return null;
    }

    public static void reload() {
        LOADED.clear();
        FILENAME2UID.clear();
        PLAYER_INSTANCES.clear();
        DialogFiles.reload();
    }

    public static synchronized void tick(MinecraftServer server) {
        ServerTickRateManager tickManager = server.tickRateManager();
        if (!tickManager.isFrozen()) {
            for (DialogPlayer dialogPlayer : new ArrayList<>(PLAYER_INSTANCES.values())) {
                dialogPlayer.tick();
            }
        }
    }

    public static DialogPlayer getPlayerInstance(String uuid) {
        return PLAYER_INSTANCES.get(uuid);
    }
}
