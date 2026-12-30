package cc.thonly.reverie_dreams.paper.danmaku;

import cc.thonly.reverie_dreams.data.danmaku.CombatAttempt.Direction;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/** Optional vanilla input bindings. Scoped fire and held weapon actions have priority. */
public final class CombatControls implements Listener {
    private final DanmakuCombat combat;
    private final Set<UUID> enabled = new HashSet<>();

    CombatControls(DanmakuCombat combat) { this.combat = combat; }

    public LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("combat").requires(source -> source.getSender() instanceof Player)
                .executes(ctx -> run(ctx.getSource(), this::help))
                .then(action("lock", this::lock))
                .then(action("unlock", combat::unlock))
                .then(action("status", this::status))
                .then(action("bomb", this::bomb))
                .then(action("dash", player -> dash(player, movement(player)))
                        .then(action("forward", player -> dash(player, new Direction(1, 0))))
                        .then(action("back", player -> dash(player, new Direction(-1, 0))))
                        .then(action("left", player -> dash(player, new Direction(0, -1))))
                        .then(action("right", player -> dash(player, new Direction(0, 1)))))
                .then(action("controls", this::help)
                        .then(action("on", player -> set(player, true)))
                        .then(action("off", player -> set(player, false))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> action(String name, Consumer<Player> action) {
        return Commands.literal(name).executes(ctx -> run(ctx.getSource(), action));
    }

    private static int run(CommandSourceStack source, Consumer<Player> action) {
        if (!(source.getSender() instanceof Player player)) return 0;
        action.accept(player);
        return 1;
    }

    private void help(Player player) {
        player.sendMessage(Component.text("/touhou combat lock 锁定或切换，再次对准同一目标可解除。"
                + "\n/touhou combat dash [forward|back|left|right] 冲刺，原地默认向后。"
                + "\n/touhou combat bomb 使用副手或背包中的 Bomb。"
                + "\n/touhou combat controls on 或 off 切换本次在线期间的换手快捷操作。"));
        status(player);
    }

    private void status(Player player) {
        var s = combat.status(player);
        player.sendMessage(Component.text("换手快捷操作" + (enabled.contains(player.getUniqueId()) ? "已开启" : "已关闭")
                + "  " + (s.selected() == null ? "未锁定" : s.blocked() == 0 ? "锁定中" : "目标被遮挡")
                + "  灵力 " + s.spirit() + "  冲刺冷却 " + s.cooldown() + " 刻"
                + "\n擦弹 " + s.grazes() + "  精准 " + s.precise() + "  受击 " + s.hits()
                + "  Bomb " + s.bombs() + "  当前 " + s.points() + " 分"));
    }

    private void set(Player player, boolean on) {
        if (on) enabled.add(player.getUniqueId());
        else enabled.remove(player.getUniqueId());
        player.sendMessage(Component.text(on ? "手持弹幕武器时，换手键锁定。锁定后，移动加换手冲刺，潜行加换手使用 Bomb，停步换手切换或解除。"
                : "已恢复原版换手操作。"));
    }

    private void lock(Player player) {
        if (!combat.armed(player)) DanmakuCombat.hint(player, "请先手持弹幕或射击武器");
        else combat.toggle(player);
    }

    private void bomb(Player player) {
        if (!combat.bomb(player)) DanmakuCombat.hint(player, combat.target(player) == null
                ? "请先锁定可见目标" : "背包中没有可用的 Bomb");
    }

    private void dash(Player player, Direction direction) {
        if (combat.dash(player, direction)) return;
        var state = combat.status(player);
        DanmakuCombat.hint(player, combat.target(player) == null ? "请先锁定可见目标"
                : state.cooldown() > 4 ? "冲刺冷却中" : state.spirit() < 20 ? "冲刺需要 20 点灵力" : "暂时无法冲刺");
    }

    private static Direction movement(Player player) {
        var input = player.getCurrentInput();
        return new Direction(Boolean.compare(input.isForward(), input.isBackward()),
                Boolean.compare(input.isRight(), input.isLeft()));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void swap(PlayerSwapHandItemsEvent event) {
        var player = event.getPlayer();
        if (!enabled.contains(player.getUniqueId()) || player.hasActiveItem() || !combat.armed(player)) return;
        event.setCancelled(true);
        var input = player.getCurrentInput();
        if (!combat.hasSelection(player)) lock(player);
        else if (player.isSneaking()) bomb(player);
        else if (input.isForward() != input.isBackward() || input.isRight() != input.isLeft()) dash(player, movement(player));
        else lock(player);
    }

    @EventHandler
    public void quit(PlayerQuitEvent event) { enabled.remove(event.getPlayer().getUniqueId()); }
}
