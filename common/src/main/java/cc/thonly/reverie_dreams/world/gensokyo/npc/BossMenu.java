package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.entity.npc.NPCSimpleEntity;
import cc.thonly.reverie_dreams.util.command.PermissionPredicates;
import cc.thonly.reverie_dreams.world.RDBuiltInGameRules;
import com.mojang.logging.LogUtils;
import eu.pb4.sgui.api.elements.GuiElementBuilder;
import eu.pb4.sgui.api.gui.SimpleGui;
import net.minecraft.ChatFormatting;
import net.minecraft.core.ClientAsset;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.TooltipDisplay;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossPlan.Difficulty;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.ChallengeText.message;

/** All selections and the displayed record belong to the opening player. No client-supplied rewards. */
public final class BossMenu extends SimpleGui {
    private static final int PAGE = 28;
    private static final List<Item> FLAGS = List.of(Items.LIME_BANNER, Items.LIGHT_BLUE_BANNER,
            Items.RED_BANNER, Items.PURPLE_BANNER);
    private final ServerPlayer owner;
    private final BossCollection book;
    private final List<BossRoster.Entry> roles = List.copyOf(BossRoster.entries().values());
    private int page, phasePage;
    private BossRoster.Entry selected;
    private net.minecraft.world.Difficulty world;

    static boolean canManage(ServerPlayer player) {
        return PermissionPredicates.isGameMasters().test(player.createCommandSourceStack());
    }

    private static boolean nearbyResident(ServerPlayer player, Mob npc) {
        if (!(npc instanceof ResidentEntity resident) || !resident.isCharacter()
                || !player.level().getGameRules().get(RDBuiltInGameRules.DO_GENSOKYO_NPCS.value())
                || !ResidentPrototype.canInteract(player, resident) || !player.hasLineOfSight(resident)) return false;
        var character = ResidentCharacters.get(resident.roleId());
        return character != null && ResidentCharacters.belongsTo(player.level(), character);
    }

    private static BossRoster.Entry nearbyRole(ServerPlayer player, Mob npc) {
        if (!player.isAlive() || player.isSpectator() || !npc.isAlive() || npc.isRemoved()
                || player.level() != npc.level() || !player.isWithinEntityInteractionRange(npc, 0.0)
                || player.level().getEntity(npc.getUUID()) != npc) return null;
        if (npc instanceof ResidentEntity resident) {
            if (!nearbyResident(player, resident)) return null;
            var character = ResidentCharacters.get(resident.roleId());
            return character == null ? null : BossRoster.byRole(character.character().identifier());
        }
        if (npc instanceof NPCSimpleEntity companion && !companion.getCustomerContainer().isCustomerMode()) {
            return BossRoster.byRole(companion.getRoleType().identify());
        }
        return null;
    }

    public static boolean canOffer(ServerPlayer player, Mob npc) {
        return nearbyRole(player, npc) != null;
    }

