package cc.thonly.reverie_dreams.fabric.datagen.lang;

import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;

/** Player-facing challenge text. Character names, commands and session tokens are supplied at runtime. */
public final class ChallengeLang {
    private final FabricLanguageProvider.TranslationBuilder builder;
    private final String locale;

    private ChallengeLang(FabricLanguageProvider.TranslationBuilder builder, String locale) {
        this.builder = builder;
        this.locale = locale;
    }

    public static void add(FabricLanguageProvider.TranslationBuilder builder, String locale) {
        var messages = new ChallengeLang(builder, locale);
        messages.party();
        messages.combat();
        messages.exit();
        messages.reward();
        messages.arena();
        messages.menu();
        messages.report();
        messages.source();
        messages.counter();
        messages.book();
        messages.roster();
    }

    private void line(String key, String simplified, String traditional, String japanese, String english) {
        builder.add("challenge.reverie_dreams." + key, switch (locale) {
            case "zh_cn" -> simplified;
            case "zh_tw" -> traditional;
            case "ja_jp" -> japanese;
            case "en_us" -> english;
            default -> throw new IllegalArgumentException("Unsupported challenge locale " + locale);
        });
    }

    private void party() {
        line("party.busy", "已有队伍或挑战", "已有隊伍或挑戰",
                "パーティーまたは挑戦に参加中", "Already in a party or challenge");
        line("party.invite", "%1$s 邀你挑战 %2$s · %3$s · 60 秒", "%1$s 邀你挑戰 %2$s · %3$s · 60 秒",
                "%1$s から %2$s 戦への招待 · %3$s · 60 秒", "%1$s invites you to fight %2$s · %3$s · 60s");
        line("party.join", "加入队伍", "加入隊伍",
                "参加する", "Join party");
        line("party.none", "附近无人可邀请", "附近無人可邀請",
                "近くに招待できる仲間がいません", "Nobody nearby to invite");
        line("party.expired", "邀请已失效", "邀請已失效",
                "招待の期限切れ", "Invitation expired");
        line("party.denied", "无法加入队伍", "無法加入隊伍",
                "パーティーに参加できません", "Cannot join this party");
        line("party.leader", "由队长发起挑战", "由隊長發起挑戰",
                "リーダーが挑戦を開始します", "The leader starts the fight");
        line("party.wait", "等待队友加入", "等待隊友加入",
                "仲間の参加を待っています", "Waiting for a teammate");
        line("party.changed", "队伍或难度已变更，请重新组队", "隊伍或難度已變更，請重新組隊",
                "メンバーか難易度が変わりました。再編成してください", "Party or difficulty changed. Regroup to continue");
        line("party.unavailable", "组队挑战准备失败", "組隊挑戰準備失敗",
                "パーティー戦の準備に失敗しました", "Could not start the party challenge");
        line("party.start", "出发", "出發",
                "出発", "Start");
        line("party.disband", "解散", "解散",
                "解散", "Disband");
        line("party.leave", "退队", "退隊",
                "脱退", "Leave party");
        line("party.disbanded", "队伍已解散", "隊伍已解散",
                "パーティーを解散しました", "Party disbanded");
        line("party.left", "已离队", "已離隊",
                "パーティーを抜けました", "Left the party");
        line("party.ended", "组队结束", "組隊結束",
                "募集終了", "Recruitment ended");
    }

    private void combat() {
        line("combat.precise_dash", "精准冲刺  +%s", "精準衝刺  +%s",
                "ジャストダッシュ  +%s", "Perfect dash  +%s");
    }

    private void exit() {
        line("exit.blocked", "隙间受阻", "隙間受阻",
                "スキマが塞がれています", "Gap blocked");
        line("exit.portal", "返程隙间 · %s", "返程隙間 · %s",
                "帰還のスキマ · %s", "Return gap · %s");
        line("exit.now", "返程", "返程",
                "帰還", "Return");
        line("exit.time", "%1$s  ·  %2$s 秒后返程", "%1$s  ·  %2$s 秒後返程",
                "%1$s  ·  帰還まで %2$s 秒", "%1$s  ·  Returning in %2$ss");
        line("exit.retry", "结算重试中", "結算重試中",
                "精算を再試行中", "Retrying settlement");
    }

