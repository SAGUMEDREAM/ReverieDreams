# NPC YSM appearance

Developer-authored ResidentDefinition and ResidentCharacter entries accept the optional string field `ysm_model`. Omit it to retain the current villager or registered character skin.

Example field in an existing NPC definition:

```json
"ysm_model": "reimu"
```

This reads `assets/reverie_dreams/ysm_model/reimu.ysm` from the client's active resource packs, including mod resources. The value is the filename without `.ysm`, a namespace or directory separators. Lowercase letters, digits, underscores, hyphens and embedded dots are supported. The resource manager applies normal resource-pack priority. Do not put the file under `data/` or the server's config folder.

The dedicated server decodes the NPC definition and synchronizes only this ID through entity data. It does not read asset bytes, initialize a YSM loader, change model files or send model bytes. Clients must have the matching asset in their installed or server-provided resource pack; this feature does not implement resource-pack delivery.

Install either Fox Model Loader or Sparkle Morpher on the client. The selected backend parses the resource through the provider's existing APIs and retains a private model assembly. It is not imported into player model libraries and does not change player selections. Resource reload releases NPC pose references and private assemblies, clears missing/invalid entries and reloads them on demand. Missing providers, missing resources and loading/rendering errors retain the existing NPC appearance. The same resident entity, dialogue, quests, movement, collision size and nameplate remain in use.

No player picker, upload, command or per-player appearance override is added for these residents. Companion NPC model selection is a separate existing feature.

For authored built-in NPC data, update the existing datagen provider/typed constructor and run the repository root `gradlew datagen`; do not edit generated JSON directly. Existing constructors keep `ysm_model` empty, so existing definitions remain compatible.

## Scene stations

Built-in scene characters are authored in `ResidentCharactersProvider` and generated into `data/reverie_dreams/gensokyo_characters/default.json`. Keep their character IDs stable when moving a station. The existing station installer updates a character's saved home when the new area is loaded and safe; datagen itself never edits a world save. Administrator-disabled characters stay disabled.

A station indicates where players can meet a character. Kyouko stays near the Myouren Temple entrance, Mystia uses the village restaurant counter, and Utsuho uses a safe furnace platform. Nazrin visits the temple and Yuuka visits the flower shop. Kogasa works at the forge.

Aunn guards the shrine approach, Yuugi meets visitors outside an Old Capital teahouse, Yoshika guards the mausoleum forecourt for Seiga, and Shinmyoumaru stays in the castle. These entries use the existing resident behavior; adding a station does not add character-specific dialogue, quests or a daily schedule.

### Mountain, forest and lunar stations

The optional `dimension` field defaults to `reverie_dreams:gensokyo`, including worlds where the authored map replaces the overworld. The mountain buildings come from the seeded map at runtime. The installer checks for a generated building in the destination chunk before moving a character into the tengu settlement. In `reverie_dreams:the_moon`, the anchor identifies a unique template in the V5 capital plan. A missing or repeated template, an unselected coast or a legacy layout cannot supply this anchor. Both maps apply the building orientation to local foot positions and walking rectangles.

The stories establish the following connections. The choice of rooms and walking areas belongs to this mod.

