package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.entity.KappaProfession;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.*;

final class KappaLang {
    private KappaLang() {}

    static void add(FabricLanguageProvider.TranslationBuilder builder, int column) {
        builder.add(RDEntityTypes.KAPPA.value(), new String[]{"河童","河童","河童","Kappa"}[column]);
        builder.add(RDEntityTypes.KAPPA_EGG.asItem(), new String[]{"河童刷怪蛋","河童生怪蛋","河童のスポーンエッグ","Kappa Spawn Egg"}[column]);
        var lines = new Lines(builder, column);
        GenbuLang.add(builder, column);
        lines.add("dialog.reverie_dreams.settlement.kappa.hint", "沿玄武涧找同职业的河童交单。东岸有工坊，北汊有观测员，水下有打捞队。",
                "沿玄武澗找同職業的河童交單。東岸有工坊，北汊有觀測員，水下有打撈隊。",
                "玄武の沢で同じ職の河童に届けよう。東岸の工房、北の観測所、川底の回収班を探してね。",
                "Deliver to a kappa of the same trade. Look east for artisans, north for surveyors and underwater for divers.");
        lines.add("dialog.reverie_dreams.settlement.kappa.market","每种货物每天限购一次。好感达到 5 和 8 会有新货。",
                "每種貨物每天限購一次。好感達到 5 和 8 會有新貨。","各品は一日一回まで。好感度5と8で品ぞろえが増えるよ。",
                "Once per item each day. More goods unlock at 5 and 8 standing.");
        String prefix = "entity.reverie_dreams.kappa.";
        lines.add(prefix+"busy","现在可顾不上谈生意！","現在可顧不上談生意！","今は商売どころじゃないよ！","Bad time for business!");
        lines.add(prefix+"full","先收着吧，明天再带来。","先收著吧，明天再帶來。","今日はもう十分。また明日ね。","Keep it for tomorrow. We've had our share.");
        lines.add(prefix+"shy","别过来！……除非你带了黄瓜。","別過來！……除非你帶了小黃瓜。","近寄らないで！……胡瓜を持ってるなら別だけど。","Stay back! …Unless you brought cucumbers.");
        lines.add(prefix+"thanks","给我的？那我就收下了！","給我的？那我就收下了！","私に？ じゃあ、ありがたく！","For me? Don't mind if I do!");
        String[][] names = {
                {"打捞河童","打撈河童","引き揚げ河童","Salvage Kappa"},
                {"工程河童","工程河童","技師河童","Engineer Kappa"},
                {"光学河童","光學河童","光学河童","Optical Kappa"},
                {"商人河童","商人河童","行商河童","Merchant Kappa"},
                {"料理河童","料理河童","料理河童","Cook Kappa"},
                {"巡逻河童","巡邏河童","見回り河童","Patrol Kappa"}};
        String[][] greetings = {
                {"网又挂在石头上了。带线了吗？","網又掛在石頭上了。帶線了嗎？","網がまた岩に引っかかった。糸はある？","Caught my net on a rock again. Got any string?"},
                {"听见线圈嗡嗡响了吗？快绕完了。","聽見線圈嗡嗡響了嗎？快繞完了。","コイルの音、聞こえる？ もうすぐ巻き終わるよ。","Hear the coil hum? Nearly finished winding it."},
                {"嘘，别挡住那束光。","噓，別擋住那束光。","しっ、光を遮らないで。","Shh. Mind the beam."},
                {"趁我还没收摊，看看今天的货？","趁我還沒收攤，看看今天的貨？","店じまいの前に見ていく？","Want to see today's stock before I pack up?"},
                {"洗好手再过来。尝尝刚腌的黄瓜？","洗好手再過來。嚐嚐剛醃的小黃瓜？","手を洗ってね。漬けたての胡瓜、どう？","Clean hands first. Want a freshly pickled cucumber?"},
                {"过河看脚下，这里有暗流。","過河看腳下，這裡有暗流。","足元に気をつけて。流れが速いよ。","Watch your step. The current runs deep here."}};
        String[][] chatter = {
                {"昨天捞到一只靴子。今天说不定能凑齐一双。","昨天撈到一隻靴子。今天說不定能湊齊一雙。","昨日は長靴が片方。今日はもう片方かな。","Fished up one boot yesterday. Maybe I'll find its mate today."},
                {"扳手有两用，拧螺母，还有敲醒打盹的同事。","扳手有兩用，擰螺母，還有敲醒打盹的同事。","レンチはナットを締めたり、居眠り仲間を起こしたり。","My wrench tightens nuts and wakes sleeping colleagues."},
                {"雨一落在镜片上，迷彩就露馅了。","雨一落在鏡片上，迷彩就露餡了。","レンズに雨粒がつくと迷彩がばれるんだ。","A raindrop on the lens gives away the camouflage."},
                {"熟客能买到广播器。别问我怎么关掉隔壁那台。","熟客能買到廣播器。別問我怎麼關掉隔壁那台。","常連には放送機もあるよ。隣のは止められないけど。","Regulars can buy a speaker. I wish I could silence the one next door."},
                {"午饭多做了一份，留给还没上岸的那位。","午飯多做了一份，留給還沒上岸的那位。","まだ潜ってる子の分も作っておいたよ。","Packed an extra lunch for the one who's still diving."},
                {"水罐都灌满了。今晚又轮到我值夜。","水罐都灌滿了。今晚又輪到我值夜。","タンクは満タン。今夜も私が夜番だ。","Both tanks full. Night watch again."}};
        for (var job : KappaProfession.values()) {
            builder.add(job.label(), names[job.ordinal()][column]);
            builder.add(job.label()+".greet", greetings[job.ordinal()][column]);
            builder.add(job.label()+".talk", chatter[job.ordinal()][column]);
        }
        lines.request(NET,"修补捞网","修補撈網","網の繕い","Mend the net");
        lines.request(COIL,"重绕线圈","重繞線圈","コイルの巻き直し","Rewind the coil");
        lines.request(LENS,"抛光镜片","拋光鏡片","レンズ磨き","Polish the lens");
        lines.request(WRAPPING,"赶集前的包裹","趕集前的包裹","市の荷造り","Pack for market");
        lines.request(PICKLES,"给工坊加餐","給工坊加餐","工房の夜食","Feed the workshop");
        lines.request(RESERVOIR,"水炮检修","水炮檢修","水砲の整備","Service the water cannon");
        lines.request(SHRIMP,"购买溪虾","購買溪蝦","川エビを買う","Buy river shrimp");
        lines.request(RAIL,"购买停车控制轨","購買停車控制軌","停車レールを買う","Buy stop rail");
        lines.request(DETECTOR,"购买标识检测轨","購買標識檢測軌","識別レールを買う","Buy tag detector rail");
        lines.request(SENDER,"购买无线发送器","購買無線發送器","送信機を買う","Buy wireless transmitter");
        lines.request(RECEIVER,"购买无线接收器","購買無線接收器","受信機を買う","Buy wireless receiver");
        lines.request(SCOPE,"购买望远镜","購買望遠鏡","望遠鏡を買う","Buy spyglass");
        lines.request(DELAY,"购买接通延迟器","購買接通延遲器","遅延器を買う","Buy signal delay");
        lines.request(TONIC,"购买气保健","購買氣保健","栄養剤を買う","Buy tonic");
        lines.request(RADIO,"购买广播器","購買廣播器","放送機を買う","Buy speaker");
        lines.request(CUCUMBERS,"购买腌黄瓜","購買醃黃瓜","胡瓜漬けを買う","Buy pickles");
        lines.request(RATIONS,"购买饭团","購買飯糰","おにぎりを買う","Buy rice balls");
        lines.request(LEATHER,"购买防水皮革","購買防水皮革","防水革を買う","Buy waterproof leather");
    }

    private record Lines(FabricLanguageProvider.TranslationBuilder builder, int column) {
        void add(String key, String... words) { builder.add(key, words[column]); }
        void request(SettlementRequest request, String... words) { add(request.key(), words); }
    }
}
