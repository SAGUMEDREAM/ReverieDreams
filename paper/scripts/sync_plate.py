"""Map the source plate's 24 blockstates onto one existing display model without changing its UVs."""
import argparse
from math import isclose

from content_sources import MOD, ROOT, read_json, resources
from pack_fragments import sync_fragments
from sync_cuisine import dish_template
from sync_wool import rotation

ID = MOD + ":plate"
MODEL = MOD + ":block/plate"
SUPPORT = {"floor": 0, "slab": 8, "path": 9}
# Y rotation, then the local positive X axis in world coordinates.
FACING = {"south": (0, 1, 0), "west": (90, 0, 1), "north": (180, -1, 0), "east": (270, 0, -1)}


def validate_model(base, derived, paired, drop, name):
    scale = 10 / 14 if paired else 1
    center = 5.5 if paired else 8
    if (base["textures"] != derived["textures"] or base["parent"] != derived["parent"]
            or len(base["elements"]) != len(derived["elements"])):
        raise ValueError(f"Review plate geometry {name}")
    for source, target in zip(base["elements"], derived["elements"]):
        if (set(source) != {"from", "to", "faces"} or set(target) != set(source)
                or source["faces"] != target["faces"]):
            raise ValueError(f"Review plate faces {name}")
        for key in ("from", "to"):
            x, y, z = source[key]
            point = (center + (x - 8) * scale, y - drop, 8 + (z - 8) * scale)
            if not all(isclose(a, b, abs_tol=1e-7) for a, b in zip(target[key], point, strict=True)):
                raise ValueError(f"Review plate coordinates {name}")


def collect(root):
    models = resources(root, "assets", "models")
    items = resources(root, "assets", "items")
    base = read_json(models[MODEL])
    for key in (ID, MOD + ":plated_cuisine/plate"):
        if read_json(items[key]) != {"model": {"type": "minecraft:model", "model": MODEL}}:
            raise ValueError(f"Review plate selector {key}")
    states = read_json(resources(root, "assets", "blockstates")[ID])["variants"]
    properties = {"facing": {"type": "horizontal_direction", "default": "south"},
                  "support": {"type": "string", "values": list(SUPPORT), "default": "floor"},
                  "has_drink": {"type": "boolean", "default": False}}
    appearances, variants = {}, {}
    visual = dish_template()["state"]["state"]
    for support, drop in SUPPORT.items():
        for paired in (False, True):
            scale = 10 / 14 if paired else 1
            shift = -2.5 / 16 if paired else 0
            model = MODEL + ("_side" if paired else "") + ("_" + support if drop else "")
            validate_model(base, read_json(models[model]), paired, drop, model)
            for facing, (yaw, dx, dz) in FACING.items():
                key = f"facing={facing},has_drink={str(paired).lower()},support={support}"
                if states[key] != {"model": model, **({"y": yaw} if yaw else {})}:
                    raise ValueError(f"Review plate rotation {key}")
                # The client rotates an ItemDisplay by another half turn after the display transform.
                render = {"item": MOD + ":plated_cuisine/plate", "display_transform": "NONE",
                          "scale": [scale, 1, scale], "translation": [dx * shift, -drop / 16, dz * shift],
                          "rotation": rotation({"y": yaw - 180})}
                appearances[key] = {"state": visual, "transparent": True, "entity_renderer": render}
                variants[key] = {"appearance": key}
    if variants.keys() != states.keys():
        raise ValueError("Review plate states")
    loot = read_json(resources(root, "data", "loot_table")[MOD + ":blocks/plate"])
    if loot["pools"] != [{"bonus_rolls": 0, "conditions": [{"condition": "minecraft:survives_explosion"}],
                          "entries": [{"type": "minecraft:item", "name": ID}], "rolls": 1}]:
        raise ValueError("Review plate drops")
    settings = {"item": ID, "hardness": 0.8, "resistance": 0.8, "can_occlude": False, "is_suffocating": False,
                "is_redstone_conductor": False, "is_view_blocking": False, "push_reaction": "block", "light_block": 0,
                "sounds": {k: "minecraft:block.glass." + k for k in ("break", "fall", "hit", "place", "step")}}
    block = {"settings": settings, "behavior": {"type": ID},
             "states": {"properties": properties, "appearances": appearances, "variants": variants},
             "loot": {"pools": [{"rolls": 1, "entries": [{"type": "item", "item": ID}],
                                 "conditions": [{"type": "survives_explosion"}]}]}}
    label = f"block.{MOD}.plate"
    lore = [f"item.{MOD}.decoration.plate_{key}" for key in ("place", "eat")]
    item = {"material": "paper", "model": MODEL, "behavior": {"type": "block_item", "block": ID},
            "data": {"item_name": f"<!i><lang:{label}>", "lore": [f"<!i><gray><lang:{key}>" for key in lore]}}
    translations = {}
    languages = resources(root, "assets", "lang")
    for lang in ("en_us", "zh_cn", "zh_tw", "ja_jp"):
        table = read_json(languages[MOD + ":" + lang])
        translations[lang] = {key: table[key] for key in (label, *lore)}
    # cuisine-shared-assets already owns the plate mesh and atlas.
    return {"items": {ID: item}, "blocks": {ID: block}}, None, translations


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    sync_fragments(ROOT, "plate", *collect(ROOT), check=args.check)