    private void reward() {
        line("reward.first", "%1$s %2$s 首通！获得 %3$s 个点。", "%1$s %2$s 首通！獲得 %3$s 個點。",
                "%1$s（%2$s）初クリア！点を %3$s 個獲得しました。", "First clear of %1$s on %2$s! You earned %3$s points.");
        line("reward.capture", "无伤收取！额外 3000 分，获得 1 个点。", "無傷收取！額外 3000 分，獲得 1 個點。",
                "ノーダメージで取得！スコア 3000 加算、点を 1 個獲得しました。", "Flawless capture! You earned 3,000 bonus score and 1 point.");
        line("reward.cards", "新收取 %s 张符卡。", "新收取 %s 張符卡。",
                "スペルカードを新たに %s 枚取得しました。", "New spell cards captured: %s.");
        line("reward.view", "查看图鉴", "查看圖鑑",
                "図鑑を見る", "View journal");
        line("reward.stars", "+%1$s ★  共 %2$s ★", "+%1$s ★  共 %2$s ★",
                "+%1$s ★  計 %2$s ★", "+%1$s ★  Total %2$s ★");
    }

    private void arena() {
        line("arena.difficulty", "未知难度", "未知難度",
                "不明な難易度", "Unknown difficulty");
        line("arena.closed", "场地未开放", "場地未開放",
                "会場は閉鎖中です", "Arena closed");
        line("arena.no_preview", "暂无可预览的场地", "暫無可預覽的場地",
                "プレビューできる会場がありません", "No arena to preview");
        line("arena.admin", "需要管理员权限", "需要管理員權限",
                "管理者権限が必要です", "Admin permissions required");
        line("arena.unavailable", "场地不可用", "場地無法使用",
                "会場を利用できません", "Arena unavailable");
        line("arena.busy", "挑战或返程中", "挑戰或返程中",
                "挑戦中または帰還中", "Challenge or return in progress");
        line("arena.ground", "站稳后再挑战", "站穩後再挑戰",
                "安全な足場から挑戦してください", "Start from solid ground");
        line("arena.full", "场地已满", "場地已滿",
                "会場は満員です", "All arenas occupied");
        line("arena.cancel", "取消", "取消",
                "取消", "Cancel");
        line("arena.preparing", "准备中 · %s", "準備中 · %s",
                "準備中 · %s", "Preparing · %s");
        line("arena.generic", "场地", "場地",
                "会場", "the arena");
        line("arena.load", "场地加载失败", "場地載入失敗",
                "会場の読み込み失敗", "Arena load failed");
        line("arena.progress", "场地准备 %s%%", "場地準備 %s%%",
                "会場準備 %s%%", "Preparing arena %s%%");
        line("arena.template", "场地准备失败", "場地準備失敗",
                "会場の準備失敗", "Arena preparation failed");
        line("arena.cancelled", "已取消准备", "已取消準備",
                "準備を中止しました", "Preparation cancelled");
        line("arena.admin_preview", "预览需要管理员权限", "預覽需要管理員權限",
                "プレビューには管理者権限が必要です", "Preview requires admin permissions");
        line("arena.spawn", "入场点受阻", "入場點受阻",
                "開始地点が塞がれています", "Entry point blocked");
        line("arena.ready", "%s · 就绪", "%s · 就緒",
                "%s · 準備完了", "%s · Ready");
        line("arena.open", "打开挑战", "開啟挑戰",
                "挑戦を開く", "Open challenge");
        line("arena.team_spawn", "队伍入场点不足", "隊伍入場點不足",
                "パーティーの開始地点が不足しています", "Not enough party spawn points");
        line("arena.return_failed", "返程位置保存失败", "返程位置儲存失敗",
                "帰還地点の保存失敗", "Could not save the return point");
        line("arena.boundary", "结界边缘", "結界邊緣",
                "結界の端", "Arena boundary");
        line("arena.weapon", "背包已满，武器留在入场点", "背包已滿，武器留在入場點",
                "持ち物がいっぱいです。武器は開始地点にあります", "Inventory full. Weapon at entry point");
        line("arena.preview", "场地预览 · 10 分钟", "場地預覽 · 10 分鐘",
                "会場プレビュー · 10 分", "Arena preview · 10 min");
        line("arena.duel", "%3$s · %2$s · %1$s 管血", "%3$s · %2$s · %1$s 條血",
                "%3$s · %2$s · ゲージ %1$s 本", "%3$s · %2$s · %1$s bars");
        line("arena.arm", "装备弹幕武器", "裝備彈幕武器",
                "弾幕武器を装備してください", "Equip a danmaku weapon");
        line("arena.training", "10 秒内用 Alt + 左键锁定，保持三轮", "10 秒內用 Alt + 左鍵鎖定，保持三輪",
                "10 秒以内に Alt + 左クリックでロックし、3 波しのぐ", "Alt + left click within 10s · Stay locked for 3 waves");
        line("arena.defeat", "限时击破标靶", "限時擊破標靶",
                "時間内に標的を撃破", "Break the target before time runs out");
        line("arena.survive", "坚持到倒计时结束", "堅持到倒數結束",
                "時間切れまで耐えよう", "Survive until time runs out");
        line("arena.leave", "退出", "退出",
                "退出", "Leave");
        line("arena.phantom", "符卡幻影", "符卡幻影",
                "スペルの幻影", "Spell phantom");
        line("arena.target", "练习标靶", "練習標靶",
                "練習標的", "Practice target");
    }

