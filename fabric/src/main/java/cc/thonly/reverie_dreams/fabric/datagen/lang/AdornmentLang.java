package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.creative_tab.content.AccessoryCreativeTab;
import cc.thonly.reverie_dreams.registry.content.item.Adornment;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

public final class AdornmentLang {
    private AdornmentLang() {}

    public static void add(TranslationBuilder builder, String locale) {
        int i = switch (locale) {
            case "zh_cn" -> 0;
            case "zh_tw" -> 1;
            case "ja_jp" -> 2;
            case "en_us" -> 3;
            default -> throw new IllegalArgumentException("Unknown adornment locale " + locale);
        };
        builder.add(AccessoryCreativeTab.TITLE_KEY, new String[]{"梦隐的幻想乡 | 饰品", "夢隱的幻想鄉 | 飾品", "夢隠れの幻想郷 | アクセサリー", "Gensokyo: Reverie of Lost Dreams - Accessories"}[i]);
        builder.add(RDItems.HAKUREI_RIBBON.asItem(), new String[]{"博丽飘带", "博麗飄帶", "博麗のリボン", "Hakurei Ribbon"}[i]);
        builder.add(RDItems.TENGU_CHARM.asItem(), new String[]{"天狗羽结", "天狗羽結", "天狗の羽結び", "Tengu Feather Knot"}[i]);
        builder.add(RDItems.GRAZE_BELL.asItem(), new String[]{"擦弹铃", "擦彈鈴", "グレイズの鈴", "Graze Bell"}[i]);
        builder.add("trinkets.slot.head.rd_horns", new String[]{"角饰", "角飾", "飾り角", "Horns"}[i]);
        builder.add("trinkets.slot.legs.rd_tails", new String[]{"尾饰", "尾飾", "飾りしっぽ", "Tails"}[i]);
        builder.add("item.reverie_dreams.rd_horns.description", new String[]{"角饰 · 仅供装饰", "角飾 · 僅供裝飾", "飾り角 · 見た目専用", "Horns · Cosmetic only"}[i]);
        builder.add("item.reverie_dreams.rd_tails.description", new String[]{"尾饰 · 仅供装饰", "尾飾 · 僅供裝飾", "飾りしっぽ · 見た目専用", "Tail · Cosmetic only"}[i]);
        for (var piece : Adornment.ALL) {
            var name = switch (piece) {
                case STAR -> new String[]{"旧都·赤星独角", "舊都·赤星獨角", "旧都の赤星一本角", "Old Capital Star Horn"};
                case KNOTTED -> new String[]{"酒宴·绳结双角", "酒宴·繩結雙角", "酒宴の結び角", "Feastday Knotted Horns"};
                case HAKUTAKU -> new String[]{"满月·白泽双角", "滿月·白澤雙角", "満月の白沢の角", "Full Moon Hakutaku Horns"};
                case JADE_HORNS -> new String[]{"龙宫·青玉枝角", "龍宮·青玉枝角", "竜宮の翡翠の角", "Jade Dragon Antlers"};
                case WOLF -> new String[]{"巡山·白狼尾", "巡山·白狼尾", "山巡りの白狼の尾", "Patroller’s White Wolf Tail"};
                case FOX -> new String[]{"迷途·金狐尾", "迷途·金狐尾", "迷い路の金狐の尾", "Wandering Golden Fox Tail"};
                case CAT -> new String[]{"猫又·墨色双尾", "貓又·墨色雙尾", "猫又の墨色の二尾", "Inky Nekomata Tails"};
                case TANUKI -> new String[]{"佐渡·蓬松狸尾", "佐渡·蓬鬆狸尾", "佐渡のふさふさ狸しっぽ", "Sado Tanuki Tail"};
                case RABBIT -> new String[]{"竹林·月兔绒尾", "竹林·月兔絨尾", "竹林の月兎のしっぽ", "Moon Rabbit Puff Tail"};
                case HORSE -> new String[]{"劲风·骊马长尾", "勁風·驪馬長尾", "疾風の黒馬の尾", "Windswept Black Horse Tail"};
                case DRAGON -> new String[]{"龙宫·青鳞长尾", "龍宮·青鱗長尾", "竜宮の青鱗の尾", "Jade Dragon Tail"};
                case NINE -> new String[]{"境界·九尾金扇", "境界·九尾金扇", "境界の九尾金扇", "Golden Fan of Nine Tails"};
            };
            var hint = switch (piece) {
                case STAR -> new String[]{"旧都的夜空，也有一颗星。", "舊都的夜空，也有一顆星。", "旧都の夜空にも星がひとつ。", "One star still shines over the Old Capital."};
                case KNOTTED -> new String[]{"打个结，免得忘了下次酒宴。", "打個結，免得忘了下次酒宴。", "次の宴を忘れぬようにひと結び。", "A knot to remember the next feast."};
                case HAKUTAKU -> new String[]{"两角之间，恰好盛一轮月。", "兩角之間，恰好盛一輪月。", "角の間に満月がすっぽり。", "Just enough room for the full moon."};
                case JADE_HORNS -> new String[]{"潮水退去，枝头还留着海色。", "潮水退去，枝頭還留著海色。", "潮が引いても枝先に海の色。", "The tide leaves its color on the tips."};
                case WOLF -> new String[]{"今天也只是来巡视的。", "今天也只是來巡視的。", "今日も見回りに来ただけです。", "Just here on patrol. As always."};
                case FOX -> new String[]{"油锅一响，尾尖先到了。", "油鍋一響，尾尖先到了。", "油がはぜると、尾の先がそわそわ。", "The tail hears the fryer first."};
                case CAT -> new String[]{"一条鱼，两票赞成。", "一條魚，兩票贊成。", "魚一匹、賛成二票。", "One fish. Two votes in favor."};
                case TANUKI -> new String[]{"叶子能变，米香变不出来。", "葉子能變，米香變不出來。", "葉っぱじゃご飯の香りは出せない。", "A leaf can fool the eyes. Fresh rice fools no nose."};
                case RABBIT -> new String[]{"再捣一下，麻薯就好了。", "再搗一下，麻糬就好了。", "あとひとつきで、お餅の完成。", "One more tap and the mochi is ready."};
                case HORSE -> new String[]{"风总是慢一步。", "風總是慢一步。", "風はいつも一歩遅れ。", "The wind is always a stride behind."};
                case DRAGON -> new String[]{"水里写下一行青色的字。", "水裡寫下一行青色的字。", "水に描く青い一筆。", "A stroke of jade across the water."};
                case NINE -> new String[]{"数到第八条时，第一条又动了。", "數到第八條時，第一條又動了。", "八本まで数えたら、一本目がまた動いた。", "By eight, the first one has moved again."};
            };
            builder.add(piece.item.asItem(), name[i]);
            builder.add(piece.hintKey(), hint[i]);
        }
    }
}
