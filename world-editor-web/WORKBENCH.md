# 幻想乡作者 / AI 工作台

网页、在线 CLI 与 MCP 共用候选任务核心。支持有界查询、锚点移动/旋转、高程设置/抬降/平滑、已有群系/地表涂绘，以及预览、保存、撤销、中断恢复。只需 Node.js 22 或更新版本，没有 npm 运行依赖。

## 开始使用

仓库根目录运行：

```powershell
.\world-editor-web\start-author.ps1
```

打开 `http://127.0.0.1:3210/author.html`，终端保持运行，Ctrl+C 停止。可传 `-Port 3211`、`-Source 'E:\你的作者副本'` 或 `-NoBrowser`，也可直接运行 `node world-editor-web/server.mjs`。

默认作者源为 `.agent/workspaces/gensokyo-author/source/map.json`。持续任务存于该源目录的 `.author-jobs/`，传输日志与撤销快照存于 `.author-transfers/`。这些内容不进 Git；备份作者工作时保留整个 source 目录。旧 `map_source/gensokyo` 不会自动迁移，需要使用时显式设置 `GENSOYO_EDITOR_SOURCE`，保护其中已有工作。

1. 作者源为空时，点击“预览从正式资源导入”，核对目标后执行计划，建立独立 raw 图层副本。
2. 声明任务范围、允许图层或锚点 ID、保护范围，创建候选任务。
3. 填操作区域和数值，应用到候选。任务文件立即保存，作者地图尚未改变。
4. 查看变化热区、锚点前后占地、高程采样、填挖量与边界高差，执行静态检查。
5. 保存作者源；重启网页或服务后仍能选中任务继续操作。
6. 需要更新游戏资源时，单独预览同步计划，指定大于作者源和正式资源当前版本的 `mapVersion`，核对目标和文件后执行。

旧编辑器的同步/导入按钮现在进入工作台。旧页面持有浏览器租约，防止未广播的本地修改被覆盖；保存任务或执行传输前，先保存旧编辑器并离开该页面。正常离开立即释放，异常关闭最长约30秒过期。在线协作、未保存协作修改及正在进行的保存会话同样阻止作者发布。

## 坐标与操作

以下全部使用世界坐标，端点包含在内；无需自行减 origin。

| 参数 | 契约 |
|---|---|
| 任务 / 保护范围 | `[minX,minY,minZ,maxX,maxY,maxZ]` |
| 地形操作区域 | `[minX,minZ,maxX,maxZ]` |
| 允许图层 | `height`、`biome`、`surface` |
| 涂绘值 | 当前调色板已有的注册 ID / 方块状态字符串，不能传数字索引 |
| 空列 | `-32768` 保留，不参与平滑，不创建或填补 |
| 保护范围 | 覆盖的列及高程抬降穿过的整个 Y 段均不得修改 |

单次区域查询/任务最多262144列，可用更小 `maxColumns` 收紧预算。高程前后都须符合任务 Y 范围。锚点原始和候选完整包围盒都须在范围内；只支持所选模板的位置和四种90°旋转，保留镜像与其他字段。缩放非1的模板、NBT 内部造型、地下方块、道路网络及调色板扩展暂不属于这些操作。

```json
[
  {"key":"raise-001","type":"height.offset","region":[101,201,102,202],"delta":2},
  {"key":"level-001","type":"height.set","region":[103,201,104,202],"value":12},
  {"key":"smooth-001","type":"height.smooth","region":[101,201,104,202],"iterations":2,"blend":0.5},
  {"key":"biome-001","type":"biome.paint","region":[101,201,102,202],"value":"minecraft:plains"},
  {"key":"surface-001","type":"surface.paint","region":[101,201,102,202],"value":"minecraft:grass_block"},
  {"key":"move-001","type":"anchor.set","id":"example:house","pos":[116,12,216],"rotation":"CLOCKWISE_90"}
]
```

坐标/ID 仅为示例，按真实现场替换。每项操作有唯一 key；重试用相同 key 和参数，不会累加；同 key 不同参数拒绝。批次失败不保存前半批候选。

## AI 接入

先启动网页服务，再运行在线 CLI；接口绑定服务器配置的作者源，调用方不能指定任意文件路径。

```powershell
node world-editor-web/author-client.mjs --list
node world-editor-web/author-client.mjs world_status
node world-editor-web/author-client.mjs task_create '@request.json'
node world-editor-web/author-client.mjs task_apply '@operations-request.json'
```

`request.json` 例：`{"bounds":[100,0,200,131,127,231],"layers":["height","biome"],"anchorIds":[]}`。操作请求为 `{"id":"创建时返回的id","operations":[上述操作]}`。

