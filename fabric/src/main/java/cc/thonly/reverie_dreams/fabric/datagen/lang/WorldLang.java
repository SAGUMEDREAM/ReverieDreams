package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.world.RDBuiltInGameRules;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinBiomes;
import cc.thonly.reverie_dreams.world.gen.biome.MapleForestRegion;
import cc.thonly.reverie_dreams.world.gensokyo.bamboo.BambooForestBootstrap;
import cc.thonly.reverie_dreams.world.moon.MoonBiomes;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;
import net.minecraft.util.Util;

public interface  WorldLang {
    static void add(TranslationBuilder builder) {
        addPreset(builder, "zh_cn");
        builder.add(Util.makeDescriptionId("biome", RDBuiltinBiomes.DREAM.identifier()), "梦境");
        builder.add(Util.makeDescriptionId("biome", RDBuiltinBiomes.NIGHTMARE.identifier()), "黯梦");
        builder.add(Util.makeDescriptionId("biome", MapleForestRegion.MAPLE_FOREST.identifier()), "枫树森林");
        builder.add(Util.makeDescriptionId("biome", RDBuiltinBiomes.GENSOKYO_PLAINS.identifier()), "幻想乡平原");
        builder.add("biome.reverie_dreams.gensokyo_forest", "幻想乡森林");
        builder.add("biome.reverie_dreams.gensokyo_jungle", "幻想乡丛林");
        builder.add("biome.reverie_dreams.gensokyo_birch_forest", "幻想乡白桦林");
        builder.add("biome.reverie_dreams.gensokyo_taiga", "幻想乡针叶林");
        builder.add("biome.reverie_dreams.gensokyo_cherry_grove", "幻想乡樱花林");
        builder.add("biome.reverie_dreams.gensokyo_dark_forest", "幻想乡黑森林");
        builder.add("biome.reverie_dreams.gensokyo_magic_forest", "魔法森林");
        builder.add(Util.makeDescriptionId("biome", RDBuiltinBiomes.MAGIC_FOREST.identifier()), "主世界魔法森林");
        builder.add("biome.reverie_dreams.gensokyo_maple_forest", "幻想乡枫树林");
        builder.add(Util.makeDescriptionId("biome", RDBuiltinBiomes.THE_MOON.identifier()), "月面高地");
        builder.add(Util.makeDescriptionId("biome", MoonBiomes.BASALT_MARE.identifier()), "玄武月海");
        builder.add(Util.makeDescriptionId("biome", MoonBiomes.SHADOW_ICE_CRATER.identifier()), "阴影冰坑");
        builder.add(Util.makeDescriptionId("biome", RDBuiltinBiomes.MOON_SEA.identifier()), "月海境界");
        builder.add(Util.makeDescriptionId("biome", RDBuiltinBiomes.GENSOKYO_PHANTOM_MEADOW.identifier()),"幻草原");
        builder.add(Util.makeDescriptionId("biome", RDBuiltinBiomes.GENSOKYO_MUENZUKA.identifier()),"无缘塚");
        builder.add(Util.makeDescriptionId("biome", RDBuiltinBiomes.GENSOKYO_GARDEN_OF_THE_SUN.identifier()),"太阳花田");
        builder.add(Util.makeDescriptionId("biome", BambooForestBootstrap.BIOME.identifier()),"迷途竹林");
    }

    private static String text(String locale, String cn, String tw, String jp, String en) {
        return switch (locale) {
            case "zh_tw" -> tw;
            case "ja_jp" -> jp;
            case "en_us" -> en;
            default -> cn;
        };
    }

    /** These UI translations are declared here for all four locales. */
    public static boolean overridesCatalog(String key) {
        return switch (key) {
            case "reverie_dreams.settings.client",
                 "reverie_dreams.settings.client.scope",
                 "reverie_dreams.settings.client.audio",
                 "reverie_dreams.settings.client.rendering",
                 "reverie_dreams.fumo.audio.title",
                 "reverie_dreams.radio.disabled_hint" -> true;
            default -> false;
        };
    }

