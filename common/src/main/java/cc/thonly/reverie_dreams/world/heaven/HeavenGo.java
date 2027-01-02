package cc.thonly.reverie_dreams.world.heaven;

import cc.thonly.reverie_dreams.block.entity.BoardGameBlockEntity;
import cc.thonly.reverie_dreams.board.BoardDisplays;
import cc.thonly.reverie_dreams.board.BoardGames;
import cc.thonly.reverie_dreams.board.BoardKind;
import cc.thonly.reverie_dreams.board.BoardPosition;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.heaven.HeavenDweller.Activity;
import cc.thonly.reverie_dreams.world.heaven.HeavenDweller.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** A short practice game on the cloud court. Neither resident ever joins the persistent match. */
public final class HeavenGo {
    static final BlockPos BOARD = HeavenResidentSites.origin(HeavenResidentSites.CLOUD_COURT).orElseThrow().above();
    private static final int FIRST_STONE = 20;
    private static final int MOVE_TICKS = 28;

    private HeavenGo() {}

    private static boolean idle(BoardGameBlockEntity host) {
        var game = host.game();
        return host.getBlockState().is(RDBlocks.GO_BOARD.asBlock()) && game != null
                && game.position.kind == BoardKind.GO && game.position.phase() == BoardPosition.Phase.PLAY
                && game.position.ply() == 0 && !game.started && game.aiSide == 0
                && game.players[0] == null && game.players[1] == null;
    }

    public static boolean isCourt(Level level, BlockPos board) {
        return level.dimension().equals(RDBuiltinLevels.HEAVEN) && BOARD.equals(board);
    }

    static boolean available(ServerLevel level, BlockPos board) {
        return isCourt(level, board) && level.hasChunkAt(board)
                && level.getBlockEntity(board) instanceof BoardGameBlockEntity host
                && idle(host) && !BoardGames.hasViewer(host);
    }

    /** Signed ticks around this resident's move. Both sound and pose follow the board clock. */
    public static int gestureOffset(Site site, int elapsed) {
        int turn = Math.floorDiv(elapsed - FIRST_STONE + MOVE_TICKS / 2, MOVE_TICKS);
        if (turn < 0 || turn >= Opening.POSITIONS.size()
                || site != (turn % 2 == 0 ? Site.PLUM : Site.WISTERIA)) return MOVE_TICKS;
        return elapsed - FIRST_STONE - turn * MOVE_TICKS;
    }

    static void play(ServerLevel level, HeavenDweller actor, BlockPos board, int elapsed) {
        if (gestureOffset(actor.site(), elapsed) == 0)
            level.playSound(null, board, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS,
                    .32F, actor.site() == Site.PLUM ? 1.25F : 1.45F);
    }

    private static final class Opening {
        // Top left is A9, matching BoardPosition.coordinate on the nine-line board.
        static final List<BoardPosition> POSITIONS = opening();

        private static List<BoardPosition> opening() {
            var position = new BoardPosition(BoardKind.GO);
            var positions = new ArrayList<BoardPosition>();
            for (var point : List.of("C7", "G3", "G7", "C3", "E3", "E4", "F3", "F4", "G4",
                    "G5", "G2", "H3", "H4", "D3", "D2", "D4", "E2")) {
                int square = position.index(point.charAt(0) - 'A', '9' - point.charAt(1));
                position = Objects.requireNonNull(position.play(new BoardPosition.Move(-1, square)), point);
                positions.add(position);
            }
            return List.copyOf(positions);
        }
    }

    /** Renderer-local cache for the one standalone Go board. No level or host is retained. */
    public static final class Preview {
        private int stones;
        private Direction facing;
        private List<BoardDisplays.Part> parts = List.of();

        public List<BoardDisplays.Part> parts(BoardGameBlockEntity host) {
            var level = host.getLevel();
            if (level == null || !isCourt(level, host.getBlockPos()) || !idle(host)
                    || !(level.getEntity(Site.PLUM.id) instanceof HeavenDweller black)
                    || !(level.getEntity(Site.WISTERIA.id) instanceof HeavenDweller white)
                    || !playing(black) || !playing(white)) return BoardDisplays.parts(host);
            int elapsed = Math.min(black.activityTicks(), white.activityTicks());
            if (elapsed < FIRST_STONE) return BoardDisplays.parts(host);
            int count = Math.min(Opening.POSITIONS.size(), (elapsed - FIRST_STONE) / MOVE_TICKS + 1);
            if (count != stones || facing != host.facing()) {
                parts = BoardDisplays.goPreview(host, Opening.POSITIONS.get(count - 1));
                facing = host.facing();
                stones = count;
            }
            return parts;
        }

        private static boolean playing(HeavenDweller actor) {
            return actor.activity() == Activity.GO && BOARD.equals(actor.focusBlock())
                    && actor.distanceToSqr(BOARD.getCenter()) < 9;
        }
    }
}