    // Only the one-time token and action go to the client. The server owns the NPC and role.
    record Prompt(UUID token, Mob npc, BossRoster.Entry role, Runnable chat, int expires,
                  BossRoster.Entry opponent, Difficulty difficulty) {
        private static void present(ServerPlayer player, Mob npc, BossRoster.Entry role, Runnable chat,
                                    BossRoster.Entry opponent) {
            var server = player.level().getServer();
            var prompt = new Prompt(UUID.randomUUID(), npc, role, chat, server.getTickCount() + 1200,
                    opponent, Difficulty.fromWorld(player.level().getDifficulty()));
            ResidentPrototype.get(server).prompt(player, prompt);
        }

        void open(ServerPlayer player) {
            var layout = new ResidentDialogLayout(opponent == null ? role == null ? npc.getName() : role.name() : opponent.name());
            if (opponent == null) {
                if (npc instanceof ResidentEntity resident) {
                    var character = ResidentCharacters.get(resident.roleId());
                    if (character != null) {
                        layout.identity(Component.translatableWithFallback(
                                character.anchor().toLanguageKey("landmark"), role == null ? "会面与资料" : role.site().title()));
                    }
                }
                layout.speech(message("menu.choose"));
                if (chat != null) layout.choice(message("menu.talk").withStyle(ChatFormatting.AQUA),
                        message("menu.talk_hint"), ChallengeText.prompt(token, "talk"));
                if (role != null) layout.choice(message("menu.challenge").withStyle(ChatFormatting.GOLD),
                        message("menu.challenge_hint"), ChallengeText.prompt(token, "challenge"));
                if (npc instanceof ResidentEntity resident && ResidentArchiveDialog.canOpen(player, resident)) {
                    layout.choice(Component.literal("人物档案与参考图录").withStyle(ChatFormatting.AQUA),
                            Component.literal("阅览相关人物记录、身份说明与资料来源"), ChallengeText.prompt(token, "archives"));
                }
                if (npc instanceof ResidentEntity resident && ResidentMeetingDialog.canOffer(player, resident)) {
                    for (var meeting : ResidentMeetingDialog.offers(resident))
                        layout.choice(ResidentMeetingDialog.label(player, meeting), Component.literal("查看时限、地点与再次会面条件"),
                                ChallengeText.prompt(token, "meeting_" + meeting.getSerializedName()));
                }
                layout.footer(message("menu.close"), message("menu.close_hint"), ChallengeText.prompt(token, "close"));
            } else {
                var plan = BossTuning.field(opponent, difficulty);
                layout.identity(Component.literal(opponent.site().title()).append(" · ")
                        .append(ChallengeText.difficulty(difficulty).withStyle(ChatFormatting.GOLD)));
                layout.choice(message("menu.solo").withStyle(ChatFormatting.GOLD),
                        message("menu.solo_hint", plan.bars().size(), plan.totalHp()), ChallengeText.prompt(token, "solo"));
                layout.choice(message("menu.party").withStyle(ChatFormatting.AQUA),
                        message("menu.party_hint", BossParty.LIMIT), ChallengeText.prompt(token, "party"));
                var group = BossRoster.groupFor(role);
                if (group != null) {
                    var target = opponent == role ? message("menu.sisters") : message("menu.individual");
                    layout.choice(target.withStyle(ChatFormatting.LIGHT_PURPLE),
                            (opponent == role ? group : role).name(), ChallengeText.prompt(token, "switch"));
                }
                layout.footer(message("menu.back"), message("menu.back_hint"), ChallengeText.prompt(token, "back"));
            }
            layout.open(player);
        }

        void choose(ServerPlayer player, String action) {
            if (action.equals("close")) {
                return;
            }
            boolean valid = role != null ? nearbyRole(player, npc) == role : nearbyResident(player, npc);
            if (player.level().getServer().getTickCount() >= expires || !valid) {
                player.sendSystemMessage(message("menu.ended"));
                return;
            }
            if (opponent == null) {
                if (action.equals("talk") && chat != null) chat.run();
                else if (action.equals("challenge") && role != null) present(player, npc, role, chat, role);
                else if (action.equals("archives") && npc instanceof ResidentEntity resident) ResidentArchiveDialog.open(player, resident);
                else if (npc instanceof ResidentEntity resident && ResidentMeetingDialog.canOffer(player, resident)) {
                    for (var meeting : ResidentMeetingDialog.offers(resident))
                        if (action.equals("meeting_" + meeting.getSerializedName())) ResidentMeetingDialog.invite(player, resident, meeting);
                }
                return;
            }
            if (action.equals("back")) {
                present(player, npc, role, chat, null);
                return;
            }
            var group = BossRoster.groupFor(role);
            if (action.equals("switch") && group != null) {
                present(player, npc, role, chat, opponent == role ? group : role);
                return;
            }
            if (difficulty != Difficulty.fromWorld(player.level().getDifficulty())) {
                player.sendSystemMessage(message("menu.reselect"));
                present(player, npc, role, chat, opponent);
                return;
            }
            var arena = ResidentPrototype.get(player.level().getServer()).arena();
            if (action.equals("solo")) arena.challenge(player, opponent);
            else if (action.equals("party")) arena.parties.invite(player, opponent);
        }
    }

    public static boolean openNpc(ServerPlayer player, Mob npc, Runnable chat) {
        var entry = nearbyRole(player, npc);
        if (entry == null && !nearbyResident(player, npc)) return false;
        Prompt.present(player, npc, entry, chat, null);
        return true;
    }

    public static void openChallenge(ServerPlayer player, Mob npc) {
        var entry = nearbyRole(player, npc);
        if (entry != null) Prompt.present(player, npc, entry, null, entry);
    }

    static int show(ServerPlayer player, String id, int report) {
        if (report == 0 && !canManage(player)) return 0;
        var entry = id == null ? null : BossRoster.entries().get(id);
        if (id != null && entry == null) return 0;
        try {
            var book = BossCollection.read(player.level().getServer(), player.getUUID());
            if (report > 0) book.showReport(player, report);
            else return new BossMenu(player, book, entry).open() ? 1 : 0;
            return 1;
        } catch (IOException e) {
            LogUtils.getLogger().error("Cannot read trial collection for {}", player.getUUID(), e);
            player.sendSystemMessage(message("menu.read_failed"));
            return 0;
        }
    }

