package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.server.dialog.DialogBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Menus are disposable. Persistent facts and quest mutations live in the book. */
final class ResidentDialogueSession {
    private record Session(UUID token, ResidentEntity entity, ResidentDefinition definition, Identifier node, int expires,
                           List<ResidentDialogue.Option> options) {}
    private final Map<UUID, Session> sessions = new HashMap<>();
    private final ResidentPrototype runtime;
    private final ResidentQuestBook book;
    ResidentDialogueSession(ResidentPrototype runtime, ResidentQuestBook book) { this.runtime = runtime; this.book = book; }
    void forget(ServerPlayer player) { sessions.remove(player.getUUID()); }
    void expire(int tick) { sessions.values().removeIf(session -> session.expires < tick || !session.entity.isAlive()); }
    boolean open(ServerPlayer player, ResidentEntity entity) {
        var definition = entity.definition();
        if (definition == null || definition.story().isEmpty()) return false;
        open(player, entity, definition.story().get().entry()); return true;
    }
    private void open(ServerPlayer player, ResidentEntity entity, Identifier nodeId) {
        var definition = entity.definition(); var graph = definition.story().orElseThrow(); var node = graph.nodes().get(nodeId);
        var profile = book.load(player); if (profile == null || profile.pending().isPresent()) return;
        var context = ResidentQuestBook.Context.read(player, profile, Map.of());
        var options = node.options().stream().filter(option -> option.when().map(condition -> condition.test(context)).orElse(true)).toList();
        var session = new Session(UUID.randomUUID(), entity, definition, nodeId, player.level().getServer().getTickCount() + 600, options);
        sessions.put(player.getUUID(), session);
        DialogBuilder.builder(builder -> {
            builder.key(ResidentPrototype.ACTION);
            builder.common(common -> { common.title(node.speaker().isEmpty() ? definition.name() : node.speaker()).setPause(false); common.addTextBody(node.text(), 300); });
            builder.actions(buttons -> {
                for (int index = 0; index < options.size(); index++) {
                    var payload = new CompoundTag(); payload.putBoolean("graph", true); payload.putString("session", session.token.toString()); payload.putInt("choice", index);
                    buttons.addButton(Component.literal(options.get(index).label()), Optional.of(buttons.actionBuilder().customAction(ResidentPrototype.ACTION, payload)));
                }
                buttons.addButton(Component.literal("关闭"), Optional.empty());
            });
        }).get().buildOrThrow().open(player);
    }
    void handle(ServerPlayer player, CompoundTag tag) {
        var session = sessions.get(player.getUUID());
        if (session == null || !session.token.toString().equals(tag.getStringOr("session", ""))) return;
        sessions.remove(player.getUUID()); // Consume before any effect, including rejected or duplicate clicks.
        int index = tag.getIntOr("choice", -1);
        if (index < 0 || index >= session.options.size() || session.expires < player.level().getServer().getTickCount()
                || session.definition != session.entity.definition() || !ResidentPrototype.canInteract(player, session.entity)) return;
        var option = session.options.get(index); var profile = book.load(player);
        if (profile == null || profile.pending().isPresent() || !option.when().map(condition -> condition.test(ResidentQuestBook.Context.read(player, profile, Map.of()))).orElse(true)) return;
        if (option.action().map(action -> runtime.storyAction(player, session.definition, action)).orElse(true)) {
            ResidentQuestEvents.report(player, ResidentQuest.Event.DIALOGUE, option.id(), 1);
            if (option.next().isPresent() && player.level() == session.entity.level()) open(player, session.entity, option.next().get());
        } else player.sendSystemMessage(Component.literal("当前无法执行该选项。"));
    }
}