    static void addPreset(TranslationBuilder builder, String locale) {
        builder.add("castle_storm.reverie_dreams.trail", text(locale,
                "辉针城 · 沿东面林间小径寻找逆风", "輝針城 · 沿東面林間小徑尋找逆風",
                "輝針城へ · 東の林道を進み、逆巻く風を探そう", "Shining Needle Castle · Follow the eastern trail to the updraft"));
        builder.add("castle_storm.reverie_dreams.enter", text(locale,
                "走进风眼，乘风前往辉针城", "走進風眼，乘風前往輝針城",
                "風の目に入って輝針城へ", "Step into the eye of the storm to ride to Shining Needle Castle"));
        builder.add("castle_storm.reverie_dreams.return", text(locale,
                "在光环中央潜行，乘风返回林间", "在光環中央潛行，乘風返回林間",
                "光の輪の中心でスニークして森へ戻る", "Sneak in the ring of light to ride back to the forest"));
        builder.add("castle_storm.reverie_dreams.flying", text(locale,
                "长按潜行可离开风道，缓缓飘落", "長按潛行可離開風道，緩緩飄落",
                "スニーク長押しで風から離れ、ゆっくり降りる", "Hold sneak to leave the current and drift down"));
        builder.add("castle_storm.reverie_dreams.drift", text(locale,
                "风势渐缓，正在缓降", "風勢漸緩，正在緩降",
                "風が弱まり、ゆっくり降下中", "The wind eases. You drift gently down."));
        builder.add("reverie_dreams.tengu.role.guard", text(locale, "聚落警卫", "聚落警衛", "集落の警備員", "Settlement guard"));
        builder.add("reverie_dreams.tengu.standing", text(locale, "天狗聚落关系：%s", "天狗聚落關係：%s", "天狗の集落との関係：%s", "Tengu settlement standing: %s"));
        builder.add("reverie_dreams.tengu.refused", text(locale, "聚落仍在警戒，或你与天狗关系不佳，暂不接待。", "聚落仍在警戒，或你與天狗關係不佳，暫不接待。", "警戒中、または信頼が低いため、今は応対できません。", "Service unavailable while you are under alert or distrusted by the settlement."));
        builder.add("reverie_dreams.tengu.talk.social", text(locale, "忙完了，一起聊聊今天山里的见闻吧。", "忙完了，一起聊聊今天山裡的見聞吧。", "一息ついて、今日の山の出来事でも話しましょう。", "A moment's rest. What happened around the mountain today?"));
        builder.add("reverie_dreams.tengu.role.tavern", text(locale, "酒馆店主", "酒館店主", "酒場の店主", "Tavern keeper"));
        builder.add("reverie_dreams.tengu.role.reporter", text(locale, "报社记者", "報社記者", "新聞記者", "Reporter"));
        builder.add("reverie_dreams.tengu.role.shopkeeper", text(locale, "聚落商贩", "聚落商販", "集落の商人", "Shopkeeper"));
        builder.add("reverie_dreams.tengu.role.resident", text(locale, "聚落居民", "聚落居民", "集落の住民", "Resident"));
        builder.add("reverie_dreams.tengu.talk.guard", text(locale, "我在这里值勤，请沿街道通行。", "我在這裡值勤，請沿街道通行。", "ここで見張りをしています。道に沿って進んでください。", "I'm on duty here. Please keep to the streets."));
        builder.add("reverie_dreams.tengu.talk.tavern", text(locale, "赶路辛苦了，营业时来喝一杯天狗踊吧。", "趕路辛苦了，營業時來喝一杯天狗踊吧。", "旅のお疲れに、開店中は天狗踊を一杯どうぞ。", "Long journey? Stop by for a Tengu Dance sake during opening hours."));
        builder.add("reverie_dreams.tengu.talk.reporter", text(locale, "我正沿街采访。有什么山下的新鲜事吗？来，拍张照片！", "我正沿街採訪。有什麼山下的新鮮事嗎？來，拍張照片！", "街で取材中です。山の外のニュースは？一枚撮りましょう！", "I'm reporting around town. Any news from below the mountain? Let's take a photo!"));
        builder.add("reverie_dreams.tengu.talk.shopkeeper", text(locale, "纸张已经备好了，开店后欢迎来看看。", "紙張已經備好了，開店後歡迎來看看。", "紙は用意できています。開店したらどうぞ。", "The paper is ready. Come browse when the shop opens."));
        builder.add("reverie_dreams.tengu.talk.resident", text(locale, "我就住在附近。白天出来走走，天黑便回家。", "我就住在附近。白天出來走走，天黑便回家。", "この近くに住んでいます。昼は散歩して、夜には家へ帰ります。", "I live nearby. A walk in the daytime, then home for the night."));
        builder.add("reverie_dreams.settings.music",
                text(locale, "NPC 音乐", "NPC 音樂", "NPC の音楽", "NPC music"));
        builder.add("reverie_dreams.settings.combat",
                text(locale, "NPC 战斗", "NPC 戰鬥", "NPC の戦闘", "NPC combat"));
        builder.add("reverie_dreams.settings.spawning",
                text(locale, "生物生成", "生物生成", "モブの出現", "Mob spawning"));
        builder.add("reverie_dreams.settings.farming",
                text(locale, "养殖与采集", "養殖與採集", "飼育と採集", "Farming & gathering"));
        builder.add("reverie_dreams.settings.restaurant",
                text(locale, "餐厅经营", "餐廳經營", "飲食店の経営", "Restaurant"));
        builder.add("reverie_dreams.settings.guide.scope",
                text(locale, "看看每条规则有什么用，默认值是多少。", "顯示預設規則說明，不能用於查看目前伺服器的實際值。", "既定のルールの説明です。サーバーの現在の値ではありません。", "Shows default rules, not the server's current values."));
        builder.add("reverie_dreams.settings.rules.scope",
                text(locale, "只改这个世界，其他存档不受影响。", "僅影響目前世界，隨存檔儲存；需要管理權限。", "このワールドだけに適用し、ワールドに保存します。管理権限が必要です。", "Only affects this world and is saved with it. Requires gamemaster permission."));
        builder.add("reverie_dreams.settings.draft",
                text(locale, "确认后保存；取消会放弃本页所有分类的未保存修改。", "確認後儲存；取消會放棄本頁所有分類的未儲存修改。", "確定すると保存します。キャンセルすると全タブの未保存の変更を破棄します。", "Confirm to save. Cancel discards unsaved changes across all tabs on this screen."));
        builder.add("reverie_dreams.settings.client.save",
                text(locale, "画面页确认后保存；声音页修改后立即保存。", "畫面頁確認後儲存；聲音頁修改後立即儲存。", "表示設定は確定時、音声設定は変更時に保存します。", "Confirm visual changes to save them. Audio pages save changes immediately."));
        builder.add("reverie_dreams.settings.client.danmaku",
                text(locale, "弹幕效果", "彈幕畫面設定", "弾幕の表示設定", "Danmaku visuals"));
        builder.add("reverie_dreams.combat.camera", text(locale, "锁定镜头", "鎖定鏡頭", "ロックオン時のカメラ", "Lock-on camera"));
        builder.add("reverie_dreams.combat.camera.free", text(locale, "自由镜头", "自由鏡頭", "自由", "Free"));
        builder.add("reverie_dreams.combat.camera.soft", text(locale, "柔和跟随", "柔和跟隨", "画面端で追従", "Soft follow"));
        builder.add("reverie_dreams.combat.camera.track", text(locale, "强制跟随", "強制跟隨", "常に追従", "Always follow"));
        builder.add("reverie_dreams.combat.camera.hint", text(locale, "自由镜头只调整射向，柔和跟随在目标接近画面边缘时转向。STG 视角保持独立。", "自由鏡頭只調整射向，柔和跟隨在目標接近畫面邊緣時轉向。STG 視角保持獨立。", "自由では弾の向きだけを補正します。画面端で追従では目標が端に近づくと視点が動きます。STG 視点には影響しません。", "Free adjusts shots only. Soft follow turns near the edge of the screen. STG keeps its own view."));
        builder.add("reverie_dreams.combat.cover", text(locale, "弹路受阻", "彈道受阻", "射線が遮られています", "Shot blocked"));
        builder.add("reverie_dreams.combat.motion", text(locale, "冲刺视野与重击震动", "衝刺視野與重擊震動", "ダッシュの視野変化と強打の揺れ", "Dash FOV and impact shake"));
        builder.add("reverie_dreams.combat.flash", text(locale, "符卡暗幕与受击闪光", "符卡暗幕與受擊閃光", "宣言時の暗転と被弾フラッシュ", "Spell dimming and damage flashes"));
        builder.add("reverie_dreams.combat.friendly", text(locale, "友方弹幕可见度 (%)", "友方彈幕可見度 (%)", "味方弾の視認性 (%)", "Friendly shot visibility (%)"));
        builder.add("reverie_dreams.combat.trails", text(locale, "敌弹描边与高速拖尾", "敵彈描邊與高速拖尾", "敵弾の縁取りと残像", "Enemy outlines and fast shot trails"));
        builder.add("reverie_dreams.combat.focus", text(locale, "密集弹幕时淡化自身", "密集彈幕時淡化自身", "弾幕が濃い時に自機を薄く表示", "Fade player in dense fire"));
        builder.add("reverie_dreams.combat.dash_blocked", text(locale, "暂时无法冲刺", "暫時無法衝刺", "今はダッシュできません", "Cannot dash right now"));
        builder.add("reverie_dreams.combat.air", text(locale, "落地后恢复空中冲刺", "落地後恢復空中衝刺", "着地で空中ダッシュ回復", "Land to restore air dashes"));
        builder.add("reverie_dreams.combat.obscured", text(locale, "目标被遮挡", "目標被遮擋", "ターゲットが見えません", "Target obscured"));
        builder.add("reverie_dreams.combat.captured", text(locale, "符卡收取成功", "符卡收取成功", "スペルカード取得", "Spell Card Captured"));
        builder.add("reverie_dreams.combat.cleared", text(locale, "符卡挑战通过", "符卡挑戰通過", "スペルチャレンジ成功", "Spell Challenge Cleared"));
        builder.add("reverie_dreams.combat.result", text(locale, "%1$s 分   擦弹 %2$s   精准 %3$s   受击 %4$s", "%1$s 分   擦彈 %2$s   精準 %3$s   受擊 %4$s", "%1$s 点   グレイズ %2$s   精密 %3$s   被弾 %4$s", "%1$s pts   Graze %2$s   Precise %3$s   Hits %4$s"));
        builder.add("reverie_dreams.radio.disabled_hint",
                text(locale, "唱片机已启动；请在模组设置 → 画面与声音 → 网络电台开启本机播放。", "唱片機已啟動；請在模組設定 → 個人設定 → 網路電台開啟本機播放。", "レコードプレーヤーが起動しています。MOD 設定 → 個人設定 → ネットラジオで再生を有効にしてください。", "A record player is active. Enable playback in Mod settings → Personal settings → Internet radio."));
        builder.add("reverie_dreams.fumo.audio.title",
                text(locale, "Fumo 音乐律动", "Fumo 音樂律動", "Fumo の音楽連動", "Fumo music response"));
        builder.add("reverie_dreams.settings.client.rendering",
                text(locale, "画面", "畫面", "表示", "Visuals"));
        builder.add("reverie_dreams.settings.client.audio",
                text(locale, "声音", "聲音", "音声", "Audio"));
        builder.add("reverie_dreams.settings.client.scope",
                text(locale, "调整弹幕效果、Fumo 律动和网络电台。", "僅影響本機的畫面和聲音。", "この端末の表示と音声にのみ適用します。", "Only affects visuals and audio on this device."));
        builder.add("reverie_dreams.settings.client",
                text(locale, "画面与声音", "個人設定", "個人設定", "Personal settings"));
        // builder.add(RDBuiltInGameRules.DO_GHOST.value().getDescriptionId(),
                // text(locale, "允许幽灵生成", "允許幽靈生成", "幽霊の出現を許可", "Allow ghost spawning"));
        builder.add(RDBuiltInGameRules.DO_GHOST.value().getDescriptionId(),
                text(locale, "旧幽灵规则（已停用）", "舊幽靈規則（已停用）", "旧幽霊設定（無効）", "Legacy ghost rule (inactive)"));
        builder.add(RDBuiltInGameRules.DO_FAIRY_SPAWNING.value().getDescriptionId(),
                text(locale, "允许妖精自然生成", "允許妖精自然生成", "妖精の自然出現を許可", "Allow natural fairy spawning"));
        builder.add(RDBuiltInGameRules.DO_AQUATIC_SPAWNING.value().getDescriptionId(),
                text(locale, "允许模组水生生物自然生成", "允許模組水生生物自然生成", "MODの水生生物の自然出現を許可", "Allow natural spawning of mod aquatic creatures"));
        builder.add(RDBuiltInGameRules.DO_GENSOKYO_NPCS.value().getDescriptionId(),
                text(locale, "启用幻想乡居民", "啟用幻想鄉居民", "幻想郷の住民を有効化", "Enable Gensokyo residents"));
        builder.add(RDBuiltInGameRules.PROTECT_GENSOKYO_BUILDINGS.value().getDescriptionId(),
                text(locale, "保护幻想乡建筑免于自然刷怪", "保護幻想鄉建築免於自然生怪", "幻想郷の建物内での敵の自然出現を防ぐ", "Prevent natural hostile spawns in Gensokyo buildings"));
        builder.add(RDBuiltInGameRules.ALLOW_MULTIPLAYER_TIME_STOP.value().getDescriptionId(),
                text(locale, "允许多人游戏中的普通玩家时停", "允許多人遊戲中的一般玩家暫停時間", "マルチプレイで一般プレイヤーの時間停止を許可", "Allow non-operators to stop time in multiplayer"));
        builder.add(RDBuiltInGameRules.MAX_UPGRADED_HEALTH.value().getDescriptionId(),
                text(locale, "玩家生命升级上限", "玩家生命升級上限", "プレイヤーの体力強化上限", "Player health upgrade cap"));
        builder.add(RDBuiltInGameRules.MAX_NPC_UPGRADED_HEALTH.value().getDescriptionId(),
                text(locale, "NPC 生命升级上限", "NPC 生命升級上限", "NPCの体力強化上限", "NPC health upgrade cap"));
        builder.add(RDBuiltInGameRules.ALLOW_MANUAL_CUSTOMER_MODE.value().getDescriptionId(),
                text(locale, "允许手动指定 NPC 顾客", "允許手動指定 NPC 顧客", "NPCを手動で客に指定できる", "Allow assigning NPCs as customers"));
        builder.add(RDBuiltInGameRules.NPC_CLAIM_EMPTY_CHESTS.value().getDescriptionId(),
                text(locale, "允许 NPC 自动使用空箱", "允許 NPC 自動使用空箱", "NPCによる空のチェストの自動使用を許可", "Allow NPCs to claim empty chests"));
        builder.add(RDBuiltInGameRules.NPC_AUTO_LOGISTICS.value().getDescriptionId(),
                text(locale, "启用 NPC 自动物流", "啟用 NPC 自動物流", "NPCの自動運搬を有効化", "Enable automatic NPC logistics"));
        builder.add(RDBuiltInGameRules.FREE_CHOICE_OF_ROLE.value().getDescriptionId(),
                text(locale, "自由选择角色", "自由選擇角色", "キャラクターの自由選択", "Free choice of role"));
        // builder.add(RDBuiltInGameRules.DO_GHOST.value().getDescriptionId() + ".description",
                // text(locale, "控制幽灵自然生成和夜间遭遇。", "控制幽靈自然生成和夜間遭遇。", "幽霊の自然出現と夜の遭遇を制御します。", "Controls both natural spawns and hauntings."));
        builder.add(RDBuiltInGameRules.DO_GHOST.value().getDescriptionId() + ".description",
                text(locale, "仅为读取旧存档保留，不影响冥界幽灵。", "僅供讀取舊存檔，不影響冥界幽靈。",
                        "旧ワールドの読み込み専用です。冥界の霊には影響しません。", "Retained for old saves. Has no effect on Netherworld spirits."));
        builder.add(RDBuiltInGameRules.DO_GENSOKYO_NPCS.value().getDescriptionId() + ".description",
                text(locale, "关闭后暂停居民活动和补充，保留现有居民。", "關閉後暫停居民活動與補充，保留現有居民。", "無効にすると住民を残したまま活動と補充を一時停止します。", "Pauses activity and replacements without deleting existing residents."));
        builder.add(RDBuiltInGameRules.PROTECT_GENSOKYO_BUILDINGS.value().getDescriptionId() + ".description",
                text(locale, "不影响人间之里、三月精之家和自定义区域。", "不影響人間之里、三月精之家和自訂區域。", "人間の里、三妖精の家、独自の区域には影響しません。", "Leaves the Human Village, the fairies’ treehouse and custom regions unchanged."));
        builder.add(RDBuiltInGameRules.MAX_UPGRADED_HEALTH.value().getDescriptionId() + ".description",
                text(locale, "仅影响后续升级，不扣除已有生命值。", "僅影響後續升級，不扣除既有生命值。", "今後の強化だけに適用され、現在の体力は減りません。", "Applies to future upgrades without reducing existing health."));
        builder.add(RDBuiltInGameRules.MAX_NPC_UPGRADED_HEALTH.value().getDescriptionId() + ".description",
                text(locale, "仅影响后续升级，不扣除已有生命值。", "僅影響後續升級，不扣除既有生命值。", "今後の強化だけに適用され、現在の体力は減りません。", "Applies to future upgrades without reducing existing health."));
        builder.add(RDBuiltInGameRules.NPC_AUTO_LOGISTICS.value().getDescriptionId() + ".description",
                text(locale, "关闭后完成当前搬运，停止接取新任务。", "關閉後完成目前搬運，停止接取新任務。", "無効にしても進行中の運搬は完了します。", "Workers finish current transfers before stopping."));
        builder.add(RDBuiltInGameRules.DO_FAIRY_SPAWNING.value().getDescriptionId() + ".description",
                text(locale, "仅控制妖精自然生成。", "僅控制妖精自然生成。", "妖精の自然出現だけを制御します。", "Only affects natural fairy spawns."));
        builder.add(RDBuiltInGameRules.DO_AQUATIC_SPAWNING.value().getDescriptionId() + ".description",
                text(locale, "仅控制模组水生生物的自然生成。", "僅控制模組水生生物的自然生成。", "この MOD の水生生物の自然出現だけを制御します。", "Only affects natural spawns of aquatic mobs from this mod."));
        builder.add(RDBuiltInGameRules.FREE_CHOICE_OF_ROLE.value().getDescriptionId() + ".description",
                text(locale, "允许玩家自行选择角色。", "允許玩家自行選擇角色。", "プレイヤーが自分のキャラクターを選べます。", "Lets players choose their own role."));
        builder.add(RDBuiltInGameRules.ALLOW_MULTIPLAYER_TIME_STOP.value().getDescriptionId() + ".description",
                text(locale, "只影响多人游戏中的普通玩家。", "只影響多人遊戲中的一般玩家。", "マルチプレイの一般プレイヤーにのみ適用します。", "Only affects non-operators in multiplayer."));
        builder.add(RDBuiltInGameRules.ALLOW_MANUAL_CUSTOMER_MODE.value().getDescriptionId() + ".description",
                text(locale, "允许玩家手动将 NPC 设为顾客。", "允許玩家手動將 NPC 設為顧客。", "NPC を手動で客に設定できます。", "Lets players manually assign the customer role to NPCs."));
        builder.add(RDBuiltInGameRules.NPC_CLAIM_EMPTY_CHESTS.value().getDescriptionId() + ".description",
                text(locale, "允许分类时使用空箱。", "允許分類時使用空箱。", "仕分けに空のチェストを使えます。", "Allows empty chests to be claimed while sorting."));
        builder.add(RDBuiltInGameRules.PROTECT_GENSOKYO_FROM_CREEPERS.value().getDescriptionId() + ".description",
                text(locale, "只保护幻想乡方块，爆炸仍会伤害实体。", "只保護幻想鄉方塊，爆炸仍會傷害實體。", "幻想郷のブロックだけを保護し、爆発はエンティティにダメージを与えます。", "Protects blocks in Gensokyo. Explosions still damage entities."));
        builder.add("reverie_dreams.settings.general",
                text(locale, "通用设置", "本機全域設定", "この端末の共通設定", "Local global settings"));
        builder.add("reverie_dreams.settings.general.scope",
                text(locale, "本机的存档共用这些设置。联机时以服务器设置为准。", "由本機儲存，供所有單人存檔共用；多人遊戲使用伺服器設定。", "この端末の全シングルプレイワールドで共有します。マルチプレイではサーバー設定を使います。", "Saved on this device and shared by all singleplayer worlds. Multiplayer uses the server's settings."));
        builder.add("reverie_dreams.settings.remote",
                text(locale, "多人游戏的世界规则与全局设置由服务器管理。", "多人遊戲的世界規則與全域設定由伺服器管理。", "マルチプレイのルールと共通設定はサーバーが管理します。", "The server manages world rules and global settings in multiplayer."));
        builder.add("reverie_dreams.settings.rules",
                text(locale, "当前世界的游戏规则", "目前世界規則", "このワールドのルール", "Current world rules"));
        builder.add("reverie_dreams.settings.guide",
                text(locale, "默认游戏规则", "世界規則說明", "ワールドルールの説明", "World rule guide"));
        builder.add("reverie_dreams.settings.guide.note",
                text(locale, "要修改规则，请在有管理权限的世界里打开设置。", "以下為預設值。進入世界並取得管理權限後，可查看和修改實際規則。", "以下は既定値です。ワールド内で管理権限があれば、実際の値を確認・変更できます。", "These are defaults. Join a world with gamemaster permission to view and edit its actual rules."));
        builder.add("reverie_dreams.settings.gensokyo",
                text(locale, "幻想乡", "幻想鄉", "幻想郷", "Gensokyo"));
        builder.add("text.autoconfig.reverie_dreams.option.enableGensokyoFarLands",
                text(locale, "生成边境之地", "生成邊境之地", "ファーランドを生成", "Generate Far Lands"));
        builder.add("text.autoconfig.reverie_dreams.option.enableGensokyoFarLands.@Tooltip",
                text(locale, "在幻想乡固定地图外生成边境之地。重启后仅影响新区块。", "在幻想鄉固定地圖外生成邊境之地。重啟後僅影響新區塊。", "幻想郷の固定マップ外に生成します。再起動後、新しいチャンクにのみ適用されます。", "Generate Far Lands outside the fixed Gensokyo map. Applies to new chunks after restart."));
        builder.add("text.autoconfig.reverie_dreams.option.gensokyoFarLandsStart",
                text(locale, "边境之地起始距离（格）", "邊境之地起始距離（格）", "ファーランドの開始距離（ブロック）", "Far Lands start (blocks)"));
        builder.add("text.autoconfig.reverie_dreams.option.gensokyoFarLandsStart.@Tooltip",
                text(locale, "X 或 Z 坐标的绝对值达到此距离时开始生成。重启后生效。", "X 或 Z 座標的絕對值達到此距離時開始生成。重啟後生效。", "X または Z 座標の絶対値がこの距離に達すると生成します。再起動後に適用されます。", "Starts when the absolute X or Z coordinate reaches this distance. Requires a restart."));
        builder.add("text.autoconfig.reverie_dreams.option.forceGensokyoBoundaryReturn",
                text(locale, "强制拉回博丽大结界外的玩家", "強制拉回博麗大結界外的玩家", "博麗大結界の外に出たプレイヤーを戻す", "Return players outside the Great Hakurei Barrier"));
        builder.add("text.autoconfig.reverie_dreams.option.forceGensokyoBoundaryReturn.@Tooltip",
                text(locale, "旁观者始终豁免。关闭后可传送到结界外并停留，结界碰撞仍生效。", "旁觀者始終豁免。關閉後可傳送到結界外並停留，結界碰撞仍生效。", "観戦者は対象外です。オフにすると結界外へテレポートして滞在できます。結界の当たり判定は残ります。", "Spectators are exempt. Disable to allow teleporting and staying outside. The collision wall remains."));
        builder.add("reverie_dreams.settings.work",
                text(locale, "NPC 工作与仓库", "NPC 工作與倉儲", "NPC の作業と収納", "NPC work & storage"));
        builder.add("reverie_dreams.settings.production",
                text(locale, "餐厅与生产", "餐廳與生產", "飲食店と生産", "Dining & production"));
        builder.add("reverie_dreams.settings.companions",
                text(locale, "战斗与音乐", "戰鬥與音樂", "戦闘と音楽", "Combat & music"));
        builder.add("reverie_dreams.settings.advanced",
                text(locale, "高级设置", "進階設定", "高度な設定", "Advanced settings"));


        builder.add("reverie_dreams.settings.invalid",
                text(locale, "配置异常，已停用", "設定異常，已停用", "設定エラーのため無効", "Disabled due to invalid configuration"));
        builder.add("reverie_dreams.settings.ai.info",
                text(locale, "AI 对话开关　%s。模型与请求额度在 config/reverie_dreams/ai.json 中设置。", "AI 對話開關　%s。模型與請求額度在 config/reverie_dreams/ai.json 中設定。", "AI 会話　%s。モデルと利用上限は config/reverie_dreams/ai.json で設定します。", "AI chat switch · %s. Configure models and limits in config/reverie_dreams/ai.json."));
        builder.add("reverie_dreams.settings.reload.info",
                text(locale, "管理员可用 /touhou config reload ai 重载 AI 配置。兼容与压缩设置需重启。", "管理員可用 /touhou config reload ai 重新載入 AI 設定。相容與壓縮設定需重啟。", "管理者は /touhou config reload ai で AI 設定を再読込できます。互換性と圧縮の設定には再起動が必要です。", "Admins can run /touhou config reload ai to reload AI settings. Compatibility and compression changes require a restart."));
        builder.add("reverie_dreams.settings.limit",
                text(locale, "最多可添加 64 项", "最多可新增 64 項", "最大 64 件です", "Maximum of 64 entries"));
        builder.add("reverie_dreams.settings.choice.auto",
                text(locale, "自动", "自動", "自動", "Automatic"));
        builder.add("reverie_dreams.settings.choice.honey",
                text(locale, "蜂蜜瓶", "蜂蜜瓶", "ハチミツ入りの瓶", "Honey bottle"));
        builder.add("reverie_dreams.settings.choice.honeycomb",
                text(locale, "蜜脾", "蜂巢", "ハニカム", "Honeycomb"));
        builder.add("reverie_dreams.settings.choice.owner_threat",
                text(locale, "优先保护主人", "優先保護主人", "主人の防衛を優先", "Protect owner first"));
        builder.add("reverie_dreams.settings.choice.npc_threat",
                text(locale, "优先自卫", "優先自衛", "自衛を優先", "Defend self first"));
        builder.add("reverie_dreams.settings.choice.nearest",
                text(locale, "距离最近", "距離最近", "最も近い敵", "Nearest enemy"));
        builder.add("reverie_dreams.config.status",
                text(locale, "配置版本 %s · AI %s · 区域 %s · 兼容与压缩变更待重启 %s", "設定版本 %s · AI %s · 區域 %s · 相容與壓縮變更待重啟 %s", "設定バージョン %s · AI %s · 区域 %s · 互換性と圧縮の再起動待ち %s", "Config v%s · AI %s · Regions %s · Compatibility/compression restart pending %s"));
        builder.add("reverie_dreams.config.failed",
                text(locale, "无法加载 %s，已保留上次有效设置。", "無法載入 %s，已保留上次有效設定。", "%s を読み込めません。以前の設定を維持します。", "Failed to load %s. Previous settings retained."));
        builder.add(RDBuiltInGameRules.PROTECT_GENSOKYO_FROM_CREEPERS.value().getDescriptionId(), switch (locale) {
            case "en_us" -> "Prevent creeper explosions from breaking blocks in Gensokyo";
            case "ja_jp" -> "幻想郷でクリーパーの爆発によるブロック破壊を防ぐ";
            case "zh_tw" -> "禁止苦力怕在幻想鄉炸毀方塊";
            default -> "禁止苦力怕在幻想乡炸毁方块";
        });
        builder.add("generator.reverie_dreams.gensokyo", switch (locale) {
            case "en_us" -> "Gensokyo";
            case "ja_jp" -> "幻想郷";
            case "zh_tw" -> "幻想鄉";
            default -> "幻想乡";
        });
        builder.add("item.reverie_dreams.boundary_ofuda.already_home", switch (locale) {
            case "en_us" -> "Gensokyo is this world's overworld; no boundary crossing is needed.";
            case "ja_jp" -> "このワールドのオーバーワールドは幻想郷です。境界を渡る必要はありません。";
            case "zh_tw" -> "目前存檔以幻想鄉為主世界，無需使用境界符往返。";
            default -> "当前存档以幻想乡为主世界，无需使用境界符往返。";
        });
    }
}