    // Only the administrative roster command opens a container.
    private BossMenu(ServerPlayer player, BossCollection book, BossRoster.Entry entry) {
        super(MenuType.GENERIC_9x6, player, false);
        owner = player;
        this.book = book;
        selected = entry;
        if (entry != null) page = roles.indexOf(entry) / PAGE;
        setTitle(message("menu.title", book.stars()));
        render();
    }

    private boolean valid() {
        return !owner.hasDisconnected() && owner.isAlive() && canManage(owner);
    }

    @Override public void onTick() {
        super.onTick();
        if (!valid()) close();
        else if (owner.level().getDifficulty() != world) render();
    }

    private void button(int slot, Item icon, Component name, List<Component> notes, Runnable run) {
        button(slot, new ItemStack(icon), name, notes, run);
    }

    private void button(int slot, ItemStack icon, Component name, List<Component> notes, Runnable run) {
        setSlot(slot, new GuiElementBuilder(icon).setItemName(name).setLore(notes)
                .setCallback((index, click, input, gui) -> {
                    if (gui != this || !valid()) {
                        close();
                        return;
                    }
                    // A difficulty change may arrive between a menu tick and its click.
                    if (owner.level().getDifficulty() != world) {
                        render();
                        owner.sendSystemMessage(message("menu.confirm"));
                        return;
                    }
                    run.run();
                }));
    }

    private static Component text(String s) {
        return text(Component.literal(s));
    }

    private static Component text(Component message) {
        return message.copy().withStyle(ChatFormatting.GRAY);
    }

    private static Component label(Component message) {
        return message.copy().withStyle(ChatFormatting.AQUA);
    }

    private static Component label(String s) {
        return label(Component.literal(s));
    }

    private void render() {
        world = owner.level().getDifficulty();
        for (int i = 0; i < size; i++) clearSlot(i);
        if (selected == null) roster();
        else detail();
        button(49, Items.WRITABLE_BOOK, label(message("menu.recent")), List.of(), () -> {
            close();
            book.showReport(owner, 1);
        });
        button(53, Items.BARRIER, label(message("menu.leave")), List.of(), () -> {
            close();
            ResidentPrototype.get(owner.level().getServer()).arena().leave(owner);
        });
    }

