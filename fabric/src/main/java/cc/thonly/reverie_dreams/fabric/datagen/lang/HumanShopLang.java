package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.settlement.MoonbowShop.Stall;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;

/** Owns feedback for physical shops and ordinary residents' daily markets. */
public final class HumanShopLang {
    private HumanShopLang() {}

    public static void add(FabricLanguageProvider.TranslationBuilder builder, String locale) {
        SettlementDialogLang.add(builder, locale);
        int language = switch (locale) {
            case "zh_tw" -> 1;
            case "ja_jp" -> 2;
            case "en_us" -> 3;
            default -> 0;
        };
        builder.add(RDEntityTypes.MOONBOW_MERCHANT.value(), new String[]{"月虹商贩", "月虹商販", "月虹の商人", "Moonbow Merchant"}[language]);
        builder.add(Stall.RED.key(), new String[]{"月虹书铺", "月虹書鋪", "月虹書店", "Moonbow Bookshop"}[language]);
        builder.add(Stall.BLUE.key(), new String[]{"云锦奇物屋", "雲錦奇物屋", "雲錦の小間物屋", "Cloudsilk Curios"}[language]);
        builder.add(Stall.PURPLE.key(), new String[]{"紫晶工坊", "紫晶工坊", "紫水晶工房", "Amethyst Workshop"}[language]);
        builder.add(Stall.GREEN.key(), new String[]{"青叶茶摊", "青葉茶攤", "青葉茶屋", "Greenleaf Teahouse"}[language]);
        builder.add("shop.reverie_dreams.moonbow.alarm", new String[]{"市场遇袭，暂停交易。", "市場遇襲，暫停交易。",
                "襲撃のため、取引を中止しています。", "The market is under attack. Trading is suspended."}[language]);
        String[] text = switch (locale) {
            case "en_us" -> new String[]{"Village bookseller", "Serving another customer. Please wait.",
                    "Closed. Open from morning until sunset (1000–12000).", "The shopkeeper is away from the counter.",
                    "Sold out. Restock the goods chest to resume sales.", "Shop storage is unavailable or the till is full. No payment taken."};
            case "ja_jp" -> new String[]{"村の本売り", "ほかのお客様に対応中です。お待ちください。",
                    "閉店中。朝から日暮れまで営業します（1000～12000）。", "店主は売り場にいません。",
                    "売り切れです。商品チェストへの補充が必要です。", "在庫を確認できないか、代金箱が満杯です。代金は受け取りません。"};
            case "zh_tw" -> new String[]{"居民書販", "正在接待其他客人，請稍候。", "已打烊，早晨至日落前營業（1000～12000）。",
                    "店主尚未到櫃檯，請稍候。", "書已售罄，商品箱補貨後恢復販售。", "庫存箱不可用或錢箱已滿，本次不收款。"};
            default -> new String[]{"居民书贩", "正在接待其他客人，请稍候。", "已打烊，早晨至日落前营业（1000～12000）。",
                    "店主尚未到柜台，请稍候。", "书已售罄，商品箱补货后恢复出售。", "库存箱不可用或钱箱已满，本次不收款。"};
        };
        String[] keys = {"bookseller", "busy", "closed", "away", "sold_out", "storage_unavailable"};
        for (int i = 0; i < keys.length; i++) builder.add("shop.reverie_dreams." + keys[i], text[i]);
        builder.add("shop.reverie_dreams.market_closed", switch (locale) {
            case "en_us" -> "Closed. Residents trade during their daytime routine.";
            case "ja_jp" -> "営業は日中です。またお越しください。";
            case "zh_tw" -> "已打烊，居民在白天活動時交易。";
            default -> "已打烊，居民在白天活动时交易。";
        });
        builder.add("shop.reverie_dreams.market_sold_out", switch (locale) {
            case "en_us" -> "Today's stock or buyback quota for this item is exhausted. No payment taken. Come back tomorrow.";
            case "ja_jp" -> "本日の在庫または買取枠は終了しました。代金は受け取りません。また明日お越しください。";
            case "zh_tw" -> "這項商品今日已售罄或收購額用完，本次不收款；明天再來。";
            default -> "这项商品今日已售罄或收购额用完，本次不收款；明天再来。";
        });
    }
}