| 工具 | 用途 |
|---|---|
| `world_status` / `region_query` | 地图、锚点、调色板、任务和区域查询 |
| `task_create` / `task_apply` / `task_preview` | 创建、修改和预览持久化候选 |
| `task_validate` | 静态与文件基线检查，确认 `errors` 为空 |
| `task_commit` / `task_revert` / `task_recover` | 作者源保存、受保护撤销和恢复 |
| `transfer_plan` / `transfer_inspect` | 导入/同步计划及前后 SHA |
| `transfer_commit` / `transfer_revert` / `transfer_recover` | 显式传输、撤销和恢复 |

MCP 入口 `author-mcp.mjs` 使用标准 stdio JSON-RPC，支持协议 `2025-11-25` 和 `2025-06-18` 的生命周期与工具调用，已通过官方 TypeScript SDK 1.32.3 实际连接验证。参考官方[传输规范](https://modelcontextprotocol.io/specification/2025-11-25/basic/transports)、[生命周期](https://modelcontextprotocol.io/specification/2025-11-25/basic/lifecycle)和[工具规范](https://modelcontextprotocol.io/specification/2025-11-25/server/tools)。

Codex `config.toml` 配置示例（替换为本机路径；工具不自动改用户配置）：

```toml
[mcp_servers.gensokyo_author]
command = 'D:\Program Files\nodejs\node.exe'
args = ['E:\CodeProject\JavaProject\ReverieDreams\world-editor-web\author-mcp.mjs']

[mcp_servers.gensokyo_author.env]
GENSOYO_AUTHOR_URL = 'http://127.0.0.1:3210'
```

配置房间密码时，给 CLI/MCP 进程设置 `GENSOYO_AUTHOR_PASSWORD` 和可选 `GENSOYO_AUTHOR_ROLE`；沿用编辑器登录与角色权限。viewer 可查询/检查，不能创建或发布。服务重启使会话失效时，重新连接 CLI/MCP。默认监听 localhost，无需为 AI 接入改成公网监听。

推荐 AI 顺序：查询现场 → 声明范围/允许对象/保护区 → 创建候选 → 应用操作 → 预览和检查 → 按授权保存作者源 → 单独核对并同步正式资源。检查报错时报告具体冲突，不能删除锁、放宽范围或覆盖新工作来继续。

## 恢复与交付边界

写入采用独占锁、同目录临时文件替换、持久化前后快照和文件集合日志。**多文件发布不是操作系统原子事务**；异常中断时 `.author-pending.json` 阻止工具把半写地图当完整地图使用。选择对应任务/传输的“恢复中断”，继续日志记录的保存或撤销。只清理由本工具创建且所属进程已退出的锁；未知锁、损坏快照或后续修改均保留现场并拒绝覆盖。

撤销要求对应文件和依赖没有后来修改，恢复原始字节。已撤销的任务保留历史，继续编辑应新建任务。并行任务冲突时基于最新作者源重新创建并重放操作，本版不自动合并冲突。编辑器revision回执新增sourceSignature；重启会识别离线或中断后的源变化，并清除旧图层预览缓存。

正式同步完整检查图层长度、高程、调色板索引、地图/道路契约与地下覆盖，并在执行前再次核对两端 SHA。同步版本写入正式候选；作者检查点保留自身版本，网页分别显示。旧层文件不被静默删除，由 `map.layers` 选择有效文件。

同步后按项目规则处理地图相关地标、农田和生成元数据，必要时在仓库根运行 `.\gradlew.bat datagen`，再做相关编译与定向原生验证。工具不自动运行 datagen、不改玩家存档、不提交/推送 Git、不生成或更新 `build/dist`。

平面图和采样曲线不代表游戏碰撞、建筑接地、实体、通行或最终外观验收；边界高差是审查提示。实际修改按 AGENTS 的人工蓝图 / AI 新增视觉范围做相应验收。

大地图当前整图解码，12800×10240 约655 MB 图层内存，完整编码核对实测峰值约1.6 GB。区域查询只返回摘要，但不是流式局部读取。建议小范围建立候选，避免多个进程同时展开全图。

离线 `author-cli.mjs` 仍提供 `inspect-world`、`inspect-region`、`begin`、`apply`、`preview`、`validate`、`commit`、`revert`、`recover`；`begin` 另需 map/job 文件路径，可选 templates。它绕过浏览器占用状态，只适合关闭所有相关编辑器后使用；日常 AI 优先在线 CLI / MCP。

回归入口为 `node --test`，Java 图层兼容测试需项目 JDK。执行时按 AGENTS 设置独立临时目录、记录测试范围并清理，不能对正式作者副本运行测试脚本。