    private void menu() {
        line("menu.choose", "你想做什么？", "你想做什麼？",
                "何をしますか？", "What would you like to do?");
        line("menu.talk", "交谈", "交談",
                "話す", "Talk");
        line("menu.talk_hint", "聊几句", "聊幾句",
                "少しおしゃべりする", "Have a chat");
        line("menu.challenge", "挑战", "挑戰",
                "挑戦", "Challenge");
        line("menu.challenge_hint", "单人 / 组队", "單人 / 組隊",
                "ソロ / パーティー", "Solo / Party");
        line("menu.close", "告辞", "告辭",
                "別れる", "Goodbye");
        line("menu.close_hint", "结束对话", "結束對話",
                "会話を終える", "End the conversation");
        line("menu.solo", "单人挑战", "單人挑戰",
                "ソロ挑戦", "Solo challenge");
        line("menu.solo_hint", "%1$s 管血 · %2$s HP", "%1$s 條血 · %2$s HP",
                "ゲージ %1$s 本 · %2$s HP", "%1$s bars · %2$s HP");
        line("menu.party", "组队挑战", "組隊挑戰",
                "パーティー挑戦", "Party challenge");
        line("menu.party_hint", "2～%s 人 · 邀请范围 12 格", "2～%s 人 · 邀請範圍 12 格",
                "2～%s 人 · 招待範囲 12 ブロック", "2–%s players · 12-block invite range");
        line("menu.sisters", "组合战", "組合戰",
                "三姉妹戦", "Trio");
        line("menu.individual", "个人战", "個人戰",
                "個別戦", "Individual");
        line("menu.back", "返回", "返回",
                "戻る", "Back");
        line("menu.back_hint", "返回对话", "返回對話",
                "会話に戻る", "Return to the conversation");
        line("menu.ended", "对话已结束", "對話已結束",
                "会話終了", "Conversation ended");
        line("menu.reselect", "难度已变更，请重新选择", "難度已變更，請重新選擇",
                "難易度変更。選び直してください", "Difficulty changed. Choose again");
        line("menu.read_failed", "收藏读取失败", "收藏讀取失敗",
                "コレクション読み込み失敗", "Could not load collection");
        line("menu.title", "角色挑战   ·   %s ★", "角色挑戰   ·   %s ★",
                "キャラクター挑戦   ·   %s ★", "Character challenges   ·   %s ★");
        line("menu.confirm", "难度已变更，请再次确认", "難度已變更，請再次確認",
                "難易度変更。もう一度確認してください", "Difficulty changed. Confirm again");
        line("menu.recent", "最近战报", "最近戰報",
                "最近の戦績", "Recent battles");
        line("menu.leave", "退出挑战", "退出挑戰",
                "挑戦をやめる", "Leave challenge");
        line("menu.collection", "角色收藏  %1$s / %2$s", "角色收藏  %1$s / %2$s",
                "キャラクター図鑑  %1$s / %2$s", "Character collection  %1$s / %2$s");
        line("menu.clears", "已击破 %1$s / %2$s", "已擊破 %1$s / %2$s",
                "撃破済み %1$s / %2$s", "Defeated %1$s / %2$s");
        line("menu.gold_count", "无伤金印 %1$s / %2$s", "無傷金印 %1$s / %2$s",
                "無傷金印 %1$s / %2$s", "Flawless seals %1$s / %2$s");
        line("menu.gold", "无伤金印", "無傷金印",
                "無傷金印", "Flawless seal");
        line("menu.first", "首通印", "首通印",
                "初クリア印", "First clear seal");
        line("menu.uncleared", "未击破", "未擊破",
                "未撃破", "Undefeated");
        line("menu.previous", "上一页", "上一頁",
                "前のページ", "Previous page");
        line("menu.next", "下一页", "下一頁",
                "次のページ", "Next page");
        line("menu.counter", "破招 · %s", "破招 · %s",
                "カウンター · %s", "Counter · %s");
        line("menu.world", "世界难度 · %s", "世界難度 · %s",
                "ワールド難易度 · %s", "World difficulty · %s");
        line("menu.wins", "胜 %1$s / %2$s   无伤 %3$s", "勝 %1$s / %2$s   無傷 %3$s",
                "勝利 %1$s / %2$s   無傷 %3$s", "Wins %1$s / %2$s   Flawless %3$s");
        line("menu.phase", "%1$s  %2$s HP  %3$s 秒", "%1$s  %2$s HP  %3$s 秒",
                "%1$s  %2$s HP  %3$s 秒", "%1$s  %2$s HP  %3$s s");
        line("menu.dps", "限时全击破 · %s DPS", "限時全擊破 · %s DPS",
                "全ゲージ撃破 · %s DPS", "Clear every bar · %s DPS");
        line("menu.solo_stats", "单人 · %1$s 管血 · %2$s HP", "單人 · %1$s 條血 · %2$s HP",
                "ソロ · ゲージ %1$s 本 · %2$s HP", "Solo · %1$s health bars · %2$s HP");
        line("menu.no_win", "还未击破", "尚未擊破",
                "まだ撃破していません", "No clears yet");
        line("menu.best", "最快 %1$s 秒   最高分 %2$s", "最快 %1$s 秒   最高分 %2$s",
                "最速 %1$s 秒   最高得点 %2$s", "Best time %1$s s   High score %2$s");
        line("menu.captures", "收取 %1$s 种符卡，共 %2$s 次", "收取 %1$s 種符卡，共 %2$s 次",
                "取得したスペルカード %1$s 種、計 %2$s 回", "%1$s unique spell cards, %2$s captures");
        line("menu.actual", "实战 %s DPS", "實戰 %s DPS",
                "実戦 %s DPS", "Combat DPS %s");
        line("menu.record", "战绩 · %s", "戰績 · %s",
                "戦績 · %s", "Record · %s");
        line("menu.rewards", "奖励预览", "獎勵預覽",
                "報酬一覧", "Reward preview");
        line("menu.has_first", "已获首通印", "已獲首通印",
                "初クリア印取得済み", "First clear seal earned");
        line("menu.earn_first", "首次击破  +%s ★  首通印", "首次擊破  +%s ★  首通印",
                "初撃破  +%s ★  初クリア印", "First clear  +%s ★  First clear seal");
        line("menu.has_gold", "已获无伤金印", "已獲無傷金印",
                "無傷金印取得済み", "Flawless seal earned");
        line("menu.earn_gold", "首次无伤且不使用 Bomb  +1 ★  金印", "首次無傷且不使用 Bomb  +1 ★  金印",
                "初ノーダメージ・ノーボム  +1 ★  金印", "First clear without damage or bombs  +1 ★  Gold seal");
        line("menu.eligible", "生存 / 冒险 · 关闭飞行与无敌", "生存 / 冒險 · 關閉飛行與無敵",
                "サバイバル / アドベンチャー · 飛行・無敵なし", "Survival / Adventure · No flight or invulnerability");
        line("menu.preview", "预览 · %s", "預覽 · %s",
                "プレビュー · %s", "Preview · %s");
        line("menu.area", "范围 · %1$s × %2$s 格", "範圍 · %1$s × %2$s 格",
                "範囲 · %1$s × %2$s ブロック", "Area · %1$s × %2$s blocks");
        line("menu.start", "发起挑战 · %1$s  /  %2$s", "發起挑戰 · %1$s  /  %2$s",
                "挑戦開始 · %1$s  /  %2$s", "Challenge · %1$s  /  %2$s");
        line("menu.site", "场地 · %s", "場地 · %s",
                "会場 · %s", "Arena · %s");
        line("menu.weapons", "弹幕锁定 · Alt + 左键", "彈幕鎖定 · Alt + 左鍵",
                "弾幕ロック · Alt + 左クリック", "Lock on · Alt + left click");
        line("menu.party_size", "组队挑战 · 2～%s 人", "組隊挑戰 · 2～%s 人",
                "パーティー挑戦 · 2～%s 人", "Party challenge · 2–%s players");
        line("menu.invite", "邀请范围 12 格 · 60 秒", "邀請範圍 12 格 · 60 秒",
                "招待範囲 12 ブロック · 60 秒", "Invite range 12 blocks · 60s");
        line("menu.scaling", "血量 · 2 人 ×1.8　3 人 ×2.6　4 人 ×3", "血量 · 2 人 ×1.8　3 人 ×2.6　4 人 ×3",
                "体力 · 2 人 ×1.8　3 人 ×2.6　4 人 ×3", "HP · 2P ×1.8　3P ×2.6　4P ×3");
        line("menu.depart", "共同击破 · 独立计分", "共同擊破 · 獨立計分",
                "共同撃破 · 個別スコア", "Shared fight · Individual scores");
        line("menu.warmup", "预加载场地", "預載場地",
                "会場を事前読み込み", "Preload arena");
        line("menu.stay", "准备范围 · 8 格", "準備範圍 · 8 格",
                "準備範囲 · 8 ブロック", "Stay within 8 blocks");
        line("menu.all", "所有角色", "所有角色",
                "全キャラクター", "All characters");
    }

