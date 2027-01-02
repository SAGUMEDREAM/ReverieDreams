package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.skin.SkinType;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.danmaku.touhou.TouhouSpell;
import cc.thonly.reverie_dreams.registry.content.danmaku.touhou.TouhouSpells;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.ChallengeText.message;

/** Normal attack choreography is authored per owner. Spells retain the catalog's owner and timing. */
final class BossRoster {
    enum Style { RUSH, SNIPE, WHEEL, PINCER, RIPOSTE, STEP, BEAT, BLOOM }

    record Entry(String id, String key, Identifier bullet, int color, int cadence,
                 BossDeck deck, ResidentDefinition.Trial trial, BossSignature signature, BossSite site,
                 Supplier<BossBrain> brainFactory) {
        List<TouhouSpell> cards() { return deck.cards(); }
        BossBrain newBrain() { return brainFactory.get(); }
        Component name() { return Component.translatable(key); }

        String skinId(int stage) {
            return switch (id) {
                case "meirin" -> "hoan_meirin";
                case "remilia" -> "remila";
                case "kochiuya_sanae" -> "kochiya_sanae";
                case "prismriver" -> switch (stage % 3) {
                    case 0 -> "lunasa_prismriver";
                    case 1 -> "merlin_prismriver";
                    default -> "lyrica_prismriver";
                };
                default -> id;
            };
        }

        SkinType skin(int stage) {
            return BuiltInRegistryProviders.SKIN_TYPE.findValue(ReverieDreams.id(skinId(stage))).orElseThrow();
        }
    }

    private static final Map<String, Entry> ALL = BossDefinitions.build(TouhouSpells.catalog());

    static Map<String, Entry> entries() { return ALL; }

    static Entry require(String id) {
        var entry = ALL.get(id);
        if (entry == null) throw new IllegalArgumentException("Unknown boss " + id);
        return entry;
    }

    static Entry byRole(Identifier id) {
        return id != null && id.getNamespace().equals(ReverieDreams.MOD_ID) ? ALL.get(id.getPath()) : null;
    }

    // The trio has no separate NPC. Each sister also retains her own duel.
    static Entry groupFor(Entry solo) {
        return switch (solo.id()) {
            case "lunasa_prismriver", "merlin_prismriver", "lyrica_prismriver" -> ALL.get("prismriver");
            default -> null;
        };
    }

    static Entry byChallenge(Identifier id) {
        String path = id.getPath();
        if (!path.startsWith("boss/")) return null;
        var entry = ALL.get(path.substring(5));
        return entry != null && entry.trial().challenge().equals(id) ? entry : null;
    }

    static int list(ServerPlayer player, int page) {
        int size = 7;
        int pages = Math.ceilDiv(ALL.size(), size);
        if (page > pages) {
            player.sendSystemMessage(message("roster.pages", pages));
            return 0;
        }
        player.sendSystemMessage(message("roster.title", page, pages)
                .withStyle(ChatFormatting.GOLD));
        ALL.values().stream().skip((long) (page - 1) * size).limit(size).forEach(entry -> {
            var plan = BossPlan.build(entry, BossPlan.Difficulty.NORMAL);
            var info = Component.literal(entry.id() + "  " + plan.signature().name() + "  " + plan.totalHp() + " HP");
            for (var card : plan.bars().stream().filter(BossPlan.Bar::spell).map(BossPlan.Bar::card).toList()) info.append("\n").append(
                    BossDeck.title(card));
            player.sendSystemMessage(Component.empty().append(Component.empty().append(entry.name()).withStyle(style ->
                    style.withColor(ChatFormatting.AQUA).withClickEvent(new ClickEvent.RunCommand("/touhou challenge boss " + entry.id()))
                            .withHoverEvent(new HoverEvent.ShowText(info))))
                    .append("  ").append(message("roster.bars", plan.bars().size(), entry.newBrain().hint()))
                    .append(ChallengeText.command(message("roster.difficulty"), "book " + entry.id())));
        });
        var nav = Component.empty();
        if (page > 1) nav.append(pageLink(message("menu.previous"), page - 1));
        if (page < pages) nav.append(pageLink(message("menu.next"), page + 1));
        player.sendSystemMessage(nav);
        return 1;
    }

    private static Component pageLink(Component label, int page) {
        return Component.literal(" [").append(label).append("] ").withStyle(style -> style.withColor(ChatFormatting.YELLOW)
                .withClickEvent(new ClickEvent.RunCommand("/touhou challenge boss list " + page)));
    }

    private BossRoster() {}
}
