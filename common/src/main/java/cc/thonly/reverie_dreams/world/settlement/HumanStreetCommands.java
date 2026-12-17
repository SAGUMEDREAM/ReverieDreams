package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.network.chat.Component;

/** Explicit stockroom binding and read-only inspection. The parent requires game-master permission. */
public final class HumanStreetCommands {
    private HumanStreetCommands() {}

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("street")
                .then(Commands.literal("status").executes(HumanStreetCommands::status))
                .then(Commands.literal("arrival")
                        .then(Commands.literal("auto").executes(c -> {
                            HumanStreetArrivals.automatic(c.getSource().getLevel());
                            c.getSource().sendSuccess(() -> Component.literal("已启用自动选择街区外围安全到访点；只检查已加载位置并核对往返路线。"), false); return 1;
                        }))
                        .then(Commands.argument("point", BlockPosArgument.blockPos()).executes(c -> {
                            boolean bound = HumanStreetArrivals.bind(c.getSource().getLevel(), BlockPosArgument.getLoadedBlockPos(c, "point"));
                            if (!bound) { c.getSource().sendFailure(Component.literal("到访点需要位于书店40格内、已加载且可安全站立，不能位于固定建筑。")); return 0; }
                            c.getSource().sendSuccess(() -> Component.literal("已指定流浪汉到访点。仅填补已确认死亡空位；冷却2400刻，先核对住处/岗位往返，旧货物须先退回原箱。"), false);
                            return 1;
                        }))
                        .then(Commands.literal("off").executes(c -> {
                            HumanStreetArrivals.disable(c.getSource().getLevel());
                            c.getSource().sendSuccess(() -> Component.literal("已停用流浪汉到访；死亡记录和空位保留。"), false); return 1;
                        })))
                .then(Commands.literal("supply")
                        .then(Commands.argument("chest", BlockPosArgument.blockPos())
                                .then(Commands.argument("approach", BlockPosArgument.blockPos()).executes(HumanStreetCommands::supply))))
                .then(Commands.literal("pause").executes(c -> pause(c, true)))
                .then(Commands.literal("resume").executes(c -> pause(c, false)))
                .then(Commands.literal("recover").executes(HumanStreetCommands::recover));
    }

    private static int supply(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        var source = c.getSource();
        boolean accepted = HumanVillageStreet.bindSupply(source.getLevel(), BlockPosArgument.getLoadedBlockPos(c, "chest"),
                BlockPosArgument.getLoadedBlockPos(c, "approach"));
        if (!accepted) { source.sendFailure(Component.literal("绑定失败：需要已登记的搬运者、40格内的普通单箱/桶及同高相邻站位；不能占用商店两箱、固定建筑或改绑在途货物。")); return 0; }
        source.sendSuccess(() -> Component.literal("已指定供货箱。搬运者将先核对往返路线；请放入普通书，售罄后每次最多搬8本。用 street status 查看进度。"), false);
        return 1;
    }

    private static int pause(CommandContext<CommandSourceStack> c, boolean paused) {
        if (!HumanVillageStreet.pause(c.getSource().getLevel(), paused)) return 0;
        c.getSource().sendSuccess(() -> Component.literal(paused ? "已暂停安排新补货；现有任务继续保管/交付。" : "已恢复自动补货。"), false);
        return 1;
    }

    private static int recover(CommandContext<CommandSourceStack> c) {
        boolean returned = HumanVillageStreet.recover(c.getSource().getLevel());
        if (!returned) { c.getSource().sendFailure(Component.literal("未能退货：可能没有任务，或原供货箱未加载、已移除、空间不足。自动补货已暂停，在途货物仍留在维度记录中。")); return 0; }
        c.getSource().sendSuccess(() -> Component.literal("货物已整批退回原供货箱（尚未取货则取消任务），自动补货保持暂停。核对后可 resume。"), false);
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> c) {
        var source = c.getSource(); var level = source.getLevel();
        var state = HumanVillageStreet.existing(level);
        var shopState = level.getDataStorage().get(HumanVillageShop.State.TYPE);
        var shop = shopState == null ? null : shopState.binding();
        if (state == null || shop == null) { source.sendFailure(Component.literal("当前维度尚未登记生成住宅书店街区；请靠近有普通居民的生成住宅加载区域。")); return 0; }
        source.sendSuccess(() -> Component.literal("街区居民=" + state.residents().size() + "/6；书店柜台=" + shop.locations().post().toShortString()
                + "，商品箱=" + shop.locations().goods().toShortString() + "；营业1000–12000刻。补货：" + state.status()), false);
        if (state.supply() != null) source.sendSuccess(() -> Component.literal("供货箱=" + state.supply().chest().toShortString()
                + "；取货站位=" + state.supply().approach().toShortString()), false);
        var data = level.getDataStorage().get(SettlementPilotData.TYPE);
        var arrivals = HumanStreetArrivals.existing(level);
        if (arrivals != null) {
            source.sendSuccess(() -> Component.literal("到访模式=" + (arrivals.automatic() ? "自动外围" : "手动/关闭")
                    + "；到访点=" + (arrivals.point() == null ? "待选择/未设置" : arrivals.point().toShortString())
                    + "；" + arrivals.status() + "；等待=" + Math.max(0, arrivals.due() - level.getGameTime()) + "刻"), false);
            for (var dead : arrivals.departed().reversed().stream().limit(6).toList())
                source.sendSuccess(() -> Component.literal("前任[" + dead.slot() + "] " + dead.id() + " 已死亡，住处已由新身份接任"), false);
        }
        for (var resident : state.residents()) {
            var entity = level.getEntity(resident.id());
            var routine = HumanVillageStreet.routine(resident);
            source.sendSuccess(() -> Component.literal("[" + resident.slot() + "] " + resident.id() + " 住处=" + resident.home().toShortString()
                    + " 日间去处=" + (resident.post() == null ? "调查中" : resident.post().toShortString())
                    + " 活动时段=" + routine.workStart() + "–" + routine.workEnd()
                    + " 状态=" + (resident.deceased() ? "已死亡，保留身份及在途记录" : entity instanceof HumanEntity human ? human.residenceActivity() : "未加载")), false);
            var haul = data == null ? null : data.haul(resident.id());
            if (haul != null) source.sendSuccess(() -> Component.literal("  搬运=" + (haul.cargo().isEmpty() ? "待取货" : "维度持有货物")
                    + " " + haul.item() + "×" + haul.count() + "，" + haul.source().chest().toShortString() + " → " + haul.destination().chest().toShortString()), false);
        }
        if (data != null) for (var receipt : data.haulReceipts().stream()
                .filter(r -> state.resident(r.resident()) != null || arrivals != null && arrivals.departed().stream().anyMatch(d -> d.id().equals(r.resident())))
                .toList().reversed().stream().limit(10).toList())
            source.sendSuccess(() -> Component.literal("物流#" + receipt.sequence() + " " + receipt.action() + " " + receipt.batch()
                    + "：" + receipt.source().toShortString() + " → " + receipt.destination().toShortString()), false);
        return 1;
    }
}
