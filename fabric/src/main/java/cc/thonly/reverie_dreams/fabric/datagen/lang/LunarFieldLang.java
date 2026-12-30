package cc.thonly.reverie_dreams.fabric.datagen.lang;

import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

public final class LunarFieldLang {
    private LunarFieldLang() {}

    public static void add(TranslationBuilder builder, String locale) {
        var messages = switch (locale) {
            case "zh_cn" -> new Messages("矿场", "月兔驻屯地", "失守的驻屯地", "纯化之地", "冰坑封存库", "静海沉迹", "坠毁飞船",
                    "接下海门勘察委托。修复信号塔，用指南针定位遗址。调查任意 %s 类后回来领制式手枪。",
                    "已记录%s（%s/%s）。回海门港区的讲台交卷。",
                    "已调查 %s/%s 类。右键深处的箱子、木桶或磁石。集齐全部记录可再领狙击步枪。",
                    "海门已收到首批报告。手枪和弹匣交给你了。",
                    "月面全域勘察完成，狙击步枪与弹匣已发放。",
                    "发现信号塔，X %s，Z %s。右键塔内磁石检修。",
                    "正在搜索信号塔，稍后空手再点讲台。", "本港附近未收到塔讯。尝试去内陆寻找信号塔。");
            case "zh_tw" -> new Messages("礦場", "月兔駐地", "失守的駐地", "純化之地", "冰坑封存庫", "靜海沉跡", "墜毀飛船",
                    "接下海門勘查委託。修復訊號塔，用指南針定位遺址。調查任意 %s 類後回來領制式手槍。",
                    "已記錄%s（%s/%s）。回海門港區的講台繳交。",
                    "已調查 %s/%s 類。右鍵深處的箱子、木桶或磁石。蒐齊全部紀錄可再領狙擊步槍。",
                    "海門已收到首批報告。手槍和彈匣交給你了。",
                    "月面全域勘查完成，狙擊步槍與彈匣已發放。",
                    "發現訊號塔，X %s，Z %s。右鍵塔內磁石檢修。",
                    "正在搜尋訊號塔，稍後空手再點講台。", "本港附近未收到塔訊。試著去內陸尋找訊號塔。");
            case "ja_jp" -> new Messages("鉱山", "玉兎の駐屯地", "陥落した駐屯地", "純化の地", "氷穴の封印庫", "静かの海の水没遺跡", "墜落船",
                    "海門の調査依頼を受けた。通信塔を修理し、コンパスで遺跡を探そう。%s 種類調べて戻れば制式拳銃がもらえる。",
                    "%s を記録（%s/%s）。港の書見台で報告しよう。",
                    "調査済み %s/%s。奥のチェスト、樽、ロードストーンを右クリック。全件報告すると狙撃銃がもらえる。",
                    "最初の報告を受理した。拳銃と弾倉を支給する。",
                    "月面の全調査が完了した。狙撃銃と弾倉は支給済みだ。",
                    "通信塔を発見。X %s、Z %s。塔内のロードストーンで修理しよう。",
                    "通信塔を検索中。しばらくしてから素手で書見台を調べよう。", "港には信号が届かない。内陸で通信塔を探そう。");
            default -> new Messages("Mine", "Rabbit garrison", "Overrun garrison", "Purified grove", "Ice vault", "Sunken ruins", "Crashed ship",
                    "Harbor survey accepted. Repair a signal tower and set a compass bearing. Report any %s kinds of sites for a service pistol.",
                    "Recorded %s (%s/%s). Report to the harbor lectern.",
                    "Surveyed %s/%s. Interact with the chest, barrel or lodestone deep inside each site. Complete all reports for a sniper rifle.",
                    "First report received. Pistol and magazine issued.",
                    "Survey complete. Sniper rifle and magazine issued.",
                    "Tower at X %s, Z %s. Use the lodestone inside to repair it.",
                    "Searching for towers. Check the lectern again with an empty hand shortly.", "No tower signal near the harbor. Look inland.");
        };
        builder.add("moon_signal.target.mine", messages.mine);
        builder.add("moon_signal.target.garrison", messages.garrison);
        builder.add("moon_signal.target.lost", messages.lost);
        builder.add("moon_signal.target.purification", messages.purification);
        builder.add("moon_signal.target.vault", messages.vault);
        builder.add("moon_signal.target.abyss", messages.abyss);
        builder.add("moon_signal.target.wreck", messages.wreck);
        builder.add("lunar_survey.start", messages.start);
        builder.add("lunar_survey.recorded", messages.recorded);
        builder.add("lunar_survey.progress", messages.progress);
        builder.add("lunar_survey.paid", messages.paid);
        builder.add("lunar_survey.complete", messages.complete);
        builder.add("lunar_survey.bearing", messages.bearing);
        builder.add("lunar_survey.search", messages.search);
        builder.add("lunar_survey.missing", messages.missing);
    }

    private record Messages(String mine, String garrison, String lost, String purification, String vault,
                            String abyss, String wreck, String start, String recorded, String progress,
                            String paid, String complete, String bearing, String search, String missing) {}
}
