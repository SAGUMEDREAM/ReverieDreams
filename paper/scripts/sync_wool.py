"""Bind all RDWoolBlocks families to their own Mod models and vanilla wool textures."""
import argparse
import json
from math import cos, radians, sin
from pathlib import Path
import re

from content_sources import MOD, ROOT, read_json, resources
from pack_fragments import sync_fragments

TAGS = {"slab": "minecraft:slabs", "stairs": "minecraft:stairs"}
PROPERTIES = {
    "slab": {"type": {"type": "slab_type", "default": "bottom"}},
    "stairs": {"facing": {"type": "horizontal_direction"}, "half": {"type": "single_block_half"},
               "shape": {"type": "stairs_shape"}},
}
PREFIX = MOD + ":wool/"


def rotation(model):
    """Vanilla block model rotations, first -X, then -Y, as CE's (x, y, z, w) display quaternion."""
    x, y = (radians(-model.get(axis, 0)) / 2 for axis in ("x", "y"))
    return [round(v, 9) for v in (sin(x)*cos(y), cos(x)*sin(y), -sin(x)*sin(y), cos(x)*cos(y))]


def template(kind, variants, bindings):
    properties = {**PROPERTIES[kind], "waterlogged": {"type": "boolean", "default": False}}
    appearances, states = {}, {}
    if len(variants) != (3 if kind == "slab" else 40):
        raise ValueError(f"Review {kind} selectors")
    for key, model in variants.items():
        if not isinstance(model, dict) or model.keys() - {"model", "x", "y", "uvlock"}:
            raise ValueError(f"Review {kind} model {model}")
        slot = bindings[model["model"]]
        for wet in (False, True):
            name = key + ",waterlogged=" + str(wet).lower()
            # An unchanged stair/slab carrier supplies collision. The display supplies the actual colour.
            appearances[name] = {"state": f"oak_{kind}[{name}]", "entity_renderer": {
                "item": "${" + slot + "}", "display_transform": "NONE", "scale": 1.005, "rotation": rotation(model)}}
            settings = {}
            if key == "type=double":
                settings.update(is_suffocating=True, is_redstone_conductor=True, can_occlude=True)
            if wet:
                settings.update(fluid_state="water", burnable=False, resistance=1200.0)
            states[name] = {"appearance": name}
            if settings:
                states[name]["settings"] = settings
    return {"properties": properties, "appearances": appearances, "variants": states}


def wool_keys(common):
    registry = (common / f"main/java/cc/thonly/{MOD}/registry/content/block/RDWoolBlocks.java").read_text("utf8")
    if ("DyeColor.values()" not in registry or registry.count("Properties.ofFullCopy(wool)") != 2
            or any(f"FlammableBlockRegistry.register({kind}, 30, 60)" not in registry
                   or f"FuelRegistry.register(100, {kind})" not in registry for kind in TAGS)):
        raise ValueError("Review wool registration, flammability and fuel time")
    data = common / "generated/resources/data"
    ids = read_json(data / MOD / "tags/block/shears_wool.json")["values"]
    if ids[0] != {"id": "#minecraft:wool", "required": False}:
        raise ValueError("Review the vanilla wool extension")
    custom = ids[1:]
    names = [key.removesuffix("_slab").split(":")[1] for key in custom if key.endswith("_slab")]
    expected = [f"{MOD}:{name}_{kind}" for name in names for kind in TAGS]
    if (len(set(names)) != 16 or custom != expected
            or not all(re.fullmatch("[a-z_]+_wool", name) for name in names)):
        raise ValueError("Review the registered wool families")
    for kind, tag in TAGS.items():
        keys = {key for key in custom if key.endswith("_" + kind)}
        for category, path in (("item", tag), ("block", tag), ("block", "minecraft:dampens_vibrations")):
            tags = data / "minecraft/tags" / category
            values = read_json(tags / (path.split(":")[1] + ".json"))["values"]
            if not keys.issubset(v for v in values if isinstance(v, str)):
                raise ValueError(f"Missing wool {category} tag members in {path}")
    return names


