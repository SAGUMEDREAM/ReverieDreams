package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.ChallengeText.message;

/** Private to the player. History is informational and must never block a return or duplicate quest rewards. */
final class ChallengeHistory {
    static final int LIMIT = 10;
    private static final Codec<List<ResidentChallengeResult>> CODEC = ResidentChallengeResult.CODEC.listOf();
    private static final Logger LOGGER = LogUtils.getLogger();

    private ChallengeHistory() {}

    static List<ResidentChallengeResult> read(MinecraftServer server, UUID player) throws IOException {
        return ResidentFiles.read(ResidentFiles.challengeHistory(server, player), CODEC).orElse(List.of());
    }

    static List<ResidentChallengeResult> prepend(List<ResidentChallengeResult> previous, ResidentChallengeResult result) {
        var records = new ArrayList<ResidentChallengeResult>(LIMIT);
        records.add(result);
        for (var item : previous) {
            if (!item.session().equals(result.session())) records.add(item);
            if (records.size() == LIMIT) break;
        }
        return records;
    }

    static ResidentChallengeResult.Recording remember(MinecraftServer server, UUID player, ResidentChallengeResult result) {
        try {
            var previous = read(server, player);
            if (previous.stream().anyMatch(old -> old.session().equals(result.session())))
                return ResidentChallengeResult.Recording.ALREADY_HANDLED;
            ResidentFiles.write(ResidentFiles.challengeHistory(server, player), CODEC, prepend(previous, result));
            return ResidentChallengeResult.Recording.SAVED;
        } catch (IOException | RuntimeException failure) {
            LOGGER.error("Could not save challenge history for player {} session {}", player, result.session(), failure);
            return ResidentChallengeResult.Recording.RETRY;
        }
    }

    static boolean show(ServerPlayer player, int index) {
        try {
            var history = read(player.level().getServer(), player.getUUID());
            if (index > history.size()) {
                player.sendSystemMessage(message("report.missing", history.size()));
                return false;
            }
            var result = history.get(index - 1);
            details(player, message("report.recent", index, outcome(result)), result.challenge(), result.difficulty(), result.metrics());
            return true;
        } catch (IOException failure) {
            LOGGER.warn("Could not read challenge history for {}", player.getUUID(), failure);
            player.sendSystemMessage(message("report.read_failed"));
            return false;
        }
    }

    static boolean overview(ServerPlayer player) {
        try {
            var rows = read(player.level().getServer(), player.getUUID());
            if (rows.isEmpty()) {
                player.sendSystemMessage(message("report.empty"));
                return false;
            }
            player.sendSystemMessage(message("report.overview", rows.size()));
            for (var line : overviewLines(rows)) {
                player.sendSystemMessage(line);
            }
            return true;
        } catch (IOException failure) {
            LOGGER.warn("Could not read challenge history for {}", player.getUUID(), failure);
            player.sendSystemMessage(message("report.read_failed"));
            return false;
        }
    }

    static List<Component> overviewLines(List<ResidentChallengeResult> rows) {
        record Key(Identifier id, String difficulty) {}
        var groups = new LinkedHashMap<Key, List<ResidentChallengeResult>>();
        for (var row : rows) groups.computeIfAbsent(new Key(row.challenge(), row.difficulty()), k -> new ArrayList<>()).add(row);
        var lines = new ArrayList<Component>();
        groups.forEach((key, results) -> {
            int completed = 0;
            var times = new ArrayList<Double>();
            for (var result : results) {
                switch (result.outcome()) {
                    case WIN -> {
                        completed++;
                        times.add(value(result.metrics(), "combat_ticks") / 20);
                    }
                    case LOSS, TIMEOUT -> completed++;
                    default -> { }
                }
            }
            times.sort(Double::compare);
            int wins = times.size();
            var rate = completed == 0 ? message("report.pending")
                    : message("report.rate", wins, completed, String.format(Locale.ROOT, "%.0f", wins * 100.0 / completed));
            var line = Component.literal(key.id + " · " + key.difficulty + "  ").append(rate);
            if (wins > 0) {
                double median = (times.get((wins - 1) / 2) + times.get(wins / 2)) / 2;
                line.append("  ").append(message("report.time", oneDecimal(median), oneDecimal(times.getFirst())));
            }
            lines.add(line.append("  ").append(message("report.unfinished", results.size() - completed)));
        });
        return lines;
    }

    static Component outcome(ResidentChallengeResult result) {
        return switch (result.outcome()) {
            case WIN -> message("report.win");
            case LOSS -> message("report.loss");
            case TIMEOUT -> message("report.timeout");
            case EXIT -> message("report.exit");
            case DISCONNECT -> message("report.disconnect");
            case INTERRUPTED -> message("report.interrupted");
        };
    }

