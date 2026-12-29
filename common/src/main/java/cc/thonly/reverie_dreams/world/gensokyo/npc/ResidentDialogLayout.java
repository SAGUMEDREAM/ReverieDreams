package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.server.dialog.DialogBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dialog.action.Action;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Presentation only. Callers own option order, session tokens and validation. */
final class ResidentDialogLayout {
    private static final int WIDTH = 300;
    private record Button(Component label, Optional<Component> hint, Optional<Action> action) {}

    private final Component title;
    private final List<Component> lines = new ArrayList<>();
    private final List<Button> choices = new ArrayList<>();
    private Button footer = new Button(ChallengeText.message("menu.close"), Optional.empty(), Optional.empty());
    private boolean singleColumn;

    ResidentDialogLayout(Component title) {
        this.title = title.copy().withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD);
    }

    void identity(Component subtitle) {
        lines.add(subtitle.copy().withStyle(ChatFormatting.GRAY));
    }

    void speech(Component text) {
        lines.add(Component.literal("「").append(text).append("」").withStyle(ChatFormatting.WHITE));
    }

    void status(Component text) {
        lines.add(text);
    }

    void singleColumn() {
        singleColumn = true;
    }

    void choice(Component label, CompoundTag payload) {
        choice(label, null, payload);
    }

    void choice(Component label, Component hint, CompoundTag payload) {
        choices.add(button(label, hint, payload));
    }

    void footer(Component label, Component hint, CompoundTag payload) {
        footer = button(label, hint, payload);
    }

    private static Button button(Component label, Component hint, CompoundTag payload) {
        var click = new ClickEvent.Custom(ResidentPrototype.ACTION, Optional.of(payload));
        return new Button(label, Optional.ofNullable(hint), Optional.of(new StaticAction(click)));
    }

    void open(ServerPlayer player) {
        int columns = singleColumn || choices.size() < 2 ? 1 : 2;
        DialogBuilder.builder(builder -> {
            builder.key(ResidentPrototype.ACTION).columns(columns);
            builder.common(common -> {
                common.title(title).setCanCloseWithEscape(true).setPause(false);
                for (var line : lines) common.addTextBody(line, WIDTH);
            });
            builder.actions(buttons -> {
                for (var choice : choices) {
                    buttons.addButton(choice.label, choice.hint, columns == 1 ? WIDTH : 145, choice.action);
                }
                // MultiActionDialog requires a non-empty action list, including terminal story nodes.
                if (choices.isEmpty()) buttons.addButton(footer.label, footer.hint, WIDTH, footer.action);
                else builder.exitAction(footer.label, footer.hint, WIDTH, footer.action);
            });
        }).get().buildOrThrow().open(player);
    }
}
