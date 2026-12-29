package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.entity.LunarRabbit;
import cc.thonly.reverie_dreams.entity.Kappa;
import cc.thonly.reverie_dreams.entity.OldCapitalResident;
import cc.thonly.reverie_dreams.entity.Tengu;
import cc.thonly.reverie_dreams.entity.YoukaiRabbit;
import cc.thonly.reverie_dreams.server.dialog.DialogBuilder;
import cc.thonly.reverie_dreams.server.dialog.NPCSpeech;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarMarket;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarResident;
import cc.thonly.reverie_dreams.world.settlement.HumanEconomy;
import cc.thonly.reverie_dreams.world.settlement.HumanEconomyData;
import cc.thonly.reverie_dreams.world.settlement.SettlementPilotData;
import cc.thonly.reverie_dreams.world.settlement.SettlementTradeSession;
import cc.thonly.reverie_dreams.world.settlement.TenguResidentData;
import cc.thonly.reverie_dreams.world.settlement.TenguResidents;
import cc.thonly.reverie_dreams.world.settlement.TenguSecurity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Mobile residents use the existing resident click channel, without impersonating a fixed station. */
final class SettlementDialog {
    private static final String PREFIX = "dialog.reverie_dreams.settlement.";
    private static final int SESSION_TICKS = 600;
    private static final int LISTEN_TICKS = 120;
    private final ResidentQuestBook book;
    private final Map<UUID, Menu> menus = new HashMap<>();

    SettlementDialog(ResidentQuestBook book) { this.book = book; }

    enum Page { HOME, DETAILS, CONFIRM_DROP, JOURNAL }
    enum Choice {
        TRADE("trade"), CHAT("talk"), DIRECTIONS("directions"), OFFER("request"), PROGRESS("progress"),
        READY("submit"), ACCEPT("accept"), SUBMIT("submit"), DROP("abandon"), CONFIRM("abandon"),
        JOURNAL("journal"), EXTRA(null), BUY("buy"), BACK(null);

        final String label;
        Choice(String label) { this.label = label; }
    }

    enum State { NONE, AVAILABLE, ACTIVE, READY }

    record Speaker(String community, boolean merchant, SettlementRequest request) {
        Speaker with(SettlementRequest selected) { return new Speaker(community, merchant, selected); }
    }

    private record Menu(UUID token, Mob mob, Speaker speaker, Component greeting, ResidentQuest quest,
                        int expires, List<Choice> options, Map<Integer, SettlementRequest> extras,
                        SettlementRequest selected) {}

    void tick(MinecraftServer server) {
        int now = server.getTickCount();
        menus.entrySet().removeIf(entry -> {
            var menu = entry.getValue();
            if (now > menu.expires || !menu.mob.isAlive()) return true;
            // A short pause leaves the merchant available to others and never overrides an alarm.
            if (now <= menu.expires - SESSION_TICKS + LISTEN_TICKS) {
                var player = server.getPlayerList().getPlayer(entry.getKey());
                if (player == null || !menu.speaker.equals(identify(player, menu.mob))) return true;
                menu.mob.getNavigation().stop();
                menu.mob.getLookControl().setLookAt(player, 30, 30);
            }
            return false;
        });
    }
    void forget(ServerPlayer player) { menus.remove(player.getUUID()); }

    static SettlementRequest humanRequest(HumanEconomyData.Profession job) {
        if (job == HumanEconomyData.Profession.BEAN_GROWER) return SettlementRequest.BREAKFAST;
        return job == HumanEconomyData.Profession.TOFU_MAKER || job == HumanEconomyData.Profession.BAKER
                ? SettlementRequest.SOYBEANS : null;
    }

