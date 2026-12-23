# 月都武器原稿

原稿从恢复保留的 Blockbench 文件重建，几何以当前正式模型为准（含后来调整的枪管护套、枪托导轨与准星）。仅修复16面的UV跨度到既有系列2像素/模型单位；源PNG、几何、显示姿态与模型ID保持当前值。

固定手工模型例外：原稿 `lunar_type_4_smg.bbmodel` 对应 `common/src/main/resources/assets/reverie_dreams/models/item/lunar_type_4_smg.json`，通过Blockbench Java Block/Item codec导出。不要将固定逐面UV改写为Java建模或在普通datagen中重排。独立视觉验收状态见任务记录。

`lunar_type_5_sniper.bbmodel` 对应同目录正式模型 `lunar_type_5_sniper.json`，同样从恢复原稿回填当前正式几何；只修正 bolt 的 north/south/up/down 四面 UV 跨度到2像素/模型单位。两份原稿都嵌入当前 `lunar_arsenal.png`，并保留指向工程源图集的相对路径。导出时保留元素顺序、逐面UV、display与现有资源ID。
