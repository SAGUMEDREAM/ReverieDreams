package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;

/** Read-only administrator inspection; no minting or inventory bridge to players. */
public final class HumanEconomyCommands {
    private HumanEconomyCommands() {}
    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("economy")
                .then(Commands.literal("status").executes(HumanEconomyCommands::status))
                .then(Commands.literal("resident").then(Commands.argument("resident", EntityArgument.entity()).executes(HumanEconomyCommands::resident)));
    }
    private static int status(CommandContext<CommandSourceStack> context) {
        var source = context.getSource(); var data = HumanEconomy.existing(source.getLevel());
        if (data == null) { source.sendFailure(Component.literal("当前维度尚无已登记的生成居民经济。")); return 0; }
        long living = data.accounts().values().stream().filter(a -> !a.retired()).count();
        source.sendSuccess(() -> Component.literal("村庄经济：居民=" + living + "，遗产账户=" + (data.accounts().size() - living)
                + "，金库=" + data.treasury() + "，居民与遗产余额=" + (data.totalMoney() - data.treasury())
                + "，资金总量=" + data.totalMoney() + "/" + HumanEconomyData.INITIAL_MONEY + "，成交=" + data.sequence()
                + "。NPC生活物资、钱包与玩家交易库存完全独立。"), false);
        for (var receipt : data.receipts().stream().skip(Math.max(0, data.receipts().size() - 5)).toList())
            source.sendSuccess(() -> Component.literal("#" + receipt.sequence() + " " + receipt.seller() + " → " + receipt.buyer()
                    + " " + receipt.good().label + "×1，成交=" + receipt.price() + "，税=" + receipt.tax()), false);
        return 1;
    }
    private static int resident(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var source = context.getSource(); var entity = EntityArgument.getEntity(context, "resident");
        var data = HumanEconomy.existing(source.getLevel());
        var account = data == null ? null : data.account(entity.getUUID());
        if (!(entity instanceof HumanEntity human) || entity.level() != source.getLevel() || account == null) {
            source.sendFailure(Component.literal("该实体没有本维度的普通居民经济账户。")); return 0;
        }
        source.sendSuccess(() -> Component.literal(human.getUUID() + " " + account.profession().label + "，余额=" + account.coins()
                + "，饱食=" + human.getFoodData().getNutrition() + "/20，饱和=" + human.getFoodData().getSaturation()
                + "，活动=" + human.economy().activity() + "，住处=" + account.home().toShortString()), false);
        for (var good : HumanCommodity.values()) source.sendSuccess(() -> Component.literal(good.label + "=" + account.stock(good)
                + "，可售=" + account.forSale(good) + "，基价=" + good.basePrice), false);
        for (var relation : account.relations()) source.sendSuccess(() -> Component.literal("关系 " + relation.other()
                + "：信任=" + relation.trust() + "，熟悉=" + relation.familiarity()
                + "，成交=" + relation.trades() + "，互助=" + relation.help()), false);
        return 1;
    }
}
