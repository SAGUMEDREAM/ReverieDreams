"""Project the vanilla fallback and techniques. The 871 standalone card selectors stay in Common."""
import argparse
from collections import Counter
import re

from content_sources import MOD, ROOT, read_json, resources
from pack_fragments import sync_fragments

CARD = MOD + ":spellcard"
TECHNIQUE = MOD + ":combat_technique"
CATEGORY = "danmaku_pattern." + MOD + "."
ART = re.compile(r"touhou/th[0-9]+/[a-z0-9_]+_(normal|hard|extra|phantasm)")


def cases(selector):
    if (selector.get("type"), selector.get("property"), selector.get("component")) != (
            "minecraft:select", "minecraft:component", MOD + ":danmaku_pattern"):
        raise ValueError("Review upstream spellcard dispatch")
    result = {}
    for row in selector["cases"]:
        namespace, path = row["when"].split(":")
        if namespace != MOD or not ART.fullmatch(path):
            raise ValueError(f"Unexpected card ID {row['when']}")
        key = CARD + "/" + path
        if key in result:
            raise ValueError(f"Duplicate card selector {key}")
        result[key] = row["model"]
    if not result:
        raise ValueError("Missing card selectors")
    return result


def variants(root, items):
    """Report model-only items separately from CE-registered carriers and runnable Java patterns."""
    dispatch = cases(read_json(items[CARD])["model"])
    generated = root / "common/src/generated/resources"
    originals = root / "common/src/main/resources"
    models = resources(root, "assets", "models")
    standalone = {key for key in items if key.startswith(CARD + "/")}
    if dispatch.keys() != standalone:
        raise ValueError(f"Card dispatch and standalone set differ: {sorted(dispatch.keys() ^ standalone)}")
    for key, model in dispatch.items():
        path = key.split(":")[1]
        model_id = MOD + ":item/" + path
        if (items[key].relative_to(generated).as_posix() != f"assets/{MOD}/items/{path}.json"
                or read_json(items[key]) != {"model": model}
                or model != {"type": "minecraft:model", "model": model_id, "tints": [
                    {"type": "minecraft:constant", "value": -1}, {"type": "minecraft:dye", "default": 0xFFFFFF}]}):
            raise ValueError(f"Review item selector or tints for {key}")
        if (models[model_id].relative_to(generated).as_posix() != f"assets/{MOD}/models/item/{path}.json"
                or read_json(models[model_id]) != {"parent": "minecraft:item/generated", "textures": {
                    "layer0": model_id, "layer1": MOD + ":item/spellcard/difficulty_corner"}}):
            raise ValueError(f"Review layers for {key}")
        if not (originals / f"assets/{MOD}/textures/item/{path}.png").is_file():
            raise ValueError(f"Missing card image for {key}")
    return list(dispatch)


def displays(root, items, definitions, assets):
    """Unlisted types have model carriers, never an ordinary ammo behaviour. The pagoda owns laser."""
    models = resources(root, "assets", "models")
    assets["source_models"] = []
    for name in ("big_laser", "short_laser", "lunatic_moon", "familiar"):
        key = f"{MOD}:danmaku/{name}"
        base = f"{MOD}:item/danmaku/{name}"
        model = read_json(items[key])["model"]
        tinted = name in ("short_laser", "familiar")
        if tinted:
            if (model.get("component") != "minecraft:dyed_color" or model["on_false"]["model"] != base
                    or model["on_true"]["model"] != base + "_dyed"
                    or model["on_true"]["tints"][-1]["type"] != "minecraft:dye"):
                raise ValueError(f"Unexpected tinted visual {key}")
        elif model != {"type": "minecraft:model", "model": base}:
            raise ValueError(f"Unexpected plain visual {key}")
        definitions[key] = {"material": "paper", "model": model if tinted else base}
        for suffix in (("", "_dyed") if tinted else ("",)):
            path = models[base + suffix]
            raw = name in ("big_laser", "familiar")
            source = root / ("common/src/main/resources" if raw else "common/src/generated/resources")
            assets["source_models" if raw else "models"].append(path.relative_to(source).as_posix())
            for texture in read_json(path)["textures"].values():
                if name == "big_laser" and texture == MOD + ":item/danmaku/laser":
                    continue
                if texture not in (base, base + "_overlay"):
                    raise ValueError(f"Unexpected texture {texture} for {path}")
                entry = f"assets/{MOD}/textures/{texture.split(':')[1]}.png"
                if not (root / "common/src/main/resources" / entry).is_file():
                    raise ValueError(f"Missing {entry}")
                if entry not in assets["textures"]:
                    assets["textures"].append(entry)


