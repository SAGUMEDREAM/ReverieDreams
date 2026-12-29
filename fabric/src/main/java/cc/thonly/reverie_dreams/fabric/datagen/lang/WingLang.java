package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.registry.content.advancement.RDBuiltInAdvancements;
import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

public final class WingLang {
    private WingLang() {}

    public static void add(TranslationBuilder builder, String locale) {
        int i = switch (locale) {
            case "zh_cn" -> 0;
            case "zh_tw" -> 1;
            case "ja_jp" -> 2;
            case "en_us" -> 3;
            default -> throw new IllegalArgumentException("Unknown wing locale " + locale);
        };
        builder.add("trinkets.slot.chest.rd_wings", new String[]{"翼饰", "翼飾", "飾り羽", "Wings"}[i]);
        builder.add(WingAccessory.BLANK.asItem(), new String[]{"空白翼胚", "空白翼胚", "飾り羽の素", "Wing Blank"}[i]);
        AdvancementLang.addAdvancement(builder, RDBuiltInAdvancements.FIRST_WINGS,
                new String[]{"初次展翼", "初次展翼", "初めての羽ばたき", "First Wingbeat"}[i],
                new String[]{"获得任意一款翼饰", "獲得任一款翼飾", "いずれかの飾り羽を手に入れる", "Obtain any pair of cosmetic wings"}[i]);
        AdvancementLang.addAdvancement(builder, RDBuiltInAdvancements.SCARLET_SISTERS,
                new String[]{"红魔馆的姐妹", "紅魔館的姊妹", "紅魔館の姉妹", "Sisters of the Scarlet Devil Mansion"}[i],
                new String[]{"收集芙兰朵露和蕾米利亚的翼饰", "收集芙蘭朵露和蕾米莉亞的翼飾",
                        "フランドールとレミリアの飾り羽を両方集める", "Collect both Flandre’s and Remilia’s wings"}[i]);
        AdvancementLang.addAdvancement(builder, RDBuiltInAdvancements.GENSOKYO_SKY,
                new String[]{"幻想乡的天空", "幻想鄉的天空", "幻想郷の空", "The Skies of Gensokyo"}[i],
                new String[]{"集齐全部十二款翼饰", "集齊全部十二款翼飾", "全12種類の飾り羽を集める", "Collect all 12 pairs of cosmetic wings"}[i]);
        builder.add(WingAccessory.DESCRIPTION, new String[]{"翼饰 · 仅供装饰，无法飞行", "翼飾 · 僅供裝飾，無法飛行",
                "飾り羽 · 空を飛ぶことはできません", "Cosmetic wings · Does not grant flight"}[i]);
        for (WingAccessory wing : WingAccessory.ALL) {
            String[] names = switch (wing) {
                case FLANDRE -> new String[]{"芙兰朵露的七曜晶翼", "芙蘭朵露的七曜晶翼", "フランドールの七曜晶翼", "Flandre’s Prismatic Wings"};
                case REMILIA -> new String[]{"蕾米利亚的绯夜蝠翼", "蕾米莉亞的緋夜蝠翼", "レミリアの紅夜の翼", "Remilia’s Scarlet Bat Wings"};
                case NUE -> new String[]{"封兽鵺的正体不明之翼", "封獸鵺的正體不明之翼", "封獣ぬえの正体不明の翼", "Nue’s Unidentified Wings"};
                case CROW_TENGU -> new String[]{"鸦天狗的疾风鸦羽", "鴉天狗的疾風鴉羽", "鴉天狗の疾風の羽", "Crow Tengu’s Gale Wings"};
                case CIRNO -> new String[]{"琪露诺的六晶冰翼", "琪露諾的六晶冰翼", "チルノの六晶氷翼", "Cirno’s Six Ice Crystals"};
                case DAIYOUSEI -> new String[]{"大妖精的薄翠妖精翼", "大妖精的薄翠妖精翼", "大妖精の薄緑の羽", "Daiyousei’s Jade Wings"};
                case LILY_WHITE -> new String[]{"莉莉白的报春之翼", "莉莉白的報春之翼", "リリーホワイトの春告げの羽", "Lily White’s Wings of Spring"};
                case MYSTIA -> new String[]{"米斯蒂娅的夜雀之翼", "米斯蒂婭的夜雀之翼", "ミスティアの夜雀の羽", "Mystia’s Night Sparrow Wings"};
                case UTSUHO -> new String[]{"灵乌路空的地底黑翼", "靈烏路空的地底黑翼", "霊烏路空の地底の黒翼", "Utsuho’s Subterranean Wings"};
                case CLOWNPIECE -> new String[]{"克劳恩皮丝的星火之翼", "克勞恩皮絲的星火之翼", "クラウンピースの星火の羽", "Clownpiece’s Starfire Wings"};
                case HATATE -> new String[]{"姬海棠果的取材鸦翼", "姬海棠果的取材鴉翼", "姫海棠はたての取材の羽", "Hatate’s Reporter Wings"};
                case LARVA -> new String[]{"爱塔妮堤·拉尔瓦的凤蝶之翼", "愛塔妮堤·拉爾瓦的鳳蝶之翼", "エタニティラルバのアゲハの羽", "Eternity Larva’s Swallowtail Wings"};
            };
            builder.add(wing.item().asItem(), names[i]);
        }
    }
}