    private void report() {
        line("report.none", "未找到战报", "找不到戰報",
                "戦績が見つかりません", "Report not found");
        line("report.label", "挑战 · %1$s · 破招 %2$s", "挑戰 · %1$s · 破招 %2$s",
                "挑戦 · %1$s · 攻略 %2$s 回", "Challenge · %1$s · Counters %2$s");
        line("report.live", "进行中", "進行中",
                "進行中", "In progress");
        line("report.missing", "未找到战报 · 共 %s 场", "找不到戰報 · 共 %s 場",
                "戦績が見つかりません · 全 %s 戦", "Report not found · %s recorded");
        line("report.recent", "最近第 %1$s 场 · %2$s", "最近第 %1$s 場 · %2$s",
                "直近 %1$s 戦目 · %2$s", "Recent battle #%1$s · %2$s");
        line("report.read_failed", "战报读取失败", "戰報讀取失敗",
                "戦績の読み込み失敗", "Could not load report");
        line("report.empty", "暂无战报", "暫無戰報",
                "戦績なし", "No reports yet");
        line("report.overview", "最近 %s 场", "最近 %s 場",
                "直近 %s 戦", "Last %s fights");
        line("report.pending", "暂无结算", "暫無結算",
                "終了した戦闘なし", "No completed battles");
        line("report.rate", "%1$s 胜 / %2$s 场（%3$s%%）", "%1$s 勝 / %2$s 場（%3$s%%）",
                "%2$s 戦中 %1$s 勝（%3$s%%）", "%1$s wins / %2$s battles (%3$s%%)");
        line("report.time", "通关中位 %1$s 秒  最快 %2$s 秒", "通關中位 %1$s 秒  最快 %2$s 秒",
                "クリア時間の中央値 %1$s 秒  最速 %2$s 秒", "Median clear %1$s s  Best %2$s s");
        line("report.unfinished", "未结算 %s", "未結算 %s",
                "未決着 %s", "Unfinished %s");
        line("report.win", "胜利", "勝利",
                "勝利", "Victory");
        line("report.loss", "战败", "戰敗",
                "敗北", "Defeat");
        line("report.timeout", "超时", "超時",
                "時間切れ", "Time out");
        line("report.exit", "退出", "退出",
                "退出", "Left");
        line("report.disconnect", "断线", "斷線",
                "切断", "Disconnected");
        line("report.interrupted", "中断", "中斷",
                "中断", "Interrupted");
        line("report.line", "%1$s 秒  输出 %2$s  承伤 %3$s  DPS %4$s", "%1$s 秒  輸出 %2$s  承傷 %3$s  DPS %4$s",
                "%1$s 秒  与ダメージ %2$s  被ダメージ %3$s  DPS %4$s", "%1$s s  Damage dealt %2$s  Taken %3$s  DPS %4$s");
        line("report.counters", "破招 %s", "破招 %s",
                "攻略 %s 回", "Counters %s");
        line("report.no_details", "暂无明细", "暫無明細",
                "詳細なし", "No details available");
        line("report.combat", "战斗 %s", "戰鬥 %s",
                "戦闘 %s", "Combat %s");
        line("report.gear", "入场 %1$s HP  护甲 %2$s  韧性 %3$s", "入場 %1$s HP  護甲 %2$s  韌性 %3$s",
                "入場時 %1$s HP  防御力 %2$s  防具強度 %3$s", "Starting HP %1$s  Armor %2$s  Toughness %3$s");
        line("report.control", "阶段控制平均 %1$s μs / 峰值 %2$s μs", "階段控制平均 %1$s μs / 峰值 %2$s μs",
                "段階制御 平均 %1$s μs / 最大 %2$s μs", "Phase control average %1$s μs / peak %2$s μs");
        line("report.mspt", "全服采样 %s ms/tick", "全服取樣 %s ms/tick",
                "サーバー計測値 %s ms/tick", "Server sample %s ms/tick");
        line("report.hits", "输出 %1$s 次（生命 %2$s / 吸收 %3$s）  受击 %4$s 次（生命 %5$s / 吸收 %6$s）", "輸出 %1$s 次（生命 %2$s / 吸收 %3$s）  受擊 %4$s 次（生命 %5$s / 吸收 %6$s）",
                "命中 %1$s 回（体力 %2$s / 吸収 %3$s）  被弾 %4$s 回（体力 %5$s / 吸収 %6$s）", "Hits dealt %1$s (health %2$s / absorption %3$s)  Hits taken %4$s (health %5$s / absorption %6$s)");
        line("report.actions", "擦弹 %1$s  冲刺 %2$s  精准 %3$s  Bomb %4$s  总用时 %5$s 秒", "擦彈 %1$s  衝刺 %2$s  精準 %3$s  Bomb %4$s  總用時 %5$s 秒",
                "グレイズ %1$s  ダッシュ %2$s  ジャスト %3$s  ボム %4$s  合計 %5$s 秒", "Grazes %1$s  Dashes %2$s  Perfect %3$s  Bombs %4$s  Total %5$s s");
        line("report.dealt", "输出来源", "輸出來源",
                "与ダメージ内訳", "Damage dealt by source");
        line("report.taken", "承伤来源", "承傷來源",
                "被ダメージ内訳", "Damage taken by source");
        line("report.score", "符卡得分 %1$s  已通过 %2$s 阶段", "符卡得分 %1$s  已通過 %2$s 階段",
                "スペルスコア %1$s  クリア済み %2$s 段階", "Spell score %1$s  Phases cleared %2$s");
        line("report.projectiles", "转场 %1$s 秒  弹量 %2$s  峰值 %3$s  平均 %4$s 发/秒", "轉場 %1$s 秒  彈量 %2$s  峰值 %3$s  平均 %4$s 發/秒",
                "移行 %1$s 秒  弾数 %2$s  最大 %3$s  平均 %4$s 発/秒", "Transitions %1$s s  Bullets %2$s  Peak %3$s  Average %4$s/s");
        line("report.spell", "符卡", "符卡",
                "スペルカード", "Spell card");
        line("report.normal", "非符", "非符",
                "通常攻撃", "Non-spell");
        line("report.phase", "阶段", "階段",
                "段階", "Phase");
        line("report.captured", "收取", "收取",
                "取得", "Captured");
        line("report.cleared", "击破", "擊破",
                "撃破", "Cleared");
        line("report.detail", "需 %1$s  剩 %2$ss  峰值 %3$s", "需 %1$s  剩 %2$ss  峰值 %3$s",
                "必要 %1$s  残り %2$s 秒  最大 %3$s", "Required %1$s  Remaining %2$s s  Peak %3$s");
    }