    private static Speaker identify(ServerPlayer player, Mob mob) {
        if (!player.isAlive() || player.isSpectator() || !mob.isAlive() || mob.isSleeping() || mob.getTarget() != null
                || mob.isOnFire() || mob.hurtTime > 0 || player.level() != mob.level()
                || player.level().getEntity(mob.getUUID()) != mob || !player.isWithinEntityInteractionRange(mob, 0)
                || !player.hasLineOfSight(mob)) return null;
        if (mob instanceof Kappa kappa && kappa.canTalk(player))
            return new Speaker("kappa", false, kappa.job().request);
        if (mob instanceof HumanEntity human && !human.isChild() && !human.isTame()) {
            boolean merchant = SettlementTradeSession.offersTrade(human);
            var economy = HumanEconomy.existing(player.level());
            var account = economy == null ? null : economy.account(human.getUUID());
            boolean enrolled = account != null && !account.retired() && human.residenceBed() != null;
            if (!merchant && !enrolled && !SettlementPilotData.hasAssignment(human)) return null;
            return new Speaker("human", merchant, enrolled && !SettlementPilotData.hasAssignment(human)
                    ? humanRequest(account.profession()) : null);
        }
        if (mob instanceof Tengu tengu) {
            var local = TenguResidents.resident(tengu);
            if (local == null || TenguSecurity.refuses(tengu, player)) return null;
            var role = local.slot().role();
            var request = switch (role) {
                case REPORTER -> SettlementRequest.NEWSPRINT;
                case GUARD -> SettlementRequest.ROUNDS;
                default -> null;
            };
            return new Speaker("tengu", role.merchant() && SettlementTradeSession.offersTrade(tengu), request);
        }
        if (mob instanceof LunarResident local && local.post() != null && !local.life().alarmed()
                && !(mob instanceof LunarRabbit rabbit && rabbit.isEvacuating())) {
            var stall = local.life().stall();
            return new Speaker("moon", stall != null, stall == LunarMarket.Stall.TEA ? SettlementRequest.TEA : null);
        }
        if (mob instanceof OldCapitalResident oni && oni.settled() && !oni.isTame())
            return new Speaker("oni", false, SettlementRequest.FEAST);
        if (mob instanceof YoukaiRabbit rabbit && rabbit.canTradeWith(player))
            return new Speaker("rabbit", true, SettlementRequest.CARROTS);
        return null;
    }

    private static ResidentQuest quest(Speaker speaker) {
        return speaker.request == null ? null : ResidentDefinition.allQuests().get(speaker.request.id());
    }

    private State state(ServerPlayer player, Speaker speaker) {
        var quest = quest(speaker);
        if (quest == null) return State.NONE;
        var profile = book.load(player);
        if (profile == null || profile.pending().isPresent()) return State.NONE;
        var id = speaker.request.id();
        if (profile.active().containsKey(id)) return book.ready(player, id, quest) ? State.READY : State.ACTIVE;
        return book.canAccept(player, id, quest) ? State.AVAILABLE : State.NONE;
    }

    static List<Choice> choices(Page page, boolean merchant, State state, boolean hints, boolean journal) {
        var choices = new ArrayList<Choice>();
        switch (page) {
            case HOME -> {
                if (merchant) choices.add(Choice.TRADE);
                switch (state) {
                    case AVAILABLE -> choices.add(Choice.OFFER);
                    case ACTIVE -> choices.add(Choice.PROGRESS);
                    case READY -> choices.add(Choice.READY);
                    case NONE -> {}
                }
                choices.add(Choice.CHAT);
                if (hints) choices.add(Choice.DIRECTIONS);
                if (journal) choices.add(Choice.JOURNAL);
            }
            case DETAILS -> {
                if (state == State.AVAILABLE) choices.add(Choice.ACCEPT);
                if (state == State.READY) choices.add(Choice.SUBMIT);
                if (state == State.ACTIVE || state == State.READY) choices.add(Choice.DROP);
                choices.add(Choice.BACK);
            }
            case CONFIRM_DROP -> {
                if (state == State.ACTIVE || state == State.READY) choices.add(Choice.CONFIRM);
                choices.add(Choice.BACK);
            }
            case JOURNAL -> choices.add(Choice.BACK);
        }
        return List.copyOf(choices);
    }

    boolean open(ServerPlayer player, Mob mob, Component greeting) {
        var speaker = identify(player, mob);
        if (speaker == null) return false;
        show(player, mob, speaker, greeting, Page.HOME);
        return true;
    }

    static Component text(String key, Object... args) { return Component.translatable(PREFIX + key, args); }

