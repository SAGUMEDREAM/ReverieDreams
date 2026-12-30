# ReverieDreams Paper + CraftEngine

目标环境为 Minecraft / Paper 26.1.2 build 74、CraftEngine 26.8.2 和 Java 25。核心插件由 [paper-plugin.yml](src/main/resources/paper-plugin.yml) 引导，CraftEngine 必需，BetterModel 和独立世界插件为可选依赖。Paper 端仍处于迁移阶段。

## 与主 Mod 的进度

本表按本地 2026-12-30 的工作树核对，起点为 `0d5be47f0`。统计包括其他会话尚未提交的主 Mod 改动，资源取自 `common/src/main/resources` 和 `common/src/generated/resources`。同名文件、配方引用和实际可玩行为分开计数，不能据此计算整个移植的完成百分比。

| 对照项 | Paper 对应数 / 主 Mod 源数 | 已核对与缺口 |
| --- | ---: | --- |
| 同名物品 | 1,326 / 2,505 | 按完整 ID 对照 CE 物品和 `items` 文件。符卡和战技各计一个物品。 |
| 物品定义（含变体） | 2,197 / 2,505 | 另有 871 个单独的符卡物品模型。已含 308 个摆盘显示用物品，尚缺 308 个文件。 |
| 唱片 | 10 / 10 | 主 Mod 的 `jukebox_song` 与唱片物品逐个绑定。 |
| 符卡图案 | 621 / 621 | 当前主线目录另有 250 张仅有卡面的符卡。4 种格斗招式、1 个练习图案另计。 |
| 道具和武器 | 55 / 67 | [注册核对](scripts/audit_special_items.py)从 RDItems 的直接工厂、构造器引用和月都枚举提取，包含子弹与弹匣。这里是物品定义的子集。 |
| 方块状态 | 502 / 641 | 以 CE 方块与家具 ID 的并集匹配 `blockstates`。含 164 个菜肴方块，尚缺 139 个文件。碰撞、连接规则和摆放方向仍需逐项验证。 |
| 原生配方 | 392 / 506 | 覆盖项核对输入、排列、产物、数量、分组、烹饪字段及弹匣、轨迹模板组件。另有 114 条没有直接映射。 |
| 弹幕制作 | 432 / 432 | 27 个可制作弹型，每型 16 色。打包时读取主 Mod 的原始配方。 |
| 弹幕图案 | 27 / 27 | 使用原始 6×6 矩阵。图案决定弹型，轨迹决定飞行方式。 |
| 玩家轨迹 | 16 / 16 | 工作台 4 种、祭坛 7 种、结构宝箱 5 种。旧普通轨迹库保留给现有代码调用。 |
| NPC 角色 | 195 / 195 | 195 张默认皮肤和 36 组 85 套额外衣装来自原有 PAK2。服务器按玩家可见性请求签名，等待期间显示默认模型。 |
| 角色卡 | 27 / 27 | 组别、顺序、成员、色值和祭坛产物组件逐项核对。 |
| 厨房 | 163 / 163 | 快照逐字段核对，使用当前食材 ID。 |
| 酿酒 | 46 / 46 | 快照逐字段核对，支持不同配方的每批份数及已取出状态。 |
| 幻想乡祭坛 | 104 / 104 | 直接读取原文件，所有配方均已验证合成和取出。档案复活另计。 |
| 药研、石磨、晒药竹匾 | 24 / 24 | 直接读取 21 条研磨、2 条碾磨、1 条草药晾晒配方及药草标签。 |

CE 源配置有 **1,468 个物品、434 个方块、70 个家具、440 条配方、20 个音效和 7 个模板**。家具物品已计入物品总数。未匹配到同名主 Mod 物品文件的 142 个定义有 140 个建筑内部模型和 2 个 Fumo。这轮在 24 件外观饰品、3 件战斗饰品和 3 种祭坛原料的基础上增加了 8 种符纸、境界石像、隙间之球、17 件祭坛道具、相册和姬海棠果的手机。飞刀和冈格尼尔的飞行模型、诱饵人偶和扫帚的展示模型及宝塔激光各占一个物品 ID，激光不计入 27 种可制作弹幕。绀珠药沿用原版药水物品，另以组件标识。

440 条配方包括 392 条直接映射、27 条动态染色适配和 21 条同格冲突分流配方。二至五式月都弹匣的四个源配方沿用 `minecraft` 命名空间，CE ID 使用 `reverie_dreams`。114 条未直连的源配方按导出器首先遇到的原因归类，缺少产物 110 条、缺少材料 1 条、特殊配方类型 2 条、跨命名空间 1 条。两条特殊配方中，动态弹幕染色已经通过 CE 分项适配，`directed_dream_step` 的锻造转换尚未接入。

[空白翼胚](../common/src/generated/resources/data/reverie_dreams/recipe/wing_blank.json)、[御守](../common/src/generated/resources/data/reverie_dreams/recipe/omamori.json)和[御札](../common/src/generated/resources/data/reverie_dreams/recipe/ofuda.json)已接入工作台。祭坛可制作 12 件翼饰、4 件角饰和 8 件尾饰。先以御守合成[迷途·金狐尾](../common/src/generated/resources/data/reverie_dreams/gensokyo_altar_recipe/golden_fox_tail.json)，再以它为核心按[九尾配方](../common/src/generated/resources/data/reverie_dreams/gensokyo_altar_recipe/nine_fox_tails.json)升级。

### 本轮玩法

