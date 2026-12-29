# 玄武涧河童原稿

`sources.json` 列出六种职业的 24 个 Blockbench 原稿。每份包含一张 128 × 128 图集、19 组骨骼及头部和双手挂点。左上 64 × 64 区域沿用窄臂皮肤展开，其他部分给帽檐、头发、装备和职业配件使用。源文件后缀 01 至 04 对应实体的 KappaStyle 0 至 3。

| Profession | 分工 |
| --- | --- |
| salvager | 打捞 |
| engineer | 工程 |
| optical | 光学 |
| merchant | 行商 |
| cook | 料理 |
| guard | 巡河 |

在仓库根目录使用 Node.js 执行以下命令。

```sh
node tools/model-authoring/kappa/export.mjs
node tools/model-authoring/kappa/export.mjs --check
```

导出器将嵌入图集原样复制到 `common/src/main/resources/assets/reverie_dreams/textures/entity`，几何写入同一资产根下的 `geckolib/models/entity`。它按 Blockbench 的大纲顺序保留逐面 UV，转换 X 轴、上下表面纹理方向和旋转坐标。第二条命令只校验，不写文件。

五组共用动作由 `geckolib/animations/entity/kappa.animation.json` 维护。改变关节名或枢轴时需同时检查待机、行走、游水、休息与工程臂动作。职业与款式映射由 `KappaProfession.model` 定义。语言、刷怪蛋和委托数据沿用根 datagen 任务。
