package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldBiomes;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.Region;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;
import net.minecraft.util.Util;

public final class NetherworldLang {
    private NetherworldLang() {}

    public static void add(TranslationBuilder builder, String locale) {
        builder.add(RDBuiltinLevels.NETHERWORLD.identifier().toLanguageKey("dimension"),
                text(locale, "冥界", "冥界", "冥界", "Netherworld"));
        builder.add("landmark.reverie_dreams.netherworld/hakugyokurou",
                text(locale, "白玉楼", "白玉樓", "白玉楼", "Hakugyokurou"));
        for (var region : Region.values()) {
            builder.add(Util.makeDescriptionId("biome", NetherworldBiomes.key(region).identifier()), switch (region) {
                case CHERRY -> text(locale, "冥界樱林", "冥界櫻林", "冥界の桜林", "Netherworld Cherry Grove");
                case MIST -> text(locale, "云雾岭", "雲霧嶺", "霞の峰", "Mistbound Peaks");
                case MEADOW -> text(locale, "灵草原", "靈草原", "霊の原", "Spirit Meadow");
                case MAPLE -> text(locale, "晚枫谷", "晚楓谷", "夕楓の谷", "Autumn Maple Vale");
                case BUTTERFLY -> text(locale, "幽蝶林", "幽蝶林", "幽蝶の森", "Phantom Butterfly Wood");
                case LAKE -> text(locale, "幽明湖", "幽明湖", "幽明の湖", "Stillwater Lake");
                case GRAVES -> text(locale, "冥界墓地", "冥界墓地", "冥界の墓地", "Netherworld Cemetery");
                case BAMBOO -> text(locale, "露竹林", "露竹林", "露の竹林", "Dewy Bamboo Grove");
            });
        }
        builder.add(RDEntityTypes.GARDEN_WISP.value().getDescriptionId(),
                text(locale, "庭灯幽灵", "庭燈幽靈", "庭灯の霊", "Garden Wisp"));
        builder.add(RDEntityTypes.RETURNING_BUTTERFLY.value().getDescriptionId(),
                text(locale, "返魂蝶", "返魂蝶", "返魂蝶", "Returning Butterfly"));
        builder.add(RDEntityTypes.FERRY_SPIRIT.value().getDescriptionId(),
                text(locale, "渡川幽灵", "渡川幽靈", "渡しの霊", "Ferry Spirit"));
        builder.add(RDEntityTypes.GRAVE_LANTERN.value().getDescriptionId(),
                text(locale, "守冢灯灵", "守塚燈靈", "墓守の灯", "Grave Lantern"));
        var message = new Messages(builder, locale);
        message.add("guide_back", "跟着庭灯幽灵下山，到门前右键返程。", "跟著庭燈幽靈下山，到門前右鍵返程。",
                "庭灯の霊について石段を下り、門を右クリックして帰ろう。", "Follow the wisp down the stairs, then use the gate to return.");
        message.add("guide_hint", "空手潜行点灯，可请庭灯幽灵带路返程。", "空手潛行點燈，可請庭燈幽靈帶路返程。",
                "空手でスニークしながら庭灯を使うと帰り道を案内してくれます。", "Sneak and use a garden lantern with an empty hand for directions back.");
        message.add("arrival", "沿长阶上山，在山门内右键冒着魂火的雪见灯笼。", "沿長階上山，在山門內右鍵冒著魂火的雪見燈籠。",
                "石段を上り、山門の内側で魂の光を放つ雪見灯籠を右クリック。", "Climb the steps and use the snow lantern with a blue flame beyond the gate.");
        message.add("home", "幽明结界的另一侧，幻想乡。", "幽明結界的另一側，幻想鄉。", "幽明結界の向こう、幻想郷。", "Beyond the barrier lies Gensokyo.");
        message.add("wait", "请先下坐骑，稍候再过界。", "請先下坐騎，稍候再過界。", "乗り物から降り、少し待ってください。", "Dismount and wait a moment before crossing.");
        message.add("blocked", "结界另一端暂无安全落脚点。", "結界另一端暫無安全落腳點。", "結界の先に安全な足場がありません。", "There is no safe landing beyond the barrier.");
        message.add("fallback", "云台无法落脚，已返回主世界出生点附近。", "雲臺無法落腳，已返回主世界出生點附近。",
                "雲の足場が使えないため、地上の初期地点に戻りました。", "The cloud terrace was unsafe. You returned near world spawn.");
        message.add("lamp_0", "引灵 %s/3　去山门内东侧的雪见灯笼。", "引靈 %s/3　去山門內東側的雪見燈籠。",
                "道案内 %s/3　山門の内側、東の灯籠へ。", "Guests %s/3   Find the lantern on the east side of the gate.");
        message.add("lamp_1", "引灵 %s/3　去弧桥北岸西侧的雪见灯笼。", "引靈 %s/3　去弧橋北岸西側的雪見燈籠。",
                "道案内 %s/3　橋の北岸、西の灯籠へ。", "Guests %s/3   Look west of the bridge on the north shore.");
        message.add("lamp_2", "引灵 %s/3　去东玄关阶前的雪见灯笼。", "引靈 %s/3　去東玄關階前的雪見燈籠。",
                "道案内 %s/3　東玄関の階段前にある灯籠へ。", "Guests %s/3   Look beside the steps of the east entrance.");
        message.add("invitation", "三位客人都到了。夜里带一份食物去东宴厅找泛蓝光的茶具。", "三位客人都到了。夜裡帶一份食物去東宴廳找泛藍光的茶具。",
                "三人が揃った。夜に食べ物を持ち、東の宴席で青く光る茶器へ。", "All three guests have arrived. Bring food to the blue-lit tea set in the east hall at night.");
        message.add("dusk", "日落后再来开席吧。", "日落後再來開席吧。", "宴は日暮れからです。", "The feast begins after sunset.");
        message.add("offer", "手持食物潜行右键茶具，交付一份。", "手持食物潛行右鍵茶具，交付一份。",
                "食べ物を持ち、しゃがんで茶器を右クリックすると一つ供えます。", "Sneak and use the tea set with food in hand to offer one serving.");
        message.add("served", "夜樱宴开席了。收下樱花布丁，去后庭的西行妖前看看吧。", "夜櫻宴開席了。收下櫻花布丁，去後庭的西行妖前看看吧。",
                "夜桜の宴が始まった。桜プリンを受け取り、裏庭の西行妖へ。", "The feast has begun. Take the cherry pudding and visit the old tree behind the house.");
        message.add("after_supper", "从北廊去后庭，在西行妖前轻触御币。", "從北廊去後庭，在西行妖前輕觸御幣。",
                "北の渡り廊下を抜け、西行妖の前の御幣に触れよう。", "Follow the north gallery and touch the gohei in front of the old tree.");
        message.add("sleeping", "封印沉寂。先从山门内的雪见灯笼开始引灵，办一场夜樱宴。", "封印沉寂。先從山門內的雪見燈籠開始引靈，辦一場夜櫻宴。",
                "封印は静かだ。山門の灯籠から客を導き、夜桜の宴を開こう。", "The seal is still. Start at the gate lantern, guide the guests and host the feast.");
        message.add("discover", "在%s寻得春意　%s/8", "在%s尋得春意　%s/8", "%sで春を見つけた　%s/8", "Spring found in %s   %s/8");
        message.add("spring", "春意 %s/3　到庭外的不同群系走走，再回来轻触御币。", "春意 %s/3　到庭外的不同群系走走，再回來輕觸御幣。",
                "春 %s/3　庭の外で異なるバイオームを訪れ、御幣に戻ろう。", "Spring %s/3   Visit different biomes beyond the garden, then return to the gohei.");
        message.add("blessing", "纸垂轻响，古樱依然沉睡。获得 60 经验，集齐八处春意再来。", "紙垂輕響，古櫻依然沉睡。獲得 60 經驗，集齊八處春意再來。",
                "紙垂が揺れ、古桜は眠り続ける。経験値60。八つの春を集めて戻ろう。", "Paper streamers stir. The old cherry sleeps on. Gained 60 XP. Return with all eight signs of spring.");
        message.add("explored", "八处春意齐聚，收下白玉楼的雪见灯笼。", "八處春意齊聚，收下白玉樓的雪見燈籠。",
                "八つの春が揃い、白玉楼の雪見灯籠を受け取った。", "All eight signs of spring. A snow lantern from the estate is yours.");
        message.add("peace", "春意 %s/8　风过枝梢，封印安稳。", "春意 %s/8　風過枝梢，封印安穩。",
                "春 %s/8　枝を風が渡り、封印は穏やかだ。", "Spring %s/8   Wind brushes the branches. The seal holds.");
        message.add("begin_east", "从东靶开始，沿魂火依次右键四方标靶。", "從東靶開始，沿魂火依次右鍵四方標靶。",
                "東の的から始め、魂の光を追って四方の的を右クリック。", "Start at the east target. Follow the spirit flames and use each target.");
        message.add("trial_start", "步法练习　30 秒内依次触碰北、西、南、东靶。", "步法練習　30 秒內依次觸碰北、西、南、東靶。",
                "足運びの稽古　30秒以内に北、西、南、東の的を順に。", "Footwork drill   Touch north, west, south and east targets in 30 seconds.");
        message.add("target_0", "回到东靶。", "回到東靶。", "東の的へ戻ろう。", "Return to the east target.");
        message.add("target_1", "下一处是北靶。", "下一處是北靶。", "次は北の的。", "Next, north.");
        message.add("target_2", "下一处是西靶。", "下一處是西靶。", "次は西の的。", "Next, west.");
        message.add("target_3", "下一处是南靶。", "下一處是南靶。", "次は南の的。", "Next, south.");
        message.add("trial_end", "用时 %s 秒　个人最佳 %s 秒", "用時 %s 秒　個人最佳 %s 秒", "記録 %s 秒　自己最高 %s 秒", "Time %s s   Personal best %s s");
        message.add("timeout", "时间到。触碰东靶可重试。", "時間到。觸碰東靶可重試。", "時間切れ。東の的から再挑戦。", "Time's up. Use the east target to retry.");
    }

    private static String text(String locale, String zh, String tw, String ja, String en) {
        return switch (locale) {
            case "zh_tw" -> tw;
            case "ja_jp" -> ja;
            case "en_us" -> en;
            default -> zh;
        };
    }

    private record Messages(TranslationBuilder builder, String locale) {
        void add(String key, String zh, String tw, String ja, String en) {
            builder.add("netherworld.reverie_dreams." + key, text(locale, zh, tw, ja, en));
        }
    }
}