- [御札](src/main/java/cc/thonly/reverie_dreams/paper/ofuda/OfudaModule.java)通过祭坛获得。镇宅符保护 8 格内目标，警戒符感应 6 格内敌人并发出 20 刻、强度 15 的信号，两种符均最多保留 24,000 刻。引路符保留 48,000 刻。潜行对已有引路符右键可绑定路线，对空气右键向前指路，潜行时反向。只搜索 48 格内已载入的路标。拆下不返还。
- 清净符移除指定负面效果，照妖符让 16 格内符合条件的目标发光。封魔符对普通敌人定身 60 刻，受伤解封，抗性持续 200 刻。退魔符命中造成 11 点魔法伤害，波及其他适用目标时造成 7.5 点。识别亡灵和主 Mod 的妖怪、妖精标签，未迁移的实体及精神错乱效果来源仍有缺口。
- [鸟居](src/main/java/cc/thonly/reverie_dreams/paper/ofuda/BoundaryTravel.java)需要已载入的幻想乡、完整门框和安全落点。主世界废弃鸟居旁的石像以铜锭或铜币点亮，激活后 30 秒内穿过门框才会传送。神社石像被破坏后可空手点击门柱回程。首次穿门进度按玩家记录。境界符札可开启持续 3 分钟的双向裂隙，每位玩家进入幻想乡前都要亲自完成首次穿门。
- [隙间之球](src/main/java/cc/thonly/reverie_dreams/paper/ofuda/GapBall.java)对空气右键，或潜行时对方块右键打开管理界面。每个球保存 0 至 4 共五个位置，点击记录会写入当前维度和脚下坐标。删除当前目标后自动选取第一个有效位置。对方块右键，在相邻的两格空位开启 30 秒单向裂隙，球冷却 5 秒。借用别人的球仍须本人到访目标维度。菜单链接两分钟后失效，打开后换手或更换物品需重新打开。
- [绀珠药](src/main/java/cc/thonly/reverie_dreams/paper/food/KanjuProtection.java)以玻璃瓶为祭坛核心。喝下后记录饮用点并返还玻璃瓶，3 分钟内首次受到致命伤时回到记录处并恢复最大生命值，优先于不死图腾。牛奶解除效果。Paper 按在线游戏刻计时，剩余时间和位置随玩家保存。原版客户端以药水颜色、名称和说明辨识，没有主 Mod 的自定义状态图标。
- [饰品](src/main/java/cc/thonly/reverie_dreams/paper/wardrobe/WardrobeModule.java)与盔甲独立。手持饰品对空气右键可直接装备空槽，潜行右键或输入 `/touhou wardrobe` 打开饰品栏。点击背包饰品穿戴或替换，左键槽位卸下，外观饰品可右键切换显示。背包全满时禁止卸下。生存模式遵守绑定诅咒，死亡时按保留物品规则和消失诅咒处理。
- [模型组装](gradle/wearable-models.gradle)从主 Mod 原稿读取骨骼、盒体、枢轴和贴图，供 Paper 用临时物品展示实体表现动作。翼饰祭坛动画持续 80 刻。步幅以玩家位移估算，部分粒子用原版彩色粉尘近似。展示实体不随存档持久化，穿戴物和显示开关独立随玩家保存。
- [强化台](src/main/java/cc/thonly/reverie_dreams/paper/danmakucrafting/DanmakuCraftingRules.java) 支持威力、速度、分裂、速射和精准。各自上限为 5、4、2、3、3 级，总容量 10 级。首级按上述顺序分别使用火药、羽毛、妖精之尘、红石粉、紫水晶碎片，每种消耗 4 个。速度首级也可用 1 个速度羽毛。第 2 至 5 级分别消耗 1、2、4、6 颗对应颜色的宝玉。经验费用等于目标等级，创造模式免经验。界面预览展示属性、下级材料、经验和返还物。
- 未强化且未安装模板的普通弹幕在末发后消耗。强化过或已安装模板的弹幕在耐久耗尽时保留，可再补给。Power 补充 15% 耐久并向上取整，Power 方块补满。弹幕核心恢复基础数值并补满，保留轨迹。重置只按已记录的等级返还实付宝玉的一半，按红绿紫黄蓝依次结算，单颗余数带入下一色。换装退回原模板，牛奶清除时同时退回原模板和空桶。玩家背包放不下所有产物时不扣料。无玩家的控制器调用由服务端信任，所有余物随结果返回。
- [武器绑定](src/main/java/cc/thonly/reverie_dreams/paper/danmaku/BoundDanmaku.java)使用强化台。左槽放单把武器或工具，右槽放单件普通弹幕，花 2 级绑定。潜行使用优先发射，普通右键优先保留原有动作，主手在副手有物品时不自动开火。弹药单独计算冷却与磨损。用剪刀解绑花 2 级和 1 点剪刀耐久，返还原弹幕。背包装不下两件时不会成交。Power 只补绑定弹药，不能同时修武器。
- [武器维修](src/main/java/cc/thonly/reverie_dreams/paper/specialweapons/WeaponMaintenance.java)每次消耗 1 份对应材料和 1 级，修复最大耐久的 25%，向上取整。五种月都枪械有 1,200 点独立耐久，每次射击消耗 1 点，用银锭或月面信号线圈修复。喇叭枪用金锭，自然之力、八卦炉和魔法扫帚用 Power 方块或梦境水晶碎片。指定武器用尽后保留，维修前不能攻击或使用。两种铁棒和魔法扫帚可修理，用尽时损毁。
- [祭坛投射武器](src/main/java/cc/thonly/reverie_dreams/paper/specialweapons/RelicWeapons.java)的博丽御币普通使用时发中路，潜行按 Power 数量最多发三路，命中首领时增伤 15%。每路只在起手扣 1 Power，三波在第 0、4、10 刻各瞄准一次。主 Mod 四语提示把潜行路数写反，Paper 以 [HakureiCane.use](../common/src/main/java/cc/thonly/reverie_dreams/item/weapon/HakureiCane.java) 为准。御币可用铁锭、清净符或境界符维修。
- 蓬莱玉枝在第 5、10、15 刻各发三枚彩色火弹，有效命中后至少燃烧 60 刻，用任一宝玉方块维修。御币和玉枝分别用 3.4、1.5 预判目标，主 Mod 生成弹幕后才写入这两个速度值，实际初速度仍为 1.2 和 1.1。飞刀每排五枚，主刀伤害 5.5，侧刀 4.5，同一目标每排最多两次有效命中。亡灵每次另受 2 点魔法伤害。每次投掷消耗 5 耐久，用尽损毁，可在铁砧用银锭修补。
- [命中处理](src/main/java/cc/thonly/reverie_dreams/paper/danmaku/ShotEffect.java)按实际损失的生命和伤害吸收值判断。仅月都枪弹使用单独的伤害类型绕过受击间隔。玩家用狙击弹击中玩家时伤害乘以 0.65。银制武器对亡灵的近战加成在减伤前计入同一击。
- [玩家轨迹](src/main/java/cc/thonly/reverie_dreams/paper/danmaku/PlayerTrajectory.java) 包括渐速、抛弧、三拍、会射、蛇行、回翔、螺旋、折壁、穿针、分岔、落星、贴地、警戒、阶梯扫射、导引和截弹。矿井、沉船宝藏、末地城、试炼密室补给和掠夺者前哨站各有 30% 概率掉落其对应模板。玩家模板弹的最长寿命为 65 刻，不跨重启保留，普通弹幕仍可恢复。截弹针仅拦截调用方明确标记的非玩家敌方弹幕。已用测试发射器验证，正式敌方 STG 发射器尚未接入该标记。
- [祭坛防具与武器](src/main/java/cc/thonly/reverie_dreams/paper/specialweapons/GuardWeapons.java)中，天狗手盾 600 耐久，举盾 7 刻后开始格挡。花洋伞最多撑 2 秒，冷却 5 秒，给持伞者和活体坐骑速度 III、抗性 II，每刻最多清除或反弹 8 枚可见、正面飞来的外来弹体。伞的数值以主 Mod 代码为准。
- 伊吹瓢按住 3 秒完成饮用，消耗 10 耐久，冷却 130 秒，力量、速度、跳跃提升、反胃持续 60 秒。非想之剑命中有 11% 概率引雷，雨天另有 15% 概率发射风弹，同一攻击者每秒最多触发一次风弹，雷雨时额外点燃 2 秒。伊吹瓢在强化台还能用鬼角修理。
- [祝风御币](src/main/java/cc/thonly/reverie_dreams/paper/specialweapons/WindBlessing.java)命中有 33% 概率从眼前发射风弹，雨天提高到 50%。雨中潜行并按住右键 5 秒，周围非敌对生物和玩家获得 3 分钟幸运 II、1 分钟再生 I。施法后先从饱和度扣 5 点，不足部分向上取整扣饥饿值，冷却 6 分钟。和博丽御币一样可用铁锭、清净符或境界符札修理。两件天气武器通过 [SpellWeather](src/main/java/cc/thonly/reverie_dreams/paper/specialweapons/SpellWeather.java) 调用锁定版本的 `Level.isRaining()` 和 `Level.isThundering()`，计算天气过渡中的雨强与雷强。升级 Paper 时需复核这两个接口。
- [毘沙门天的宝塔](src/main/java/cc/thonly/reverie_dreams/paper/specialweapons/Pagoda.java)右键扇射五发，每发伤害 7，点燃 4 秒，耗 1 耐久、冷却 6 秒。潜行使用耗 10 耐久，冷却 45 秒。12 秒内触发 7 次，每次打击最近的三个可见敌人，造成 5 点伤害并点燃 3 秒，给本人和附近队友幸运 II、力量 I 和抗火。每次施法对每个目标只判定一次铜币掉落，直射概率 15%，领域 6%，需敌对生物且允许生物掉落。用烈焰粉修理。
- [鵺之三叉戟和冈格尼尔](src/main/java/cc/thonly/reverie_dreams/paper/specialweapons/ThrownWeapons.java)都能用下界合金锭修理，生存投掷消耗 1 点耐久。鵺之三叉戟右键蓄力至少 10 刻后松开投掷，近战对守卫者额外造成 4 点伤害，主手或副手在水中持有时获得海豚的恩惠。冈格尼尔按住右键冲锋，在第 10 至 335 刻按换手键（默认 F）投掷，需攻击冷却就绪。主 Mod 用客户端专用左键消息，Paper 松开右键只会收枪。弹体使用原生三叉戟，[显示实体](src/main/java/cc/thonly/reverie_dreams/paper/specialweapons/TridentVisual.java)复用主 Mod 模型，飞行中的冈格尼尔有两片旋转刃，落地后保留一片。
- [魔法扫帚](src/main/java/cc/thonly/reverie_dreams/paper/specialweapons/MagicBrooms.java)右键方块放置在上方，只有主人可骑乘、攻击和潜行直击回收。按跳跃上升，前进时抬头爬升、低头俯冲，冲刺加速至 1.8 倍。松开方向键逐步悬停，潜行下车。生存模式每骑乘 40 刻消耗 1 点耐久，悬停也计时。耐久上限 600，载体死亡返还原物，耗尽不返还。手持扫帚下落近战额外伤害为 2 加上每格 0.5，最多计算 6 格。绑定弹幕后潜行右键方块优先发射。
- 原版客户端使用隐形猪和临时展示实体。骑乘输入由[服务端](src/main/java/cc/thonly/reverie_dreams/paper/specialweapons/BroomFlight.java)处理。首次骑乘保留标记，若服务端已有 `touhou_people_can_fly` 进度则触发 `riding_broom`。Paper 尚无完整的主 Mod 进度树，骑乘视角与位置待客户端核对。
- [八卦炉](src/main/java/cc/thonly/reverie_dreams/paper/specialweapons/BaguaFurnaces.java)有 200 点耐久。右键发射火球，消耗 1 点，冷却 1 秒。直击基础伤害 5 点，成功后再尝试造成 3 点火焰伤害，仍受原版受伤间隔限制。2.5 格内溅射伤害随距离从 3 衰减至 0.5，排除主人和直击目标。命中点燃 2 秒，不点燃地面。
- 潜行按住右键 2 秒部署八卦炉，起手后可站起，消耗 10 点耐久，冷却 40 秒。炉体随区块保存，最多活动 600 刻，主人离线、死亡或跨世界时停火。锁定 40 格以内可见的敌人，失去目标后继续沿当前方向发射，每 10 刻造成 8 点弹幕伤害。[追踪和碰撞](src/main/java/cc/thonly/reverie_dreams/paper/specialweapons/DeployedFurnace.java)直接调用[主 Mod 的光束算法](../common/src/main/java/cc/thonly/reverie_dreams/entity/misc/spark/)。原版客户端使用六段显示实体表现光束，无法复现 Mod 客户端的加色渲染和环形特效。
- [万宝槌](src/main/java/cc/thonly/reverie_dreams/paper/specialweapons/Manpozuchi.java)潜行右键作用于自己或点击的生物。和主 Mod 一样，首次设为 1 倍，之后每次缩小 0.1 倍，到 0.2 倍后下一次恢复。档位保存在目标身上。万宝槌有 59 点耐久，金锭可修。挖掘按木镐处理，落下重击按原生重锤结算，最多计算 12 格落差。伤害上限沿用锁定版本的致密附魔系数。
- [被诅咒的诱饵人偶](src/main/java/cc/thonly/reverie_dreams/paper/specialweapons/CursedDecoys.java)右键方块，在上方放置替身，给予隐身 8 秒、速度 I 10 秒，冷却 20 秒。同一玩家在周围 64 格内只能放一个。每 10 刻吸引周围 16 格内能看见人偶、可攻击它且正追击主人或记得主人攻击的生物。人偶死亡或满 15 秒时，对周围 4 格内的敌人及与它交战的生物造成 6 点魔法伤害，附加发光 10 秒和虚弱 5 秒。排除玩家、已驯服生物和首领。人偶不存档。[仇恨读写](src/main/java/cc/thonly/reverie_dreams/paper/specialweapons/MobHostility.java)依赖锁定版本的公开方法，升级 Paper 时需要复核。
- [凤蝶纹扇](src/main/java/cc/thonly/reverie_dreams/paper/danmaku/PapilioFlight.java)从眼前发射七枚彩蝶，每枚基础伤害为 4，射程 32 格，冷却 3 秒，右键不消耗耐久。先取可见的锁定目标，再取准星直接指向的目标。没有锁定时可辅助瞄准。七条曲线在 6～23 刻内合拢，避开友方和自家宠物。原版客户端用同色粒子近似主 Mod 的拖尾，前三格留空。
- [喇叭枪](src/main/java/cc/thonly/reverie_dreams/paper/specialweapons/GunsService.java)右键后第 2、4、6 刻各尝试发射一次，每次重取视线与库存。生存模式至少有 1 个 Power 才能起手，成功发射每发扣 1 个，只有第一发成功时扣 1 点耐久，冷却 10 刻。中途换成同型号另一把枪不会继承剩下的射击。自然之力每轮发射 5 枚泡弹，每个目标每轮最多受 3 次有效伤害，三轮分开计数。
- [月都枪械](src/main/java/cc/thonly/reverie_dreams/paper/specialweapons/LunarInput.java)右键开火，一式步枪和四式冲锋枪可按住连射。空枪有弹匣时先换弹，自动枪换好继续开火。潜行短按右键换弹，优先使用副手同型弹匣，生存模式退回原有余弹。每支枪的冷却独立，一至五式容量分别为 30、15、8、40、5 发，射击间隔为 3、7、16、1、24 刻。
- 潜行按住右键满 6 刻瞄准，松开右键射击。也可瞄准时按换手键（默认 F）开火，自动枪再按一次停火。用过换手键后松开右键只收枪，先退出潜行也能取消。原版客户端没有主 Mod 的瞄准攻击包、开镜画面和姿势动画。直接与生物交互只处理一次开火或换弹。辅助瞄准以 5° 搜索可见敌人，修正偏差的 35%，上限 1.5°，不预判移动，五式开镜完全手动。
- [月都弹匣](src/main/craftengine/reverie_dreams/configuration/specialweapons.yml) 保留五种空匣和对应装填配方。梦境水晶镐现在需要魇晶，梦世界战利品尚未接入。面粉和榻榻米角共享四小麦方形，额外提供同成本的 T 形和 L 形排列，参见[同格配方处理](src/main/craftengine/reverie_dreams/configuration/recipe-compat.yml)。
- [角色卡](src/main/java/cc/thonly/reverie_dreams/paper/npc/NPCInteraction.java) 统一使用 `role_card`，组别由 `role_card_id` 持久化数据决定。用 [NPC 同步脚本](scripts/sync_npc_roles.py) 核验角色注册、角色池和祭坛的名称、颜色、产量。同一脚本还核验主 Mod 皮肤配置、角色与换装绑定及四语名称。

