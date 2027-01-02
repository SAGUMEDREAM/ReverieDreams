# 纪念饰品的独立穿戴模型

这里的 Blockbench 5 Bedrock 原稿用于玩家身上的 24 件纪念饰品。另有 `thread_doll` 和 `paper_familiar` 两份随行物原稿。穿戴模型与物品栏图标分开维护。物品栏、手持和掉落物仍走现有物品定义。

## 编辑与导出

1. 在 Blockbench 打开对应的 `.bbmodel`。原稿内嵌一张 PNG，用盒式 UV。编辑后将贴图重新嵌入原稿并保存。
2. 保留 `mount` 根节点和动画用的骨骼名。骨骼按父子层级排列，只设置枢轴，初始旋转留在立方体上。每个长宽深均为正整数，贴图偏移为非负整数。不支持镜像 UV、膨胀或隐藏导出部件。
3. 在仓库根目录运行 `node tools/model-authoring/keepsake/export.mjs`。脚本读取 `sources.json` 所列原稿，导出 Common 的 `keepsake_models/<id>.geo.json` 和 `textures/entity/keepsake/<id>.png`，并更新清单中的路径与 SHA-256。文本校验统一使用 LF，PNG 按原始字节计算。新增原稿时先在清单中增加对应的 `source` 条目。
4. 运行 `node tools/model-authoring/keepsake/export.mjs --check` 只读检查来源、盒式 UV 边界、骨骼层级以及导出文件是否一致。上述两条命令用 Node.js 内置模块，无需安装依赖。

## 挂点和动画

每 4 个模型单位对应玩家皮肤的 1 个像素。原稿以挂点为零点，Y 向上。背饰朝 +Z，胸前、发饰和随行物朝 −Z。导出时遵循 Bedrock 坐标约定反转 X 和对应的旋转方向。贴图使用原稿中的 `uv_offset`，不重新排版。

- `KeepsakeRenderer` 负责身体部位、护甲厚度、翅膀避让、随行轨迹与亮度。鞘翅占用后背时，沿用隐藏背饰本体的规则，式神札仍可环绕。
- `KeepsakeModel` 通过 `WearableGeometry` 烘焙各部件。每次提交使用玩家当前的动作快照。修改骨骼名时同步核对该类的动画绑定。
- 例外资源与挂点对应关系如下。

| 原稿 | 挂点或动作 |
| --- | --- |
| `serving_apron` | 胸前，左右裙摆分别随迈出的腿抬起 |
| `scarlet_shawl`、`spectral_shawl` | 肩背，长带分节或蝶翼摆动 |
| `rear_portal`、`kappa_rig` | 肩背，双扇门铰链或齿轮 |
| `half_phantom` | 身侧悬浮，攻击前探，尾焰分节 |
| `doll_spindle`、`thread_doll` | 腰间线轴，按游戏同步的数量显示 0～3 个随行人偶 |
| `shikigami_scroll`、`paper_familiar` | 背后卷轴，两个随行式神札 |
