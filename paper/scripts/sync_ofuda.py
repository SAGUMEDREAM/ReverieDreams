"""Refresh CraftEngine's existing block/item references for consumable paper charms."""

import argparse
import re
from pathlib import Path

from content_sources import MOD, ROOT, read_json, resources
from pack_fragments import sync_fragments
from ofuda_text import localized


PLACED = ("ward_ofuda", "alarm_ofuda", "guidance_ofuda")
UTILITY = ("sealing_ofuda", "purifying_ofuda", "revealing_ofuda")
COOLDOWN = {"guidance_ofuda": 1, "sealing_ofuda": 2, "purifying_ofuda": 2, "revealing_ofuda": 5,
            "exorcism_paper": 1.5}
DIRECTIONS = ("up", "down", "north", "south", "west", "east")
PAPERS = (*PLACED, *UTILITY, "boundary_ofuda", "exorcism_paper")


def check_registry(root):
    folder = root / "common/src/main/java/cc/thonly" / MOD / "registry/content/item"
    source = (folder / "RDOfudaItems.java").read_text(encoding="utf8")
    for factory, ids in (("placed", PLACED), ("utility", UTILITY)):
        rows = re.findall(rf'= {factory}\("([a-z_]+)", \w+\.Kind\.(\w+)\);', source)
        if rows != [(key, key.removesuffix("_ofuda").upper()) for key in ids] or ".stacksTo(16)" not in source:
            raise ValueError(f"{factory} charms changed")
    tools = (folder / "RDItems.java").read_text(encoding="utf8")
    for key, size in [("boundary_ofuda", 16), ("exorcism_paper", 64)]:
        if not re.search(rf'registerItem\("{key}",\s*props -> new \w+\(props.stacksTo\({size}\)\)', tools):
            raise ValueError(f"Unexpected {key} registry declaration")


def block(key, states, loot):
    identifier = f"{MOD}:{key}"
    if read_json(loot[f"{MOD}:blocks/{key}"]) != {"type": "minecraft:block"}:
        raise ValueError(f"Review drops before publishing {key}")
    rows = read_json(states[identifier])["variants"]
    props = {"facing": {"type": "direction", "default": "up"},
             "powered": {"type": "boolean", "default": False}}
    if len(rows) != 12:
        raise ValueError(f"Unrecognised orientations for {key}")
    appearances, variants = {}, {}
    for face in DIRECTIONS:
        for powered in ("false", "true"):
            selector = f"facing={face},powered={powered}"
            source = rows[selector]
            if set(source) - {"model", "x", "y"} or source["model"] != f"{MOD}:block/{key}":
                raise ValueError(f"Unrecognised variant for {key} {selector}")
            model = {"path": source["model"], **{k: source[k] for k in ("x", "y") if k in source}}
            # These two non-colliding base state pools are shared with crops and plants.
            pool = "tripwire" if face in ("up", "north", "south") else "higher_tripwire"
            appearance = {"auto_state": pool, "model": model}
            if appearances.setdefault(face, appearance) != appearance:
                raise ValueError(f"Powered state changes {key} appearance")
            variants[selector] = {"appearance": face}
    settings = {"item": identifier, "hardness": 0, "resistance": 0, "can_occlude": False,
                "is_suffocating": False, "is_redstone_conductor": False, "is_view_blocking": False,
                "push_reaction": "destroy", "light_block": 0,
                "sounds": {action: "minecraft:block.grass." + action
                           for action in ("break", "fall", "hit", "place", "step")}}
    return {"settings": settings, "behavior": {"type": f"{MOD}:placed_ofuda"},
            "state": {"properties": props, "appearances": appearances, "variants": variants}}


def shrine(root, items, blocks, models, textures, keys, states, loot, generated, source_models):
    name = "boundary_statue"
    identifier = f"{MOD}:{name}"
    item, model = f"{MOD}:item/{name}", f"{MOD}:block/{name}"
    if read_json(generated[identifier]) != {"model": {"type": "minecraft:model", "model": item}}:
        raise ValueError("Unexpected statue item")
    picture = read_json(source_models[item])
    if picture["parent"] != model:
        raise ValueError("Unexpected statue parent")
    geometry = read_json(source_models[model])
    atlas = f"block/japanese_shrine/{name}"
    if geometry["textures"]["atlas"] != f"{MOD}:{atlas}" or not geometry["elements"]:
        raise ValueError("Unexpected statue geometry")
    drops = read_json(loot[f"{MOD}:blocks/{name}"])
    if len(drops["pools"]) != 1 or drops["pools"][0]["entries"] != [{"type": "minecraft:item", "name": identifier}]:
        raise ValueError("Statue drops changed")
    keys.add(f"block.{MOD}.{name}")
    keys.add("dialog.gap.arrived")
    models.extend(f"assets/{MOD}/models/{part}/{name}.json" for part in ("block", "item"))
    textures.append(f"assets/{MOD}/textures/{atlas}.png")
    items[identifier] = {"material": "paper", "data": {"item_name": f"<!i><lang:block.{MOD}.{name}>"},
                         "model": item, "behavior": {"type": "block_item", "block": identifier}}
    appearances, variants = {}, {}
    for selector, row in read_json(states[identifier])["variants"].items():
        face = selector.removeprefix("facing=")
        if face not in DIRECTIONS[2:] or row["model"] != model:
            raise ValueError(f"Unknown statue variant {selector}")
        appearances[face] = {"auto_state": "solid", "model": {"path": model, "y": row.get("y", 0)}}
        for lit in ("false", "true"):
            variants[f"{selector},lit={lit}"] = {"appearance": face, "settings": {"luminance": 6 if lit == "true" else 0}}
    if len(appearances) != 4:
        raise ValueError("Unexpected statue facing count")
    blocks[identifier] = {
        "settings": {"item": identifier, "hardness": 1.5, "resistance": 6.0, "can_occlude": False,
                     "is_suffocating": False, "is_redstone_conductor": False, "push_reaction": "block",
                     "sounds": {action: "minecraft:block.stone." + action
                                for action in ("break", "fall", "hit", "place", "step")}},
        "behavior": {"type": f"{MOD}:boundary_statue"},
        "state": {"properties": {"facing": {"type": "horizontal_direction", "default": "north"},
                                 "lit": {"type": "boolean", "default": False}},
                  "appearances": appearances, "variants": variants},
        "loot": {"pools": [{"rolls": 1, "entries": [{"type": "item", "item": identifier}],
                            "conditions": [{"type": "survives_explosion"}]}]}}
    # Only the offset, mirror and rotation are needed to recover Torii.hakurei.
    source = read_json(root / "common/src/main/resources/data" / MOD / "gensokyo/map.json")
    anchors = [a for a in source["anchors"] if a["id"] == f"{MOD}:hakurei_shrine"]
    if len(anchors) != 1 or anchors[0]["scale"] != 1 or anchors[0]["template"] != f"{MOD}:gensokyo/hakurei_shrine":
        raise ValueError("Review the Hakurei Shrine gate offset")
    return {k: anchors[0][k] for k in ("pos", "rotation", "mirror")}


