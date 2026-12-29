package cc.thonly.reverie_dreams.block.entity;

import cc.thonly.reverie_dreams.registry.content.block.entity.RDBlockEntityTypes;
import cc.thonly.reverie_dreams.server.nota.player.SongPlayer;
import cc.thonly.reverie_dreams.util.nbs.NotaUtils;
import cc.thonly.reverie_dreams.world.gensokyo.npc.BossMusic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class MusicBlockEntity extends BlockEntity {
    private String select = "";
    private String bossTrack = "";
    private int retryTicks;

    public MusicBlockEntity(BlockPos pos, BlockState state) {
        super(RDBlockEntityTypes.MUSIC_BLOCK.value(), pos, state);
    }

    public boolean upgraded() {
        return level != null && level.getBlockState(worldPosition.below()).is(Blocks.AMETHYST_BLOCK);
    }

    public boolean playingBossTrack() { return !bossTrack.isEmpty(); }

    public int getPlayCooldown() { return retryTicks; }

    public String getSelect() { return playingBossTrack() ? bossTrack : select; }

    public void setSelect(String file) {
        changeSelection(file == null ? "" : file, "");
    }

    /** Only called after the server has checked this player's songbook. */
    public boolean selectBossTrack(String id) {
        if (!upgraded() || BossMusic.playlist(id) == null) return false;
        changeSelection("", id);
        return true;
    }

    private void changeSelection(String file, String boss) {
        if (level != null) NotaUtils.stopAt(level, worldPosition);
        select = file;
        bossTrack = boss;
        retryTicks = 0;
        setChanged();
    }

    @Nullable
    public SongPlayer getSelfPlayer() {
        var players = NotaUtils.blockMusicPlayCache.get(level);
        return players == null ? null : players.get(worldPosition.asLong());
    }

    public static void tick(Level world, BlockPos pos, BlockState state, MusicBlockEntity box) {
        if (!(world instanceof ServerLevel server)) return;
        if (box.playingBossTrack() && !box.upgraded()) {
            box.setSelect("");
            return;
        }
        var player = box.getSelfPlayer();
        if (!world.hasNeighborSignal(pos)) {
            if (player != null) NotaUtils.stopAt(world, pos);
            box.retryTicks = 0;
            return;
        }
        if (box.getSelect().isEmpty()) return;
        if (player == null || !player.isPlaying()) {
            if (box.retryTicks > 0) box.retryTicks--;
            else box.startPlayback();
            return;
        }
        if (world.getGameTime() % 5 == 0) {
            for (var listener : server.players()) {
                if (!player.hasPlayer(listener) && pos.closerToCenterThan(listener.position(), NotaUtils.MAX_DISTANCE))
                    player.addPlayer(listener);
            }
            server.sendParticles(ParticleTypes.NOTE, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, 1, 0, 0, 0, 0);
        }
    }

    public void startPlayback() {
        if (!(level instanceof ServerLevel) || isRemoved() || !level.hasNeighborSignal(worldPosition)) return;
        retryTicks = 100;
        if (playingBossTrack()) {
            if (!upgraded()) return;
            var playlist = BossMusic.playlist(bossTrack);
            if (playlist != null) NotaUtils.playAt(level, worldPosition, playlist);
        } else if (!select.isEmpty()) {
            NotaUtils.playAt(level, worldPosition, select);
        }
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel) NotaUtils.stopAt(level, worldPosition);
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putString("Select", select);
        if (playingBossTrack()) view.putString("BossTrack", bossTrack);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        bossTrack = view.getStringOr("BossTrack", "");
        select = playingBossTrack() ? "" : view.getStringOr("Select", "");
    }

    public int play() {
        List<String> filenames = this.getFilenames();
        if (filenames.isEmpty() || !filenames.contains(select)) {
            return -1;
        }

        this.startPlayback();
        return filenames.indexOf(select);
    }

    public int prev() {
        List<String> filenames = this.getFilenames();
        if (filenames.isEmpty())
            return -1;

        int index = filenames.indexOf(select);
        if (index == -1)
            index = 0;

        index = (index - 1 + filenames.size()) % filenames.size();
        setSelect(filenames.get(index));
        return index;
    }

    public int next() {
        List<String> filenames = this.getFilenames();
        if (filenames.isEmpty())
            return -1;

        int index = filenames.indexOf(select);
        index = (index + 1) % filenames.size();
        setSelect(filenames.get(index));
        return index;
    }


    public List<String> getFilenames() {
        return NotaUtils.getFileNames();
    }
}
