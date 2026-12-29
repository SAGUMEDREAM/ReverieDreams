package cc.thonly.reverie_dreams.server.nota.player;

import cc.thonly.reverie_dreams.api.nota.NotaAPI;
import cc.thonly.reverie_dreams.server.nota.model.playmode.MonoMode;
import cc.thonly.reverie_dreams.server.nota.model.Layer;
import cc.thonly.reverie_dreams.server.nota.model.Note;
import cc.thonly.reverie_dreams.server.nota.model.Playlist;
import cc.thonly.reverie_dreams.server.nota.model.Song;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

/**
 * SongPlayer playing to everyone added to it no matter where they are
 */
public class RadioSongPlayer extends SongPlayer {

	public RadioSongPlayer(Song song) {
		super(song);
		this.channelMode = MonoMode.LISTENER;
	}

	public RadioSongPlayer(Playlist playlist) {
		super(playlist);
		this.channelMode = MonoMode.LISTENER;
	}

	@Override
	public void playTick(Player player, int tick) {
		byte playerVolume = NotaAPI.getPlayerVolume(player);

		for(Layer layer : song.getLayerHashMap().values()) {
			Note note = layer.getNote(tick);
			if(note == null) {
				continue;
			}

			float volume = (layer.getVolume() * (int) this.volume * (int) playerVolume * note.getVelocity()) / 100_00_00_00F;
			channelMode.play(player, BlockPos.containing(player.getEyePosition()), song, layer, note, volume, !enable10Octave);
		}
	}
}
