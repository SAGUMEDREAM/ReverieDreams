# 幻想乡配置与迁移

修改世界玩法请使用原版 `/gamerule reverie_dreams:<规则名> <值>`。同一服务器的各个存档独立记录。举例，`/gamerule reverie_dreams:do_ghost true` 同时开启幽灵自然生成和相关遭遇。

| 规则名 | 默认值 | 生效范围 |
| --- | --- | --- |
| do_ghost | false | 幽灵自然生成和遭遇 |
| do_fairy_spawning | true | 妖精自然生成 |
| do_aquatic_spawning | true | 模组水生生物自然生成 |
| do_gensokyo_npcs | true | 居民活动和补充，关闭后保留已有居民 |
| protect_gensokyo_buildings | true | 新增建筑防刷区域，人间之里、三月精之家和自定义 ID 仍独立生效 |
| protect_gensokyo_from_creepers | true | 幻想乡苦力怕爆炸的方块保护 |
| free_choice_of_role | false | 自由选择角色 |
| allow_multiplayer_time_stop | false | 多人普通玩家时停权限 |
| max_upgraded_health | 40 | 玩家后续升级上限，1–1024 |
| max_npc_upgraded_health | 1024 | NPC 后续升级上限，1–1024 |
| allow_manual_customer_mode | false | 手动设置顾客 |
| npc_claim_empty_chests | true | 分类时占用空箱 |
| npc_auto_logistics | true | 是否接取新搬运任务，当前搬运可完成 |

## 服主操作

所有路径相对于 `config/`。升级前请备份旧配置，尤其注意旧文件可能包含明文密钥。

- `reverie_dreams.json` 管理通用维护和性能参数。区块压缩变更需重启。
- 主菜单或单人游戏中可在模组配置 → 本地服务端设置 → 幻想乡调整边境之地和博丽大结界。
- 在 `reverie_dreams.json` 中设置 `"enableGensokyoFarLands": true` 并重启游戏或服务端，即可在幻想乡生成边境之地。默认关闭。用 `"gensokyoFarLandsStart": 12550824` 指定起始距离（1～29,999,983 格，修改后需重启）。固定地图外，X 或 Z 绝对值达到该值时出现边境之墙，两个方向都达到时出现层状的边境之角。只影响新生成的区块。
- `reverie_dreams.json` 中的 `"forceGensokyoBoundaryReturn": true` 控制博丽大结界的玩家拉回。设为 `false` 后，非旁观玩家可传送到结界外并停留。旁观玩家始终豁免。结界碰撞、方块保护和生物限制保持不变。
- `reverie_dreams/ai.json` 管理 `enabled`、`provider`、`generation`、`limits`。环境变量 `REVERIE_DREAMS_AI_API_KEY` 优先于 `provider.apiKey`，只在请求时读取。建议使用环境变量并清空文件中的旧密钥。AI 服务还受玩家偏好及 NPC 能力限制。
- `reverie_dreams/npc.json` 管理 NPC 工作、餐厅与音乐参数，工作判断时读取。
- `reverie_dreams/regions.json` 管理防刷范围。首次加载优先继承原有 `reverie_dreams-regions.json`，保留旧文件。新路径已存在时只读新路径。
- `reverie_dreams/compatibility.json` 管理原版别名及平台兼容选项，重启生效。别名省略时沿用开发环境默认值。

管理员可用 `/touhou config reload` 重载全部可热更配置，或在末尾加 `ai`、`npc`、`regions` 单独重载。失败时保留运行中的设置。启动时 AI 文件无效会单独停用 AI，修复后可重新加载。`/touhou config status` 显示版本、AI 开关、区域数量及上次完整重载检测到的待重启变更。感叹号表示对应配置加载异常。

## 开发约定

世界玩法放入游戏规则。服务器成本、上限与算法参数由服务端文件管理。仅本机使用的画面、音频仍用三个 `*-client.json`。需要服务端知道的个人偏好归 PlayerSettings，单个 NPC 的偏好归实体持久化。奖励、权重、标签和商店数据使用数据包与 `/reload`。菜单只展示服务端授权的操作，执行前再校验。

主文件版本 2 把旧玩法字段留在隐藏的 `legacyGameplay` 中，为尚未打开的旧世界保留迁移输入。旧存档通过已有的 do_ghost 和未补齐的规则集识别，在原版填充默认值之前按存档执行一次。幽灵沿用旧配置与旧规则的逻辑与，其他项只补缺失值。迁移版本与导入清单保存在该世界的 `reverie_dreams:game_rule_migration` 中。重载配置不会再次导入。新逻辑禁止读取已标记废弃的玩法字段。

边境之地设置在每次打开存档时读取，保存后退出并重新进入存档即可生效，无需重启整个游戏。删除区块文件前先退出存档，重新进入后被删除的区块会按新设置生成。当前运行中的世界保持原生成参数。

边境之地采用低/高两组16倍频噪声及8倍频选择噪声的旧版异常插值机制。经典128格纵向范围等比映射到幻想乡整个高度，海平面以下的密度空腔充水。起始位置受4格密度网格插值影响，可能在所设距离前3格出现过渡。地形随世界种子变化。已有区块需重新生成才能更新。
