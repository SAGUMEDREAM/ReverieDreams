package cc.thonly.reverie_dreams.server.nota.model.playmode;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.server.nota.model.Layer;
import cc.thonly.reverie_dreams.server.nota.model.Note;
import cc.thonly.reverie_dreams.server.nota.model.Song;
import cc.thonly.reverie_dreams.server.nota.utils.InstrumentUtils;
import cc.thonly.reverie_dreams.server.nota.utils.NoteUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/**
 * {@link Note} is played inside of {@link Player}'s head.
 */
public class MonoMode extends ChannelMode {
    public static final ChannelMode LISTENER = new MonoMode(true);

    private final boolean direct;

    public MonoMode() { this(false); }

    private MonoMode(boolean direct) { this.direct = direct; }

    @Override
    public synchronized void play(Player player, BlockPos pos, Song song, Layer layer, Note note, float volume, boolean doTranspose) {
        float pitch;
        if (doTranspose) {
            pitch = NoteUtils.getPitchTransposed(note);
        } else {
            pitch = NoteUtils.getPitchInOctave(note);
        }
        if (direct) {
            if (player instanceof ServerPlayer target && volume > 0) {
                target.connection.send(new ClientboundSoundPacket(Holder.direct(InstrumentUtils.getInstrument(note.getInstrument())),
                        SoundSource.RECORDS, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, volume, pitch, 0L));
            }
            return;
        }
        if (ReverieDreams.getServer() == null) {
            return;
        }
        ReverieDreams.getServer().executeIfPossible(() -> {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), InstrumentUtils.getInstrument(note.getInstrument()), SoundSource.RECORDS, volume, pitch);
        });
    }
}