    private static Component item(ResidentQuest.Reward stack) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(stack.item())).getHoverName();
    }

    private static void needs(List<Component> lines, ServerPlayer player, SettlementRequest request) {
        var quest = ResidentDefinition.allQuests().get(request.id());
        var profile = ResidentPrototype.get(player.level().getServer()).questProfile(player);
        var progress = profile.active().getOrDefault(request.id(), Map.of());
        quest.objectives().visit(objective -> {
            if (!(objective instanceof ResidentQuest.Count count)) return;
            String key;
            if (count.id().equals(SettlementRequest.TOFU_COUNTER)) key = "buy_tofu";
            else if (count.id().equals(SettlementRequest.REPORTER)) key = "talk_reporter";
            else if (count.id().equals(SettlementRequest.SHOPKEEPER)) key = "talk_shopkeeper";
            else if (count.id().equals(SettlementRequest.DEFENCE)) key = "defence";
            else if (count.id().equals(SettlementRequest.GUARD)) key = "drill_guard";
            else if (count.id().equals(SettlementRequest.VENDOR)) key = "drill_vendor";
            else return;
            lines.add(text(key, progress.getOrDefault(count.id(), 0), count.amount()));
        });
        for (var cost : quest.costs())
            lines.add(text("need", item(cost), ResidentQuestBook.materials(player, cost), cost.amount()));
    }

    private static List<SettlementRequest> activeRequests(ResidentQuestProfile profile) {
        var active = new ArrayList<SettlementRequest>();
        if (profile != null) for (var request : SettlementRequest.values()) {
            if (profile.active().containsKey(request.id()) && ResidentDefinition.allQuests().containsKey(request.id()))
                active.add(request);
        }
        return active;
    }

    private static List<Component> journalLines(ServerPlayer player, List<SettlementRequest> active) {
        var lines = new ArrayList<Component>();
        for (var request : active) {
            lines.add(Component.translatable(request.key()));
            needs(lines, player, request);
            lines.add(switch (request) {
                case SOYBEANS -> text("human.hint");
                case BREAKFAST -> text("breakfast.hint");
                case ROUNDS -> text("rounds.hint");
                case NEWSPRINT -> text("tengu.hint");
                case TEA -> text("moon.hint");
                case FEAST -> Component.translatable("entity.reverie_dreams.old_capital_resident");
                case NET, COIL, LENS, WRAPPING, PICKLES, RESERVOIR -> text("kappa.hint");
                case CARROTS -> Component.translatable("entity.reverie_dreams.youkai_rabbit");
                case WINE -> text("wine.hint");
                case PAPER -> text("paper.hint");
                case WATCH -> text("watch.hint");
                case DRILL -> text("drill.hint");
                case BANQUET, NIGHT -> text("oni");
                case PRANK -> text("rabbit");
                default -> text("special");
            });
        }
        return lines;
    }

    static void openJournal(ServerPlayer player) {
        var active = activeRequests(ResidentPrototype.get(player.level().getServer()).questProfile(player));
        DialogBuilder.builder(builder -> {
            builder.key(ResidentPrototype.ACTION);
            builder.common(common -> {
                common.title(Component.empty().append(text("journal")).append(" (" + active.size() + ")"))
                        .setCanCloseWithEscape(true).setPause(false);
                for (var line : journalLines(player, active)) common.addTextBody(line, 300);
                if (active.isEmpty()) common.addTextBody(text("human.hint"), 300);
            });
            builder.actions(buttons -> buttons.addButton(Component.translatable("gui.close"), Optional.empty()));
        }).get().buildOrThrow().open(player);
    }

    private static Component speakerName(ServerPlayer player, Mob mob) {
        if (mob.hasCustomName()) return mob.getName();
        if (mob instanceof Kappa kappa) return Component.translatable(kappa.job().label());
        if (mob instanceof Tengu tengu)
            return Component.translatable(TenguResidents.resident(tengu).slot().role().translationKey());
        if (mob instanceof LunarResident local && local.life().stall() != null)
            return Component.translatable(local.life().stall().key());
        if (mob instanceof HumanEntity) {
            var economy = HumanEconomy.existing(player.level());
            var account = economy == null ? null : economy.account(mob.getUUID());
            if (account != null && !account.retired()) return Component.literal(account.profession().label);
        }
        return mob.getName();
    }

    private void show(ServerPlayer player, Mob mob, Speaker speaker, Component greeting, Page page) {
        show(player, mob, speaker, greeting, page, speaker.request);
    }

    private void show(ServerPlayer player, Mob mob, Speaker speaker, Component greeting, Page page, SettlementRequest selected) {
        var quest = quest(speaker.with(selected));
        var state = state(player, speaker.with(selected));
        if (state == State.NONE && (page == Page.DETAILS || page == Page.CONFIRM_DROP)) {
            show(player, mob, speaker, greeting, Page.HOME);
            return;
        }
        var profile = book.load(player);
        var active = activeRequests(profile);
        boolean hints = mob instanceof Kappa || mob instanceof HumanEntity || mob instanceof Tengu || mob instanceof LunarResident;
        boolean refused = SettlementLife.refuses(player, mob);
        var options = new ArrayList<>(choices(page, speaker.merchant && !refused, state, hints, !active.isEmpty()));
        var extras = new HashMap<Integer, SettlementRequest>();
        if (page == Page.HOME) {
            for (var extra : SettlementOccasion.offers(player, mob, speaker, profile)) {
                if (state(player, speaker.with(extra)) == State.NONE) continue;
                extras.put(options.size(), extra);
                options.add(Choice.EXTRA);
            }
        } else if (page == Page.DETAILS && selected.sale()) {
            options.clear();
            options.add(Choice.BUY);
            options.add(Choice.BACK);
        }
        mob.getNavigation().stop();
        mob.getLookControl().setLookAt(player, 30, 30);
        var menu = new Menu(UUID.randomUUID(), mob, speaker, greeting, quest,
                player.level().getServer().getTickCount() + SESSION_TICKS, options, extras, selected);
        menus.put(player.getUUID(), menu);
        var lines = new ArrayList<Component>();
        Component name = speakerName(player, mob);
        Component title = switch (page) {
            case HOME -> {
                int standing = SettlementLife.standing(player, mob);
                if (standing != 0) lines.add(text("standing", standing));
                if (refused) lines.add(text("refused").copy().withStyle(ChatFormatting.RED));
                else if (speaker.merchant && SettlementLife.friendly(standing)) lines.add(text("friendly"));
                if (mob instanceof HumanEntity && SettlementOccasion.fair(player.level())) lines.add(text("fair"));
                if (speaker.request == SettlementRequest.SOYBEANS && state != State.NONE
                        && SettlementOccasion.lowTofu(player.level(), mob)) lines.add(text("tofu.hint"));
                if (state != State.NONE) lines.add(Component.translatable(speaker.request.key())
                        .withStyle(state == State.READY ? ChatFormatting.GREEN : ChatFormatting.GOLD));
                if (mob instanceof Kappa && !refused) lines.add(text("kappa.market"));
                yield name;
            }
            case DETAILS -> {
                if (selected == SettlementRequest.WATCH) lines.add(text("watch.hint"));
                if (selected == SettlementRequest.DRILL) lines.add(text("drill.hint"));
                if (selected == SettlementRequest.WINE) lines.add(text("wine.hint"));
                if (selected == SettlementRequest.PAPER) lines.add(text("paper.hint"));
                needs(lines, player, selected);
                for (var reward : quest.rewards()) lines.add(text("reward", item(reward), reward.amount()));
                lines.add(text(selected == SettlementRequest.NIGHT || selected.sale() && mob instanceof Kappa ? "limited" : selected.sale() ? "special" : "daily"));
                yield Component.translatable(selected.key());
            }
            case CONFIRM_DROP -> {
                lines.add(text("confirm"));
                yield Component.translatable(selected.key());
            }
            case JOURNAL -> {
                lines.addAll(journalLines(player, active));
                yield text("journal");
            }
        };
        var layout = new ResidentDialogLayout(title);
        if (page == Page.HOME) {
            String landmark = switch (speaker.community) {
                case "human" -> "human_village";
                case "kappa" -> "genbu_ravine";
                case "tengu" -> "tengu_settlement";
                case "rabbit" -> "bamboo_forest_of_the_lost";
                default -> null;
            };
            if (landmark != null) layout.identity(Component.translatable("landmark.reverie_dreams." + landmark));
            else if (!title.equals(mob.getName())) layout.identity(mob.getName());
            layout.speech(greeting);
        } else {
            layout.identity(name);
        }
        lines.forEach(layout::status);
        for (int i = 0; i < options.size(); i++) {
            var choice = options.get(i);
            var tag = new CompoundTag();
            tag.putBoolean("settlement", true);
            tag.putString("session", menu.token.toString());
            tag.putInt("choice", i);
            var label = switch (choice) {
                case BACK -> ChallengeText.message("menu.back");
                case EXTRA -> Component.translatable(extras.get(i).key());
                default -> text(choice.label);
            };
            var color = switch (choice) {
                case DROP, CONFIRM -> ChatFormatting.RED;
                case TRADE, BUY, OFFER, EXTRA -> ChatFormatting.GOLD;
                case READY, SUBMIT, ACCEPT -> ChatFormatting.GREEN;
                case CHAT, DIRECTIONS -> ChatFormatting.AQUA;
                default -> ChatFormatting.WHITE;
            };
            layout.choice(label.copy().withStyle(color), tag);
        }
        var close = new CompoundTag();
        close.putBoolean("settlement", true);
        close.putString("session", menu.token.toString());
        close.putBoolean("close", true);
        layout.footer(ChallengeText.message("menu.close"), null, close);
        layout.open(player);
    }

    void handle(ServerPlayer player, CompoundTag tag) {
        var menu = menus.get(player.getUUID());
        if (menu == null || !menu.token.toString().equals(tag.getStringOr("session", ""))) return;
        forget(player);
        if (tag.getBooleanOr("close", false)) return;
        int index = tag.getIntOr("choice", -1);
        if (index < 0 || index >= menu.options.size() || menu.expires < player.level().getServer().getTickCount()
                || !menu.speaker.equals(identify(player, menu.mob)) || menu.quest != quest(menu.speaker.with(menu.selected))) {
            player.sendSystemMessage(text("expired"), true);
            return;
        }
        var speaker = menu.speaker;
        var mob = menu.mob;
        var choice = menu.options.get(index);
        var selected = menu.extras.getOrDefault(index, menu.selected);
        if (selected != speaker.request && choice != Choice.BACK
                && !SettlementOccasion.offers(player, mob, speaker, book.load(player)).contains(selected)) {
            player.sendSystemMessage(text("expired"), true);
            return;
        }
        switch (choice) {
            case EXTRA -> show(player, mob, speaker, menu.greeting, Page.DETAILS, selected);
            case BUY -> {
                if (book.purchase(player, selected, menu.quest)) NPCSpeech.sayTo(mob, player, text("purchased"));
                else player.sendSystemMessage(text("short"), true);
            }
            case TRADE -> {
                if (mob instanceof YoukaiRabbit rabbit) rabbit.openTrade(player);
                else if (mob instanceof SettlementTradeSession.Merchant merchant)
                    merchant.settlementTradeSession().interact(mob, player);
            }
            case CHAT -> {
                if (mob instanceof LunarRabbit rabbit) SettlementOccasion.checkIn(player, rabbit);
                if (mob instanceof Tengu tengu) {
                    TenguResidents.chat(tengu, player);
                    var role = TenguResidents.resident(tengu).slot().role();
                    if (role == TenguResidentData.Role.REPORTER || role == TenguResidentData.Role.SHOPKEEPER)
                        ResidentQuestEvents.report(player, ResidentQuest.Event.DIALOGUE,
                                role == TenguResidentData.Role.REPORTER ? SettlementRequest.REPORTER : SettlementRequest.SHOPKEEPER, 1);
                }
                else if (mob instanceof Kappa kappa) NPCSpeech.sayTo(mob, player, Component.translatable(kappa.job().label() + ".talk"));
                else NPCSpeech.sayTo(mob, player, mob instanceof LunarResident ? menu.greeting : text(speaker.community + ".talk"));
            }
            case DIRECTIONS -> NPCSpeech.sayTo(mob, player, text(speaker.community + ".hint"));
            case JOURNAL -> show(player, mob, speaker, menu.greeting, Page.JOURNAL);
            case BACK -> show(player, mob, speaker, menu.greeting, Page.HOME);
            case OFFER, PROGRESS, READY -> show(player, mob, speaker, menu.greeting, Page.DETAILS);
            case DROP -> show(player, mob, speaker, menu.greeting, Page.CONFIRM_DROP, selected);
            case ACCEPT, CONFIRM, SUBMIT -> {
                var id = selected.id();
                boolean success = switch (choice) {
                    case ACCEPT -> book.accept(player, id, menu.quest);
                    case CONFIRM -> book.abandon(player, id);
                    case SUBMIT -> book.complete(player, id, menu.quest, switch (selected) {
                        case SOYBEANS, WINE, PAPER -> mob.getUUID();
                        default -> null;
                    });
                    default -> throw new IllegalStateException();
                };
                if (!success) player.sendSystemMessage(text("expired"), true);
                else if (choice == Choice.SUBMIT) NPCSpeech.sayTo(mob, player, text("done"));
                else if (choice == Choice.ACCEPT) show(player, mob, speaker, menu.greeting, Page.DETAILS, selected);
                else show(player, mob, speaker, menu.greeting, Page.HOME);
            }
        }
    }
}