| Character | Encounter | Story reference |
| --- | --- | --- |
| Aya | Newspaper office | [*Mountain of Faith*, stage 4 profile](https://thwiki.cc/射命丸文) and [*Perfect Memento in Strict Sense*](https://thwiki.cc/东方求闻史纪/射命丸文/中日对照) (reporter on Youkai Mountain) |
| Momiji | Side of the main gate | [*Mountain of Faith*, stage 4 midboss profile](https://thwiki.cc/犬走椛) (mountain patrol, normally stationed behind the waterfall) |
| Megumu and Tsukasa | Dais and front of the great tengu hall | [*Unconnected Marketeers*, stage 5 profiles](https://thwiki.cc/附带文档:东方虹龙洞/Omake) (leader and aide) |
| Sannyo | Visiting mountain clients in the tavern | [*Unconnected Marketeers*, stage 3](https://thwiki.cc/附带文档:东方虹龙洞/Omake) and [*Lotus Eaters*, ch. 31](https://thwiki.cc/东方醉蝶华/第三十一话). Her gambling venues are distinct from the tavern. The Geidontei branch still exists in the story. |
| Eternity Larva | Underground room in the forest | [*Visionary Fairies in Shrine*, ch. 9, part 1](https://thwiki.cc/东方三月精_～_Visionary_Fairies_in_Shrine./第九话前) (winter shelter) |
| Toyohime | Watatsuki residence | [*Silent Sinner in Blue* and the *Symposium of Post-mysticism* interview](https://thwiki.cc/绵月丰姬) (lunar princess) |
| Sagume | One-wing residence | [*Legacy of Lunatic Kingdom*, stage 4](https://thwiki.cc/附带文档:东方绀珠传/Omake) (lunar official). This particular residence was designed for the mod. |
| Seiran and Ringo | Separate stalls in the Human Village | [*Who's Who of Humans & Youkai*, Dusk Edition, part 8](https://thwiki.cc/东方Project人妖名鉴_宵暗篇/第8部分/中日对照) (the two stayed on Earth and compete in the dango trade) |
| Yorihime | Watatsuki drill yard, beside the rabbit formation | [*Cage in Lunatic Runagate*, ch. 3](https://thwiki.cc/东方儚月抄_～_Cage_in_Lunatic_Runagate./第三话/中日对照) (she trains the moon rabbits, including Reisen) |
| Hatate | Upstairs in the tengu photo studio | [*Double Spoiler*, character notes](https://thwiki.cc/附带文档:东方文花帖DS/Omake) and [*Who's Who of Humans & Youkai*, Dusk Edition, part 6](https://thwiki.cc/东方Project人妖名鉴_宵暗篇/第6部分/中日对照) (a mountain reporter publishing her own paper with spirit photography) |
| Shizuha | Under the maple at the Aki sisters’ house | [*Symposium of Post-mysticism*, Shizuha](https://thwiki.cc/东方求闻口授/秋静叶/中日对照) (autumn foliage) |
| Minoriko | On the field margin at the same house | [*Symposium of Post-mysticism*, Minoriko](https://thwiki.cc/东方求闻口授/秋穰子/中日对照) (harvest and farmland). Her walking area runs along the path to keep her off the crops. |

## Challenge arenas

One server owns eight single-player cells in `reverie_dreams:npc_prototype_arena`, spaced 2048 blocks apart. A trial without `arena` retains the original practice platform. A trial with `arena` references a map by ID. Multiple trials can use the same ID. Keep their `challenge` IDs distinct for quest tracking.

For a private development data pack, put an ordinary, single-palette structure in `data/example/structure/arena/court.nbt`. The following example describes a 33 × 33 floor with its minimum corner at local (0, 0, 0). The map ID `example:court` comes from `data/example/challenge_arena/court.json`.

```json
{
  "structure": "example:arena/court",
  "access": "preview",
  "center": [16, 1, 16],
  "player_spawn": [0, 0, 3],
  "target_spawn": [0, 0, -3],
  "radius": 16,
  "height": 24,
  "time_of_day": 6000,
  "raining": false
}
```

The center is the local **feet** position in the NBT. Spawns are offsets from that center and must be at least two blocks apart. Both need a solid floor, no fluid and two blocks of clearance. The square playing area spans ±radius (4–24 inclusive) and height is 4–48. The template must cover the entire horizontal playing area and fit within ±128 horizontally from the center and 128 layers vertically. Keep the target within the weapon lock range. The perimeter fills air with barriers. Leave its walls and roof clear of interactive blocks.

Only static block states are copied. Entities and block entity payloads, including container contents and sign text, are omitted. Portal blocks, spawners and command blocks cause preparation to fail. Block changes are blocked in the arena. Use trusted, inert scenery. Time of day (0–23999) and rain are optional per-player client overrides. To reuse the same scenery at night, reference the same NBT in another map definition with a different time.

| Access | Entry |
| --- | --- |
| `draft`, `disabled` | Closed, including to previews |
| `preview` (default) | Game masters only |
| `testing` | Game masters and players listed as UUID strings in `testers` |
| `released` | NPC trials with a matching `arena` field, plus game master preview |

1. After a resource reload, use `/touhou challenge status` to check occupied cells and the number of loaded map definitions. Map geometry is checked on first use.
2. Use `/touhou challenge preview example:court` to inspect the map without spawning a target, issuing rewards or recording challenge progress. Preview lasts ten minutes. Stay within eight blocks of the request point during preparation.
3. Use `/touhou challenge leave` to cancel preparation or return. Abandoned rounds release the cell independently of the saved return point. Cached scenery does not hold a chunk ticket between visits.
4. For public play, explicitly set the map to `released` and reference it with `"arena": "example:court"` inside the existing NPC trial. The map alone creates no NPC or encounter. For built-in content use the project Fabric providers, the shared `ChallengeArenaMap.CODEC` and root `datagen` task. Keep unpublished assets outside packaged resources.