### 羊毛台阶与楼梯

[16 色羊毛](src/main/craftengine/reverie_dreams/configuration/wool.yml)沿用主 Mod 的 32 条配方、80 个模型，单件可作 100 刻燃料。用橡木同形状态处理碰撞、合并、转角和含水，用展示实体呈现外观。原版剪刀按羊毛采速 5 生效。CraftEngine 26.8.2 会给羊毛追加隔断振动标签，[服务器端校正](src/main/java/cc/thonly/reverie_dreams/paper/tools/WoolToolTags.java)只处理带本项目剪刀标签的自定义形态，保留振动衰减和原版整块的隔断，CE 重载时重绑。升级 CE 后需要连同标签代理复测。展示实体旋转无法逐面还原原版 `uvlock`，尚未在真人客户端核对纹理方向。

### 菜肴与摆盘

- [菜肴](src/main/java/cc/thonly/reverie_dreams/paper/kitchen/CuisineItem.java)普通右键食用，潜行右键放下，生存模式每次成功放置消耗一份。164 道菜使用主 Mod 对应的方块模型，拆下仍是可食用物品。绊线载体无碰撞，选框高半格，横向比原版菜肴宽。
- [食品同步](scripts/sync_foods.py)核对 262 个条目的饥饿、饱和度、食用动作和容器等数据。属性数不再额外增加饱食度。瓶装牛奶可在满饱食度时饮用，清除状态并提供 90 秒防醉。
- [饮品效果](src/main/java/cc/thonly/reverie_dreams/paper/food/BeverageSpecialEffects.java)同步 46 款饮品和 22 种属性。[每杯结算](src/main/java/cc/thonly/reverie_dreams/paper/food/BeverageConsumeContext.java)先解酒再计算醉意，同级正面效果延长，低阶时长折半合入高阶，最多 5 分钟。醉意三级延长反胃和虚弱，四级继续饮酒会加重反应。防醉期间只阻止新增醉意和酒精导致的反胃、虚弱、失明。两项状态独立计时，原版客户端用物品栏上方文字提示变化，饮品详情常显。
- [摆盘同步](scripts/sync_cuisine.py)校验 165 个菜肴与盘子、93 个其他食物、50 个杯装饮品的原始模型引用。显示物品仅供渲染。
- [盘子](src/main/java/cc/thonly/reverie_dreams/paper/plate/PlateController.java)用三个石英和一个物品展示框合成。普通右键放一份菜或一杯饮品，已有内容时右键取下。潜行右键直接食用点击的那一侧，原版容器余物留在盘中。展示丢失时从区块里的库存重建，餐厅菜的预订信息与侧杯分开保存。
- [盘子状态](scripts/sync_plate.py)按主 Mod 的四个朝向、有无侧杯和三种支撑核验全部 24 种组合，复用原盘模型及贴图。下半砖合并成双层时，盘子随之升高。纯净客户端选框使用绊线的半格高度，不能随支撑下移或单独勾勒杯子，按点击的横向位置选槽。草径台阶状态已保留，待对应方块接入。第三方模型没有已知边界时按单位物品估算缩放。

### 水稻与作物

- 一份大米可以合成两粒水稻种子。12 种作物都能种在原版耕地和稻田上。种子与收获食材的堆肥成功率分别为 30% 和 60%。[作物同步脚本](scripts/sync_farming.py)从主 Mod 登记与生成资源核对物品、种子标签、成长阶段、纹理和成熟掉落。更新食材后先同步对应的食品、菜肴及工作站，再同步作物与原生配方。
- [种植逻辑](src/main/java/cc/thonly/reverie_dreams/paper/farming/FarmingModule.java)按光照、脚下及邻近耕地湿度、同种作物排列计算生长概率。稻田放下时湿度为 7，不会自然干涸或被踩坏。水稻从 0 到 4 共五个阶段，骨粉一次增加 1～3 级。成熟时右键收获 1～3 份大米和 2～3 粒种子，原地复种。伙伴收割时会用掉一粒掉落的种子。幼苗没有掉落。CE 使用绊线状态和甘蔗状态显示作物，五个水稻阶段均用原始模型，客户端选框与主 Mod 的两种高度仍有差别。
- [野外掉落](src/main/java/cc/thonly/reverie_dreams/paper/farming/FarmingDrops.java)保留短草的两次独立抽取。普通池 5% 在含水稻的 8 种种子中均分，稀有池 1% 在红薯、白萝卜、香椿和葡萄之间均分。用锄头破坏藤蔓有 10% 机会按 10 比 3 抽葡萄或葡萄种子。橡树和白桦树叶有 0.5% 机会掉香椿种子。僵尸、尸壳、僵尸村民有 3% 机会掉红薯种子，兔子有 3% 机会掉白萝卜种子。
- 橡树、白桦、深色橡树和云杉原木有 7% 机会掉松露，普通冰有 10% 机会掉魔法冰。流浪者额外以 25% 概率掉冰鳞。原版 Monster 类生物有 35% 机会同时掉 Power 和 Point，各为 1～2 个。生物附加掉落受 `MOB_DROPS` 控制。

### 药研、石磨与晒药竹匾

- 手持原料右键放入一份。药研和石磨空手右键研磨，每 4 刻最多计 1 次，当前配方需要 8 次。完成后再右键取出。空置时空手右键查看配方。成熟大豆现在会掉落大豆与种子。石磨可将大豆磨成豆浆，再与黑盐合成豆腐。
- 晒药竹匾有四个独立槽位，可投放蕨、蒲公英或兰花。上方露天、天气无雨且日照充足时，每秒累计 20 刻，共需 1,200 刻。空手查看各槽进度，潜行空手从最后一格开始取回，未晒完会返还原物。干药草可用药研制成药草粉。
- [工作站模块](src/main/java/cc/thonly/reverie_dreams/paper/workshop/WorkshopController.java)随 CE 区块保存物品、进度和转轮角度，配方 ID、所需工作量或产物变化时重新计数。菜单只展示配方，不提供漏斗接口。[同步脚本](scripts/sync_workshops.py)引用主 Mod 的原模型和界面图，使用独立的 `reverie_dreams:workshop` 字体。药研和竹匾无碰撞，石磨用原版仙人掌状态近似，原生五盒碰撞与三个选择框尚未精确还原。翻页按钮的放大效果和转轮动画待图形客户端确认。

### 六种草药制剂

用工作台无序合成，每次得到 2 份，每组最多 16 份。按住使用键两秒，药膏用涂抹动作，其他用进食动作。满饱食也可使用。中途松开或用药条件消失时保留原物。

| 物品 | 原料 | 使用条件与效果 |
| --- | --- | --- |
| 药草膏 | 药草粉、黏液球 | 仅受伤且没有药草恢复时可用。8 秒内分四次各恢复 1 点生命。 |
| 止毒散 | 药草粉、木炭 | 解除中毒，15 秒内防止中毒。 |
| 清心丸 | 药草粉、紫水晶碎片 | 仅失明、黑暗或反胃时可用，清除这三种状态。 |
| 温身药 | 干药草、烈焰粉 | 清除冻结进度并防冻 3 分钟。 |
| 清凉膏 | 药草粉、黏土球、海带 | 立刻灭火，1 分钟内把燃烧时间限制在 2 秒以内，仍会受火焰和岩浆伤害。 |
| 潜水丸 | 药草粉、干药草、海带 | 2 分钟内隔刻抑制水下耗氧，仍会溺水。 |

