"""Sync the Paper role registry and card membership from the current Mod workspace.

Only explicit Java registrations are supported. Fail before writing on any unparsed
declaration, missing group member, mismatched altar output or missing translation.
No Mod files or skin images are modified.
"""
import argparse
import json
from pathlib import Path
import re

from content_sources import MOD, ROOT, read_json, resources


def rows(path, declaration, pattern):
    source = path.read_text(encoding="utf-8")
    source = re.sub(r"/\*.*?\*/|//[^\n]*", "", source, flags=re.S)
    matches = re.findall(pattern, source, re.S)
    if not matches or len(matches) != len(re.findall(declaration, source)):
        raise ValueError(f"Unrecognised registration in {path}")
    return matches


def add(mapping, key, value):
    if key in mapping:
        raise ValueError(f"Duplicate registration {key}")
    mapping[key] = value


def collect(root):
    registry = root / "common/src/main/java/cc/thonly" / MOD / "registry/content"
    textures = set(read_json(root / "paper/src/main/craftengine/npc-shared-assets.json")["textures"])
    skin_ids = {}
    for symbol, key in rows(registry / "skin/GensokyoSkinTypes.java", r"public static final SkinType\s+",
                            r'SkinType (\w+) = register\(new SkinType\(ReverieDreams.id\("([^"]+)"\)\)\)'):
        add(skin_ids, symbol, MOD + ":" + key)
    configs = resources(root, "data", "skin_config")
    languages = resources(root, "assets", "lang")
    translations = {lang: read_json(languages[MOD + ":" + lang]) for lang in ("en_us", "zh_cn", "zh_tw", "ja_jp")}
    keys = []
    roles, constants = {}, {}
    for symbol, key, skin_symbol in rows(
            registry / "NPCRoleTypes.java", r"public static final NPCRoleType\s+",
            r'NPCRoleType (\w+) = registerRole\(new NPCRoleType\(ReverieDreams.id\("([^"]+)"\), GensokyoSkinTypes\.(\w+)\)\)'):
        role_id, skin_id = MOD + ":" + key, skin_ids[skin_symbol]
        add(constants, symbol, role_id)
        name = f"entity.{MOD}.{key}"
        keys.append(name)
        config = read_json(configs[skin_id])
        if config["registry_key"] != skin_id or config["type"] not in ("slim", "wide"):
            raise ValueError(f"Invalid skin config for {role_id}")
        relative = "entity/player/skin/" + skin_id.split(":", 1)[1]
        path = f"assets/{MOD}/textures/{relative}.png"
        available = path in textures
        add(roles, role_id, {"id": role_id, "sourceConstant": symbol, "translationKey": name,
                             "names": {lang: table[name] for lang, table in translations.items()},
                             "skin": {"id": skin_id, "textureKey": MOD + ":" + relative if available else None,
                                      "texturePath": path if available else None, "publicTexture": available,
                                      "sourceConfig": config}})
    # The skin and role symbols are not interchangeable (e.g. REMILA vs REMILIA).
    sets = {}
    used = {role["skin"]["id"] for role in roles.values()}
    for original, role_symbol, raw in rows(
            registry / "skin/NPCSkinSets.java", r"\bof\(GensokyoSkinTypes\.",
            r'of\(GensokyoSkinTypes\.(\w+),\s*\(\)\s*->\s*NPCRoleTypes\.(\w+),\s*([^)]+)\)'):
        role = constants[role_symbol]
        skin = roles[role]["skin"]
        if skin_ids[original] != skin["id"] or not re.fullmatch(r'"[a-z0-9_]+"(?:,\s*"[a-z0-9_]+")*\s*', raw):
            raise ValueError(f"Invalid outfit binding for {role}")
        choices = []
        for style in re.findall(r'"([a-z0-9_]+)"', raw):
            key = skin["id"] + "_variant_" + style
            config = read_json(configs[key])
            if key in used or config["registry_key"] != key or config["type"] != skin["sourceConfig"]["type"]:
                raise ValueError(f"Invalid outfit {key}")
            used.add(key)
            name = f"skin_variant.{MOD}.{style}"
            keys.append(name)
            choices.append({"id": key, "model": config["type"], "translationKey": name,
                            "fallback": translations["zh_cn"][name]})
        add(sets, role, choices)
    for role, choices in sets.items():
        roles[role]["outfits"] = choices
    keys.extend(key for key in translations["zh_cn"] if key.startswith(("gui.npc.outfit.", "gui.npc.page.")))
    keys.extend(("gui.npc.info.food", "gui.npc.info.food.nutrition", "gui.npc.info.food.saturation"))
    keys.extend(("item.reverie_dreams.custom_skin_selector", "gui.reverie_dreams.custom_skin_selector.title",
                 "gui.reverie_dreams.close"))
    modes = rows(registry / "NPCWorkModes.java", r"public static final NPCWorkMode\s+",
                 r'NPCWorkMode (\w+) = register\(ReverieDreams.id\("([^"]+)"\),\s*new NPCWorkMode\("\2",')
    paper_modes = root / "paper/src/main/java/cc/thonly" / MOD / "paper/npc/NPCWorkMode.java"
    if modes != re.findall(r'\b([A-Z_]+)\("([^"]+)", (?:true|false)\)', paper_modes.read_text(encoding="utf8")):
        raise ValueError(f"Paper work modes differ from the built-in Mod registry {modes}")
    keys.extend("gui.npc.work.mode." + path for _, path in modes)
    altar = resources(root, "data", "gensokyo_altar_recipe")
    groups = {}
    for symbol, key, colour, body in rows(
            registry / "RoleCards.java", r"public static final RoleCard\s+",
            r'RoleCard (\w+) = register\(new RoleCard\(ReverieDreams.id\("([^"]+)"\),\s*(\w+)L,\s*List.of\((.*?)\)\s*\).build\(\)\);'):
        group = MOD + ":" + key
        refs = [member.strip() for member in body.split(",") if member.strip()]
        if not refs or any(not re.fullmatch(r"NPCRoleTypes\.\w+", member) for member in refs):
            raise ValueError(f"Malformed membership for {group}")
        members = [constants[member.split(".")[1]] for member in refs]
        add(groups, group, {"sourceConstant": symbol, "color": int(colour, 0), "roles": members})
        name = f"{MOD}.{key}_role_card"
        keys.append(name)
        expected = {MOD + ":role_card_id": group, "minecraft:dyed_color": int(colour, 0),
                    "minecraft:item_name": {"translate": name}}
        if read_json(altar[group])["output"] != {"id": MOD + ":role_card", "count": 1, "components": expected}:
            raise ValueError(f"Altar and registry differ for {group}")
    source_groups = {read_json(path)["output"]["components"][MOD + ":role_card_id"]
                     for path in altar.values() if read_json(path)["output"]["id"] == MOD + ":role_card"}
    if source_groups != groups.keys():
        raise ValueError("Role card registrations and altar rows disagree")
    return roles, groups, {lang: {key: table[key] for key in keys} for lang, table in translations.items()}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=ROOT)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    root = args.root.resolve()
    roles, cards, languages = collect(root)
    domain = root / "paper/src/main/resources/migration/npc-domain.json"
    npc = read_json(domain)
    npc["roles"], npc["roleCards"] = roles, cards
    npc["representation"].pop("missingOriginalSkin", None)
    npc["representation"]["skinBinding"] = "Server-side PAK2, on-demand unlisted MineSkin v2 signed textures, sealed local cache and static fallback"
    npc["interaction"]["inventoryUi"]["outfitButton"] = "right-click slot 25 for roles with alternate outfits"
    npc["interaction"].pop("roleCardItems", None)
    files = {domain: npc}
    for lang, entries in languages.items():
        path = root / "paper/src/main/craftengine/translations-npc" / (lang + ".json")
        files[path] = dict(sorted((read_json(path) | entries).items()))
    stale = []
    for path, data in files.items():
        result = json.dumps(data, indent=2, ensure_ascii=False) + "\n"
        if path.read_text(encoding="utf-8") != result:
            stale.append(path)
            if not args.check:
                path.write_text(result, encoding="utf-8", newline="\n")
    print(f"roles={len(roles)} cards={len(cards)} public_pngs={sum(r['skin']['publicTexture'] for r in roles.values())}"
          f" outfit_sets={sum('outfits' in r for r in roles.values())}"
          f" outfits={sum(len(r.get('outfits', [])) for r in roles.values())}")
    if args.check and stale:
        raise SystemExit(f"Stale Paper NPC registry or translations: {stale}")


if __name__ == "__main__":
    main()
