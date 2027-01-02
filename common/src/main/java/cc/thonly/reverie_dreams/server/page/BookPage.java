package cc.thonly.reverie_dreams.server.page;

import cc.thonly.reverie_dreams.server.CustomClickActionRegistry;
import cc.thonly.reverie_dreams.server.dialog.ActionBuilder;
import cc.thonly.reverie_dreams.server.dialog.ActionButtonBuilder;
import cc.thonly.reverie_dreams.server.dialog.CommonDialogDataBuilder;
import cc.thonly.reverie_dreams.server.dialog.DialogBuilder;
import cc.thonly.reverie_dreams.server.dialog.DialogEntry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dialog.action.Action;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

@SuppressWarnings("ALL")
public final class BookPage {
    @FunctionalInterface
    public interface Sheets {
        DialogEntry render(String language, int sheet);
    }

    private final @Nullable Sheets sheets;
    final Identifier key;
    final RegistryAccess registryAccess;
    final CommonDialogDataBuilder common;
    final ActionButtonBuilder actions;
    @Nullable
    final Identifier prev;

    protected BookPage(Identifier key,
                       RegistryAccess registryAccess,
                       CommonDialogDataBuilder common, ActionButtonBuilder actions,
                       @Nullable Identifier prev, @Nullable Sheets sheets) {
        this.key = key;
        this.registryAccess = registryAccess;
        this.common = common;
        this.actions = actions;
        this.prev = prev;
        this.sheets = sheets;
    }

    public void open(ServerPlayer player) {
        open(player, 0);
    }

    public void open(ServerPlayer player, int sheet) {
        createDialog(player.clientInformation().language(), sheet).open(player);
    }

    public DialogEntry createDialog() {
        return createDialog("en_us", 0);
    }

    public DialogEntry createDialog(String language, int sheet) {
        if (sheets != null) return sheets.render(language, sheet);
        return DialogBuilder.builder(builder -> {
            builder.replaceCommonBuilder(this.common);
            // 复制而不是复用：返回按钮不能累积到原始页面 builder 里。
            builder.replaceActionsBuilder(this.actions.copy());
            builder.common(common -> {
                common.title(Component.translatable(this.titleLangKey()));
                common.setCanCloseWithEscape(true);
                common.setPause(true);
            });
            builder.actions(actions -> {
                ActionBuilder actionBuilder = actions.actionBuilder();
                if (this.prev == null) {
                    CompoundTag compoundTag = new CompoundTag();
                    compoundTag.putString("id", this.key.toString());
                    Action action = actionBuilder.customAll(CustomClickActionRegistry.PAGE_BACK_KEY, compoundTag);
                    actions.addButton(Component.translatable("gui.reverie_dreams.back"), 180, Optional.of(action));
                } else {
                    CompoundTag compoundTag = new CompoundTag();
                    compoundTag.putString("id", this.prev.toString());
                    Action action = actionBuilder.customAll(CustomClickActionRegistry.PAGE_GOTO_KEY, compoundTag);
                    actions.addButton(Component.translatable("gui.reverie_dreams.back"), 180, Optional.of(action));
                }
            });
            builder.key(this.key);
        }).get().buildOrThrow();
    }

    public Identifier key() {
        return this.key;
    }

    public MutableComponent titleKey(Identifier registryKey) {
        return Component.empty().append(Component.translatable(this.titleLangKey()));
    }

    public MutableComponent contentKey(Identifier registryKey) {
        return Component.empty().append(Component.translatable(this.contentLangKey()));
    }

    public String titleLangKey() {
        return this.key.toLanguageKey() + ".title";
    }

    public String contentLangKey() {
        return this.key.toLanguageKey() + ".content";
    }

    public static BookPageBuilder builder(RegistryAccess registryAccess) {
        return new BookPageBuilder(registryAccess);
    }

}