[药效逻辑](src/main/java/cc/thonly/reverie_dreams/paper/food/HerbalTreatment.java)按玩家在线刻计时，退出和重启保留剩余时间。牛奶、正常死亡和图腾复活会清除药效。原版客户端用粒子提示，无法显示主 Mod 的自定义状态图标。状态保存在玩家数据中，原版效果命令不能直接操作这些计时器。

### Bad Apple!!

[祭坛配方](../common/src/generated/resources/data/reverie_dreams/gensokyo_altar_recipe/bad_apple.json)用金苹果作核心，得到可食用的 `bad_apple`。每组 16 个，饱腹时也能吃，食用需 32 刻，恢复 4 点饥饿值和 9.6 点饱和度。主 Mod 只引用金苹果的食品属性，没有再生或伤害吸收效果。唱片是另一种物品。

[播放逻辑](src/main/java/cc/thonly/reverie_dreams/paper/item/prop/BadAppleItemBehaviour.java)开服时异步调用[原解码器](../common/src/main/java/cc/thonly/reverie_dreams/server/dialog/video/BadAppleVideo.java)。所有人共享一份压缩帧，每人有独立进度。未就绪或本人正在播放时不能再次食用。音乐从脚下的方块响起，附近玩家可听见。15 刻后食用者每刻收到一帧原版对话框，冻结时暂停更新。点“返回”只停止自己的画面和声音。客户端包只需现有音频、模型、贴图及文本，视频数据留在服务端。

### 唱片

[曲目注册](src/main/java/cc/thonly/reverie_dreams/paper/album/AlbumRegistry.java)在 Paper 启动时读取主 Mod 生成的曲目。10 张唱片使用原版唱片机，比较器输出 6。播放期间输出红石强度 15。唱片 `bad-apple` 和食物 `bad_apple` 引用同一份音频，不能互相替代。11 张通用结构箱战利品表另有一次 20% 的机会等权抽取一张唱片。

### 符卡与战技

[构建入口](gradle/spellcards.gradle)直接编译主 Mod 的图案工厂和数据类型。[图案库](src/main/java/cc/thonly/reverie_dreams/paper/spellcard/PatternLibrary.java)按源注册顺序收集带工厂的图案。目录有普通 344、困难 352、Extra 162、Phantasm 13 张卡面。缺少工厂的条目不能制成符卡。

[卡片](src/stg/java/cc/thonly/reverie_dreams/item/danmaku/PatternItems.java)用 `reverie_dreams:danmaku_pattern` 保存完整图案 ID，按原版 `item_model` 选用主 Mod 的独立模型。每个图案有自己的冷却组，符卡有 3 点耐久，战技无耐久。右键施放，冷却取图案时长，符卡最短 40 刻，战技最短 10 刻。最后一次使用后留下耗尽的收藏品，创造模式免耗。空白、耗尽和图案无效的物品不提供锁定。

[结构箱](src/main/java/cc/thonly/reverie_dreams/paper/spellcard/StructureRewards.java)按完整战利品表 ID 选取。23 张表独立进行 25% 和 12% 两次抽取，每次从有工厂的 621 张东方符卡中等权抽一张。主线两次都取完整卡池，可能抽到同一张。另有 11 张通用表独立尝试 30% 的生命或 Bomb 碎片（1～3 个）和 20% 的对应成品（1 个），保留原版掉落、种子和轨迹模板。

[`/touhou pattern <id>`](src/main/java/cc/thonly/reverie_dreams/paper/command/PatternCommand.java)使用 Paper 的游戏管理员权限检查和 `reverie_dreams.admin.pattern` 权限节点。执行者须为玩家。支持符卡、战技和练习图案，使用完整 ID，例如 `/touhou pattern reverie_dreams:touhou/th06/s01_002_normal`。未注册、只含卡面或背包已满时不发放。

[时间线](../common/src/main/java/cc/thonly/reverie_dreams/data/danmaku/stg/runtime/DanmakuPatternRuntime.java)和[运动计算](../common/src/main/java/cc/thonly/reverie_dreams/data/danmaku/stg/motion/DanmakuMotionState.java)直接使用主 Mod 源码。[Paper 弹体](src/main/java/cc/thonly/reverie_dreams/paper/danmaku/SpellFlight.java)走普通弹幕共用的命中、拦截、擦弹和消弹逻辑。内置东方符卡与其使魔每个图案实例共用每刻 48 发、同时 384 弹和 16 束激光的限制。发射者战败时清除所持弹体，离开维度则沿用最后的位置。

[激光](src/stg/java/cc/thonly/reverie_dreams/entity/misc/DanmakuLaserEntity.java)先显示预警线，激活后每个目标每 10 刻尝试一次伤害。移动光束沿用主线的前端增长、尾部推进和整段扫掠判定。普通客户端通过原版展示实体、粒子和 32 格内的 Boss 栏表现时间线，无法完全复刻主 Mod 的自绘光效。

### 锁定与冲刺

[战斗控制](src/main/java/cc/thonly/reverie_dreams/paper/danmaku/CombatControls.java)可以通过命令使用。原版客户端无法上报主 Mod 自定义按键，快捷操作默认关闭。使用 `/touhou combat controls on` 后持续到断线或执行 `/touhou combat controls off`，月都枪开镜和冈格尼尔蓄力优先。

| 命令 | 开启快捷操作后 | 效果 |
| --- | --- | --- |
| `/touhou combat lock` | 手持射手物品按换手键 | 在 32 格内选敌。准星直指优先，其次选取 25° 内可见的敌人。直接点中才会选中玩家或中立生物。 |
| `/touhou combat unlock` | 锁定后停步再按换手键，准星对准同一目标或空处 | 解除锁定并结束本轮计分。若准星直指另一目标，快捷键切换目标，保留得分和资源。 |
| `/touhou combat dash [forward\|back\|left\|right]` | 锁定后按住方向加换手键 | 冲刺 5 刻，消耗 20 灵力，冷却 40 刻。可提前 4 刻输入，命令不指定方向时读取移动输入，静止时向后。 |
| `/touhou combat bomb` | 锁定后潜行加换手键 | 先查副手，再查物品栏 36 格。需要目标可见，受 Bomb 自身冷却约束。 |
| `/touhou combat status` | 屏幕上方显示当前目标和状态 | 查看灵力、擦弹、精准、受击、Bomb 次数和当前得分。 |

[锁定服务](src/main/java/cc/thonly/reverie_dreams/paper/danmaku/DanmakuCombat.java)读取主线 `danmaku_shooters` 和嵌套 `danmaku_item`，45 个来源 ID 均已在 CE 定义。普通射击在 5° 内辅助瞄准。锁定后瞄向目标中心，适用的弹型会预判非玩家的横向移动。开镜狙击保持手动。视线受阻时停止追踪，连续 10 刻后解除锁定。锁定且潜行时，弹幕判定箱缩为边长 0.24 格的立方体。

[灵力](../common/src/main/java/cc/thonly/reverie_dreams/data/danmaku/DanmakuResources.java)与[分数](../common/src/main/java/cc/thonly/reverie_dreams/data/danmaku/SpellScore.java)直接使用主线源码。普通擦弹恢复 2 灵力，冲刺最初 3 刻内首次擦弹再恢复 10。解除锁定不能重置灵力、空中冲刺或冷却。当前 HUD 使用原版 Boss 栏，尚未复现 Mod 的镜头、准星、震动和 STG 视角。

### 战斗饰品

三个工作台配方共用一个[披风栏](src/main/java/cc/thonly/reverie_dreams/paper/wardrobe/CombatCharm.java)。`/touhou wardrobe` 的四格从左到右为角饰、翼饰、尾饰、披风。可替换披风，不占用胸甲栏，未佩戴的饰品不生效。原来三个外观槽位的物品和可见性保留。

- [天狗羽结](../common/src/generated/resources/data/reverie_dreams/recipe/tengu_charm.json)把冲刺冷却缩短至 30 刻，允许两次空中冲刺。
- [擦弹铃](../common/src/generated/resources/data/reverie_dreams/recipe/graze_bell.json)将每发擦弹的灵力回复提高至 4，精准冲刺另返还 15。
- [博丽飘带](../common/src/generated/resources/data/reverie_dreams/recipe/hakurei_ribbon.json)锁定后可在空中按住跳跃上升，配合潜行缓降。每秒消耗 15 点灵力，累计持续 60 刻。脚下真实接地后补满飞行时间，耗尽灵力后要松开跳跃重按。没有摔落保护。

### Bomb 与擦弹

- [Bomb](src/main/java/cc/thonly/reverie_dreams/paper/specialitems2/BombService.java)每次消耗 1 个，冷却 40 刻，创造模式只计冷却。以使用者碰撞箱向三轴各扩展 20 格，清除有敌方主人的弹幕。每发奖励 1 点，合并为一组掉在脚下，最多 24 点。无主弹、自己和友方的弹幕保留。普通客户端用电火花、金色粒子及音效表现 24 刻冲击波。
- [擦弹](src/main/java/cc/thonly/reverie_dreams/paper/danmaku/GrazeTracker.java)检查弹幕每刻实际飞过的整段，遇到阻挡或命中即截断。每发可给不同玩家各计一次，3 刻内的额外擦弹只省略提示音。直接被命中、处在膨胀碰撞箱内、旁观或创造、玩家发射、无主和友军的弹幕均不计入。锁定时每次有效擦弹都会计分。

### 天狗摄影

