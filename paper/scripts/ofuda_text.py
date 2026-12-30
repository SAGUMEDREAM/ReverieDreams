"""Only fill missing Paper language entries. Existing translations always win."""
from content_sources import MOD


# Use Mod translations as soon as they exist. Some locales predate the six charms.
def localized(table, keys, lang):
    fallback = {}
    if lang != "zh_cn":
        def entry(key, english, japanese, traditional):
            fallback[key] = {"en_us": english, "ja_jp": japanese, "zh_tw": traditional}[lang]

        def name(key, *labels):
            for kind in ("item", "block"):
                entry(f"{kind}.{MOD}.{key}", *labels)

        def lines(key, english, japanese, traditional):
            for i, translations in enumerate(zip(english, japanese, traditional, strict=True)):
                entry(f"{key}.{i}", *translations)

        entry("dialog.gap.no_target_world", "The destination world is unavailable.",
              "行き先のワールドが見つかりません。", "隙間目標世界不存在。")
        name("ward_ofuda", "Warding Ofuda", "魔除けの札", "鎮宅符")
        name("guidance_ofuda", "Guidance Ofuda", "道しるべの札", "引路符")
        name("purifying_ofuda", "Purifying Ofuda", "浄化の札", "清淨符")
        name("revealing_ofuda", "Revealing Ofuda", "見破りの札", "照妖符")
        name("sealing_ofuda", "Sealing Ofuda", "封魔の札", "封魔符")
        entry(f"message.{MOD}.ofuda.bound", "Bound to this route.", "この道しるべの経路に接続しました。", "已與這條引路符路線相連。")
        entry(f"message.{MOD}.ofuda.no_route", "No more markers nearby. Sneak to go back.",
              "次の道しるべがありません。しゃがむと逆方向を探します。", "附近沒有下一張有效路標，可潛行嘗試反向指路。")
        entry(f"message.{MOD}.ofuda.revealed", "Revealed %s targets.", "%s 体を照らしました。", "照見 %s 個目標。")
        entry(f"message.{MOD}.ofuda.route", "Next marker about %s blocks away.",
              "次の道しるべまで約 %s ブロック。", "下一張引路符距此約 %s 格。")
        entry(f"item.{MOD}.exorcism_paper.description.1", "Effective against undead, youkai and fairies.",
              "アンデッド、妖怪、妖精に有効。", "克制亡靈、妖怪與妖精。")
        lines(f"item.{MOD}.boundary_ofuda.description",
              ("After crossing the torii, use on a block to reach Hakurei Shrine.",
               "In Gensokyo, open a way back to where you came from.", "Consumes one charm. The passage lasts 3 minutes."),
              ("鳥居をくぐった後、ブロックに使うと博麗神社へ。", "幻想郷で使うと元の場所へ戻れます。", "札を1枚消費し、3分間通路が開きます。"),
              ("穿過鳥居進入幻想鄉後，右鍵方塊前往博麗神社。", "在幻想鄉使用則返回來處。", "通道持續 3 分鐘，消耗一張符。"))
        lines(f"tooltip.{MOD}.alarm_ofuda",
              ("Place on a solid face to detect enemies within 6 blocks.",
               "Rings and sends a 1-second redstone pulse, then burns up.", "Lasts one day. Ignores allies and tamed pets."),
              ("丈夫な面に貼ると6ブロック以内の敵を監視。", "敵を見つけると鐘を鳴らし、1秒間の信号を出して燃え尽きます。", "持続は1日。味方と飼い慣らした仲間には反応しません。"),
              ("右鍵貼於堅固方塊表面，監視 6 格內的敵怪。", "觸發時響鈴並發出 1 秒紅石訊號，隨後燃盡。", "未觸發時保持一個遊戲日，友方與馴服夥伴不觸發。"))
        lines(f"tooltip.{MOD}.guidance_ofuda",
              ("Place markers in order. Use in air to follow them, sneak to reverse.",
               "Sneak and use on another marker to bind this stack to its route.",
               "Finds loaded markers within 48 blocks. Lasts 2 days. Guidance is free."),
              ("設置順に道案内。空中で使い、しゃがむと逆方向へ。", "しゃがんで既存の札に使うと手持ちの束を同じ経路に接続。", "48ブロック以内の読み込み済みの札を探索。設置は2日間、案内で消費しません。"),
              ("右鍵方塊貼下路標，右鍵空氣沿放置順序指路，潛行時反向。", "潛行點擊已有引路符，將手中整疊綁定到同一條路線。", "僅搜尋 48 格內已載入路標，路標持續兩個遊戲日，指路不消耗。"))
        lines(f"tooltip.{MOD}.purifying_ofuda",
              ("Use to cleanse yourself, an ally or your pet.",
               "Removes poison, wither, slowness, weakness, blindness, darkness, nausea and mental disorder.",
               "Keeps other effects. Consumed only on success. Cooldown 2s."),
              ("自分、味方、飼い慣らした仲間を浄化。", "毒、衰弱、移動速度低下、弱体化、盲目、暗闇、吐き気、精神錯乱を解除。", "他の効果は維持。成功時のみ消費。再使用まで2秒。"),
              ("右鍵淨化自身，對友方或自己的夥伴右鍵可為其淨化。", "解除中毒、凋零、緩慢、虛弱、失明、黑暗、反胃和精神錯亂。", "保留其他效果，沒有可解除的狀態時不消耗。冷卻 2 秒。"))
        lines(f"tooltip.{MOD}.revealing_ofuda",
              ("Makes hostile youkai, fairies and undead within 16 blocks glow for 10s.",
               "Marks invisible enemies without removing invisibility.", "Ignores allies and pets. Consumed only on success. Cooldown 5s."),
              ("16ブロック以内の敵対する妖怪、妖精、アンデッドを10秒間発光させます。", "透明化を解除せずに敵を表示。", "味方とペットを除外。成功時のみ消費。再使用まで5秒。"),
              ("右鍵使 16 格內的敵對妖怪、妖精與亡靈發光 10 秒。", "可標記隱身目標，不改變目標的隱身狀態。", "未發現目標時不消耗，保護友方與馴服夥伴。冷卻 5 秒。"))
        lines(f"tooltip.{MOD}.sealing_ofuda",
              ("Throw or apply to a hostile mob without damaging it.",
               "Stops movement and random teleportation for 3s or until hurt.",
               "Grants 10s of seal resistance. Bosses are only slowed for 1s. Cooldown 2s."),
              ("投げるか敵に直接貼り付けます。ダメージは与えません。", "移動とランダムな瞬間移動を3秒間封じ、被弾で解除。", "耐性は10秒間。ボスには1秒間の鈍足のみ。再使用まで2秒。"),
              ("右鍵投擲，或直接貼在敵怪身上，不造成傷害。", "定身並禁止隨機瞬移 3 秒，受到傷害提前解除。", "同一目標 10 秒內不能再封印，首領至多緩慢 1 秒，尊重效果免疫。冷卻 2 秒。"))
        lines(f"tooltip.{MOD}.ward_ofuda",
              ("Place on a solid face to repel ordinary enemies within 8 blocks.",
               "Lasts one day. Ignores bosses, allies and tamed pets.", "Does not stack. Vanishes on removal or expiry. The altar makes 8."),
              ("丈夫な面に貼ると8ブロック以内の通常の敵を退けます。", "持続は1日。ボス、味方、ペットには効きません。", "重複不可。破壊や時間切れで消滅。祭壇で8枚作れます。"),
              ("右鍵貼於堅固方塊表面，驅避 8 格內的普通敵怪。", "持續一個遊戲日，首領、友方與馴服夥伴不受影響。", "同區域不疊加強度，拆除或到期後消失。祭壇每批製作 8 張。"))
    return {key: table[key] if key in table else fallback[key] for key in sorted(keys)}
