package cc.thonly.reverie_dreams.fabric.datagen.lang;

import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

/** Owns the runtime spawn diagnostic messages in the four supported locales. */
public final class YoukaiSpawnLang {
    private YoukaiSpawnLang() {}
    public static void add(TranslationBuilder builder, String locale) {
        int lang = switch (locale) { case "zh_cn" -> 0; case "zh_tw" -> 1; case "en_us" -> 2; case "ja_jp" -> 3; default -> throw new IllegalArgumentException(locale); };
        add(builder, lang, "unknown", "未知的非妖精生成条目：%s", "未知的非妖精生成項目：%s", "Unknown non-fairy spawn entry: %s", "妖精以外の出現項目が不明です：%s");
        add(builder, lang, "chunk_unloaded", "目标区块未加载；诊断不会加载区块。", "目標區塊未載入；診斷不會載入區塊。", "Target chunk is not loaded; diagnostics do not load chunks.", "対象チャンクは未読込です。診断では読み込みません。");
        add(builder, lang, "table", "%s @ %s：当前实际生成表权重 %s/%s", "%s @ %s：目前實際生成表權重 %s/%s", "%s @ %s: weight in the current spawn table %s/%s", "%s @ %s：現在の出現テーブルの重み %s/%s");
        add(builder, lang, "category", "类别 %s：%s/%s（上次自然生成周期快照：%s）", "類別 %s：%s/%s（上次自然生成週期快照：%s）", "Category %s: %s/%s (last natural spawn cycle: %s)", "分類 %s：%s/%s（直近の自然出現処理：%s）");
        add(builder, lang, "full", "全局名额已满", "全域名額已滿", "global cap full", "全体上限に到達");
        add(builder, lang, "available", "全局尚有名额", "全域尚有名額", "global capacity available", "全体上限に空きあり");
        add(builder, lang, "no_state", "尚无自然生成周期快照，类别名额未知。", "尚無自然生成週期快照，類別名額未知。", "No natural spawn snapshot; category capacity is unknown.", "自然出現処理の記録がなく、分類上限は不明です。");
        add(builder, lang, "local", "64×24×64 范围三族合计 %s/%s；当前判定：%s", "64×24×64 範圍三族合計 %s/%s；目前判定：%s", "Three species within ±64 horizontal/±24 vertical: %s/%s; result: %s", "水平±64・垂直±24の三種合計 %s/%s；判定：%s");
        add(builder, lang, "probe", "使用独立随机源单次探测落点规则：%s；含随机门槛，不代表历史结果。", "以獨立隨機源單次探測落點規則：%s；含隨機門檻，不代表歷史結果。", "One placement probe with an independent RNG: %s; random gates do not reconstruct past results.", "独立乱数による出現地点の単発判定：%s。過去の結果は再現しません。");
        add(builder, lang, "context", "保护区拒绝=%s；自然生物生成开关=%s；最近玩家距离=%s（-1 表示无玩家）", "保護區拒絕=%s；自然生物生成開關=%s；最近玩家距離=%s（-1 表示無玩家）", "Region denies=%s; mob spawning=%s; nearest player=%s blocks (-1: none)", "保護区域による拒否=%s；自然出現=%s；最寄りプレイヤー距離=%s（-1：なし）");
        add(builder, lang, "caveat", "权重为 0 表示当前表中没有条目；权重非零只表示可能抽中。此快照不记录历史抽签；玩家距离、局部类别预算、碰撞及后续原版检查仍可能拒绝。", "權重為 0 表示目前表中沒有項目；非零僅表示可能抽中。此快照不記錄歷史抽籤；玩家距離、局部類別預算、碰撞及後續原版檢查仍可能拒絕。", "Zero weight means absent from this table; nonzero means eligible for selection, not a measured encounter rate. This snapshot has no historical draws. Player distance, local category budgets, collision and later vanilla checks can still reject.", "重み0は項目なし、非0は抽選対象です。遭遇率や過去の抽選結果ではありません。距離・局所分類上限・衝突などで拒否される場合があります。");
        String[] keys = {"allowed", "dimension", "maple_forest", "daytime", "peaceful", "habitat", "surface", "placement", "local_cap", "light"};
        String[][] values = {
                {"落点规则通过", "维度不符", "幻想乡枫林排除", "不在夜间 13000～23000", "和平难度", "栖息地不符", "地面或头部空间不符", "原版落点不合法", "局部人口已满", "亮度不符"},
                {"落點規則通過", "維度不符", "幻想鄉楓林排除", "不在夜間 13000～23000", "和平難度", "棲息地不符", "地面或頭部空間不符", "原版落點不合法", "局部人口已滿", "亮度不符"},
                {"placement rules passed", "wrong dimension", "Gensokyo maple forest excluded", "outside night 13000–23000", "peaceful difficulty", "wrong habitat", "unsuitable surface or headroom", "invalid vanilla placement", "local population cap full", "unsuitable light"},
                {"地点判定に合格", "ディメンション不適合", "幻想郷の楓林は対象外", "夜間13000～23000以外", "ピースフル", "生息地不適合", "地面または頭上の空間が不適合", "バニラの地点判定で拒否", "局所個体数の上限", "明るさ不適合"}
        };
        for (int i = 0; i < keys.length; i++) builder.add("command.touhou.youkai.reason." + keys[i], values[lang][i]);
    }
    private static void add(TranslationBuilder builder, int lang, String key, String... values) {
        builder.add("command.touhou.youkai." + key, values[lang]);
    }
}
