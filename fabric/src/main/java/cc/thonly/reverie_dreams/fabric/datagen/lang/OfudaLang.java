package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.registry.content.item.RDOfudaItems;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

final class OfudaLang {
    static void add(TranslationBuilder builder) {
        builder.add(RDOfudaItems.WARD_OFUDA.asItem(), "镇宅符");
        builder.add(RDOfudaItems.SEALING_OFUDA.asItem(), "封魔符");
        builder.add(RDOfudaItems.ALARM_OFUDA.asItem(), "警戒符");
        builder.add(RDOfudaItems.PURIFYING_OFUDA.asItem(), "清净符");
        builder.add(RDOfudaItems.GUIDANCE_OFUDA.asItem(), "引路符");
        builder.add(RDOfudaItems.REVEALING_OFUDA.asItem(), "照妖符");
        builder.add("block.reverie_dreams.ward_ofuda", "镇宅符");
        builder.add("block.reverie_dreams.alarm_ofuda", "警戒符");
        builder.add("block.reverie_dreams.guidance_ofuda", "引路符");
        description(builder, "ward_ofuda", "右键贴于坚固方块表面，驱避 8 格内的普通敌怪。", "持续一个游戏日；首领、友方与驯服伙伴不受影响。", "同区域不叠加强度；拆除或到期后消失。祭坛每批制作 8 张。");
        description(builder, "sealing_ofuda", "右键投掷，或直接贴在敌怪身上；不造成伤害。", "定身并禁止随机瞬移 3 秒，受到伤害提前解除。", "同一目标 10 秒内不能再封印；首领至多缓慢 1 秒，尊重效果免疫。冷却 2 秒。");
        description(builder, "alarm_ofuda", "右键贴于坚固方块表面，监视 6 格内的敌怪。", "触发时响铃并发出 1 秒红石信号，随后燃尽。", "未触发时保持一个游戏日；友方与驯服伙伴不触发。");
        description(builder, "purifying_ofuda", "右键净化自身；对友方或自己的伙伴右键可为其净化。", "解除中毒、凋零、缓慢、虚弱、失明、黑暗、反胃和精神错乱。", "保留其他效果；没有可解除的状态时不消耗。冷却 2 秒。");
        description(builder, "guidance_ofuda", "右键方块贴下路标；右键空气沿放置顺序指路，潜行时反向。", "潜行点击已有引路符，将手中整叠绑定到同一条路线。", "仅搜索 48 格内已加载路标，路标持续两个游戏日；指路不消耗。");
        description(builder, "revealing_ofuda", "右键使 16 格内的敌对妖怪、妖精与亡灵发光 10 秒。", "可标记隐身目标，不改变目标的隐身状态。", "未发现目标时不消耗；保护友方与驯服伙伴。冷却 5 秒。");
        builder.add("effect.reverie_dreams.sealed", "封魔");
        builder.add("effect.reverie_dreams.seal_resistance", "封印抵抗");
        builder.add("entity.reverie_dreams.thrown_sealing_ofuda", "抛出的封魔符");
        builder.add("message.reverie_dreams.ofuda.revealed", "照见 %s 个目标。");
        builder.add("message.reverie_dreams.ofuda.bound", "已与这条引路符路线相连。");
        builder.add("message.reverie_dreams.ofuda.no_route", "附近没有下一张有效路标；可潜行尝试反向指路。");
        builder.add("message.reverie_dreams.ofuda.route", "下一张引路符距此约 %s 格。");
    }
    private static void description(TranslationBuilder builder, String id, String first, String second, String third) {
        builder.add("tooltip.reverie_dreams." + id + ".0", first);
        builder.add("tooltip.reverie_dreams." + id + ".1", second);
        builder.add("tooltip.reverie_dreams." + id + ".2", third);
    }
    private OfudaLang() {}
}
