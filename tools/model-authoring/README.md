# 自定义模型原稿

`home/` 和 `shrine/` 是现有模型恢复出的 Blockbench 原稿。几何、逐面 UV 与当前贴图对应，物品展示姿态保存在相应原稿的 Display 设置中。`sources.mjs` 显式列出每份原稿导出的模型 ID；炬燵 16 个连接态仍逐个保留，后续部件复用必须先证明等价。

在 Blockbench 中编辑 `.bbmodel`，不要修改 Java 坐标或生成树。贴图通过 `relative_path` 引用 `common/src/main/resources/assets/.../textures`；绘制后把 PNG 保存回该源路径，再保存原稿，避免不同连接态持有过时的嵌入图集。当前迁移未重绘或重新排布任何 PNG。

用本机 Blockbench 调试端口导出（例如使用 `--remote-debugging-port=9437` 启动独立编辑器）：

```powershell
node tools/model-authoring/export-models.mjs --port=9437 --family=home --check
node tools/model-authoring/export-models.mjs --port=9437 --family=home
.\gradlew.bat datagen
```

导出器通过 Blockbench 原生 Codec 打开原稿并导出，临时项目结束后恢复此前项目；原稿和源 PNG 不被该命令修改。导出目标为 `fabric/src/main/resources/<namespace>/datagen/authored_models/{block,item}/`，这些是有明确原稿归属的模型输入。`AuthoredModels` 只在 I/O 边界读取它们，并交给唯一的 Fabric 模型 Provider 生成最终资源；不会安排 UV 或制作几何。

`--check` 不写导出物。等价的角度表示（如 225° 与 -135°）、省略的展示默认值和 `minecraft` 默认命名空间不会制造无意义差异。几何元素与有意义的数组顺序保留。新增一个原稿时在 `sources.mjs` 登记，并在所属模型贡献者登记方块、状态和模型引用；不要把物品定义、blockstate、配方或标签塞进原稿导入器。

贴图和模型 ID 保持现有值。原稿恢复与格式验证不代表现有美术获得用户验收，也不授权自动修改碰撞或游戏规则。

女性天狗职业服装原稿见 [`tengu/README.md`](tengu/README.md) 与该目录的 `sources.json`。这是独立的实体几何导出清单，不使用上面的方块/物品 `sources.mjs` 或 `AuthoredModels` Provider；运行时复用现有女性天狗骨骼动画。
