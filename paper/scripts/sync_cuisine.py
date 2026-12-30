"""Assemble the existing plated models and placeable dish blocks for CraftEngine 26.8.2."""
import argparse
import re

from content_sources import MOD, ROOT, read_json, resources
from pack_fragments import sync_fragments
from sync_foods import RICE, registrations

DISH = f"{MOD}:cuisine/"
TEMPLATE = f"{MOD}:plated/dish"
PLATED = ("plated_cuisine/", "plated_food/", "plated_drink/")
# The main registry currently only supplies the simplified Chinese ingredient name.
RICE_NAMES = {"zh_tw": "稻穀", "ja_jp": "籾米", "en_us": "Unhusked Rice"}


def dish_template():
    # Reserve one unused, unconnected visual state. All dishes have a common outline and no collision.
    visual = "minecraft:tripwire[attached=false,disarmed=false,east=false,north=false,powered=false,south=false,west=false]"
    sounds = {k: f"minecraft:block.wool.{k}" for k in ("break", "fall", "hit", "place", "step")}
    settings = {"item": "${dish}", "hardness": 0.1, "resistance": 0.1, "can_occlude": False,
                "is_suffocating": False, "is_redstone_conductor": False, "is_view_blocking": False,
                "light_block": 0, "sounds": sounds}
    return {"settings": settings,
            "state": {"state": visual, "transparent": True,
                      "entity_renderer": {"item": "${display}", "display_transform": "NONE", "scale": 1.0}},
            "loot": {"pools": [{"rolls": 1, "entries": [{"type": "item", "item": "${dish}"}],
                                "conditions": [{"type": "survives_explosion"}]}]}}


def displays(root, foods):
    kitchen = root / "common/src/main/java/cc/thonly" / MOD / "block/kitchen"
    source = (kitchen / "PlatedFoods.java").read_text("utf8")
    serving = {f"{MOD}:plated_food/{ns}/{item}": f"{MOD}:block/plated_food/{ns}/{item}"
               for ns, rows in re.findall(r'add\(models, "(\w+)",(.*?)\);', source, re.S)
               for item in re.findall(r'"([a-z0-9_./-]+)"', rows)}
    drinks = (kitchen / "PlatedDrinks.java").read_text("utf8")
    vanilla = re.findall(r'"(\w+)"', drinks.split("new String[]{", 1)[1].split("}", 1)[0])
    for path in vanilla:
        serving[f"{MOD}:plated_drink/minecraft/{path}"] = f"{MOD}:block/plated_drink/minecraft/{path}"
    for key, food in foods.items():
        if food.category in ("cuisine", "beverage"):
            path = key.split(":")[1]
            if food.category == "cuisine":
                serving[f"{MOD}:plated_{path}"] = f"{MOD}:block/{path}"
            else:
                serving[f"{MOD}:plated_drink/{path}"] = f"{MOD}:block/plated_drink/{path}"
    serving[f"{MOD}:plated_cuisine/plate"] = f"{MOD}:block/plate"
    return serving


def items_and_blocks(root, foods):
    models = resources(root, "assets", "models")
    selectors = resources(root, "assets", "items")
    states = resources(root, "assets", "blockstates")
    loot = resources(root, "data", "loot_table")
    display = displays(root, foods)
    expected = {key for key in selectors if key.split(":")[1].startswith(PLATED)}
    if display.keys() != expected:
        raise ValueError(f"Review plated models: {sorted(display.keys() ^ expected)}")
    dishes = {key for key in foods if key.startswith(DISH)}
    if {key for key in states if key.startswith(DISH)} != dishes:
        raise ValueError("Review cuisine item/block pairs")
    originals = root / "common/src/main/resources"
    generated = root / "common/src/generated/resources"
    textures, sources = set(), set()
    items, blocks = {}, {}
    for key, model in sorted(display.items()):
        if read_json(selectors[key]) != {"model": {"type": "minecraft:model", "model": model}}:
            raise ValueError(f"Review display selector: {key}")
        path = models[model]
        contents = read_json(path)
        if contents.get("parent") != "minecraft:block/block" or not contents["elements"]:
            raise ValueError(f"Review display geometry: {key}")
        for texture in contents["textures"].values():
            if texture.startswith("#"):
                continue
            if not texture.startswith(f"{MOD}:block/"):
                raise ValueError(f"Review display texture: {texture}")
            textures.add(f"assets/{MOD}/textures/{texture.split(':')[1]}.png")
        sources.add(path.relative_to(originals).as_posix())
        items[key] = {"material": "paper", "model": model}
        if key.startswith(MOD + ":plated_cuisine/") and not key.endswith("/plate"):
            dish = key.replace(":plated_cuisine/", ":cuisine/")
            if dish not in dishes or read_json(states[dish]) != {"variants": {"": {"model": model}}}:
                raise ValueError(f"Review block state: {dish}")
            table = read_json(loot[dish.replace(":", ":blocks/")])
            if table["pools"] != [{"bonus_rolls": 0, "conditions": [{"condition": "minecraft:survives_explosion"}],
                                  "entries": [{"type": "minecraft:item", "name": dish}], "rolls": 1}]:
                raise ValueError(f"Review drops: {dish}")
            blocks[dish] = {"template": TEMPLATE, "arguments": {"dish": dish, "display": key}}
    rice = foods[RICE]
    model = f"{MOD}:item/ingredient/rice"
    name = f"item.{MOD}.ingredient.rice"
    if (read_json(selectors[RICE]) != {"model": {"type": "minecraft:model", "model": model}}
            or read_json(models[model]) != {"parent": "minecraft:item/generated", "textures": {"layer0": model}}):
        raise ValueError("Review rice item model")
    items[RICE] = {"material": "paper", "model": model, "data": {
        "item_name": f"<!i><lang:{name}>", "food": rice.component(),
        "components": {"minecraft:max_stack_size": 64, "minecraft:consumable": rice.consumable()}},
        "settings": {"tags": [MOD + ":ingredient"], "compost_probability": 0.6}}
    textures.add(f"assets/{MOD}/textures/item/ingredient/rice.png")
    for path in sorted(textures):
        if not (originals / path).is_file():
            raise ValueError(f"Missing texture: {path}")
    assets = {"models": [models[model].relative_to(generated).as_posix()],
              "source_models": sorted(sources), "textures": sorted(textures)}
    translations = {}
    languages = resources(root, "assets", "lang")
    for lang in ("en_us", "zh_cn", "zh_tw", "ja_jp"):
        table = read_json(languages[MOD + ":" + lang])
        if lang in RICE_NAMES:
            table.setdefault(name, RICE_NAMES[lang])
        keys = ["block." + dish.replace(":", ".").replace("/", ".") for dish in blocks]
        translations[lang] = {key: table[key] for key in [name, *keys]}
    return {"templates": {TEMPLATE: dish_template()}, "items": items, "blocks": blocks}, assets, translations


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    sync_fragments(ROOT, "cuisine", *items_and_blocks(ROOT, registrations(ROOT)), check=args.check)