def collect(root):
    check_registry(root)
    items, blocks, models, textures = {}, {}, [], []
    keys = {"gate.reverie_dreams.cross_first", "dialog.gap.no_target_world"}
    asset = Path("assets") / MOD
    languages = resources(root, "assets", "lang")
    rows = {tag: read_json(languages[f"{MOD}:{tag}"]) for tag in ("en_us", "zh_cn", "zh_tw", "ja_jp")}
    keys.update(k for k in rows["zh_cn"] if k.startswith((f"gate.{MOD}.", f"message.{MOD}.ofuda.", f"item.{MOD}.boundary_ofuda.")))
    states = resources(root, "assets", "blockstates")
    loot = resources(root, "data", "loot_table")
    source_models = resources(root, "assets", "models")
    generated = resources(root, "assets", "items")
    recipes = resources(root, "data", "gensokyo_altar_recipe")
    for key in PAPERS:
        identifier = f"{MOD}:{key}"
        count = {"boundary_ofuda": 4, "exorcism_paper": 16}.get(key, 8)
        if read_json(recipes[identifier])["output"] != {"id": identifier, "count": count}:
            raise ValueError(f"Altar reference or count changed for {identifier}")
        model = f"{MOD}:item/{key}"
        if read_json(generated[identifier]) != {"model": {"type": "minecraft:model", "model": model}}:
            raise ValueError(f"Unexpected definition for {identifier}")
        for kind in (("item", "block") if key in PLACED else ("item",)):
            path = f"{kind}/{key}"
            expected = ({"parent": "minecraft:item/generated", "textures": {"layer0": model}} if kind == "item" else
                        {"parent": "minecraft:block/pressure_plate_up", "textures": {"texture": f"{MOD}:{path}"}})
            if read_json(source_models[f"{MOD}:{path}"]) != expected:
                raise ValueError(f"Unexpected model {path}")
            texture = (asset / f"textures/{path}.png").as_posix()
            if not (root / "common/src/main/resources" / texture).is_file():
                raise FileNotFoundError(texture)
            models.append((asset / f"models/{path}.json").as_posix())
            textures.append(texture)
        if key in PLACED:
            blocks[identifier] = block(key, states, loot)
            keys.add(f"block.{MOD}.{key}")
        name = f"item.{MOD}.{key}"
        prefix = name + ".description" if key in ("exorcism_paper", "boundary_ofuda") else f"tooltip.{MOD}.{key}"
        lore = sorted(label for label in rows["zh_cn"] if label == prefix or label.startswith(prefix + "."))
        if len(lore) != 3:
            raise ValueError(f"Unexpected tooltip for {key}")
        keys.update([name, *lore])
        components = {"minecraft:max_stack_size": 64 if key == "exorcism_paper" else 16}
        if key in COOLDOWN:
            components["minecraft:use_cooldown"] = {"seconds": COOLDOWN[key], "cooldown_group": identifier}
        items[identifier] = {
            "material": "paper",
            "data": {"item_name": f"<!i><lang:{name}>", "lore": [f"<!i><gray><lang:{line}>" for line in lore],
                     "components": components},
            "model": model,
            "behavior": {"type": f"{MOD}:ofuda_block_item" if key in PLACED else f"{MOD}:ofuda_item"},
        }
    anchor = shrine(root, items, blocks, models, textures, keys, states, loot, generated, source_models)
    return ({"items": items, "blocks": blocks},
            {"models": sorted(models), "textures": sorted(textures), "shrine": anchor},
            {lang: localized(table, keys, lang) for lang, table in rows.items()})


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=ROOT)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    root = args.root.resolve()
    sync_fragments(root, "ofuda", *collect(root), check=args.check)


if __name__ == "__main__":
    main()