    private void source() {
        line("source.bullet", "普通弹", "普通彈",
                "通常弾", "Standard bullets");
        line("source.piercing", "穿甲弹", "穿甲彈",
                "徹甲弾", "Piercing bullets");
        line("source.lunar", "月面枪械", "月面槍械",
                "月の銃器", "Lunar firearms");
        line("source.laser", "激光", "雷射",
                "レーザー", "Lasers");
        line("source.melee", "近战", "近戰",
                "近接攻撃", "Melee");
        line("source.other", "其他", "其他",
                "その他", "Other");
    }

    private void counter() {
        line("counter.break", "击破发光分身", "擊破發光分身",
                "光る分身を倒す", "Defeat the glowing decoy");
        line("counter.cross", "越过场地中线", "越過場地中線",
                "会場の中央線を越える", "Cross the center line");
        line("counter.flee", "离开原位两格", "離開原位兩格",
                "元の位置から 2 ブロック離れる", "Move two blocks from your starting point");
        line("counter.focus", "低速移动一格", "低速移動一格",
                "低速で 1 ブロック移動する", "Move one block in focus mode");
        line("counter.rest", "停射半秒", "停射半秒",
                "半秒間射撃を止める", "Stop shooting for half a second");
        line("counter.turn", "折返一次", "折返一次",
                "一度折り返す", "Reverse direction once");
        line("counter.approach", "靠近本体四格内", "靠近本體四格內",
                "本体の 4 ブロック以内に近づく", "Get within four blocks of the real opponent");
        line("counter.escape", "退至五格外", "退至五格外",
                "5 ブロック以上離れる", "Retreat beyond five blocks");
        line("counter.shift", "横移两格", "橫移兩格",
                "横に 2 ブロック移動する", "Move sideways two blocks");
        line("counter.center", "回到中线附近", "回到中線附近",
                "中央線付近に戻る", "Return near the center line");
        line("counter.dodge", "擦弹或冲刺", "擦彈或衝刺",
                "グレイズかダッシュをする", "Graze or dash");
        line("counter.hit", "命中本体", "命中本體",
                "本体に攻撃を当てる", "Hit the real opponent");
        line("counter.hold", "坚守脚下半秒", "堅守腳下半秒",
                "半秒間その場にとどまる", "Hold still for half a second");
        line("counter.right", "越过中线到右侧", "越過中線到右側",
                "中央線を越えて右へ", "Cross the center line to the right");
        line("counter.left", "越过中线到左侧", "越過中線到左側",
                "中央線を越えて左へ", "Cross the center line to the left");
        line("counter.success", "破招  ·  弹幕消散", "破招  ·  彈幕消散",
                "攻略成功  ·  弾幕消去", "Countered  ·  Bullets cleared");
    }

