# ReverieDreams Paper + CraftEngine

目标环境为 Minecraft / Paper 26.1.2 build 74、CraftEngine 26.8.2 和 Java 25。核心插件由 [paper-plugin.yml](src/main/resources/paper-plugin.yml) 引导，CraftEngine 必需，BetterModel 和独立世界插件为可选依赖。Paper 端仍处于迁移阶段。

## 与主 Mod 的进度

本表按 2026-12-30 本地工作树核对。基线提交为 `c7b81a5de`，包含工作区当时已修改的主 Mod 弹幕耐久。统计使用 `common/src/main/resources` 和 `common/src/generated/resources` 两棵树。数字表示资源或数据覆盖，无法直接换算成可玩完成度。

| 对照项 | Paper 对应数 / 主 Mod 源数 | 已核对与缺口 |
| --- | ---: | --- |
| 物品定义 | 691 / 2,505 | 按 `reverie_dreams:路径` 对照 `items`。尚无同名项的 1,814 个文件中含 871 个符卡、195 个重定向和 308 个摆盘物品文件。 |
| 方块状态 | 297 / 640 | 以 CE 方块与家具 ID 的并集匹配 `blockstates`。缺口包括 164 个菜肴方块状态。碰撞、连接规则和摆放方向仍需逐项验证。 |
| 原生配方 | 335 / 506 | 覆盖项核对输入、排列、产物、数量、分组、烹饪字段及已支持的弹匣组件。另有 171 条没有直接映射。 |
| 弹幕制作 | 432 / 432 | 27 个可制作弹型，每型 16 色。打包时读取主 Mod 的原始配方。 |
| 弹幕图案 | 27 / 27 | 使用原始 6×6 矩阵。普通弹型与轨迹是两套数据，当前支持 11 种常规轨迹。 |
| 厨房 | 163 / 163 | 快照逐字段核对。原料别名、相同材料的配方选择和玩家实际操作仍需区分。 |
| 酿酒 | 46 / 46 | 快照逐字段核对，支持不同配方的每批份数及已取出状态。 |
| 幻想乡祭坛 | 57 / 104 | 尚缺 47 条。已登记的 57 条中有 19 条缺少产物定义，另外 38 条通过静态引用检查。角色卡由 19 个变体适配，档案复活未接入。 |
| 其他加工 | 0 / 24 | 研磨 21 条、碾磨 2 条、草药晾晒 1 条尚无对应的独立 Paper 配方模块。 |

CE 源配置从 965 个物品、229 个方块、70 个家具和 524 条配方更新到 **985 个物品、229 个方块、70 个家具、560 条配方**。家具物品计入物品总数。294 个无同名主 Mod 物品文件的定义包括 176 个旧彩色弹幕、92 个内部建筑模型和 19 个角色卡变体。CE 的服务器加载日志还会统计引擎内置项。

560 条配方分为 335 条直接映射、203 条动态染色适配和 22 条兼容配方。二至五式月都弹匣的四个源配方沿用 `minecraft` 命名空间，CE ID 保持 `reverie_dreams`。未直接映射的 171 条按导出器首先遇到的原因归类，含缺少产物 161 条、缺少材料 3 条、结果组件需单独处理 4 条、配方类型需单独处理 2 条、跨命名空间 1 条。其中主 Mod 的动态弹幕染色由 CE 分项支持。

### 本轮玩法与兼容处理

- [弹幕与强化](src/main/java/cc/thonly/reverie_dreams/paper/danmakucrafting/DanmakuCraftingRules.java) 保留旧 `danmaku_recipe_creator`、`spell_card_template` 和 176 个旧彩色物品 ID。新图纸与模板使用 `danmaku_shape_blueprint`、`danmaku_trajectory_template`。新增 16 种弹型直接携带颜色组件。配置与主 Mod 的 27 种耐久、冷却和判定大小对照，普通弹幕末发消耗，强化弹幕耗尽后可补弹。已有物品沿用栈中的耐久上限，没有批量改存档。
- 玩家强化台每次消耗 1 个材料。Power 补 15% 耐久并向上取整，Power 方块补满。弹幕核心重置速度、伤害、数量和耐久，保留轨迹。牛奶桶清除轨迹并在材料槽返还空桶。数量强化和整块补弹扣 2 级，其余已支持操作扣 1 级，创造模式免经验。插件直接调用无玩家的控制器接口不扣玩家等级。武器绑定、解绑和专用武器维护仍需单独迁移。
- [月都弹匣](src/main/craftengine/reverie_dreams/configuration/specialweapons.yml) 五种型号合成时为空，按各自装填配方使用 Power 方块和火药。梦境镐新增魇晶配方，梦世界战利品尚未接入，保留原 Paper 合成入口。面粉和榻榻米角共享四小麦方形，额外提供同成本的 T 形和 L 形排列，见 [兼容配方](src/main/craftengine/reverie_dreams/configuration/recipe-compat.yml)。
- 厨房支持新旧竹笋 ID。大青竹笋当前作为食材使用。酿酒开工时记录本批产量，旧档无该字段时沿用 9 份，已领取的份数按存档保留。新批次妖精雨露出 3 份，气保健出 4 份。
- [资源组装](src/main/craftengine/reverie_dreams/ASSET-SOURCES.md) 使用现有模型、分拆后的独立纹理、矿物调色板和图集。角色历史元数据里的 109 条旧皮肤 PNG 路径已失效。保留角色身份与存档，未随包提供的外观回退到默认显示。没有提取受限皮肤。

### 仍需开发或验收

