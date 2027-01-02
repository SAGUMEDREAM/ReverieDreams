package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractCodecProvider;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDMedicineItems;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuest;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuestCheck;
import cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** One delivery per player, settlement request and game day. */
public final class SettlementRequestProvider extends AbstractCodecProvider<ResidentQuest> {
    private final SettlementRequest request;

    public SettlementRequestProvider(FabricPackOutput output, SettlementRequest request) {
        super(output, PackOutput.Target.DATA_PACK, SettlementRequest.DIRECTORY, request.id(), ResidentQuest.CODEC);
        this.request = request;
    }

    @Override protected ResidentQuest createData() {
        return switch (request) {
            case NET -> delivery("修补捞网", Items.STRING, 6, 6, RDIngredientItems.SHRIMP.asItem(), 2);
            case COIL -> delivery("重绕线圈", Items.COPPER_INGOT, 6, 10, Items.REDSTONE, 3);
            case LENS -> delivery("抛光镜片", Items.AMETHYST_SHARD, 4, 8, Items.TINTED_GLASS, 2);
            case WRAPPING -> delivery("赶集前的包裹", Items.PAPER, 8, 5, Items.STRING, 2);
            case PICKLES -> delivery("给工坊加餐", RDIngredientItems.CUCUMBER.asItem(), 6, 5, RDCuisineItems.PICKLED_CUCUMBERS.asItem(), 1);
            case RESERVOIR -> delivery("水炮检修", Items.IRON_INGOT, 3, 8, Items.COPPER_INGOT, 2);
            case SHRIMP -> sale("溪虾", 4, RDIngredientItems.SHRIMP.asItem(), 3);
            case RAIL -> sale("停车控制轨", 18, RDBlocks.RAIL_CONTROLLER_BLOCK.asItem(), 1);
            case DETECTOR -> sale("标识检测轨", 18, RDBlocks.SIGNAL_RAIL_BLOCK.asItem(), 1);
            case SENDER -> sale("无线发送器", 28, RDBlocks.REMOTE_SERVER.asItem(), 1);
            case RECEIVER -> sale("无线接收器", 24, RDBlocks.REMOTE_CLIENT.asItem(), 1);
            case SCOPE -> sale("望远镜", 12, Items.SPYGLASS, 1);
            case DELAY -> sale("接通延迟器", 16, RDBlocks.SIGNAL_DELAYER_BLOCK.asItem(), 1);
            case TONIC -> sale("气保健", 9, RDBeverageItems.QI_HEALTH.asItem(), 1);
            case RADIO -> sale("广播器", 24, RDBlocks.SPEAKER.asItem(), 1);
            case CUCUMBERS -> sale("腌黄瓜", 5, RDCuisineItems.PICKLED_CUCUMBERS.asItem(), 2);
            case RATIONS -> sale("饭团", 5, RDCuisineItems.RICE_BALL.asItem(), 2);
            case LEATHER -> sale("防水皮革", 18, RDItems.WATERPROOF_LEATHER.asItem(), 1);
            case BREAKFAST -> breakfast();
            case ROUNDS -> rounds();
            case WINE -> delivery("酒馆补货", RDBeverageItems.TENGU_DANCE.asItem(), 4, 6, RDCuisineItems.RICE_BALL.asItem(), 1);
            case PAPER -> delivery("天狗急购纸张", Items.PAPER, 16, 16, Items.FEATHER, 2);
            case WATCH -> daily("妖怪来袭", new ResidentQuest.Count(SettlementRequest.DEFENCE, ResidentQuest.Event.PROTECT,
                    SettlementRequest.DEFENCE, false, 1), List.of(), List.of(stack(RDItems.COPPER_COIN.asItem(), 12)));
            case DRILL -> daily("月兔集训", new ResidentQuest.Group(ResidentQuest.Kind.ALL,
                    List.of(checkIn(SettlementRequest.GUARD), checkIn(SettlementRequest.VENDOR))), List.of(),
                    List.of(stack(RDCuisineItems.MOCHI.asItem(), 3), stack(RDItems.COPPER_COIN.asItem(), 6)));
            case BANQUET -> delivery("旧都酒宴", RDBeverageItems.TENGU_DANCE.asItem(), 2, 5, Items.COOKED_SALMON, 2);
            case PRANK -> delivery("竹筒里的惊喜", Items.BAMBOO, 8, 1, Items.FIREWORK_ROCKET, 2);
            case NIGHT -> sale("旧都夜市", 5, Items.COOKED_BEEF, 3);
            case VILLAGE_GOODS -> sale("熟客药包", 12, RDMedicineItems.HERBAL_SALVE.asItem(), 1);
            case MOUNTAIN_GOODS -> sale("山里特供", 18, RDItems.WATERPROOF_LEATHER.asItem(), 1);
            case MOON_GOODS -> sale("月都点心盒", 10, RDCuisineItems.MOON_CAKE.asItem(), 2);
            case ONI_GOODS -> sale("鬼族的下酒菜", 8, Items.COOKED_SALMON, 4);
            case GROVE_GOODS -> sale("竹林珍味", 10, RDIngredientItems.TRUFFLE.asItem(), 1);
            case SOYBEANS -> delivery("明早的豆腐", RDIngredientItems.SOYBEAN.asItem(), 12, 10, RDIngredientItems.TOFU.asItem(), 2);
            case NEWSPRINT -> delivery("加印号外", Items.PAPER, 16, 12, Items.FEATHER, 3);
            case TEA -> delivery("茶摊的甜味", Items.SUGAR, 8, 8, RDIngredientItems.PEACH.asItem(), 2);
            case FEAST -> delivery("河畔的烤鱼宴", Items.COD, 6, 12, Items.COOKED_COD, 2);
            case CARROTS -> delivery("竹林里的口粮", Items.CARROT, 8, 6, Items.BAMBOO, 8);
        };
    }

