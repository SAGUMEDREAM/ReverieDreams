package cc.thonly.reverie_dreams.fabric.datagen.lang;

import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

final class TenjoLang {
    private TenjoLang() {}

    static void add(TranslationBuilder builder) {
        builder.add("tenjo.reverie_dreams.west", "西屋");
        builder.add("tenjo.reverie_dreams.south", "南屋");
        builder.add("tenjo.reverie_dreams.north", "北屋");
        builder.add("tenjo.reverie_dreams.closed", "每三天开一场，黄昏至午夜。下一场在%s（X %s，Z %s），还有 %s 刻。");
        builder.add("tenjo.reverie_dreams.active", "今晚在%s（X %s，Z %s）开局，午夜散场。");
        builder.add("tenjo.reverie_dreams.dice.title", "三骰任选两枚，和为丁还是半？");
        builder.add("tenjo.reverie_dreams.dice.even", "丁 · 一定是偶数");
        builder.add("tenjo.reverie_dreams.dice.odd", "半 · 一定是奇数");
        builder.add("tenjo.reverie_dreams.dice.unknown", "丁半皆有可能");
        builder.add("tenjo.reverie_dreams.dice.again", "再来一局");
    }
}
