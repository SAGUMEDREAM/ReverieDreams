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

A station is an encounter point, not necessarily a home or a shop ownership claim. Kyouko stays near the Myouren Temple entrance, Mystia uses the village restaurant counter, and Utsuho uses a safe furnace platform. Nazrin's temple errand and Yuuka's flower-shop visit remain encounter points. Seiran and Ringo have separate positions for their competing shops; Sannyo's Geidontei branch and Kogasa's forging work have official-story precedent.

Aunn guards the shrine approach, Yuugi meets visitors outside an Old Capital teahouse, Yoshika guards the mausoleum forecourt for Seiga, and Shinmyoumaru stays in the castle. These entries use the existing resident behavior; adding a station does not add character-specific dialogue, quests or a daily schedule.
