package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;

final class SettlementDialogLang {
    private SettlementDialogLang() {}

    static void add(FabricLanguageProvider.TranslationBuilder builder, String locale) {
        int column = switch (locale) {
            case "zh_tw" -> 1;
            case "ja_jp" -> 2;
            case "en_us" -> 3;
            default -> 0;
        };
        TenguIndustryLang.add(builder, column);
        KappaLang.add(builder, column);
        String prefix = "dialog.reverie_dreams.settlement.";
        builder.add(SettlementRequest.WINE.key(), new String[]{"酒馆补货", "酒館補貨", "酒場の仕入れ", "Restock the tavern"}[column]);
        builder.add(SettlementRequest.PAPER.key(), new String[]{"天狗急购纸张", "天狗急購紙張", "天狗の紙の買い付け", "Urgent paper order"}[column]);
        builder.add(SettlementRequest.WATCH.key(), new String[]{"妖怪来袭", "妖怪來襲", "妖怪の襲撃", "Youkai attack"}[column]);
        builder.add(SettlementRequest.DRILL.key(), new String[]{"月兔集训", "月兔集訓", "玉兎の合同訓練", "Moon rabbit drill"}[column]);
        builder.add(SettlementRequest.BANQUET.key(), new String[]{"旧都酒宴", "舊都酒宴", "旧都の酒宴", "Old Capital banquet"}[column]);
        builder.add(SettlementRequest.NIGHT.key(), new String[]{"旧都夜市", "舊都夜市", "旧都の夜市", "Old Capital night market"}[column]);
        builder.add(SettlementRequest.PRANK.key(), new String[]{"竹筒里的惊喜", "竹筒裡的驚喜", "竹筒のいたずら", "Bamboo surprise"}[column]);
        builder.add(SettlementRequest.VILLAGE_GOODS.key(), new String[]{"熟客药包", "熟客藥包", "常連の薬包", "Regulars' medicine"}[column]);
        builder.add(SettlementRequest.MOUNTAIN_GOODS.key(), new String[]{"山里特供", "山裡特供", "山の特産品", "Mountain special"}[column]);
        builder.add(SettlementRequest.MOON_GOODS.key(), new String[]{"月都点心盒", "月都點心盒", "月の都の菓子折り", "Lunar sweets"}[column]);
        builder.add(SettlementRequest.ONI_GOODS.key(), new String[]{"鬼族的下酒菜", "鬼族的下酒菜", "鬼の酒の肴", "Oni snacks"}[column]);
        builder.add(SettlementRequest.GROVE_GOODS.key(), new String[]{"竹林珍味", "竹林珍味", "竹林の珍味", "Bamboo grove delicacy"}[column]);
        builder.add(prefix + "standing", new String[]{"当地好感  %s", "當地好感  %s", "地元の評判  %s", "Local standing  %s"}[column]);
        builder.add(prefix + "friendly", new String[]{"老熟人了，买东西给你便宜些。", "老熟人了，買東西給你便宜些。", "常連さんには少しおまけするよ。", "Regulars get a better price here."}[column]);
        builder.add(prefix + "refused", new String[]{"最近大家都不想和你做生意。", "最近大家都不想和你做生意。", "今は誰も取引したがらないよ。", "Nobody here wants to trade with you right now."}[column]);
        builder.add(prefix + "special", new String[]{"熟客专享，每天限购一次。", "熟客專享，每天限購一次。", "常連限定、一日一回。", "For regulars, once a day."}[column]);
        builder.add(prefix + "buy", new String[]{"确认购买", "確認購買", "購入する", "Confirm purchase"}[column]);
        builder.add(prefix + "short", new String[]{"东西不够，带齐了再来吧。", "東西不夠，帶齊了再來吧。", "足りないよ。そろったらまた来てね。", "Come back when you have enough."}[column]);
        builder.add(prefix + "fair", new String[]{"今天赶集，摊上的东西便宜些！", "今天趕集，攤上的東西便宜些！", "今日は市の日、屋台が安いよ！", "Market day! Stall prices are down."}[column]);
        builder.add(prefix + "tofu.hint", new String[]{"豆腐快卖光了，送大豆来就能再做一批。", "豆腐快賣光了，送大豆來就能再做一批。", "豆腐が残りわずかだ。大豆があればまた作れるよ。", "We're low on tofu. Bring soybeans and we'll make more."}[column]);
        builder.add(prefix + "wine.hint", new String[]{"天狗酒馆快没酒了，送四瓶去吧。", "天狗酒館快沒酒了，送四瓶去吧。", "天狗の酒場に酒を四本届けよう。", "The tengu tavern needs four bottles."}[column]);
        builder.add(prefix + "paper.hint", new String[]{"去天狗商店，店主正急着收纸。", "去天狗商店，店主正急著收紙。", "天狗の店で急ぎの紙を買い付けている。", "The tengu shopkeeper needs paper urgently."}[column]);
        builder.add(prefix + "restocked", new String[]{"补上货了，摊子上又有得卖了！", "補上貨了，攤子上又有得賣了！", "補充できたよ。また店に並べておくね！", "Restocked! It's back on sale."}[column]);
        builder.add(prefix + "watch.hint", new String[]{"人之里遇袭了！在居民附近击退来犯的妖怪或怪物。", "人之里遇襲了！在居民附近擊退來犯的妖怪或怪物。", "人里が襲われた！ 住民の近くで敵を倒そう。", "The village is under attack! Defeat a hostile mob near a resident."}[column]);
        builder.add(prefix + "defence", new String[]{"在村民附近击败敌人  %s/%s", "在村民附近擊敗敵人  %s/%s", "住民の近くで敵を倒す  %s/%s", "Defeat a threat near a villager  %s/%s"}[column]);
        builder.add(prefix + "drill.hint", new String[]{"月兔在集训，去找守卫和摆摊的月兔对口令。", "月兔在集訓，去找守衛和擺攤的月兔對口令。", "玉兎の訓練中だ。衛兵と露店の玉兎に合言葉を伝えよう。", "Drill day! Check in with a moon rabbit guard and vendor."}[column]);
        builder.add(prefix + "drill_guard", new String[]{"和月兔守卫闲聊  %s/%s", "和月兔守衛閒聊  %s/%s", "玉兎の衛兵と話す  %s/%s", "Chat with a moon rabbit guard  %s/%s"}[column]);
        builder.add(prefix + "drill_vendor", new String[]{"和摆摊的月兔闲聊  %s/%s", "和擺攤的月兔閒聊  %s/%s", "露店の玉兎と話す  %s/%s", "Chat with a moon rabbit vendor  %s/%s"}[column]);
        builder.add(prefix + "prank", new String[]{"嘿嘿，吓一跳吧！", "嘿嘿，嚇一跳吧！", "へへっ、びっくりした？", "Hehe, got you!"}[column]);
        builder.add(prefix + "limited", new String[]{"今晚的特价，每人限买一次。", "今晚的特價，每人限買一次。", "今夜の特売、一人一回。", "Tonight's deal, once per person."}[column]);
        builder.add(prefix + "purchased", new String[]{"多谢惠顾！", "多謝惠顧！", "毎度あり！", "Thanks for shopping!"}[column]);
        builder.add(prefix + "trade", new String[]{"进行交易", "進行交易", "取引する", "Trade"}[column]);
        builder.add(prefix + "talk", new String[]{"随便聊聊", "隨便聊聊", "世間話をする", "Chat"}[column]);
        builder.add(prefix + "directions", new String[]{"哪里能接委托？", "哪裡能接委託？", "依頼はどこで？", "Who needs help?"}[column]);
        builder.add(prefix + "request", new String[]{"看看委托", "看看委託", "依頼を見る", "View request"}[column]);
        builder.add(prefix + "progress", new String[]{"关于委托…", "關於委託…", "依頼について", "Check progress"}[column]);
        builder.add(prefix + "submit", new String[]{"提交委托", "提交委託", "依頼を完了する", "Complete request"}[column]);
        builder.add(prefix + "accept", new String[]{"接受委托", "接受委託", "引き受ける", "Accept"}[column]);
        builder.add(prefix + "abandon", new String[]{"放弃委托", "放棄委託", "依頼を断る", "Abandon"}[column]);
        builder.add(prefix + "confirm", new String[]{"确定放弃这份委托？物品会留在你手里。", "確定放棄這份委託？物品會留在你手裡。", "依頼を断りますか？ 持ち物は減りません。", "Abandon this request? You will keep your items."}[column]);
        builder.add(prefix + "done", new String[]{"收到了，多谢！明天再来看看吧。", "收到了，多謝！明天再來看看吧。", "受け取りました。ありがとう！ また明日。", "That's everything, thank you! Come back tomorrow."}[column]);
        builder.add(prefix + "expired", new String[]{"情况有变，请重新交谈。", "情況有變，請重新交談。", "状況が変わりました。もう一度話しかけてください。", "Things have changed. Please speak to me again."}[column]);
        builder.add(prefix + "need", new String[]{"交付  %s  %s/%s", "交付  %s  %s/%s", "納品  %s  %s/%s", "Needed  %s  %s/%s"}[column]);
        builder.add(prefix + "reward", new String[]{"报酬  %s × %s", "報酬  %s × %s", "報酬  %s × %s", "Reward  %s × %s"}[column]);
        builder.add(prefix + "daily", new String[]{"每日可完成一次，可找同岗位的居民提交。", "每日可完成一次，可找同崗位的居民提交。", "一日一回。同じ仕事の住民にも報告できます。", "Once per day. Return to any resident in the same role."}[column]);
        builder.add(prefix + "journal", new String[]{"我的委托", "我的委託", "受けた依頼", "My requests"}[column]);
        builder.add(prefix + "human", new String[]{"今天的集市，您逛过了吗？", "今天的市集，您逛過了嗎？", "今日の市にはもう行きましたか？", "Have you been to the market today?"}[column]);
        builder.add(prefix + "human.talk", new String[]{"早上先把豆子泡上，到了傍晚，就能吃上新做的豆腐。", "早上先把豆子泡上，到了傍晚，就能吃上新做的豆腐。", "朝に豆を浸しておけば、夕方には作りたての豆腐が食べられますよ。", "Soak the beans in the morning and you'll have fresh tofu by supper."}[column]);
        builder.add(prefix + "human.hint", new String[]{"找卖豆腐的摊贩。他们每天都要备些大豆，种豆的农户手上就有。", "找賣豆腐的攤販。他們每天都要備些大豆，種豆的農戶手上就有。", "豆腐を売る人に聞いてみて。大豆なら豆農家で買えますよ。", "Ask a tofu seller. They need soybeans every day. Bean growers sell them."}[column]);
        builder.add(prefix + "tengu.hint", new String[]{"去报社找记者。碰上赶印号外的日子，纸总是不够。", "去報社找記者。碰上趕印號外的日子，紙總是不夠。", "新聞社の記者に聞いてみて。号外を出す日は紙が足りなくなるんだ。", "Ask a reporter at the newspaper office. Special editions eat up paper."}[column]);
        builder.add(prefix + "moon.hint", new String[]{"去月都的茶摊问问，做茶点的糖常常不够。", "去月都的茶攤問問，做茶點的糖常常不夠。", "月の都の茶店に寄ってみて。お茶菓子用の砂糖がよく切れるの。", "Try the tea stall in the capital. They're often short of sugar for sweets."}[column]);
        builder.add(prefix + "oni", new String[]{"河边的灯笼都点上了，就差一桌好菜！", "河邊的燈籠都點上了，就差一桌好菜！", "川辺の提灯はそろった。あとはごちそうだ！", "The lanterns are up by the river. Now we need a feast!"}[column]);
        builder.add(prefix + "oni.talk", new String[]{"沿河走，听见鼓声就快到广场了。", "沿河走，聽見鼓聲就快到廣場了。", "川沿いを歩いて、太鼓が聞こえたら広場はすぐそこだ。", "Follow the river. When you hear the drums, you're near the square."}[column]);
        builder.add(prefix + "rabbit", new String[]{"嘘，别踩响了竹叶。你带了什么来？", "噓，別踩響了竹葉。你帶了什麼來？", "しっ、笹の葉を踏まないで。何を持ってきたの？", "Shh, mind the dry leaves. What did you bring?"}[column]);
        builder.add(prefix + "rabbit.talk", new String[]{"在竹林里绕圈了？下回记得在岔路口留个记号。", "在竹林裡繞圈了？下回記得在岔路口留個記號。", "竹林で迷った？ 今度は分かれ道に印を付けてね。", "Going in circles? Leave a mark at each fork next time."}[column]);
        builder.add(SettlementRequest.SOYBEANS.key(), new String[]{"明早的豆腐", "明早的豆腐", "明日の豆腐", "Tomorrow's tofu"}[column]);
        builder.add(SettlementRequest.NEWSPRINT.key(), new String[]{"加印号外", "加印號外", "号外の増刷", "Extra edition"}[column]);
        builder.add(SettlementRequest.TEA.key(), new String[]{"茶摊的甜味", "茶攤的甜味", "茶店の甘味", "Tea and sweets"}[column]);
        builder.add(SettlementRequest.FEAST.key(), new String[]{"河畔的烤鱼宴", "河畔的烤魚宴", "川辺の焼き魚", "Riverside fish fry"}[column]);
        builder.add(SettlementRequest.CARROTS.key(), new String[]{"竹林里的口粮", "竹林裡的口糧", "竹林の食糧", "Bamboo grove provisions"}[column]);
        builder.add(SettlementRequest.BREAKFAST.key(), new String[]{"豆农的早饭", "豆農的早飯", "豆農家の朝食", "Breakfast for the bean grower"}[column]);
        builder.add(SettlementRequest.ROUNDS.key(), new String[]{"山口的两份口信", "山口的兩份口信", "山門への二つの伝言", "Two messages for the gate"}[column]);
        builder.add(prefix + "breakfast.hint", new String[]{"把买来的豆腐送给人之里的豆农。", "把買來的豆腐送給人之里的豆農。", "買った豆腐を人里の豆農家に届けよう。", "Bring the tofu back to a bean grower in the Human Village."}[column]);
        builder.add(prefix + "rounds.hint", new String[]{"听完两人的消息后，回去找天狗守卫。", "聽完兩人的消息後，回去找天狗守衛。", "二人の話を聞いたら、天狗の衛兵に報告しよう。", "Return to a tengu guard after speaking with both residents."}[column]);
        builder.add(prefix + "buy_tofu", new String[]{"接单后在人里豆腐摊购买豆腐  %s/%s", "接單後在人里豆腐攤購買豆腐  %s/%s", "受注後、人里の豆腐屋で豆腐を買う  %s/%s", "Buy tofu at a village tofu stall after accepting  %s/%s"}[column]);
        builder.add(prefix + "talk_reporter", new String[]{"和天狗记者闲聊  %s/%s", "和天狗記者閒聊  %s/%s", "天狗の記者と世間話をする  %s/%s", "Chat with a tengu reporter  %s/%s"}[column]);
        builder.add(prefix + "talk_shopkeeper", new String[]{"和天狗商店店主闲聊  %s/%s", "和天狗商店店主閒聊  %s/%s", "天狗の店主と世間話をする  %s/%s", "Chat with a tengu shopkeeper  %s/%s"}[column]);
    }
}