1. **生存获取与功能物品**。祭坛缺失产物包括迷你八卦炉、冈格尼尔、魔法扫帚等。优先补齐行为、产物和获取链。普通弹幕已覆盖可制作种类，激光等未列出的弹型、更多轨迹、脚本符卡、Boss 战和 STG 流程仍存在差距。
2. **NPC 与经营**。Paper 有 110 个角色记录，使用狼载体与假人。主 Mod [NPCWorkModes](../common/src/main/java/cc/thonly/reverie_dreams/registry/content/NPCWorkModes.java) 当前有 12 个内置工作模式。[Paper 能力表](src/main/java/cc/thonly/reverie_dreams/paper/npc/NPCWorkMode.java) 标记可用 7 个，演奏、钓鱼、顾客未实现，烹饪和上菜尚无枚举项。已有 11 种作物、18 条工具规则和 25 条装备规则，仍需核对实际行为和获取途径。
3. **世界与客户端**。主 Mod 的幻想乡、梦世界、月球、冥界和 NPC 原型场共 5 个维度。Paper 有可选的 [幻想乡世界插件](src/worldBootstrap/resources/config.yml)，默认关闭。当前工作树缺少世界验证所需的 `migration/fixtures` 采样文件，恢复并核对源指纹前不能用普通服验证替代世界验收。玩家背包操作、铁砧、战斗手感、模型、碰撞、座位、声音和客户端资源分发仍需实机检查，尚未确认 Folia 兼容。

## 重跑差异核对

在仓库根目录使用 Python 3.10+ 和 PyYAML。以下命令只读取项目数据。指定 `--output` 或 `--report` 可以把逐条结果写到本机工作区。

```powershell
python -B paper/scripts/test_content_coverage.py
python -B paper/scripts/audit_content_coverage.py --output .agent/workspaces/paper-audit/data/coverage.json
python -B paper/scripts/sync_native_recipes.py --check --report .agent/workspaces/paper-audit/data/native.json
```

[覆盖核对脚本](scripts/audit_content_coverage.py) 保留完整命名空间和子路径，检查重复来源。`missing` 是未对应的源文件，`extra` 是 Paper 独有 ID，`differences` 记录已映射字段差异，`unresolvedReferences` 列出已登记但缺少依赖的工作站配方。`linked` 表示直接使用主 Mod 文件，JAR 中的实际内容由构建测试复核。脚本不推断生存可得性、物品外观或进度解锁。

[原生配方脚本](scripts/sync_native_recipes.py) 的 `--check` 仅检查 `standard-extra.yml` 是否需同步。去掉该选项会更新此 CE 文件。脚本不写主 Mod 资源。主 Mod 数据如需修改，按仓库规范修改 Provider 并使用根 `datagen` 任务。

## 构建与临时服验证

[独立入口](standalone/settings.gradle) 复用 [Paper 构建脚本](build.gradle)，不需要配置其他加载器。离线构建需要已初始化的 Gradle、Paper 和 CE 缓存。默认从 `paper/run` 查找 CE。若缓存另存，可在 PowerShell 将 `RD_PAPER_RUNTIME` 设置成已有运行缓存的绝对路径，使用以下命令做单独编译。两个 JAR 都受 [SHA-256 锁](gradle.properties) 约束。

```powershell
$runtime = $env:RD_PAPER_RUNTIME
$ce = "$runtime/plugins/craft-engine-paper-plugin-26.8.2.jar"
$proxy = "$runtime/plugins/CraftEngine/libs/net/momirealms/craft-engine-bukkit-proxy/20260830_2307/craft-engine-bukkit-proxy-20260830_2307.jar"
.\gradlew.bat -p paper/standalone :paper:compileJava --offline --no-daemon --console=plain --max-workers=2 "-Pcraft_engine_runtime_jar=$ce" "-Pcraft_engine_proxy_jar=$proxy"
```

已有其他构建任务时，按 [仓库规范](../AGENTS.md) 隔离所有项目输出和项目缓存。实服验证使用 `E:/Temp/reverie-dreams-tests/<唯一任务标识>/` 下的独立构建目录。验证任务为 `:paper:test :paper:jar :paper:smokeProbeJar`。主插件实际由 `shadowJar` 输出，测试会组装 CE 目录。构建中间文件不作为正式交付包。

只有在本人接受 [Minecraft EULA](https://aka.ms/MinecraftEULA) 后，才可调用 [实服脚本](scripts/run_smoke.py)。传入 `--accept-eula`、`--runtime-root`、`--test-root` 和 `--build-dir`。测试根需明确指定，构建目录应包含 `libs` 和 `craftengine`。脚本新建只监听 `127.0.0.1` 的独立世界，执行首启、API 探针、真实熔炉、`ce reload all`、资源包校验、保存及重启。每阶段记录进程和错误，最终写出 `smoke-result.json`。脚本负责停服，外层调用方需在 `finally` 中核对进程退出、路径和链接后清理整个一次性目录，只保留精简证据。

## 部署注意事项

- 测试服使用 `block.serverside-blocks` 为 6000，载入 CraftEngine 内部包、默认模板和 `reverie_dreams`。正式服还需核对其他内容包占用的状态槽，并保留 `CraftEngine/cache/custom_block_states.json` 等分配缓存。
- `craftengine/reverie_dreams` 是服务器内容。客户端包由 CraftEngine 生成，需另行配置托管和分发。探针 JAR 仅供测试。独立世界插件、高度数据包和地图数据需另行核对，勿直接覆盖原世界。
- 本轮开发未更新正式 `build/dist`，没有部署到已有服务器。
