"""Map NPCRoleType's redirecting eggs to CE, in the same order as NPCSpawnEggCreativeTab."""
import argparse
import re

from content_sources import MOD, ROOT, read_json, resources
from pack_fragments import sync_fragments
from sync_npc_roles import collect

PREFIX = f"{MOD}:redirecting/"
MODEL = f"{MOD}:item/spawn_egg"
LOCALES = ("en_us", "zh_cn", "zh_tw", "ja_jp")


def palette(java):
    text = (java / "registry/content/TouhouCharacterCatalog.java").read_text("utf8")
    works = re.findall(r'new Work\((0x[0-9a-fA-F]{6}), "([a-z0-9_ ]+)"\)', text)
    if not works or len(works) != text.count("new Work("):
        raise ValueError("Review character catalog grouping and colour syntax")
    colors = {}
    for rgb, names in works:
        for name in names.split():
            if name in colors:
                raise ValueError(f"Duplicate character in work groups: {name}")
            colors[name] = int(rgb, 16)
    return colors


def project(root, check):
    java = root / "common/src/main/java/cc/thonly" / MOD
    role_class = (java / "data/npc/NPCRoleType.java").read_text("utf8")
    item_class = (java / "item/base/ColoredSpawnEggItem.java").read_text("utf8")
    if any(field not in role_class for field in ('REDIRECTING_PREFIX = "redirecting/"',
            'entityPath + "_spawn_egg"', "TouhouCharacterCatalog.find(this.id)",
            "ColoredSpawnEggItem.DEFAULT_COLOR.rgb() : character.eggColor()")):
        raise ValueError("Review NPCRoleType.build against spawn egg mapping")
    default = int(re.search(r"DEFAULT_COLOR = new DyedItemColor\((\d+)\)", item_class)[1])
    colors = palette(java)
    ranks = {name: rank for rank, name in enumerate(colors)}
    roles, _, _ = collect(root)
    keys = {name.removeprefix(MOD + ":"): data for name, data in roles.items()}
    items = resources(root, "assets", "items")
    actual = {item for item in items if item.startswith(PREFIX)}
    expected = {PREFIX + name + "_spawn_egg" for name in keys}
    if not expected or actual != expected:
        raise ValueError(f"Review redirecting roles: {sorted(actual ^ expected)}")

    files = resources(root, "assets", "lang")
    texts = {locale: read_json(files[f"{MOD}:{locale}"]) for locale in LOCALES}
    translated = {locale: {} for locale in LOCALES}
    entries = {}
    for name in sorted(keys, key=lambda key: ranks.get(key, len(ranks))):
        item = PREFIX + name + "_spawn_egg"
        model = read_json(items[item])["model"]
        if (model["type"] != "minecraft:condition" or model["property"] != "minecraft:has_component"
                or model["component"] != "minecraft:dyed_color" or model["on_false"]["model"] != MODEL
                or model["on_true"]["model"] != MODEL + "_dyed"
                or model["on_true"]["tints"] != [{"type": "minecraft:constant", "value": -1},
                                                  {"type": "minecraft:dye", "default": 0}]):
            raise ValueError(f"Review spawn egg selector: {item}")
        key = f"item.{MOD}.redirecting.{name}_spawn_egg"
        for locale, table in texts.items():
            if table[f"entity.{MOD}.redirecting.{name}"] != keys[name]["names"][locale]:
                raise ValueError(f"Redirected name differs from NPC: {name}, {locale}")
            translated[locale][key] = table[key]
        # A neutral carrier avoids vanilla offspring and entity_data fallback on unhandled interactions.
        entries[item] = {"material": "paper", "data": {"item_name": f"<!i><lang:{key}>",
                         "components": {"minecraft:dyed_color": colors.get(name, default)}}, "model": model}

    models = resources(root, "assets", "models")
    assets = {"textures": [], "models": []}
    for suffix in ("", "_dyed"):
        file = models[MODEL + suffix]
        layers = read_json(file)["textures"]
        if layers != ({"layer0": MODEL, "layer1": MODEL + "_overlay"} if suffix else {"layer0": MODEL}):
            raise ValueError(f"Review spawn egg layers: {file}")
        assets["models"].append(file.relative_to(root / "common/src/generated/resources").as_posix())
        for texture in layers.values():
            path = f"assets/{MOD}/textures/{texture.split(':')[1]}.png"
            if not (root / "common/src/main/resources" / path).is_file():
                raise ValueError(f"Missing egg texture: {path}")
            if path not in assets["textures"]:
                assets["textures"].append(path)
    sync_fragments(root, "npc-eggs", {"items": entries}, assets, translated, check=check)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    project(ROOT, parser.parse_args().check)
