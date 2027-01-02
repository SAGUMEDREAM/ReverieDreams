![NEED TRANSLATE](https://raw.githubusercontent.com/intergrav/devins-badges/refs/heads/v3/assets/cozy/translate/generic-singular_vector.svg)

**English** | [简体中文](README_zh.md)

# Gensokyo: Reverie of Lost Dreams

*Forgotten dreams don't vanish, they only drift somewhere else — and there is more than one Gensokyo. Everyone carries one.*

*There is more than one Gensokyo. It exists within everyone’s heart.*

A Touhou Project-inspired Minecraft mod: danmaku combat, new dimensions, fishing, cooking, and a custom content ecosystem.

## Compatibility

| Platform                | Status                       |
| ----------------------- | ---------------------------- |
| Fabric                  | supported                    |
| NeoForge                | supported                    |
| Polymer (server-side)   | Fabric only                  |
| JEI / REI               | supported                    |
| Polydex                 | needs the polydex2rei bridge |
| Bukkit + Fabric hybrids | not supported                |

## Features

- Reworked fishing
- Danmaku combat
- Custom workstations and factory blocks
- Moon and Dream World dimensions
- Cooking system, inspired by Mystia's Izakaya
- Built-in recipe viewer, no JEI/EMI needed
- Recruitable Touhou companions
- Crafting altars for progression

## Commands

| Command          | Description             |
| ---------------- | ----------------------- |
| `/touhou help`   | list commands           |
| `/touhou recipe` | open the recipe browser |
| `/touhou about`  | mod info and credits    |

## Translation

Incomplete. Priority: Simplified Chinese, Traditional Chinese, English, Japanese. Patches welcome.

## Credits

This is an unofficial fan project and is not affiliated with the original rights holders.

Inspired by *Touhou Project* (上海アリス幻樂団, ZUN) and *Touhou: Mystia's Izakaya*.

Visual assets inspired by *Touhou: Mystia's Izakaya* have been independently redrawn and recreated for this project. Certain gameplay mechanics and systems have also been recreated based on the original game.

All implementations and redraws in this project are independently created unless otherwise stated.

<details>
<summary>Third-party Assets</summary>

1. **可观测宇宙内最完整的东方Project角色MC皮肤**
   - Original creator: [读盘声](https://afdian.com/a/sorane)
   - Permission: Used with permission.

2. **[Totem of Fumo: A Fan-made Expansion V7.05](https://www.planetminecraft.com/texture-pack/totem-of-fumo-a-fan-made-expansion/)**
   - Original creator: Nebulaf
   - Usage: Used as a resource reference and incorporated into this project.
   - Permission: Used with permission.

3. **Partial in-game OSTs**
   - Usage: Selected music tracks are included as in-game music discs (CD items).
   - Credits: Original music sources and individual credits are provided in the corresponding in-game disc item descriptions.

4. **Gensokyo World Map Reference**
   - Original creator: [大猫凌霜](https://space.bilibili.com/7039204/)
   - Source: [一个完全基于26.3+版本原版MC的幻想乡等比例WP工程的介绍](https://www.bilibili.com/video/BV1adYF66Ehj/)
   - Usage: Used the map design and geographical layout as a reference and foundation for terrain generation.
   - Permission: Used with permission.

</details>

### Commands

Only the following command groups are supported. Legacy flat commands and renamed paths have been removed.

- Players: `/touhou help`, `about`, `recipe`, `guidebook`, `settings get <name>`, `settings set <name> <value>`, `media music set <file>`.
- Administrators: `/touhou admin config reload`, `admin media music convert_midi <file>`, `admin media video play|reload`, `admin item property food|beverage <id>`, `admin registry entry|tag <registry> <id>`, `admin guidebook open <namespace>`, `admin diagnostics blockstate check <state>`.
- Content authors: `/touhou danmaku give pattern|spellcard <id>`, `danmaku cast <id>`.
- World maintenance: `/touhou world moon city teleport`, `world dream grid preview|repair`, `world gensokyo teleport <id>`, `world gensokyo pregenerate start <id> <radius>`, `world gensokyo pregenerate status|cancel`.
- Settlements: `/touhou world gensokyo settlement resident enroll resident|trader <landmark> <entity> [bed]`, `settlement site add|connect ...`; existing `install`, `exchange`, `trade`, `haul`, `task` and `status` remain beneath `settlement`.
- Structure maintenance: `/touhou world gensokyo structure status|preview|update|rebuild <landmark|*>`, `structure job status|cancel|rollback|resume <job>`.
- Dimension regeneration: `/touhou world gensokyo regenerate confirm|status|cancel` (separate from structure maintenance).
- Developer tools: `/touhou debug loot chest`, `debug recipe block`, `debug item reset_cooldown`, `debug craftengine generate`, `debug test effect_holders`, `debug restaurant setup`. Original debug/development gates still apply.
- NPC prototype (development environment only): `/touhou debug npc place|remove`; players leave the challenge with `/touhou challenge leave`.

`/touhou help <group>` lists the commands available to the current caller. Music selection uses the same file validation, eight-block distance and redstone rules as the selection dialog. Existing command blocks and scripts must use the paths above.

### /touhou help

- /touhou help [page]: browse categories, eight entries per page.
- /touhou help <topic> [page]: browse a category; join nested topics with dots, e.g. world.gensokyo.structure.job.
- /touhou help all [page]: list every available executable usage.
- /touhou help search "<query>" [page]: search command paths and argument names, including quoted phrases.
- Click navigation to browse; click a command to suggest it without executing it. Console users can enter the same page commands.
- Descriptions, navigation, tooltips and errors support Simplified Chinese, Traditional Chinese (Taiwan and Hong Kong), English and Japanese.
- Help follows the registered command tree and permissions. Add descriptions to each base language’s `commands.json` and run the root `datagen` task. Missing descriptions inherit their category text. See [language inputs](fabric/src/main/java/cc/thonly/reverie_dreams/fabric/datagen/README.md#语言数据).
