package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.server.dialog.NPCSpeech;
import cc.thonly.reverie_dreams.world.RDBuiltInGameRules;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Native text-only panel. Client packets carry only a one-use session token and an offered choice. */
final class ResidentBondDialog {
    private static final String PREFIX = "relationship.reverie_dreams.";
    enum Choice { CHAT, GIFT, MEMORY, SERVICE, BACK }
    private record Session(UUID token, ResidentEntity npc, ResidentBonds.Profile character, int expires,
                           List<Choice> choices, ItemStack gift, ResidentBond.Memory memory) {}
    private final ResidentQuestBook book;
    private final Map<UUID, Session> sessions = new HashMap<>();
    ResidentBondDialog(ResidentQuestBook book) { this.book = book; }
    void forget(ServerPlayer player) { sessions.remove(player.getUUID()); }
    void expire(int now) { sessions.values().removeIf(s -> now >= s.expires() || s.npc().isRemoved()); }
    static Component text(String key, Object... args) { return Component.translatable(PREFIX + key, args); }
    private static long day(ServerPlayer player) { return Math.floorDiv(player.level().getOverworldClockTime(), 24000L); }
    private static boolean valid(ServerPlayer player, ResidentEntity npc) {
        return player.level().getGameRules().get(RDBuiltInGameRules.DO_GENSOKYO_NPCS.value())
                && !npc.isRemoved() && ResidentPrototype.canInteract(player, npc) && player.hasLineOfSight(npc);
    }
    boolean open(ServerPlayer player, ResidentEntity npc) { return open(player, npc, null); }
    private boolean open(ServerPlayer player, ResidentEntity npc, Component feedback) {
        var character = ResidentBonds.profile(npc);
        if (character == null || !valid(player, npc)) return false;
        var profile = book.load(player);
        if (profile == null || profile.pending().isPresent()) {
            player.sendSystemMessage(text("unavailable"), true); return true;
        }
        var bond = profile.journal().bond(character.role());
        long day = day(player);
        var gift = player.getMainHandItem().copyWithCount(1);
        int value = ResidentBonds.giftValue(character, gift);
        var memory = bond.nextMemory().orElse(null);
        var choices = new ArrayList<>(List.of(Choice.CHAT, Choice.GIFT));
        if (memory != null) choices.add(Choice.MEMORY);
        if (bond.points() >= 60) choices.add(Choice.SERVICE);
        choices.add(Choice.BACK);
        var session = new Session(UUID.randomUUID(), npc, character, player.level().getServer().getTickCount() + 600,
                List.copyOf(choices), gift, memory);
        sessions.put(player.getUUID(), session);
        var layout = new ResidentDialogLayout(text("title", npc.getName()));
        layout.singleColumn();
        layout.identity(text("scope"));
        layout.status(bond.rank() == 4 ? text("max_progress", text("rank.4"), bond.points())
                : text("progress", text("rank." + bond.rank()), bond.points(), bond.nextRank()));
        layout.status(text("daily", text(bond.available(bond.talkedDay(), day) ? "ready" : "used"),
                text(bond.available(bond.giftDay(), day) ? "ready" : "used")));
        Component likes = Component.empty();
        for (var item : character.likes()) {
            if (!likes.getString().isEmpty()) likes = likes.copy().append(" / ");
            likes = likes.copy().append(item.getDefaultInstance().getHoverName());
        }
        layout.status(text("likes", likes));
        layout.status(text("rules"));
        if (feedback != null) layout.speech(feedback);
        else layout.speech(text(character.name() + (bond.rank() >= 3 ? ".close" : ".greet")));
        for (var choice : choices) {
            String key = choice.name().toLowerCase(Locale.ROOT);
            Component hint = switch (choice) {
                case CHAT -> text("chat_hint");
                case GIFT -> gift.isEmpty() ? text("empty_hand") : text("gift_hint", gift.getHoverName(),
                        text(value == 4 ? "liked" : value == -3 ? "disliked" : value == 1 ? "ordinary" : "rejected"));
                case MEMORY -> text("memory_hint", memory.required);
                case SERVICE -> text(character.name() + ".service_hint");
                case BACK -> text("back_hint");
            };
            layout.choice(text(key).copy().withStyle(choice == Choice.GIFT && value < 0 ? ChatFormatting.RED : ChatFormatting.AQUA),
                    hint, payload(session, choices.indexOf(choice)));
        }
        layout.status(text(bond.points() >= 60 ? "service_available" : "service_locked",
                text(bond.available(bond.serviceDay(), day) ? "ready" : "used")));
        layout.open(player);
        return true;
    }
    private static CompoundTag payload(Session session, int choice) {
        var tag = new CompoundTag(); tag.putBoolean("bond", true);
        tag.putString("session", session.token().toString()); tag.putInt("choice", choice); return tag;
    }
    void handle(ServerPlayer player, CompoundTag tag) {
        var session = sessions.get(player.getUUID());
        if (session == null || !session.token().toString().equals(tag.getStringOr("session", ""))) return;
        forget(player);
        int index = tag.getIntOr("choice", -1);
        var current = ResidentBonds.profile(session.npc());
        if (index < 0 || index >= session.choices().size() || player.level().getServer().getTickCount() >= session.expires()
                || current == null || !current.role().equals(session.character().role()) || !valid(player, session.npc())) {
            player.sendSystemMessage(text("expired"), true); return;
        }
        var character = session.character();
        var role = character.role();
        var before = book.load(player);
        int previousPoints = before == null ? 0 : before.journal().bond(role).points();
        Component feedback;
        switch (session.choices().get(index)) {
            case CHAT -> {
                boolean gained = !player.hasInfiniteMaterials() && book.changeBond(player, role, b -> b.talk(day(player)));
                feedback = text(character.name() + ".greet");
                var after = book.load(player);
                int delta = after == null ? 0 : after.journal().bond(role).points() - previousPoints;
                if (gained && delta > 0) feedback = feedback.copy().append(" ").append(text("gained", delta));
                NPCSpeech.sayTo(session.npc(), player, feedback);
            }
            case GIFT -> {
                int value = ResidentBonds.giftValue(character, session.gift());
                boolean given = book.bondGift(player, character, session.gift());
                var after = book.load(player);
                int delta = after == null ? 0 : after.journal().bond(role).points() - previousPoints;
                feedback = text(given ? value < 0 ? "gift_disliked" : "gift_thanks" : "gift_denied", delta);
            }
            case MEMORY -> {
                boolean shared = !player.hasInfiniteMaterials() && session.memory() != null
                        && book.changeBond(player, role, b -> b.remember(session.memory()));
                feedback = shared ? text(character.name() + ".memory." + session.memory().getSerializedName()) : text("unavailable");
            }
            case SERVICE -> {
                boolean given = !player.hasInfiniteMaterials() && book.changeBond(player, role, b -> b.service(day(player)));
                if (given) ResidentBonds.service(player, character);
                feedback = text(given ? character.name() + ".service_hint" : "service_denied");
            }
            case BACK -> {
                BossMenu.openNpc(player, session.npc(), () -> open(player, session.npc())); return;
            }
            default -> throw new IllegalStateException();
        }
        open(player, session.npc(), feedback);
    }
}