    private ResidentQuest sale(String title, int coins, Item item, int count) {
        return daily(title, new ResidentQuest.Group(ResidentQuest.Kind.ALL, List.of()),
                List.of(stack(RDItems.COPPER_COIN.asItem(), coins)), List.of(stack(item, count)));
    }

    private ResidentQuest.Count checkIn(Identifier post) {
        return new ResidentQuest.Count(post, ResidentQuest.Event.DIALOGUE, post, false, 1);
    }

    private ResidentQuest breakfast() {
        var tofu = stack(RDIngredientItems.TOFU.asItem(), 2);
        var fromMarket = new ResidentQuestCheck(ResidentQuestCheck.Probe.ATTRIBUTE, Optional.of(SettlementRequest.MARKET_OFFER),
                Optional.empty(), Optional.empty(), SettlementRequest.humanOffer("tofu").toString(), 1, Double.MAX_VALUE);
        var bought = new ResidentQuest.Count(SettlementRequest.TOFU_COUNTER, ResidentQuest.Event.BUY, tofu.item(),
                false, tofu.amount(), Optional.of(fromMarket));
        return daily("豆农的早饭", bought, List.of(tofu), List.of(stack(RDItems.COPPER_COIN.asItem(), 12)));
    }

    private ResidentQuest rounds() {
        var reports = List.of(SettlementRequest.REPORTER, SettlementRequest.SHOPKEEPER).stream()
                .<ResidentQuest.Condition>map(key -> new ResidentQuest.Count(key, ResidentQuest.Event.DIALOGUE, key, false, 1))
                .toList();
        return daily("山口的两份口信", new ResidentQuest.Group(ResidentQuest.Kind.ALL, reports), List.of(),
                List.of(stack(RDItems.COPPER_COIN.asItem(), 8)));
    }

    private ResidentQuest delivery(String title, Item cost, int amount, int coins, Item extra, int count) {
        return daily(title, new ResidentQuest.Group(ResidentQuest.Kind.ALL, List.of()), List.of(stack(cost, amount)),
                List.of(stack(RDItems.COPPER_COIN.asItem(), coins), stack(extra, count)));
    }

    private ResidentQuest daily(String title, ResidentQuest.Condition objectives, List<ResidentQuest.Reward> costs,
                                List<ResidentQuest.Reward> rewards) {
        return new ResidentQuest(title, true, Optional.empty(), objectives, Optional.empty(), rewards, costs,
                Map.of(), List.of(new ResidentQuest.Limit(ResidentQuest.Period.TODAY, 1)));
    }

    private static ResidentQuest.Reward stack(Item item, int count) {
        return new ResidentQuest.Reward(BuiltInRegistries.ITEM.getKey(item), count);
    }

    @Override public String getName() { return "Settlement request " + request.id(); }
}
