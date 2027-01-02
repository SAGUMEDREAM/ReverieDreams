package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.server.dialog.CommonDialogDataBuilder;
import cc.thonly.reverie_dreams.world.RDBuiltInGameRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.DialogListDialog;
import net.minecraft.server.dialog.NoticeDialog;
import net.minecraft.server.level.ServerPlayer;

import java.net.URI;
import java.util.Optional;

/** Native read-only nested pages. Reading sends no custom action, command or reward request. */
final class ResidentArchiveDialog {
    private ResidentArchiveDialog() {}
    private static MutableComponent text(String fallback) { return Component.literal(fallback); }

    static boolean canOpen(ServerPlayer player, ResidentEntity npc) {
        var character = ResidentCharacters.get(npc.roleId());
        return character != null && ResidentCharacters.belongsTo(player.level(), character)
                && player.level().getGameRules().get(RDBuiltInGameRules.DO_GENSOKYO_NPCS.value())
                && !ResidentStation.visiting(player.level(), npc.stationId())
                && ResidentPrototype.canInteract(player, npc) && player.hasLineOfSight(npc)
                && !ResidentArchives.forHost(npc).isEmpty();
    }

    static boolean open(ServerPlayer player, ResidentEntity npc) {
        if (!canOpen(player, npc)) return false;
        var pages = ResidentArchives.forHost(npc).stream().map(ResidentArchiveDialog::page).toList();
        var common = new CommonDialogDataBuilder().title("人物档案与参考图录").setPause(false)
                .addTextBody(text("由 ").append(npc.getName()).append(" 提供阅览。入口地点是项目安排；资料页保留原作身份及未确认事项。"), 300)
                .build();
        player.openDialog(Holder.direct(new DialogListDialog(common, HolderSet.direct(pages),
                Optional.of(close()), 1, 300)));
        return true;
    }

    static Holder<Dialog> page(ResidentArchive entry) {
        var source = text("资料来源（修订 " + entry.revision() + "）").withStyle(style -> style
                .withColor(ChatFormatting.AQUA).withUnderlined(true).withClickEvent(new ClickEvent.OpenUrl(URI.create(entry.source()))));
        var common = new CommonDialogDataBuilder().title(entry.title()).setPause(false)
                .addTextBody(text(entry.kind()).withStyle(ChatFormatting.GRAY), 300)
                .addTextBody(text(entry.facts()), 300)
                .addTextBody(text("身份与考据边界：" + entry.caution()).withStyle(ChatFormatting.YELLOW), 300)
                .addTextBody(source, 300).build();
        return Holder.direct(new NoticeDialog(common, close()));
    }

    private static ActionButton close() {
        return new ActionButton(new CommonButtonData(Component.translatable("gui.done"), 200), Optional.empty());
    }
}
