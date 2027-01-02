package cc.thonly.reverie_dreams.world.settlement.tengu;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.server.dialog.DialogBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;

/** A shared analysis board: players choose either side, move, promote, capture and drop freely. */
public final class ShogiTable {
    public static final Identifier ACTION = ReverieDreams.id("tengu/shogi");
    private static final String PIECES = "·歩香桂銀金角飛王と杏圭全金馬龍";
    private static final int PROMOTE = 97, RESET = 98;
    private static final Map<ServerPlayer, View> VIEWS = new WeakHashMap<>();
    private record View(TenguStationEntity host, int selection, UUID ticket, long epoch, long expires) {}

    // Positive: near side. The last two banks of 8 count the pieces in hand.
    private int[] board = new int[97];
    private long epoch;
    private boolean touched;
    private int demonstration;
    public ShogiTable() { reset(); }

    private void reset() {
        Arrays.fill(board, 0);
        int[] row = {2,3,4,5,8,5,4,3,2};
        for (int i = 0; i < 9; i++) {
            board[i] = -row[i];
            board[i+72] = row[i];
            board[i+18] = -1;
            board[i+54] = 1;
        }
        board[10] = -7;
        board[16] = -6;
        board[64] = 6;
        board[70] = 7;
        demonstration = 0;
    }

    public void save(ValueOutput out) {
        out.putIntArray("Pieces", board);
        out.putBoolean("PlayerBoard", touched);
        out.putInt("Opening", demonstration);
    }
    public void load(ValueInput in) {
        var data = in.getIntArray("Pieces").orElse(null);
        if (data == null || data.length != 97) return;
        for (int i = 0; i < data.length; i++) {
            if (i < 81 ? data[i] < -15 || data[i] > 15 : data[i] < 0 || data[i] > 40) return;
        }
        board = data;
        touched = in.getBooleanOr("PlayerBoard", true);
        demonstration = Math.clamp(in.getIntOr("Opening", 0), 0, 8);
    }

    private static int piece(int p) { return p > 8 ? p - 8 : p; }
    private int at(int i) {
        if (i < 81) return board[i];
        return board[i] == 0 ? 0 : ((i - 81) % 8 + 1) * (i < 89 ? 1 : -1);
    }

    boolean play(int from, int to) {
        if (from < 0 || from >= 97 || at(from) == 0) return false;
        int mover = at(from);
        if (to == PROMOTE && from < 81) {
            if (piece(Math.abs(mover)) == 5 || Math.abs(mover) == 8) return false;
            board[from] = mover + (Math.abs(mover) > 8 ? -8 : 8) * Integer.signum(mover);
            return true;
        }
        if (to < 0 || to >= 81 || mover * at(to) > 0 || from >= 81 && at(to) != 0) return false;
        if (at(to) != 0) board[(mover > 0 ? 81 : 89) + piece(Math.abs(at(to))) - 1]++;
        if (from < 81) board[from] = 0;
        else board[from]--;
        board[to] = mover;
        return true;
    }

    /** A short demonstration for idle guards. They never edit a player's game. */
    public boolean opening() {
        if (touched) return false;
        int[] moves = {56,47,24,33,61,52,19,28,52,43,28,37,64,56,16,24};
        if (demonstration == 8) reset();
        int index = demonstration++ * 2;
        epoch++;
        return play(moves[index], moves[index + 1]);
    }

    public static void open(ServerPlayer player, TenguStationEntity host) {
        show(player, host, -1);
    }
    private static boolean valid(ServerPlayer player, TenguStationEntity host) {
        return player.isAlive() && host.getLevel() == player.level() && !host.isRemoved()
                && player.level().hasChunkAt(host.getBlockPos()) && host.stillValid(player) && host.table() != null;
    }
    public static void handle(ServerPlayer player, ServerboundCustomClickActionPacket packet) {
        if (!(packet.payload().orElse(null) instanceof CompoundTag data)) return;
        var view = VIEWS.get(player);
        if (view == null || !view.ticket.toString().equals(data.getStringOr("ticket", ""))
                || !valid(player, view.host) || player.level().getGameTime() > view.expires) return;
        VIEWS.remove(player);
        var host = view.host;
        var table = host.table();
        int key = data.getIntOr("square", -1);
        if (player.isSpectator() || !player.mayBuild() || view.epoch != table.epoch || key < 0 || key > RESET) {
            open(player, host);
            return;
        }
        if (key == RESET && view.selection == RESET) table.reset();
        else if (key == RESET) { show(player, host, RESET); return; }
        else if (!table.play(view.selection, key)) {
            show(player, host, key != view.selection && key < 97 && table.at(key) != 0 ? key : -1);
            return;
        }
        table.touched = true;
        table.epoch++;
        host.setChanged();
        open(player, host);
        for (var entry : new ArrayList<>(VIEWS.entrySet())) {
            var other = entry.getKey();
            if (other == null || other == player || entry.getValue().host != host) continue;
            if (valid(other, host)) other.sendOverlayMessage(Component.translatable("board.reverie_dreams.feedback.updated"));
        }
    }
    private static void show(ServerPlayer player, TenguStationEntity host, int selected) {
        var table = host.table();
        var view = new View(host, selected, UUID.randomUUID(), table.epoch, player.level().getGameTime() + 2400);
        VIEWS.put(player, view);
        var dialog = DialogBuilder.builder(b -> {
            // Nine ranks plus one capture column for each side. Keep all 99 buttons in nine rows.
            b.key(ACTION).columns(11);
            b.common(c -> {
                c.title(host.getBlockState().getBlock().getName()).setPause(false).setCanCloseWithEscape(true).setAfterAction(DialogAction.NONE);
                c.addTextBody(Component.translatable("tengu.reverie_dreams.shogi"), 310);
            });
            b.actions(a -> {
                for (int index = 0; index < 99; index++) {
                    int row = index / 11, column = index % 11;
                    int key = switch (column) {
                        case 0 -> row == 8 ? PROMOTE : 89 + row;
                        case 10 -> row == 8 ? RESET : 81 + row;
                        default -> row * 9 + column - 1;
                    };
                    int value = key < 97 ? table.at(key) : 0;
                    MutableComponent label;
                    if (key == RESET) label = Component.literal(selected == RESET ? "✓" : "↺");
                    else if (key == PROMOTE) label = Component.literal("成");
                    else if (key >= 81 && value == 0) label = Component.literal("–");
                    else label = Component.literal(PIECES.substring(Math.abs(value), Math.abs(value)+1)
                            + (key >= 81 && value != 0 ? Integer.toString(table.board[key]) : ""));
                    label.withStyle(selected == key ? ChatFormatting.GREEN : value < 0 ? ChatFormatting.GOLD :
                            value > 0 ? ChatFormatting.WHITE : ChatFormatting.GRAY);
                    var tag = new CompoundTag();
                    tag.putString("ticket", view.ticket.toString());
                    tag.putInt("square", key);
                    a.addButton(label, key >= 81 ? Optional.of(Component.translatable("tengu.reverie_dreams.shogi")) : Optional.empty(),
                            26, Optional.of(new StaticAction(new ClickEvent.Custom(ACTION, Optional.of(tag)))));
                }
            });
            b.exitAction(Component.translatable("gui.reverie_dreams.close"),
                    Optional.of(Component.translatable("tengu.reverie_dreams.shogi")), 120, Optional.empty());
        }).get().buildOrThrow().get().value();
        player.openDialog(Holder.direct(dialog));
    }
}
