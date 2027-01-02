package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.server.dialog.CommonDialogDataBuilder;
import cc.thonly.reverie_dreams.world.RDBuiltInGameRules;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoResidentSites;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.NoticeDialog;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** Starts only through the existing single-use, NPC-bound server menu. No reward or quest gate. */
final class ResidentMeetingDialog {
    private ResidentMeetingDialog() {}

    static List<ResidentMeetingEvents.Kind> offers(ResidentEntity npc) {
        var host = ResidentCharacters.get(npc.roleId());
        if (host == null) return List.of();
        return Arrays.stream(ResidentMeetingEvents.Kind.values()).filter(k -> k.host.equals(host.character())
                && ResidentCharacters.all().values().stream().anyMatch(guest -> guest.character().equals(k.guest)
                && guest.availability().meetingKind() == k)).toList();
    }

    static boolean canOffer(ServerPlayer player, ResidentEntity npc) {
        var character = ResidentCharacters.get(npc.roleId());
        return character != null && ResidentCharacters.belongsTo(player.level(), character)
                && player.level().getGameRules().get(RDBuiltInGameRules.DO_GENSOKYO_NPCS.value())
                && ResidentPrototype.canInteract(player, npc) && player.hasLineOfSight(npc) && !offers(npc).isEmpty();
    }

    static Component label(ServerPlayer player, ResidentMeetingEvents.Kind kind) {
        boolean open = ResidentMeetingEvents.active(player.level(), kind);
        return Component.literal((open ? "查看会面安排：" : "发起会面：") + kind.title);
    }

    static void invite(ServerPlayer player, ResidentEntity npc, ResidentMeetingEvents.Kind kind) {
        if (!canOffer(player, npc) || !offers(npc).contains(kind)) return;
        var result = ResidentMeetingEvents.request(player.level(), kind);
        var window = ResidentMeetingEvents.window(player.level(), kind);
        long now = player.level().getServer().overworld().getGameTime();
        String status = switch (result) {
            case OPENED -> "已发起本次会面，持续一个游戏日（约20分钟）。其他玩家也能在同一窗口见到来客。";
            case ACTIVE -> "本次会面仍开放，约剩" + Math.ceilDiv(Math.max(0, window.ends() - now), 1200) + "分钟。重复查看不会延长活动。";
            case COOLDOWN -> "上次会面已经结束，约" + Math.ceilDiv(Math.max(0, window.nextOpening() - now), 1200) + "分钟后可从这里再次发起。";
        };
        var data = new CommonDialogDataBuilder().title(kind.title).setPause(false)
                .addTextBody(Component.literal(status), 300)
                .addTextBody(Component.literal("会面地点：" + kind.place + "。请前往该处；这里不会将来客复制到主持人身旁。"), 300)
                .addTextBody(Component.literal(location(player, kind)), 300)
                .addTextBody(Component.literal(kind.caution), 300)
                .addTextBody(Component.literal("活动结束后临时来客离场，角色身份与已有关系记录保留；发起、查看均不发放奖励。"), 300)
                .build();
        player.openDialog(Holder.direct(new NoticeDialog(data,
                new ActionButton(new CommonButtonData(Component.translatable("gui.done"), 200), Optional.empty()))));
    }

    private static String location(ServerPlayer player, ResidentMeetingEvents.Kind kind) {
        for (var entry : ResidentCharacters.all().entrySet()) {
            var guest = entry.getValue();
            if (!guest.character().equals(kind.guest)) continue;
            var home = ResidentStation.site(player.level(), entry.getKey());
            if (home == null && player.level().getChunkSource().getGenerator() instanceof GensokyoChunkGenerator gen) {
                var map = gen.mapData();
                home = GensokyoResidentSites.origin(map, guest.anchor()).map(at -> at.offset(guest.offset())).orElse(null);
                if (home == null) for (var anchor : map.anchors()) {
                    if (anchor.id().equals(guest.anchor()) && anchor.scale() == 1) {
                        home = StructureTemplate.transform(guest.offset(), Mirror.valueOf(anchor.mirror()),
                                Rotation.valueOf(anchor.rotation()), BlockPos.ZERO).offset(anchor.pos());
                        break;
                    }
                }
            }
            if (home != null) return "参考坐标：X " + home.getX() + "，Y " + home.getY() + "，Z " + home.getZ()
                    + " 附近。只有附近区块与安全落点就绪后，来客才会出现。";
        }
        return "当前地图尚未给出可用会面点，请查看地区地图。";
    }
}
