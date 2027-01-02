![需要翻译](https://raw.githubusercontent.com/intergrav/devins-badges/refs/heads/v3/assets/cozy/translate/generic-singular_vector.svg)

[English](README.md) | **简体中文**

# 梦隐的幻想乡（Gensokyo: Reverie of Lost Dreams）

*被遗忘的梦并不会消逝，只是漂向了别处——幻想乡并非只有一个，每个人心中都有属于自己的幻想乡。*

这是一个以东方 Project 为灵感创作的 Minecraft 模组，包含弹幕战斗、全新维度、钓鱼、烹饪以及自定义内容生态系统。

## 兼容性

| 平台               | 支持情况 |
|------------------| ---------------------------- |
| Fabric           | 支持 |
| NeoForge         | 支持 |
| Polymer（服务端）     | 仅支持 Fabric |

## 主要特色

- 新钓鱼内容
- 弹幕战斗系统
- 东方原作和二创中的生物实体
- 全东方STG作的符卡还原
- 自定义工作台与生产加工方块
- 受《东方夜雀食堂》启发的烹饪系统
- 内置配方浏览器，无需安装 JEI/EMI
- 可招募的东方角色伙伴
- 用于推进游戏进程的合成祭坛
- 幻想乡维度、梦境世界维度和月球维度

## 指令

| 指令 | 说明 |
| ---------------- | ----------------------- |
| `/touhou help` | 查看指令列表 |
| `/touhou recipe` | 打开配方浏览器 |
| `/touhou about` | 查看模组信息及鸣谢 |

## 翻译与本地化

目前本地化工作尚未完成，优先支持简体中文、繁体中文、英语及日语。

欢迎提交翻译补丁及参与本地化贡献。

## 鸣谢与版权说明

本项目为非官方同人作品，与原作权利方不存在官方关联。

本项目的创作灵感来源于《东方 Project》（上海爱丽丝幻乐团，ZUN）及《东方夜雀食堂》（Touhou: Mystia's Izakaya）。

本项目中受《东方夜雀食堂》启发的视觉资源均经过独立重绘与重新制作，部分玩法机制及系统也参考原作进行了重新实现。

除另有说明外，本项目中的各项功能实现及重绘资源均为独立创作。

<details>
<summary>第三方资源及鸣谢</summary>

1. **可观测宇宙内最完整的东方Project角色MC皮肤**
    - 原作者：[读盘声](https://afdian.com/a/sorane)
    - 授权情况：已获得作者授权。

2. **[Totem of Fumo: A Fan-made Expansion V7.05](https://www.planetminecraft.com/texture-pack/totem-of-fumo-a-fan-made-expansion/)**
    - 原作者：Nebulaf
    - 使用方式：作为资源参考，并将相关资源应用于本项目。
    - 授权情况：已获得作者授权。

3. **部分游戏内音乐（OST）**
    - 使用方式：部分音乐曲目以游戏内音乐唱片（CD 物品）的形式加入本项目。
    - 署名说明：原始音乐来源及各曲目的详细署名信息均在对应的游戏内唱片物品描述中注明。

4. **幻想乡世界地图参考**
    - 原作者：[大猫凌霜](https://space.bilibili.com/7039204/)
    - 原作品：[一个完全基于26.3+版本原版MC的幻想乡等比例WP工程的介绍](https://www.bilibili.com/video/BV1adYF66Ehj/)
    - 使用方式：以原作品的地图设计及地理布局作为参考，并将其作为本项目地形生成的基础。
    - 授权情况：已获得作者授权。

</details>

### 命令规范

仅支持下列命令分组。旧一级命令和被替换的路径已移除，不保留兼容。

- 玩家： `/touhou help`, `about`, `recipe`, `guidebook`, `settings get <name>`, `settings set <name> <value>`, `media music set <file>`.
- 管理员： `/touhou admin config reload`, `admin media music convert_midi <file>`, `admin media video play|reload`, `admin item property food|beverage <id>`, `admin registry entry|tag <registry> <id>`, `admin guidebook open <namespace>`, `admin diagnostics blockstate check <state>`.
- 内容作者： `/touhou danmaku give pattern|spellcard <id>`, `danmaku cast <id>`.
- 世界维护： `/touhou world moon city teleport`, `world dream grid preview|repair`, `world gensokyo teleport <id>`, `world gensokyo pregenerate start <id> <radius>`, `world gensokyo pregenerate status|cancel`.
- 聚落： `/touhou world gensokyo settlement resident enroll resident|trader <landmark> <entity> [bed]`, `settlement site add|connect ...`; `install`、`exchange`、`trade`、`haul`、`task` 和 `status` 保留在 `settlement` 下。
- 建筑维护： `/touhou world gensokyo structure status|preview|update|rebuild <landmark|*>`, `structure job status|cancel|rollback|resume <job>`.
- 维度重生成： `/touhou world gensokyo regenerate confirm|status|cancel` （与建筑维护分开）.
- 开发工具： `/touhou debug loot chest`, `debug recipe block`, `debug item reset_cooldown`, `debug craftengine generate`, `debug test effect_holders`, `debug restaurant setup`. 仍遵循原有调试与开发环境限制。
- NPC 原型（仅开发环境）： `/touhou debug npc place|remove`; 玩家退出挑战使用 `/touhou challenge leave`.

`/touhou help <group>` 按执行者权限显示可用命令。音乐命令与选曲界面共用文件校验、8 格距离和红石播放规则。已有命令方块和脚本须改用以上路径。

### /touhou help

- /touhou help [页码]：分类目录，每页 8 项，点击分类进入帮助。
- /touhou help <分类> [页码]：查看分类下全部用法；子分类用点连接，例如 world.gensokyo.structure.job。
- /touhou help all [页码]：列出当前权限可用的所有命令。
- /touhou help search "关键词" [页码]：搜索命令路径或参数名，支持带空格的关键词。
- 上一页、下一页和目录可点击；点击具体命令只填入聊天框。控制台可直接使用相同页码命令。
- 帮助按权限与功能开关筛选已注册的命令。说明、导航、悬浮提示和错误信息支持简体中文、繁体中文（台湾和香港）、英语、日语。
- 新增命令注册后自动出现在帮助中。请在各基础语言的 `commands.json` 里添加说明，缺失时继承分类说明。维护方式见[语言数据](fabric/src/main/java/cc/thonly/reverie_dreams/fabric/datagen/README.md#语言数据)。