def collect(root):
    common = root / "common/src"
    models = resources(root, "assets", "models")
    items = resources(root, "assets", "items")
    states = resources(root, "assets", "blockstates")
    loot = resources(root, "data", "loot_table")
    model_paths, labels = [], []
    carriers, blocks, templates = {}, {}, {}
    for colour in wool_keys(common):
        wool = "minecraft:" + colour
        for kind, tag in TAGS.items():
            path = f"{colour}_{kind}"
            item, model, name = f"{MOD}:{path}", f"{MOD}:block/{path}", f"block.{MOD}.{path}"
            if read_json(items[item]) != {"model": {"type": "minecraft:model", "model": model}}:
                raise ValueError(f"Review {item} item definition")
            labels.append(name)
            carriers[item] = {"material": "paper", "data": {"item_name": f"<!i><lang:{name}>"}, "model": model,
                              "behavior": {"type": "block_item", "block": item},
                              "settings": {"fuel_time": 100, "tags": [tag]}}
            mapping = {model: "base"}
            args = {"base": item}
            for suffix in (("top",) if kind == "slab" else ("inner", "outer")):
                key = f"{MOD}:building_internal/{path}_{suffix}"
                source = model + "_" + suffix
                carriers[key] = {"material": "paper", "model": source}
                mapping[source] = suffix
                args[suffix] = key
            for source in mapping:
                data = read_json(models[source])
                if set(data["textures"].values()) != {"minecraft:block/" + colour}:
                    raise ValueError(f"Review wool textures {source}")
                model_paths.append(models[source].relative_to(common / "generated/resources").as_posix())
            if kind == "slab":
                mapping["minecraft:block/" + colour] = "full"
                args["full"] = wool
            table = read_json(loot[f"{MOD}:blocks/{path}"])["pools"][0]
            drop = table["entries"][0]
            if (drop["name"] != item or len(table["entries"]) != 1 or table["rolls"] != 1
                    or (kind == "slab" and (drop["functions"][0]["count"] != 2
                        or drop["functions"][0]["conditions"][0]["properties"] != {"type": "double"}))):
                raise ValueError(f"Review wool drop {item}")
            variants = read_json(states[item])["variants"]
            projected = template(kind, variants, mapping)
            if templates.setdefault(PREFIX + kind, projected) != projected:
                raise ValueError(f"Different {kind} shape layout in {item}")
            settings = {"item": item, "hardness": 0.8, "resistance": 0.8, "can_occlude": False,
                        "is_suffocating": False, "is_redstone_conductor": False,
                        "burnable": True, "burn_chance": 30, "fire_spread_chance": 60,
                        "tags": [tag, MOD + ":shears_wool", "minecraft:dampens_vibrations", "minecraft:wool"],
                        "sounds": {action: f"minecraft:block.wool.{action}" for action in
                                   ("break", "fall", "hit", "place", "step")}}
            blocks[item] = {"settings": settings, "behavior": {"type": kind + "_block"},
                            "states": {"template": PREFIX + kind, "arguments": args},
                            "loot": {"template": "default:loot_table/" + ("slab" if kind == "slab" else "self")}}
    languages = resources(root, "assets", "lang")
    translated = {}
    for locale in ("en_us", "zh_cn", "zh_tw", "ja_jp"):
        rows = read_json(languages[MOD + ":" + locale])
        translated[locale] = {key: rows[key] for key in labels}
    config = {"templates": templates, "items": carriers, "blocks": blocks}
    return config, {"models": model_paths}, translated


def verify_pack(root, archive, rows):
    # Inspect the final CE item dispatch and actual, resolved display quaternions for every shape.
    folder = root / "paper/src/main/craftengine"
    manifest = read_json(folder / "wool-shared-assets.json")
    states = resources(root, "assets", "blockstates")
    selectors = {}
    for name in manifest["models"]:
        if json.loads(archive.read(name)) != read_json(root / "common/src/generated/resources" / name):
            raise ValueError(f"Changed wool model {name}")
    for lang in ("en_us", "zh_cn", "zh_tw", "ja_jp"):
        expected = read_json(folder / "translations-wool" / (lang + ".json"))
        actual = json.loads(archive.read(f"assets/{MOD}/lang/{lang}.json"))
        if any(actual.get(key) != text for key, text in expected.items()):
            raise ValueError(f"Missing wool label in {lang}")
    seen, displays = set(), {}
    for row in rows:
        item, properties, display = row["id"], row["properties"], row["display"]
        if item not in selectors:
            selectors[item] = read_json(states[item])["variants"]
        key = ",".join(f"{k}={properties[k]}" for k in sorted(properties) if k != "waterlogged")
        model = selectors[item][key]
        if display not in displays:
            namespace, name = display.split(":")
            if namespace == MOD:
                path = f"assets/{MOD}/items/{name}.json"
                displays[display] = json.loads(archive.read(path))["model"]["model"]
            elif namespace == "minecraft":
                displays[display] = "minecraft:block/" + name
            else:
                raise ValueError(f"Unexpected display {display}")
        if displays[display] != model["model"]:
            raise ValueError(f"Wrong wool model {row}: {displays[display]} vs {model}")
        # A quaternion and its negative represent the same rotation.
        q = rotation(model)
        if min(max(abs(a - sign*b) for a, b in zip(row["rotation"], q)) for sign in (-1, 1)) > .0001:
            raise ValueError(f"Wrong wool rotation {row} vs {q}")
        seen.add((item, key, properties["waterlogged"]))
    expected = sum(len(values) for values in selectors.values()) * 2
    if not selectors or len(seen) != len(rows) or len(rows) != expected:
        raise ValueError(f"Incomplete wool bindings {len(seen)}/{len(rows)}/{expected}")
    return {"blocks": len(selectors), "states": len(seen), "models": len(manifest["models"]), "displays": len(displays)}


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=ROOT)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    project = args.root.resolve()
    sync_fragments(project, "wool", *collect(project), check=args.check)
