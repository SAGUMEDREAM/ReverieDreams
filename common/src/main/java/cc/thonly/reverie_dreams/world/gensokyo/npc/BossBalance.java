package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Locale;
import java.util.TreeMap;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.ChallengeText.message;

final class BossBalance {
    static void describe(ServerPlayer player, BossPlan plan, double dps) {
        var tier = plan.difficulty();
        player.sendSystemMessage(Component.empty().append(plan.entry().name()).append(String.format(Locale.ROOT,
                "  %s  %s  %d HP  最高门槛 %.2f DPS  转场 %.2fs",
                tier.id, plan.signature().name(), plan.totalHp(), plan.requiredDps(), tier.pause / 20.0)));
        int i = 0;
        for (var bar : plan.bars()) {
            String kind = bar.spell() ? bar.card().chineseName() : plan.signature().name() + " · 间隔 " + bar.cadence() + "t";
            String line = String.format(Locale.ROOT, "%d. %s  %d HP / %.1fs  需 %.2f DPS", ++i, kind,
                    bar.hp(), bar.ticks() / 20.0, bar.requiredDps());
            if (dps > 0) {
                int left = bar.ticks() - bar.killTicks(dps);
                line += String.format(Locale.ROOT, left < 0 ? "  超时，差 %.2fs" : "  余 %.2fs", Math.abs(left) / 20.0);
            }
            player.sendSystemMessage(Component.literal(line));
        }
        if (dps > 0) player.sendSystemMessage(Component.literal(String.format(Locale.ROOT,
                "恒定输出 %.2f DPS · 预计用时 %.2fs", dps, plan.simulatedTicks(dps) / 20.0)));
        if (plan.stage()) {
            player.sendSystemMessage(ChallengeText.command(message("book.open"), "stage menu " + plan.entry().id()));
            return;
        }
        player.sendSystemMessage(ChallengeText.command(message("menu.challenge"), "boss " + plan.entry().id() + " " + tier.id)
                .copy().append(ChallengeText.command(message("book.report"), "balance report " + plan.entry().id())));
    }

    static final List<BossTuning.Loadout> PRESETS = List.of(
            new BossTuning.Loadout("入门", 5, 36, 14, .70),
            new BossTuning.Loadout("标准", 6.5, 40, 16, .76),
            new BossTuning.Loadout("进阶", 8, 45, 17, .78),
            new BossTuning.Loadout("熟练", 10, 48, 20, .80));

    static void field(ServerPlayer player, BossPlan plan) {
        describe(player, plan, 0);
        for (var gear : PRESETS) {
            var sim = BossTuning.project(plan, gear);
            String line = String.format(Locale.ROOT, "%s  %.1f DPS  命中 %.0f%%  开火/躲弹 %d/%dt  ",
                    gear.name(), gear.dps(), gear.accuracy() * 100, gear.firing(), gear.evading());
            player.sendSystemMessage(Component.literal(line + (sim.timeoutBar() > 0
                    ? String.format(Locale.ROOT, "%.1fs  首次超时在第 %d 管", sim.ticks() / 20.0, sim.timeoutBar())
                    : String.format(Locale.ROOT, "%.1fs  最紧一管余 %.1fs", sim.ticks() / 20.0, sim.closestMargin() / 20.0))));
        }
    }

    static Component report(BossJournal.Page p) {
        var line = message("book.stats", p.wins(), p.fights(),
                String.format(Locale.ROOT, "%.1f", p.wins() * 100.0 / p.fights()),
                String.format(Locale.ROOT, "%.1f", p.flawless() * 100.0 / p.fights()),
                String.format(Locale.ROOT, "%.2f", p.damage() * 20 / Math.max(1, p.activeTicks())), p.peak(), p.captures());
        if (p.wins() > 0) {
            line.append("  ").append(message("book.average",
                    String.format(Locale.ROOT, "%.1f", p.winTicks() / 20.0 / p.wins())));
        }
        if (!p.defeats().isEmpty()) {
            line.append("  ").append(message("book.defeats", new TreeMap<>(p.defeats()).toString()));
        }
        return line;
    }

    private BossBalance() {}
}