def check_loot(root):
    """Make changes to the source pools visible even if the set of spell models is unchanged."""
    package = "src/main/java/cc/thonly/reverie_dreams"
    common = (root / "common" / package / "loot/RDLootModifies.java").read_text("utf8")
    paper = root / "paper" / package / "paper"
    rewards = (paper / "spellcard/StructureRewards.java").read_text("utf8")
    farming = (paper / "farming/FarmingLootBridge.java").read_text("utf8")
    source_keys = dict(re.findall(r"(\w+_CHEST)\s*=\s*BuiltInLootTables\.(\w+);", common))
    main = common.split("COMMON_CHESTS =", 1)[1].split(";", 1)[0]
    tables = [source_keys[name].lower() for name in re.findall(r"\b\w+_CHEST\b", main)]
    chests = {"minecraft:chests/" + ("village/" if name.startswith("village_") else "") + name for name in tables}
    actual = set(re.findall(r'"(minecraft:chests/[^"]+)"', farming.split("CHESTS =", 1)[1].split(";", 1)[0]))
    if not chests or chests != actual or len(tables) != len(chests):
        raise ValueError(f"Review common chest keys: {sorted(chests ^ actual)}")
    keys = r"BuiltInLootTables\.(\w+)"
    card_keys = re.findall(keys, common.split("OVERWORLD_CHESTS =", 1)[1].split(";", 1)[0])
    if not card_keys or card_keys != re.findall(keys, rewards.split("CARD_TABLES =", 1)[1].split(";", 1)[0]):
        raise ValueError("Review structure spellcard table keys")
    for method, chances, weights in (("Common", [.3, .2], [10, 10, 10, 10]), ("Spellcard", [.25, .12], [1])):
        body = common.split("void register" + method + "ChestDrops(", 1)[1].split("\n    }", 1)[0]
        if ([float(n) for n in re.findall(r"randomChance\(([\d.]+)f\)", body)] != chances
                or [int(n) for n in re.findall(r"setWeight\((\d+)\)", body)] != weights
                or body.count("ConstantValue.exactly(1)") != 2
                or (method == "Common" and body.count("UniformGenerator.between(1.0f, 3.0f)") != 2)
                or (method == "Spellcard" and ("spell.patternFactory() != null" not in body
                                               or body.count("card : cards)") != 2))):
            raise ValueError(f"Review upstream {method} chest pools and StructureRewards")
    print(f"Chest rewards: {len(card_keys)} spellcard tables, {len(chests)} common tables")


def project(root, check):
    check_loot(root)
    items = resources(root, "assets", "items")
    ids = variants(root, items)
    tech = read_json(items[TECHNIQUE])["model"]
    fallback = read_json(items[CARD])["model"]["fallback"]
    if (fallback.get("component") != "minecraft:dyed_color"
            or fallback["on_false"]["model"] != MOD + ":item/spellcard"
            or fallback["on_true"]["model"] != MOD + ":item/spellcard_dyed"
            or tech != {"type": "minecraft:model", "model": MOD + ":item/combat_technique"}):
        raise ValueError("Review card fallback or combat technique models")
    assets = {
        "models": [f"assets/{MOD}/models/item/{key}.json"
                   for key in ("spellcard", "spellcard_dyed", "combat_technique")],
        "textures": [f"assets/{MOD}/textures/item/{key}.png"
                     for key in ("spellcard", "spellcard_overlay", "spellcard/difficulty_corner")],
    }
    definitions = {}
    for item, model in ((CARD, fallback), (TECHNIQUE, tech["model"])):
        components = {"minecraft:max_stack_size": 1}
        if item == CARD:
            components.update({"minecraft:max_damage": 3, "minecraft:damage": 0, "minecraft:dyed_color": 0xFFFFFF})
        definitions[item] = {"material": "paper", "data": {
            "item_name": f"<!i><lang:item.{MOD}.{item.split(':')[1]}>", "components": components},
            "behavior": {"type": MOD + ":pattern"}, "model": model}
    displays(root, items, definitions, assets)
    translated = {}
    languages = resources(root, "assets", "lang")
    for locale in ("en_us", "zh_cn", "zh_tw", "ja_jp"):
        source = read_json(languages[MOD + ":" + locale])
        # All Touhou names are read directly from the generated language at pack assembly.
        names = {CATEGORY + key.split(CARD + "/")[1].replace("/", ".") for key in ids}
        missing = sorted(key for key in names if not source.get(key))
        if missing:
            raise ValueError(f"Missing {locale} spell names: {missing}")
        translated[locale] = {key: value for key, value in source.items() if
                              key in {"command.touhou.pattern_card.given", f"item.{MOD}.spellcard",
                                      f"item.{MOD}.spellcard.named", f"item.{MOD}.combat_technique",
                                      f"item.{MOD}.combat_technique.named"} or key.startswith(
                                  (CATEGORY + "soku.", f"item.{MOD}.spellcard.difficulty."))}
    sync_fragments(root, "spellcards", {"items": definitions}, assets, translated, check=check)
    print(f"Card art: {len(ids)} variants, {dict(Counter(key.rsplit('_', 1)[1] for key in ids))}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    project(ROOT, parser.parse_args().check)