- [天狗相机](src/main/java/cc/thonly/reverie_dreams/paper/photography/TenguCamera.java)由祭坛合成。生存拍摄需携带空照片，创造免检。按主 Mod 原生回包流程，拍摄不扣纸和耐久。潜行右键调焦，默认 75，每次加 1，上限 110。普通客户端无法回传主 Mod 的截图，服务端按快门时的视线在已加载区块中分批投射，范围 64 格。生成 128×128 锁定地图。使用地图色和最多 32 个可见生物的简化轮廓，动态方块、局部几何、材质、光影与客户端截图有差异。每人同时处理一张，背包无空位时不发图。
- [相册](src/main/java/cc/thonly/reverie_dreams/paper/photography/PhotoAlbum.java)用一张皮革、两张纸、一根线合成。另一只手拿已填地图时存入一张，无图或已满时轮换，潜行取出首张。最多 27 张，保留名称和地图编号。使用潜影盒基材禁止嵌套，拦截放置与发射。
- [姬海棠果的手机](src/main/java/cc/thonly/reverie_dreams/paper/photography/HatateFlash.java)闪光后，自己失明 15 刻、夜视 60 刻。以脚下方块为中心，沿三轴各延伸 16 格。敌人发光 100 刻，玩家失明 20 刻，其余生物 60 刻，清除有敌方主人的弹幕。冷却 120 刻，生存每次磨损 1，沿用 `hurtWithoutBreaking` 保留最后 1 点。主 Mod 香霖堂的 `outside_world` 箱含手机和相机，天狗聚落的 `press` 箱含相机。相关战利品和聚落新闻工作仍待移植。

### 角色刷怪蛋

[195 个刷怪蛋](src/main/craftengine/reverie_dreams/configuration/npc-eggs.yml)的 ID 使用 `reverie_dreams:redirecting/<角色>_spawn_egg`，例如 `reverie_dreams:redirecting/reimu_spawn_egg`。[同步脚本](scripts/sync_npc_eggs.py)核对主线角色、作品排序、染色、模型和四语名称。纯净客户端没有主 Mod 的专属创造栏。

- [角色生成](src/main/java/cc/thonly/reverie_dreams/paper/npc/NPCSpawnEggs.java)直接生成普通状态的无主角色，使用角色默认皮肤。支持主副手、碰撞表面、液体源和发射器。角色、假人和骑乘关系建立后才扣蛋，原物品槽被换掉会回滚，创造模式保留物品。
- [刷怪笼](src/main/java/cc/thonly/reverie_dreams/paper/npc/NPCSpawners.java)遵守 Paper 的刷怪笼开关和禁止刷怪蛋改写设置。笼内保存带角色标记的狼，生成后恢复伙伴外观。原版客户端预览和附近实体计数受狼载体限制。试炼刷怪笼同步更新普通与不祥配置。

### 伙伴进食

- [饥饿与恢复](src/main/java/cc/thonly/reverie_dreams/paper/npc/NPCNutrition.java)沿用主 Mod 的饥饿、饱和度、消耗和回血顺序。新伙伴从 20 / 20 开始。移动和饥饿效果增加消耗，先扣饱和度。受伤时才能触发回血或饥饿伤害，饥饿伤害不会继续扣到半血以下。
- [进食目标](src/main/java/cc/thonly/reverie_dreams/paper/npc/NPCMeals.java)优先从副手向前寻找食物，跳过四个护甲槽。普通伙伴饥饿度低于 10，或受伤且未满 20 时会找食物。幽幽子满血时也会把背包食物吃到饥饿度 20。打开伙伴背包后，跟随按钮显示实时饥饿度和饱和度。
- 伙伴能在水平 15 格的搜索范围内寻找已经加载的餐盘，抵达后等待 40 刻。待机时只取够得到的菜。关闭 `mobGriefing`、菜品属于餐厅或伙伴正在上班接单时不会取走。进食前复查物品和归属，保留侧杯。

### NPC 皮肤和衣装

主人潜行空手打开伙伴背包。支持换装的角色可右击第 26 格“停留”打开衣装页，左击仍为停留。白旗恢复默认，彩旗选择衣装。只允许同世界、存活、在线且在 32 格内的主人操作。衣装 ID 和原有角色身份分别保存，死亡档案也保留衣装。假人随区块重新加载或重启重建，持久身份使用狼载体 UUID。

服务器在 `plugins/ReverieDreams/config.yml` 设置 `npc.skins`，重启生效。未配置时使用 `on-demand`。

