package cc.thonly.reverie_dreams.fabric.datagen.lang;

import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

/** Owns all help text in the four supported locales; syntax comes from Brigadier. */
public final class CommandHelpLang {
    private CommandHelpLang() {}
    public static void add(TranslationBuilder builder, String locale) {
        int language = switch (locale) { case "zh_cn" -> 0; case "zh_tw" -> 1; case "en_us" -> 2; case "ja_jp" -> 3; default -> throw new IllegalArgumentException(locale); };
        add(builder, language, "overview", "命令分类", "指令分類", "Categories", "コマンド分類");
        add(builder, language, "all", "全部命令", "全部指令", "All commands", "すべてのコマンド");
        add(builder, language, "title", "%s · 第 %s/%s 页 · %s 项", "%s · 第 %s/%s 頁 · %s 項", "%s · Page %s/%s · %s entries", "%s · %s/%s ページ · %s 件");
        add(builder, language, "search_title", "搜索：%s", "搜尋：%s", "Search: %s", "検索：%s");
        add(builder, language, "previous", "[上一页] ", "[上一頁] ", "[Previous] ", "[前へ] ");
        add(builder, language, "next", " [下一页]", " [下一頁]", " [Next]", " [次へ]");
        add(builder, language, "home", " [目录] ", " [目錄] ", " [Contents] ", " [目次] ");
        add(builder, language, "browse", "点击查看此分类", "點擊查看此分類", "Click to browse this category", "クリックして分類を表示");
        add(builder, language, "suggest", "点击填入命令；补齐参数后执行", "點擊填入指令；補齊參數後執行", "Click to suggest; fill in arguments before running", "クリックで入力。引数を指定してから実行");
        add(builder, language, "unknown", "找不到可用的帮助分类：%s", "找不到可用的說明分類：%s", "No available help topic: %s", "利用可能なヘルプ分類がありません：%s");
        add(builder, language, "invalid_page", "页码 %s 超出范围；共 %s 页。", "頁碼 %s 超出範圍；共 %s 頁。", "Page %s is out of range; there are %s pages.", "ページ %s は範囲外です。全 %s ページ。");
        add(builder, language, "empty", "没有匹配的可用命令。", "沒有符合的可用指令。", "No matching available commands.", "一致する利用可能なコマンドはありません。");
        add(builder, language, "empty_query", "请输入命令关键词。", "請輸入指令關鍵字。", "Enter a command keyword.", "コマンドの検索語を入力してください。");
        add(builder, language, "hint", "/touhou help <分类> [页码] · 子分类用 . 连接 · all 查看全部 · search \"关键词\" [页码]", "/touhou help <分類> [頁碼] · 子分類用 . 連接 · all 查看全部 · search \"關鍵字\" [頁碼]", "/touhou help <topic> [page] · Join subtopics with . · all lists commands · search \"query\" [page]", "/touhou help <分類> [ページ] · 下位分類は . で接続 · all で一覧 · search \"検索語\" [ページ]");
        add(builder, language, "description.default", "查看命令用法", "查看指令用法", "View command usage", "コマンドの使い方を表示");
        add(builder, language, "description.admin.diagnostics.youkai", "诊断非妖精妖怪的生成表、落点与名额", "診斷非妖精妖怪的生成表、落點與名額", "Inspect non-fairy spawn tables, placement and caps", "妖精以外の出現テーブル・地点・上限を診断");
        add(builder, language, "description.help", "分页浏览、搜索命令帮助", "分頁瀏覽、搜尋指令說明", "Browse and search command help", "コマンドヘルプの閲覧・検索");
        add(builder, language, "description.about", "查看模组信息与鸣谢", "查看模組資訊與鳴謝", "Show mod information and credits", "MOD 情報とクレジットを表示");
        add(builder, language, "description.recipe", "打开配方浏览器", "開啟配方瀏覽器", "Open the recipe browser", "レシピブラウザーを開く");
        add(builder, language, "description.guidebook", "打开幻想乡手册", "開啟幻想鄉手冊", "Open the Gensokyo guidebook", "幻想郷の手引きを開く");
        add(builder, language, "description.settings", "查看或修改个人设置", "查看或修改個人設定", "View or change personal settings", "個人設定の表示・変更");
        add(builder, language, "description.settings.get", "查看指定个人设置", "查看指定個人設定", "Read a personal setting", "個人設定の値を表示");
        add(builder, language, "description.settings.set", "修改指定个人设置", "修改指定個人設定", "Change a personal setting", "個人設定の値を変更");
        add(builder, language, "description.media", "音乐播放设置", "音樂播放設定", "Music playback settings", "音楽再生の設定");
        add(builder, language, "description.media.music.set", "为音乐盒或手持乐器选择曲目；音乐盒通电后播放", "為音樂盒或手持樂器選曲；音樂盒通電後播放", "Select a song for a music block or held instrument; blocks require redstone", "音楽ブロックや手持ち楽器の曲を選択。ブロックはレッドストーンで再生");
        add(builder, language, "description.admin", "管理与诊断工具", "管理與診斷工具", "Administration and diagnostics", "管理・診断ツール");
        add(builder, language, "description.admin.config", "重载模组配置", "重新載入模組設定", "Reload mod configuration", "MOD 設定を再読み込み");
        add(builder, language, "description.admin.media", "管理音乐与视频资源", "管理音樂與影片資源", "Manage music and video resources", "音楽・動画リソースの管理");
        add(builder, language, "description.admin.media.music", "将 MIDI 转换为 NBS；* 批量转换", "將 MIDI 轉換為 NBS；* 批次轉換", "Convert MIDI to NBS; use * for a batch", "MIDI を NBS に変換。* で一括変換");
        add(builder, language, "description.admin.media.video.play", "向指定玩家播放视频，可选音效", "向指定玩家播放影片，可選音效", "Play a video for a player, with optional sound", "指定プレイヤーに動画を再生。効果音は任意");
        add(builder, language, "description.admin.media.video.reload", "重新加载视频资源", "重新載入影片資源", "Reload video resources", "動画リソースを再読み込み");
        add(builder, language, "description.admin.item", "编辑手持物品属性", "編輯手持物品屬性", "Edit properties of the held item", "手持ちアイテムの属性を編集");
        add(builder, language, "description.admin.item.property.food", "为主手物品添加食品属性", "為主手物品新增食品屬性", "Add a food property to the main-hand item", "メインハンドのアイテムに食品属性を追加");
        add(builder, language, "description.admin.item.property.beverage", "为主手物品添加饮品属性", "為主手物品新增飲品屬性", "Add a beverage property to the main-hand item", "メインハンドのアイテムに飲料属性を追加");
        add(builder, language, "description.admin.registry", "查询注册表数据", "查詢登錄表資料", "Inspect registry data", "レジストリデータを調査");
        add(builder, language, "description.admin.registry.entry", "查询注册表条目", "查詢登錄表項目", "Inspect a registry entry", "レジストリ項目を調査");
        add(builder, language, "description.admin.registry.tag", "查询注册表标签", "查詢登錄表標籤", "Inspect a registry tag", "レジストリタグを調査");
        add(builder, language, "description.admin.guidebook", "打开指定命名空间的手册", "開啟指定命名空間的手冊", "Open a guidebook namespace", "指定名前空間の手引きを開く");
        add(builder, language, "description.admin.diagnostics", "解析并检查方块状态", "解析並檢查方塊狀態", "Parse and validate a block state", "ブロック状態を解析・検証");
        add(builder, language, "description.admin.polymer", "预缓存 Polymer 皮肤", "預先快取 Polymer 皮膚", "Pre-cache Polymer skins", "Polymer スキンを事前キャッシュ");
        add(builder, language, "description.danmaku", "弹幕制作与施放工具", "彈幕製作與施放工具", "Danmaku creation and casting tools", "弾幕の制作・発動ツール");
        add(builder, language, "description.danmaku.give.pattern", "获取指定弹幕样式卡", "取得指定彈幕樣式卡", "Give a pattern card", "指定パターンの弾幕カードを取得");
        add(builder, language, "description.danmaku.give.spellcard", "获取指定配置的符卡", "取得指定設定的符卡", "Give a configured spell card", "指定設定のスペルカードを取得");
        add(builder, language, "description.danmaku.cast", "施放指定弹幕样式", "施放指定彈幕樣式", "Cast a danmaku pattern", "指定の弾幕パターンを発動");
        add(builder, language, "description.world", "维度与世界维护", "維度與世界維護", "Dimension and world maintenance", "ディメンション・ワールド管理");
        add(builder, language, "description.world.moon", "传送至月都", "傳送至月都", "Teleport to the Lunar Capital", "月の都へテレポート");
        add(builder, language, "description.world.dream.grid.preview", "预览梦境网格", "預覽夢境網格", "Preview the dream grid", "夢のグリッドをプレビュー");
        add(builder, language, "description.world.dream.grid.repair", "修复梦境网格", "修復夢境網格", "Repair the dream grid", "夢のグリッドを修復");
        add(builder, language, "description.world.gensokyo", "幻想乡地标、聚落与建筑维护", "幻想鄉地標、聚落與建築維護", "Gensokyo landmarks, settlements and structures", "幻想郷のランドマーク・集落・建築の管理");
        add(builder, language, "description.world.gensokyo.teleport", "安全传送至指定地标", "安全傳送至指定地標", "Safely teleport to a landmark", "指定ランドマークへ安全にテレポート");
        add(builder, language, "description.world.gensokyo.pregenerate.start", "预加载地标周边区块，不重置地形", "預先載入地標周邊區塊，不重設地形", "Warm up chunks around a landmark without resetting terrain", "地形をリセットせず周辺チャンクを事前読み込み");
        add(builder, language, "description.world.gensokyo.pregenerate.status", "查看区块预生成进度", "查看區塊預先生成進度", "Show chunk warmup progress", "チャンク事前読み込みの進捗を表示");
        add(builder, language, "description.world.gensokyo.pregenerate.cancel", "取消区块预生成任务", "取消區塊預先生成工作", "Cancel chunk warmup", "チャンク事前読み込みを中止");
        add(builder, language, "description.world.gensokyo.regenerate.confirm", "确认重生成幻想乡维度，执行前请备份", "確認重新生成幻想鄉維度，執行前請備份", "Confirm Gensokyo dimension regeneration; back up first", "幻想郷ディメンションの再生成を確定。事前にバックアップ");
        add(builder, language, "description.world.gensokyo.regenerate.status", "查看维度重生成状态", "查看維度重新生成狀態", "Show dimension regeneration status", "ディメンション再生成の状態を表示");
        add(builder, language, "description.world.gensokyo.regenerate.cancel", "取消维度重生成任务", "取消維度重新生成工作", "Cancel dimension regeneration", "ディメンション再生成を中止");
        add(builder, language, "description.world.gensokyo.structure.status", "查看建筑状态", "查看建築狀態", "Show structure status", "建築の状態を表示");
        add(builder, language, "description.world.gensokyo.structure.preview", "预览建筑更新差异", "預覽建築更新差異", "Preview structure update differences", "建築更新の差分をプレビュー");
        add(builder, language, "description.world.gensokyo.structure.update", "更新建筑并保留玩家改动", "更新建築並保留玩家變更", "Update structures while preserving player edits", "プレイヤーの変更を保持して建築を更新");
        add(builder, language, "description.world.gensokyo.structure.rebuild", "恢复默认建筑；执行前请备份", "恢復預設建築；執行前請備份", "Restore default structures; back up first", "建築を初期状態に復元。事前にバックアップ");
        add(builder, language, "description.world.gensokyo.structure.job.status", "查看建筑任务状态", "查看建築工作狀態", "Show a structure job status", "建築ジョブの状態を表示");
        add(builder, language, "description.world.gensokyo.structure.job.cancel", "取消建筑任务", "取消建築工作", "Cancel a structure job", "建築ジョブを中止");
        add(builder, language, "description.world.gensokyo.structure.job.rollback", "回滚建筑任务", "復原建築工作", "Roll back a structure job", "建築ジョブをロールバック");
        add(builder, language, "description.world.gensokyo.structure.job.resume", "恢复建筑任务", "繼續建築工作", "Resume a structure job", "建築ジョブを再開");
        add(builder, language, "description.world.gensokyo.settlement.install", "安装地标聚落设施", "安裝地標聚落設施", "Install settlement facilities at a landmark", "ランドマークに集落設備を設置");
        add(builder, language, "description.world.gensokyo.settlement.resident", "登记聚落居民或商人及床位", "登記聚落居民或商人與床位", "Enroll a resident or trader, optionally assigning a bed", "住民・商人を登録し、任意でベッドを指定");
        add(builder, language, "description.world.gensokyo.settlement.exchange", "配置聚落交换点", "設定聚落交換點", "Configure a settlement exchange", "集落の交換所を設定");
        add(builder, language, "description.world.gensokyo.settlement.trade", "配置聚落交易", "設定聚落交易", "Configure settlement trading", "集落の取引を設定");
        add(builder, language, "description.world.gensokyo.settlement.haul", "安排聚落物品搬运", "安排聚落物品搬運", "Arrange settlement item hauling", "集落のアイテム運搬を設定");
        add(builder, language, "description.world.gensokyo.settlement.task.visit", "安排居民访问任务", "安排居民造訪工作", "Assign a resident visit task", "住民の訪問タスクを設定");
        add(builder, language, "description.world.gensokyo.settlement.task.cancel", "取消居民任务", "取消居民工作", "Cancel a resident task", "住民のタスクを中止");
        add(builder, language, "description.world.gensokyo.settlement.site.add", "添加聚落站点", "新增聚落站點", "Add a settlement site", "集落の地点を追加");
        add(builder, language, "description.world.gensokyo.settlement.site.connect", "连接聚落站点", "連接聚落站點", "Connect settlement sites", "集落の地点を接続");
        add(builder, language, "description.world.gensokyo.settlement.status", "查看聚落状态", "查看聚落狀態", "Show settlement status", "集落の状態を表示");
        add(builder, language, "description.debug", "开发调试工具", "開發除錯工具", "Development tools", "開発・デバッグツール");
        add(builder, language, "description.debug.loot", "获取装有战利品的箱子", "取得裝有戰利品的箱子", "Give a chest with loot", "戦利品入りのチェストを取得");
        add(builder, language, "description.debug.recipe", "获取带配方材料的工作方块", "取得附配方材料的工作方塊", "Give a workstation with recipe ingredients", "レシピ材料入りの作業ブロックを取得");
        add(builder, language, "description.debug.item", "重置手持物品使用冷却", "重設手持物品使用冷卻", "Reset held item use cooldown", "手持ちアイテムの使用クールダウンをリセット");
        add(builder, language, "description.debug.craftengine", "导出 CraftEngine 配置", "匯出 CraftEngine 設定", "Export CraftEngine configuration", "CraftEngine 設定をエクスポート");
        add(builder, language, "description.debug.test", "检查效果注册引用", "檢查效果登錄參照", "Inspect effect holders", "エフェクトの登録参照を確認");
        add(builder, language, "description.debug.restaurant", "布置餐馆测试场景", "佈置餐館測試場景", "Set up a restaurant test scene", "飲食店のテスト環境を設置");
        add(builder, language, "description.debug.npc.place", "放置 NPC 原型站点", "放置 NPC 原型站點", "Place the prototype NPC station", "NPC プロトタイプ拠点を設置");
        add(builder, language, "description.debug.npc.remove", "移除 NPC 原型站点", "移除 NPC 原型站點", "Remove the prototype NPC station", "NPC プロトタイプ拠点を撤去");
        add(builder, language, "description.challenge", "退出当前原型挑战", "退出目前原型挑戰", "Leave the current prototype challenge", "現在のプロトタイプ挑戦から退出");
    }
    private static void add(TranslationBuilder builder, int language, String key, String zh, String tw, String en, String ja) {
        String text = switch (language) { case 0 -> zh; case 1 -> tw; case 2 -> en; case 3 -> ja; default -> throw new IllegalArgumentException(); };
        builder.add("command.touhou.help." + key, text);
    }
}