    private static String oneDecimal(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String amount(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static double value(Map<Identifier, Double> metrics, String key) {
        return metrics.getOrDefault(ReverieDreams.id(key), 0.0);
    }

    private static Component line(Map<Identifier, Double> metrics, String prefix) {
        return message("report.line",
                oneDecimal(value(metrics, prefix + "combat_ticks") / 20), amount(value(metrics, prefix + "damage_dealt")),
                amount(value(metrics, prefix + "damage_taken")), amount(value(metrics, prefix + "dps")));
    }

    static Component summary(ResidentChallengeResult result) {
        var text = Component.empty();
        var opponent = BossRoster.byChallenge(result.challenge());
        if (opponent != null) text.append(opponent.name()).append(" · ");
        text.append(outcome(result));
        long tenths = Math.round(value(result.metrics(), "combat_ticks") / 2);
        if (tenths > 0) {
            text.append(String.format(Locale.ROOT, "  %d:%02d.%d", tenths / 600, tenths / 10 % 60, tenths % 10));
        }
        boolean field = value(result.metrics(), "field_trial") == 1;
        text.append(ChallengeText.command(message("book.report"), field ? "stage report" : "stats 1"));
        if (field && result.outcome() == ResidentChallengeResult.Outcome.WIN) {
            text.append(ChallengeText.command(message("exit.now"), "leave"));
        }
        return text;
    }

    private static void showSources(ServerPlayer player, Map<Identifier, Double> metrics, String key, Component title) {
        var message = title.copy();
        boolean present = false;
        for (var family : ChallengeStats.Family.values()) {
            double damage = value(metrics, key + "/" + family.key);
            if (damage > 0) {
                message.append("  ").append(message("source." + family.key))
                        .append(" " + amount(damage));
                present = true;
            }
        }
        if (present) {
            player.sendSystemMessage(message);
        }
    }

    static void details(ServerPlayer player, Component label, Identifier challenge, String difficulty,
                        Map<Identifier, Double> metrics) {
        player.sendSystemMessage(label.copy().append("  " + challenge + "  " + difficulty));
        if (!metrics.containsKey(ReverieDreams.id("combat_ticks"))) {
            player.sendSystemMessage(message("report.no_details"));
            return;
        }
        player.sendSystemMessage(message("report.combat", line(metrics, "")));
        var gear = metrics.keySet().stream().filter(k -> k.getPath().startsWith("gear/"))
                .map(k -> k.getPath().substring(5)).sorted().toList();
        if (!gear.isEmpty()) {
            player.sendSystemMessage(message("report.gear",
                    String.format(Locale.ROOT, "%.0f", value(metrics, "start_max_health")),
                    String.format(Locale.ROOT, "%.0f", value(metrics, "start_armor")),
                    oneDecimal(value(metrics, "start_toughness"))).append("  " + String.join("  ", gear)));
        }
        if (metrics.containsKey(ReverieDreams.id("duel_avg_us"))) {
            var control = message("report.control",
                    oneDecimal(value(metrics, "duel_avg_us")),
                    oneDecimal(value(metrics, "duel_peak_us")));
            if (metrics.containsKey(ReverieDreams.id("server_mspt"))) {
                control.append("  ").append(message("report.mspt", amount(value(metrics, "server_mspt"))));
            }
            player.sendSystemMessage(control);
        }
        player.sendSystemMessage(message("report.hits",
                (int) value(metrics, "damage_dealt_hits"), amount(value(metrics, "damage_dealt_health")),
                amount(value(metrics, "damage_dealt_absorbed")), (int) value(metrics, "damage_taken_hits"),
                amount(value(metrics, "damage_taken_health")), amount(value(metrics, "damage_taken_absorbed"))));
        player.sendSystemMessage(message("report.actions",
                (int) value(metrics, "grazes"), (int) value(metrics, "dashes"), (int) value(metrics, "precise_dashes"),
                (int) value(metrics, "bombs"), oneDecimal(value(metrics, "duration") / 20)));
        showSources(player, metrics, "damage_dealt", message("report.dealt"));
        showSources(player, metrics, "damage_taken", message("report.taken"));
        if (metrics.containsKey(ReverieDreams.id("score"))) {
            player.sendSystemMessage(message("report.score",
                    (int) value(metrics, "score"), (int) value(metrics, "phases")));
        }
        if (metrics.containsKey(ReverieDreams.id("phase/1/limit_ticks"))) {
            player.sendSystemMessage(message("report.projectiles",
                    oneDecimal(value(metrics, "transition_ticks") / 20), (int) value(metrics, "projectiles"),
                    (int) value(metrics, "peak_projectiles"), oneDecimal(value(metrics, "shots_per_second"))));
        }
        int phases = (int) value(metrics, "phases_started");
        for (int i = 1; i <= Math.min(12, phases); i++) {
            player.sendSystemMessage(phase(metrics, i));
        }
    }

    private static Component phase(Map<Identifier, Double> metrics, int index) {
        String prefix = "phase/" + index + "/";
        double limit = value(metrics, prefix + "limit_ticks");
        var kind = limit <= 0 ? message("report.phase")
                : value(metrics, prefix + "spell") == 1 ? message("report.spell") : message("report.normal");
        var message = Component.literal(index + " ").append(kind);
        if (value(metrics, prefix + "captured") == 1 && value(metrics, "eligible") == 1) {
            message.append(" ").append(message("report.captured"));
        } else if (value(metrics, prefix + "cleared") == 1) {
            message.append(" ").append(message("report.cleared"));
        }
        message.append("  ").append(line(metrics, prefix));
        if (limit > 0) {
            message.append("  ").append(message("report.detail",
                    amount(value(metrics, prefix + "required_dps")),
                    oneDecimal(Math.max(0, limit - value(metrics, prefix + "combat_ticks")) / 20),
                    (int) value(metrics, prefix + "peak_projectiles")));
        }
        return message;
    }
}