| 模式 | 服务器行为 |
| --- | --- |
| `on-demand` | 仅当有玩家追踪假人并且本地没有有效签名时，才向 [MineSkin v2](https://docs.mineskin.org/) 提交该款皮肤。使用 unlisted 可见性。 |
| `cache-only` | 只读本机缓存，不上传。没有有效签名时显示默认模型。 |
| `off` | 不读取受保护皮肤和签名缓存，不发起网络请求。 |

[签名队列](src/main/java/cc/thonly/reverie_dreams/paper/npc/SkinResolver.java)在后台按款合并，串行提交并遵守限流。若需 API 凭据，在服务端进程环境设置 `MINESKIN_API_KEY`。不要将凭据写进配置或资源包。管理员通过 `/touhou skins` 查看当前模式、第三方皮肤数、就绪数、待办数、缓存命中数、请求数和失败数。对应权限为 `reverie_dreams.admin.skins`。遇到连续失败时先检查服务器到 MineSkin 的网络、限额及当前平台的原生运行库。

服务端插件内只有受保护的 PAK2 皮肤及运行库。客户端 CE 包不包含这些文件或原图。PNG 在内存中短暂解密，签名通过 Paper 的 Mojang 验证后，按图片 SHA-256 和手臂模型密封保存至插件目录的 `skin-cache/`，不在存档中保存签名。换机后旧缓存可能无法读取。**unlisted 仍会把 PNG 发给 MineSkin 并通过 Mojang 分发。收到皮肤的客户端能取得纹理地址，不能保证原图保密。** 禁止第三方收图的服务器应在首次启动前选择 `off` 或 `cache-only`。

#### 第三方皮肤选择器

[自定义皮肤更换工具](src/main/java/cc/thonly/reverie_dreams/paper/npc/CustomSkinDialog.java)用 8 个任意染料围住 1 根木棍合成。主手或副手持工具右击伙伴，点击名字换肤，第一行恢复该角色的默认名字和外观。创造模式可以查看未招募或其他人的角色，只有主人能提交。对话框有效期两分钟，确认时必须仍持原工具、同世界且距离不超过 64 格。工具不消耗，角色身份、背包和工作保持不变。

服主需要在 `plugins/ReverieDreams/custom-skins/` 放置已获授权的主 Mod 格式文件，重启后加载。以仓库内公开测试样例为例，将以下文件按相同的相对路径放到该目录。

- [声明文件](../common/src/main/resources/data/reverie_dreams/custom_skin_config/test/test_custom_skin.json)位于 `data/reverie_dreams/custom_skin_config/test/test_custom_skin.json`。字段 `id` 为 `reverie_dreams:test/test_custom_skin`，`model_type` 可选 `slim` 或默认的 `wide`。未指定 `icon` 时使用村民刷怪蛋。
- 图片位于 `assets/reverie_dreams/textures/entity/player/skin/test/test_custom_skin.png`。路径取自声明的命名空间和 ID，支持 64×64 或 64×32，最大 1 MiB。自定义名称使用 `entity.reverie_dreams.test.test_custom_skin` 翻译键，缺少译文时回退到 ID 路径。

[加载器](src/main/java/cc/thonly/reverie_dreams/paper/npc/CustomSkins.java)忽略重名、缺图或越界的配置。服务端不会自动把扩展目录加入客户端资源包。图片和内置衣装共用上述签名策略，`on-demand` 会向 MineSkin 发送图片，相同图片和手臂模型可复用签名。不要把希望保密的明文文件放在公开托管目录。披风和鞘翅贴图尚不能随签名更换。未安装扩展时工具仍可还原默认外观。

### 未发布版本的破坏性改动

弹幕从每色一个物品改为每种一个物品携带染色组件。删除 176 个旧彩色 ID、176 条重复染色适配、19 个旧角色卡 ID、`danmaku_recipe_creator` 和 `spell_card_template` 两个旧物品以及旧食材别名。当前图纸与模板分别使用 `danmaku_shape_blueprint` 和 `danmaku_trajectory_template`。主 Mod 的图纸**配方**仍叫 `danmaku_recipe_creator`。移除不消耗魇晶的旧梦境水晶镐配方。旧枪和弹匣物品 `weapon_of_the_moon`、`magazine` 已移除，改用 `lunar_type_1_rifle` 和 `lunar_type_1_magazine`。一式仍引用原枪模型和 `magazine` 配方 ID。没有自动迁移历史 Paper 物品、容器或测试世界。

### 仍需开发或验收

1. **生存获取与功能物品**。祭坛产物已齐。道具和武器还缺 12 项，包括梦境系列、幻想乡指南针、稻草人、Fumo 许可证与三种乐器。普通弹幕已覆盖可制作种类。仍需核对不同工具对方块的右键优先级，以及旧版脚本符卡、Boss 战和 STG 流程。
2. **NPC 与经营**。Paper 有 195 个角色记录，使用狼载体与假人。主 Mod [NPCWorkModes](../common/src/main/java/cc/thonly/reverie_dreams/registry/content/NPCWorkModes.java) 当前有 12 个内置工作模式。[Paper 能力表](src/main/java/cc/thonly/reverie_dreams/paper/npc/NPCWorkMode.java) 标记可用 7 个，演奏、钓鱼、顾客、厨师、服务员已列出，暂不可用。已有 12 种作物、18 条工具规则和 25 条装备规则，仍需核对实际行为和获取途径。
3. **世界与客户端**。主 Mod 的幻想乡、梦世界、月球、冥界和 NPC 原型场共 5 个维度。Paper 有可选的 [幻想乡世界插件](src/worldBootstrap/resources/config.yml)，默认关闭。当前工作树缺少世界验证所需的 `migration/fixtures` 采样文件，恢复并核对源指纹前不能用普通服验证替代世界验收。玩家背包操作、铁砧、战斗手感、模型、碰撞、座位、声音和客户端资源分发仍需实机检查，尚未确认 Folia 兼容。
4. **境界与御札**。当前的鸟居门框检测和跨维度逻辑需要真实世界提供门框，测试门框只在临时服生成。现有世界生成插件不接受带结构锚点的整份地图。还缺夜间开门的庭园幽灵，裂隙的透明度动画、石像碰撞与薄符选择框也与主 Mod 有差别。

## 本轮验收范围

2026-12-30 在本机回环地址执行，独立编译、109 项 JUnit、17 项 Python 回归测试以及原生配方、外观与战斗饰品、御札、隙间、祭坛武器、摄影、Bad Apple!!、工作站、药物、符卡、唱片、建筑状态、羊毛、角色、刷怪蛋、食品、菜肴、餐盘和作物同步检查通过。水稻场景下 Paper 首启通过 7,769 条断言，重启通过 6,389 条，两次均包含相同的注册检查。两个进程正常退出，没有服务端 ERROR 或 CE 配置诊断项。此前羊毛和伙伴进食各有一次因 Mojang 公钥服务超时失败，最新两次启动与重载均通过。上一次单独验证境界与隙间时，新建空白高维度记录了一条 `Empty height range` 警告，未验证真实地形生成。

- 插件内 432 份弹幕配方、27 份图案、104 份祭坛配方、24 份工作站配方和药草标签与主 Mod 源文件逐字节一致。实服核对全部 432 种弹幕产物的弹型、染色、耐久、数量与扣料。另核对 39 组强化台维修材料。祭坛 104 条均成功合成且只取出一次，含 7 种轨迹模板。另测了金狐尾升级九尾时每侧少一张御札均不扣料，补足后成功升级。
- 强化台检查了等级存取、实付宝玉返还、换装和退桶。16 种玩家轨迹均由正式服务发射，另对三拍、折壁、穿针、贴地、警戒、导引、截弹做动态检查。普通弹幕、部分领取的酿酒批次、NPC、厨房和祭坛另做重启检查。
- 两次 `ce reload all` 均生成 7,393 个客户端包文件，含 2,605 个本命名空间的模型。ZIP 完整性和选定资源引用通过检查。月都与特殊武器清单中的 19 个源模型、6 份纹理，以及祭坛武器的 23 个模型、17 份纹理以及 `bagua` 和 `tick_wave` 音效均与原稿一致，手盾双态、冈格尼尔及其飞行模型、鵺之三叉戟、万宝槌、诱饵、八卦炉、扫帚及其展示模型的分派也通过核对。摄影三件物品的分派、三份纹理、三个模型、四语文本和快门音效亦核对。两次重载均未出现此前的 120 条重复模型警告。门、栅栏门、活板门和压力板通过 [CE 状态模板](src/main/craftengine/reverie_dreams/configuration/building-states.yml)引用[原模型](src/main/craftengine/building-shared-assets.json)，压力板按下时使用 `_down`。
- [第三方皮肤场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/SkinSelectorChecks.java)首启另通过 47 项检查、重启 28 项。回环玩家实际点击 5 次对话框，覆盖非主人只读、换物和超距失效、副手换肤、重启保留名称、主手恢复默认和不消耗工具。实服为 `cache-only`，不验证在线签名后的客户端显示。单测使用模拟签名返回验证跨 ID 同图去重和离线复用。
- [饮品场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/BeveragePlayerChecks.java)首启另通过 152 项检查、重启 24 项。覆盖全部 46 款的实际提示与单品效果、醉意四级、防醉和醒酒顺序、跨杯叠加、日夜与满月、取消饮用、主副手返瓶、两项计时跨重启和牛奶清除。四种语言已核对。
- [伙伴进食场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/AppetitePlayerChecks.java)首启另通过 91 项检查、重启 30 项。覆盖受伤回血、饥饿、换槽、幽幽子、被预订的菜、关闭生物破坏、两位伙伴抢一盘菜、实际寻路取食、两份档案按身份分别保存、饱食值和消耗跨重启。四种语言核对了食物信息和 12 个工作模式。
- [餐盘场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/PlatePlayerChecks.java)首启另通过 83 项检查、重启 51 项，回环玩家分别发送 16 次、1 次操作。包括全部 24 种状态的偏移、缩放、旋转和无碰撞，主副手、取消交互与进食、空瓶、掉落取消、丢失展示实体后自动恢复、下半砖升降与支撑拆除、跨重启预订和三件物品独立返还。
- [水稻场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/RicePlayerChecks.java)首启及重启的玩家检查分别为 63、26 项，协议操作 8、2 次。检查稻田干湿、混合耕地、同种邻居、播种、取消、骨粉扣料、收割复种、重启后保留 2 级、拆撑只掉泥土与副手播种。伙伴验证包含种稻、收割与扣留一粒复种。70 份作物模型和 70 份纹理、四语各 25 条核对通过。首次注册时绊线状态不足，重新分配后两种受影响的御札和全部作物均可用。野外概率边界通过固定随机值测试，尚未逐项实测自然落叶、爆炸和锄头耗尽的事件顺序。
- [菜肴场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/CuisinePlayerChecks.java)首启另通过 43 项检查、重启 26 项，回环玩家分别发送 10 次、1 次操作。覆盖进食、牛奶、黄油容器、取消放置、生存和创造放置、重启拆除与单份掉落。检查了 164 种方块的模型和碰撞、308 个显示物品的选择器与模型、含稻谷在内的 309 份纹理和四语名称。
- [刷怪蛋场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/EggPlayerChecks.java)首启另通过 63 项检查、重启 32 项。回环玩家首启发送 12 次操作，重启发送 2 次。195 件实际物品均核对 ID、堆叠、颜色、模型条件和四语名称。抽测主副手、创造、半砖和水源、玩家或实体事件取消、换槽回滚、发射器、普通笼出怪与原版狼蛋改写、跨重启身份及试炼笼两套配置。尚未跑完整试炼。
- [羊毛场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/WoolPlayerChecks.java)首启另通过 45 项检查、重启 29 项。回环玩家首启发送 8 次操作，重启发送 1 次。实测 32 条合成、燃料、合并台阶、含水、楼梯转角与拆除复直、跨重启与单次掉落。两次启动和 CE 重载均核对 [1,376 个状态](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/WoolStateChecks.java)的碰撞、显示物、旋转、剪刀速度和振动标签。
- [建筑交互场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/BuildingPlayerChecks.java)首启另通过 50 项检查、重启 38 项。回环玩家首启发送 8 次操作，重启发送 4 次。核对四种方块放置、开合、上下门、压力板受压和复位、重启和单次掉落。两次均从 [CE 运行时](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/BuildingStateChecks.java)取出 29 个方块的 1,198 个状态，在 23 个原版载体上按客户端包逐项核对主线派发与旋转、UV 锁定，另有 127 份模型与原件一致。
- [结构箱场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/StructurePlayerChecks.java)首启另通过 136 项检查、重启 26 项。回环玩家首启发送 20 次操作，重启发送 2 次。核对全部箱表、概率边界、621 个可抽取位置、原生填箱和取消、非 OP 玩家授权和撤权、命令补全、满背包、三种发放及重启后卡片和战技的 ID。[唱片检查](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/AlbumPlayerChecks.java)通过 10 张唱片插入、存储、播放、红石输出、退片和最后一张跨重启继续播放。客户端收到 10 个不同的播放事件和 9+1 次停止事件，未用真人客户端试听。
- [符卡实战场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/PatternPlayerChecks.java)首启另通过 99 项检查、重启 40 项。回环玩家首启发送 9 次操作，重启发送 2 次，均含 1 次传送确认。两次遍历全部 871 项，按主线 ID 对照工厂、原始帧数、卡面和四种颜色。逐件验证序列化和冷却分组，检查跨类别替换、未注册 ID、装饰使魔、耗尽与重染后的重启持久化。客户端包逐张核对独立模型、物品定义、贴图和四语文本。
- [施放检查](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/SpellPlayerChecks.java)为全部 621 个内置图案创建运行时，实放练习扇、战技和 `th06/s01_002_normal`，检查同图案换卡、同时施放、三次耗尽、创造免耗、实际命中、标题栏和声音包。[弹道检查](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/SpellFlightChecks.java)覆盖分裂、变形、停止染白、再加速、使魔公转、移动光束、激光遮挡和扫射、每刻发射限制、光束数量限制和死亡清理。尚未逐卡实放全部时间线，也没有真人客户端画面验收。
- [药物场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/MedicinePlayerChecks.java)首启另通过 79 项检查、重启 26 项。回环玩家首启发送 22 次操作，重启发送 2 次，分别含 2 次和 1 次传送确认。检查六种配方、40 刻动作、取消和松手、完成前失去用药条件、低饱食四次回血、止毒和清心范围、副手和创造、冻结锁归属、燃烧伤害、40 刻耗氧 20 点、溺水、重启和牛奶。客户端包中的六张贴图、模型、物品定义与四语文本均已核对。
- 此前的[工作站场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/WorkshopPlayerChecks.java)首启另通过 214 项检查、重启 106 项。回环玩家首启发送 26 次操作，重启发送 3 次，分别含 3 次和 1 次传送确认。按主线原始配方逐条核对 23 份手动加工的实际产物，竹匾实走 1,200 有效刻。检查收获、豆腐、取消、防重复、晴雨昼夜、遮挡、反向取回、重启续作与拆除。
- 此前单独运行的[蝶扇与连发场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/FanPlayerChecks.java)首启另通过 90 项检查、重启 23 项。该场景玩家首启发送 11 次操作，重启发送 0 次。核对七色、空中实际位置与寿命、锁定优先、准星前沿、辅助、宠物保护、交互方块和绑定优先、生成取消，以及喇叭枪的换枪、转向、补料、主副手、近墙、创造、耗材和重启。关闭测试目标的受击间隔后，自然之力三轮分别命中 3 次。
- 此前单独运行的[披风栏场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/CapePlayerChecks.java)首启另通过 74 项检查、重启 26 项。该场景玩家首启发送 9 次操作，重启发送 0 次。实测旧三栏装备保留、满包拒绝取下、互换三件饰品、擦弹铃回复 19 点、天狗连续两次空中冲刺且第三次被拒。飘带按速度包回传 60 次实际移动，覆盖上升、缓降、暂停、耗尽、空中伪着地无效与实心地面恢复。重启后改名飘带只返还一次。
- 此前的[战斗场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/CombatPlayerChecks.java)首启另通过 96 项检查、重启 23 项。回环玩家首启发送 11 次操作，重启发送 0 次。核对默认换手、保护取消、视锥与直指选敌、发射方向、手动开镜、判定箱、遮挡宽限、受击与取消、两发擦弹只返还一次精准奖励、移动冲刺、快捷 Bomb 和重锁冷却。协议玩家收到 26 次 HUD 更新与 13 次自身速度包。
- 此前的[Bad Apple!! 场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/BadApplePlayerChecks.java)首启另通过 50 项检查、重启 25 项。回环玩家首启发送 8 次操作，重启发送 0 次。主客分别收到 114 帧和 18 帧，每帧有 1,024 个双字符像素。两人各收到 3 次播放、1 次停止。另测满饱食、取消、防重、冒用他人 ID、创造副手、断线重启。逐帧离线检查覆盖 4,381 帧和异常输入，未真人试听或观看。
- 此前的[Bomb 与擦弹场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/GrazePlayerChecks.java)首启另通过 58 项检查、重启 23 项。回环玩家首启发送 4 次操作，重启发送 0 次。核对 51 发敌弹的单组奖励上限、无敌弹不掉点、双手与取消、快捷调用顺序、两人共用弹道、慢弹不重复、先擦后撞、隔墙截断。两人各收到 4 次释放音、分别收到 3 次和 2 次擦弹提示音，两个音效文件与原稿一致。
- 此前的[摄影场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/PhotoPlayerChecks.java)首启另通过 82 项检查、重启 25 项。回环玩家首启发送 25 次操作，重启发送 3 次。红柱遮挡蓝墙，视野从 75 调至 110 后红柱从 12 像素变为 23 像素。另测两手拍摄与存取、满包拒绝、取消使用、相册 27 张上限及原地图 16,384 个像素重启一致。两名协议玩家验证手机冷却、磨损、同队、宠物和弹幕来源。
- 此前的[扫帚场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/BroomPlayerChecks.java)首启另通过 78 项检查、重启 38 项。回环玩家首启发送 22 次操作，重启发送 8 次。实测地面攻击 4 点、2 格下落暴击 10.5 点、10 格下落暴击 13.5 点。攻击由服务端指定落差和着地状态。两名协议玩家验证所有权，另测墙体碰撞、升降、横移、冲刺、悬停、生存与创造磨损、重启续计、取消回收、死亡与最终损毁。
- 此前的[八卦炉场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/BaguaPlayerChecks.java)首启另通过 71 项检查、重启 29 项。回环玩家发送 18 次操作。覆盖发射取消、主副手和方块使用、直击与溅射、早放和切槽、部署、光束遮挡与转向、伤害来源和间隔、最后一点耐久、重启时离线停火和恢复、600 刻到期。插件包含主 Mod 的三份光束算法类，不包含服务端依赖。
- 此前的[万宝槌](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/MalletDecoyChecks.java)和[诱饵](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/DecoyChecks.java)首启另通过 80 项检查、重启 24 项。回环玩家首启发送 23 次操作，重启发送 3 次。测得 12 格和 28 格重击均为 30.5 点，致密 II 从 20 格重击为 42.5 点。检查缩放周期、耗尽保留和重启后的下一档、诱饵放置与限额、仇恨与视线、被击破和超时引爆。未实测多人客户端。
- 此前单独运行的[投掷玩家场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/TridentPlayerChecks.java)首启另通过 69 项检查、重启 27 项。该场景玩家发送 20 次操作，验证早放、取消发射、最后一点耐久投掷和拾取、忠诚回收、激流离水与重新入水、创造和生存投掷。重启后原主人只拾回一把冈格尼尔，鵺之三叉戟耗尽时保留自定义名称。尚未验收真人客户端的旋转、朝向和动作。
- 此前单独运行的[武器玩家场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/WeaponPlayerChecks.java)首启另通过 230 项检查、重启 25 项。该场景玩家发送 55 次操作，包含使用物品、点击方块、潜行、松开、换手及切槽。服务端还触发真实窗口点击、调用射击和攻击。验证背包只剩一个空位时不能解绑、经验不足不扣料、生存消耗两级和 1 点剪刀耐久、创造免费、余弹和破损状态跨重启保留，另核对 32 组维修材料。月都三式一次射击 8 枚弹丸，弹匣和枪耐久各减 1。修复后可恢复近战。
- [防御与天气场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/GuardPlayerChecks.java)核对手盾第 7 刻后的正背面受击、花洋伞消弹与反射、伊吹瓢中断与耗尽。非想之剑采用固定随机输入的脚本攻击，未抽样真人触发率。一次重启曾在探针同步加载区块时触发 Paper 监视器，改为异步加载再回主线程后，首启和重启均未再触发。
- [祝风与宝塔场景](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/BlessingPlayerChecks.java)使用协议玩家验证天气和姿势打断、扣费和范围、扇射角度和点燃、领域筛选及持续时间。五个敌人中最近的三个可见目标各命中 7 次，另两个各 0 次。掉币概率、重复命中和恢复状态另用[确定性测试](src/test/java/cc/thonly/reverie_dreams/paper/danmaku/PagodaShotTest.java)验证，未进行多人同队实测。
- [月都枪械测试](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/LunarPlayerChecks.java)实测一式 3 刻、四式 1 刻连射间隔。覆盖副手换匣、退回余弹、瞄准减速、松开单发、换手键开火与停止、装填后连射、打空和损坏停火、换到同型号另一支枪、遮挡和五式手动瞄准。协议玩家未渲染开镜动画。
- [投射测试](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/RelicPlayerChecks.java)验证了御币分槽扣料与绑定优先、玉枝延时转向和点燃、飞刀穿过达到两次上限的目标并命中后方目标、亡灵额外伤害、常规免伤与八枚霰弹单独结算。重启测试预设一次有效命中，两把同排飞刀只再造成一次伤害。首领和玩家狙击倍率用实际实体调用伤害规则，没有第二名真人玩家对战。CE 包内 3 张贴图与 4 个模型和主 Mod 原稿一致。
- 此前的境界与隙间回环场景首启另通过 99 项玩家检查，重启另通过 37 项。服务端触发窗口点击，检查三槽、满背包、隐藏、改名、鞘翅共存、重启后卸下、祭坛展示、小铃换装和越界关窗。皮肤缓存查找 3 次，提交 0 次。资源包内 148 对骨骼模型与物品定义、960 个盒体和 24 张原稿贴图已核对。
- [御札与境界测试](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/OfudaSmokeChecks.java)由回环玩家发送使用物品与点击方块的协议包。验证空放不扣、清净保留正面效果、照妖、投掷封魔、受伤解封及退魔直击 11 点、范围 7.5 点。警戒符实测点亮红石灯，强度 15，燃尽不掉落。镇宅符清除已有目标，禁止重新获取目标的事件与随机瞬移事件由探针派发。
- 境界测试使用空白的 1,536 格高维度和临时门框，服务端定位玩家。验证残缺门框拒绝供奉、点亮消耗一个铜锭且亮度为 6、反复激活免费、穿过门框才迁移、按原侧返回、双向裂隙与传送冷却。重启后首次进度、石像亮度、贴符主人、时限与路线均已恢复，临时裂隙不保留。已核对 12 张符纸和石像贴图及原始裂隙贴图。

- [隙间与药效测试](src/integrationTest/java/cc/thonly/reverie_dreams/smoke/GapSmokeChecks.java)从服务端发来的 13 个原生页面中选取 12 次操作，覆盖跨维度记录、删除、目标回退和更换物品后拒绝旧操作。实测未到访或高度不足时不开门，单向门消失后双向门仍可用。协议玩家喝药返瓶、喝奶清除效果，服务端施加致命伤。第一次恢复满血并跨维度返回，第二次才消耗图腾。重启后球上位置、选中槽与未用完的药效都已恢复，未持图腾也成功返回。

本次没有真人登录，鼠标操作、战斗手感和客户端渲染未验收。没有验证独立世界插件或 Polymer，没有更新正式 `build/dist`。

## 重跑差异核对

在仓库根目录使用 Python 3.10+ 和 PyYAML。以下命令只读取项目源码和资源。指定 `--output` 或 `--report` 可以把逐条结果写到本机工作区。

```powershell
python -B paper/scripts/test_content_coverage.py
python -B paper/scripts/sync_npc_roles.py --check
python -B paper/scripts/sync_npc_eggs.py --check
python -B paper/scripts/sync_wearables.py --check
python -B paper/scripts/sync_ofuda.py --check
python -B paper/scripts/sync_rifts.py --check
python -B paper/scripts/sync_relics.py --check
python -B paper/scripts/sync_photography.py --check
python -B paper/scripts/sync_bad_apple.py --check
python -B paper/scripts/sync_combat_trinkets.py --check
python -B paper/scripts/sync_workshops.py --check
python -B paper/scripts/sync_medicine.py --check
python -B paper/scripts/sync_spellcards.py --check
python -B paper/scripts/sync_albums.py --check
python -B paper/scripts/sync_building_states.py --check
python -B paper/scripts/sync_wool.py --check
python -B paper/scripts/sync_foods.py --check
python -B paper/scripts/sync_cuisine.py --check
python -B paper/scripts/sync_plate.py --check
python -B paper/scripts/sync_farming.py --check
python -B paper/scripts/audit_content_coverage.py --output .agent/workspaces/paper-audit/data/coverage.json
python -B paper/scripts/sync_native_recipes.py --check --report .agent/workspaces/paper-audit/data/native.json
```

[覆盖核对脚本](scripts/audit_content_coverage.py) 保留完整命名空间和子路径，检查重复来源。`missing` 是未对应的源文件，`extra` 是 Paper 独有 ID，`differences` 记录已映射字段差异，`unresolvedReferences` 列出已登记但缺少依赖的工作站配方。`resolved` 仅统计有源文件、通过已支持字段对照、且没有已知缺失引用的条目。`linked` 表示直接使用主 Mod 文件，JAR 中的实际内容由构建测试复核。`missingInputRows` 和 `outputOnlyGaps` 按原料是否缺失分组，`specialItems` 列出当前道具和武器缺口与枪械字段差异。`maintenanceDifferences` 对照已定义武器的耗尽保留和强化台维修资格，`maintenancePending` 列出主 Mod 可修但 Paper 尚未定义的武器，`maintenanceUnknownIds` 和 `maintenanceUnmappedClasses` 提醒检查无法关联的 ID 和类型。材料及实际交易另用实服验证。`registryAudit` 和 `historicalRemainingFromOriginalAudit` 保存早期迁移范围，`sourceChangedSinceSnapshot` 只表示源码摘要变化。`playerTrajectories` 单列轨迹 ID 与来源分配。`routeDifferences` 会报告宝箱路径错误、未映射或有差异的工作台配方、祭坛的未解析依赖。脚本不推断生存可得性、物品外观或进度解锁。

[原生配方脚本](scripts/sync_native_recipes.py) 的 `--check` 仅检查 `standard-extra.yml` 是否需同步。去掉该选项会更新此 CE 文件。NPC 脚本不带 `--check` 时会更新 Paper 角色数据和四个翻译片段。[饰品脚本](scripts/sync_wearables.py)校验三种槽位、标签、模型和祭坛产物，生成 Paper 引用清单、物品和四语片段。[摄影脚本](scripts/sync_photography.py)从现有模型、物品、相册配方、祭坛和快门事件同步 CE 配置、四语文本和资源引用。[Bad Apple!! 脚本](scripts/sync_bad_apple.py)复用主线物品定义、祭坛产物、食品参数和已有资源。三种缺少食用说明的语言在 Paper 片段补译。[战斗饰品脚本](scripts/sync_combat_trinkets.py)核对披风槽标签、源物品和模型，更新 CE 物品与四语说明。[药物脚本](scripts/sync_medicine.py)检查注册类型、动作、药效时长和模型，保留主线已有词条，补译其余文本。[符卡脚本](scripts/sync_spellcards.py)核对全部卡面选择器、图层和四语文本，更新两个本体和四种展示载体的 CE 配置与资源引用。以上脚本均不写主 Mod 资源。主 Mod 数据如需修改，按仓库规范修改 Provider 并使用根 `datagen` 任务。

## 构建与临时服验证

[独立入口](standalone/settings.gradle) 复用 [Paper 构建脚本](build.gradle)，不需要配置其他加载器。离线构建需要已初始化的 Gradle、Paper 和 CE 缓存。默认从 `paper/run` 查找 CE。若缓存另存，可在 PowerShell 将 `RD_PAPER_RUNTIME` 设置成已有运行缓存的绝对路径，在隔离工程根使用以下命令做单独编译。Paper 编译还使用该目录中的 `versions/26.1.2/paper-26.1.2.jar` 和 `libraries/com/mojang/datafixerupper/9.0.19/datafixerupper-9.0.19.jar`。另需相同缓存内的 Netty `netty-buffer` 和 `netty-common` 4.2.7.Final。这四份依赖只用于编译，与 CE 及其代理一样受 [SHA-256 锁](gradle.properties) 约束。可用 `-Ppaper_runtime_root` 单独指定服务端缓存根目录，未设置该参数和环境变量时从 CE 插件所在的 `plugins` 上一级查找。升级时要复核服务端签名和行为。

```powershell
$runtime = $env:RD_PAPER_RUNTIME
$ce = "$runtime/plugins/craft-engine-paper-plugin-26.8.2.jar"
$proxy = "$runtime/plugins/CraftEngine/libs/net/momirealms/craft-engine-bukkit-proxy/20260830_2307/craft-engine-bukkit-proxy-20260830_2307.jar"
& .\gradle\queued-gradle.ps1 -p paper/standalone :paper:compileJava --offline --no-daemon --console=plain --max-workers=2 "-Pcraft_engine_runtime_jar=$ce" "-Pcraft_engine_proxy_jar=$proxy"
if ($LASTEXITCODE -ne 0) { throw "Paper compile failed ($LASTEXITCODE)" }
```

多窗口构建按仓库 `AGENTS.md` 第 10.4 节排队并隔离所有项目输出和项目缓存。旧副本可以从隔离工程根用主仓库 `gradle/queued-gradle.ps1` 的绝对路径调用。实服验证使用 `E:/Temp/reverie-dreams-tests/<唯一任务标识>/` 下的独立构建目录。验证任务为 `:paper:test :paper:jar :paper:smokeProbeJar`。主插件实际由 `shadowJar` 输出，测试会组装 CE 目录。构建中间文件不作为正式交付包。

只有在本人接受 [Minecraft EULA](https://aka.ms/MinecraftEULA) 后，才可调用 [实服脚本](scripts/run_smoke.py)。传入 `--accept-eula`、`--runtime-root`、`--test-root` 和 `--build-dir`。测试根需明确指定，构建目录应包含 `libs` 和 `craftengine`。脚本新建只监听 `127.0.0.1` 的独立世界，执行首启、API 探针、真实熔炉、`ce reload all`、资源包校验、保存及重启。每阶段记录进程和错误，最终写出 `smoke-result.json`。脚本负责停服，外层调用方需在 `finally` 中核对进程退出、路径和链接后清理整个一次性目录，只保留精简证据。

可选的 `--player-library` 指向同一测试根下单独的 npm 前缀目录，内含 `minecraft-protocol@1.68.0`，使用 `npm install --prefix <目录> --ignore-scripts --no-audit --no-fund minecraft-protocol@1.68.0` 安装。普通服探针通过后，[回环测试玩家](scripts/smoke_player.cjs)以离线身份登录，记录传送、窗口、库存及实体元数据包。测试服强制用 `cache-only`，服内探针对该玩家的实际窗口触发点击事件。该测试不启动图形客户端，也不下载资源包。

传入 `--player-suite weapons` 可在回环玩家流程中加入武器与强化台测试，`--player-suite tridents` 加入投掷、激流与拾取测试，`--player-suite relics` 加入万宝槌与诱饵测试，`--player-suite bagua` 加入八卦炉测试，`--player-suite broom` 加入扫帚测试，`--player-suite photo` 加入摄影测试，`--player-suite graze` 加入 Bomb 与擦弹测试，`--player-suite apple` 加入 Bad Apple!! 测试，`--player-suite combat` 加入锁定与冲刺测试。扫帚、摄影、擦弹、Bad Apple!! 和锁定测试仅在首启增加一个临时回环访客。`--player-suite cape` 单独检查披风栏及战斗饰品。`--player-suite fan` 检查凤蝶纹扇、喇叭枪和自然之力。`--player-suite workshop` 检查药研、石磨、晒药竹匾与大豆收获。`--player-suite medicine` 检查六种草药制剂。`--player-suite pattern` 遍历内置符卡与战技，并进行施放与弹道测试。`--player-suite rewards` 验证结构箱、图案命令和唱片。`--player-suite building` 检查门、栅栏门、活板门和压力板。`--player-suite wool` 检查羊毛台阶和楼梯。`--player-suite eggs` 检查角色刷怪蛋。`--player-suite cuisine` 检查菜肴食用与放置。`--player-suite plate` 检查双槽餐盘和下半砖。`--player-suite appetite` 检查伙伴进食、抢菜和重启存档。`--player-suite beverage` 检查饮品、醉意和防醉。`--player-suite selector` 检查第三方皮肤选择、还原和权限。`--player-suite rice` 检查水稻、稻田、施肥与收成。玩家场景选项和 `--gate-probe`、`--world` 互斥。

额外传入 `--gate-probe` 需同时启用回环玩家并先构建 `:paper:zipWorldDatapack`。它为御札测试添加项目的空白高维度，服务端搭建与原门尺寸相同的临时门框并定位玩家，协议端发送右键、投掷、饮用和原生对话框点击包。与加载真实地形的 `--world` 互斥，不能据此推断主地图可玩。

## 部署注意事项

- 测试服使用 `block.serverside-blocks` 为 6000，羊毛台阶与楼梯新增 1,376 个状态，总占用 5,288 个。载入 CraftEngine 内部包、默认模板和 `reverie_dreams`。正式服还需核对其他内容包占用的状态槽，并保留 `CraftEngine/cache/custom_block_states.json` 等分配缓存。
- `craftengine/reverie_dreams` 是服务器内容。客户端包由 CraftEngine 生成，需另行配置托管和分发。探针 JAR 仅供测试。独立世界插件、高度数据包和地图数据需另行核对，勿直接覆盖原世界。
- 本轮开发未更新正式 `build/dist`，没有部署到已有服务器。