    private void book() {
        line("book.args", "参数有误", "參數有誤",
                "引数が正しくありません", "Invalid arguments");
        line("book.site", "挑战场地 · %s", "挑戰場地 · %s",
                "挑戦会場 · %s", "Challenge arena · %s");
        line("book.open", "打开挑战菜单", "開啟挑戰選單",
                "挑戦メニューを開く", "Open challenge menu");
        line("book.preview", "预览", "預覽",
                "プレビュー", "Preview");
        line("book.error", "图鉴读取失败", "圖鑑讀取失敗",
                "図鑑の読み込み失敗", "Could not load journal");
        line("book.unknown", "未知角色", "未知角色",
                "不明なキャラクター", "Unknown character");
        line("book.list", "名单", "名單",
                "一覧", "Roster");
        line("book.pages", "共 %s 页。", "共 %s 頁。",
                "全 %s ページです。", "Total pages: %s.");
        line("book.balance", "个人平衡报告", "個人平衡報告",
                "個人バランスレポート", "Personal balance report");
        line("book.title", "击破图鉴", "擊破圖鑑",
                "撃破図鑑", "Clear journal");
        line("book.progress", "%1$s  %2$s/%3$s  角色×难度已通关 %4$s/%5$s", "%1$s  %2$s/%3$s  角色×難度已通關 %4$s/%5$s",
                "%1$s  %2$s/%3$s  キャラクター×難易度クリア %4$s/%5$s", "%1$s  %2$s/%3$s  Character and difficulty clears %4$s/%5$s");
        line("book.empty", "暂无战绩", "暫無戰績",
                "戦績なし", "No results yet");
        line("book.no_win", "未通关", "未通關",
                "未クリア", "Not cleared");
        line("book.fastest", "最快 %ss", "最快 %ss",
                "最速 %s 秒", "Fastest %s s");
        line("book.row", "%1$s  最高 %2$s 分  收取 %3$s 种", "%1$s  最高 %2$s 分  收取 %3$s 種",
                "%1$s  最高 %2$s 点  取得 %3$s 種", "%1$s  High score %2$s  Unique captures %3$s");
        line("book.detail", "详情", "詳情",
                "詳細", "Details");
        line("book.analysis", "分析", "分析",
                "分析", "Analysis");
        line("book.report", "实战报告", "實戰報告",
                "実戦レポート", "Battle report");
        line("book.stats", "%1$s/%2$s 胜 %3$s%%  无伤无 Bomb %4$s%%  DPS %5$s  峰值 %6$s  收取 %7$s 次", "%1$s/%2$s 勝 %3$s%%  無傷無 Bomb %4$s%%  DPS %5$s  峰值 %6$s  收取 %7$s 次",
                "%1$s/%2$s 勝 %3$s%%  無傷・ノーボム %4$s%%  DPS %5$s  最大 %6$s  取得 %7$s 回", "%1$s/%2$s wins %3$s%%  No hits or bombs %4$s%%  DPS %5$s  Peak %6$s  Captures %7$s");
        line("book.average", "平均 %ss", "平均 %ss",
                "平均 %s 秒", "Average %s s");
        line("book.defeats", "败因(阶段 D战败 T超时) %s", "敗因(階段 D戰敗 T超時) %s",
                "敗因（段階 D 敗北 T 時間切れ）%s", "Defeats by phase (D loss, T timeout) %s");
    }

    private void roster() {
        line("roster.pages", "角色名单共 %s 页。", "角色名單共 %s 頁。",
                "キャラクター一覧は全 %s ページです。", "Roster pages: %s.");
        line("roster.title", "角色挑战 · %1$s/%2$s", "角色挑戰 · %1$s/%2$s",
                "キャラクター戦 · %1$s/%2$s", "Character battles · %1$s/%2$s");
        line("roster.bars", "%1$s管  %2$s", "%1$s條  %2$s",
                "ゲージ %1$s 本  %2$s", "%1$s health bars  %2$s");
        line("roster.difficulty", "难度", "難度",
                "難易度", "Difficulty");
    }
}