    public static ItemStack challengeIcon() {
        var icon = new ItemStack(Items.DIAMOND_SWORD);
        icon.set(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.ATTRIBUTE_MODIFIERS, true));
        return icon;
    }

    static ItemStack portrait(BossRoster.Entry role) {
        // A texture-only patch produces a static profile. No player name lookup or remote skin request.
        var texture = new ClientAsset.ResourceTexture(role.skin(0).getTexture());
        var patch = PlayerSkin.Patch.create(Optional.of(texture), Optional.empty(), Optional.empty(), Optional.empty());
        var profile = PlayerSkin.Patch.MAP_CODEC.codec().encodeStart(NbtOps.INSTANCE, patch)
                .flatMap(tag -> ResolvableProfile.CODEC.parse(NbtOps.INSTANCE, tag)).result();
        if (profile.isEmpty()) return new ItemStack(Items.PAPER);
        var stack = new ItemStack(Items.PLAYER_HEAD);
        stack.set(DataComponents.PROFILE, profile.get());
        return stack;
    }

    private void roster() {
        int pages = Math.ceilDiv(roles.size(), PAGE);
        int cleared = 0, mastered = 0;
        for (var role : roles) {
            int rank = rank(role);
            if (rank > 0) cleared++;
            if (rank == 2) mastered++;
        }
        button(4, Items.NETHER_STAR, label(message("menu.collection", page + 1, pages)),
                List.of(text(message("menu.clears", cleared, roles.size())),
                        text(message("menu.gold_count", mastered, roles.size()))), () -> {});
        for (int i = 0; i < PAGE && i + PAGE * page < roles.size(); i++) {
            var role = roles.get(i + PAGE * page);
            int rank = rank(role);
            var icon = portrait(role);
            if (rank == 2) icon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            var name = Component.empty();
            if (rank > 0) name.append(Component.literal(rank == 2 ? "★ " : "✓ ")
                    .withStyle(rank == 2 ? ChatFormatting.GOLD : ChatFormatting.GREEN));
            name.append(role.name().copy().withColor(role.color()));
            var row = new ArrayList<Component>();
            row.add(label(role.site().title()));
            row.add(text(role.signature().name()));
            for (var d : Difficulty.values()) {
                var p = book.page(role.id(), d);
                var seal = p.flawless() > 0 ? message("menu.gold")
                        : p.wins() > 0 ? message("menu.first") : message("menu.uncleared");
                row.add(text(Component.literal(d.id + "  ").append(seal)));
            }
            button(10 + i / 7 * 9 + i % 7, icon, name, row, () -> {
                selected = role;
                phasePage = 0;
                render();
            });
        }
        if (page > 0) button(45, Items.ARROW, label(message("menu.previous")), List.of(), () -> {
                    page--;
                    render();
                });
        if (page + 1 < pages) button(51, Items.ARROW, label(message("menu.next")), List.of(), () -> {
                    page++;
                    render();
                });
    }

    private int rank(BossRoster.Entry role) {
        int best = 0;
        for (var d : Difficulty.values()) {
            var p = book.page(role.id(), d);
            best = Math.max(best, p.flawless() > 0 ? 2 : p.wins() > 0 ? 1 : 0);
        }
        return best;
    }

    private void detail() {
        var role = selected;
        var d = Difficulty.fromWorld(world);
        var plan = BossTuning.field(role, d);
        var site = role.site();
        var arena = ResidentPrototype.get(owner.level().getServer()).arena();
        var record = book.page(role.id(), d);
        button(4, portrait(role), role.name().copy().withColor(role.color()), List.of(
                label(plan.signature().name()), text(role.newBrain().hint()),
                text(message("menu.counter", BossCounter.rule(plan.signature().technique(), 0).hint))), () -> {});
        button(13, FLAGS.get(d.ordinal()), message("menu.world", world.getDisplayName())
                .append("  /  " + d.id).withStyle(ChatFormatting.AQUA),
                List.of(text(message("menu.wins", record.wins(), record.fights(), record.flawless()))), () -> {});
        var phases = new ArrayList<Component>();
        int pages = Math.ceilDiv(plan.bars().size(), 8);
        phasePage = Math.min(phasePage, pages - 1);
        int first = phasePage * 8;
        if (pages > 1) phases.add(label((phasePage + 1) + " / " + pages));
        for (int i = first; i < Math.min(first + 8, plan.bars().size()); i++) {
            var bar = plan.bars().get(i);
            phases.add(text(Component.literal((i + 1) + ". ").append(message("menu.phase",
                    bar.spell() ? bar.card().chineseName() : plan.signature().name(), bar.hp(), Math.ceilDiv(bar.ticks(), 20)))));
        }
        phases.add(text(message("menu.dps", String.format(Locale.ROOT, "%.2f", plan.requiredDps()))));
        button(20, Items.SPYGLASS, label(message("menu.solo_stats",
                plan.bars().size(), plan.totalHp())), phases, () -> {});
        if (phasePage > 0) button(19, Items.ARROW, label(message("menu.previous")), List.of(), () -> {
            phasePage--;
            render();
        });
        if (phasePage + 1 < pages) button(21, Items.ARROW, label(message("menu.next")), List.of(), () -> {
            phasePage++;
            render();
        });
        var achievements = new ArrayList<Component>();
        achievements.add(text(record.wins() == 0 ? message("menu.no_win")
                : message("menu.best", String.format(Locale.ROOT, "%.1f", record.bestTicks() / 20.0), record.score())));
        achievements.add(text(message("menu.captures", record.cards().size(), record.captures())));
        if (record.fights() > 0) {
            achievements.add(text(message("menu.actual",
                    String.format(Locale.ROOT, "%.2f", record.damage() * 20 / Math.max(1, record.activeTicks())))));
        }
        button(22, Items.BOOK, label(message("menu.record", d.id)), achievements, () -> {});
        button(24, Items.NETHER_STAR, label(message("menu.rewards")), List.of(
                text(record.wins() > 0 ? message("menu.has_first") : message("menu.earn_first", d.ordinal() + 1)),
                text(record.flawless() > 0 ? message("menu.has_gold") : message("menu.earn_gold")),
                text(message("menu.eligible"))), () -> {});
        if (canManage(owner)) {
            button(29, Items.MAP, label(message("menu.preview", site.title())),
                    List.of(text(message("menu.area", site.width(), site.width()))),
                    () -> {
                        close();
                        arena.stage(owner, role, d, true);
                    });
        }
        button(31, challengeIcon(), message("menu.start", role.name(), d.id).withStyle(ChatFormatting.GOLD),
                List.of(text(message("menu.site", site.title())), text(message("menu.weapons"))),
                () -> {
                    close();
                    arena.challenge(owner, role);
                });
        button(40, Items.CAMPFIRE, label(message("menu.party_size", BossParty.LIMIT)),
                List.of(text(message("menu.invite")), text(message("menu.scaling")), text(message("menu.depart"))),
                () -> {
                    close();
                    arena.parties.invite(owner, role);
                });
        if (canManage(owner)) {
            button(33, Items.CLOCK, label(message("menu.warmup")), List.of(text(message("menu.stay"))), () -> {
                        close();
                        arena.warmup(owner, role);
                    });
        }
        button(45, Items.ARROW, label(message("menu.all")), List.of(), () -> {
            selected = null;
            render();
        });
    }
}
