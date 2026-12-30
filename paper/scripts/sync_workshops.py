"""Link the three CraftEngine workshop stations to the Mod's original assets, tags and work recipes."""
import argparse
import re

from content_sources import MOD, ROOT, read_json, resources
from pack_fragments import sync_fragments

STATIONS = {"yagen": "grinding", "stone_mill": "milling", "herb_drying_tray": "herb_drying"}
UI = ("sgui/elements/prev", "sgui/elements/next")
SOY = ("ingredient/soybean", "ingredient/soy_milk")
DIRECTIONS = ("north", "east", "south", "west")
WORK = f"workshop.{MOD}."
TIPS = f"item.{MOD}.decoration."
MILL = ("yagen_insert", "yagen_work", "workstation")
TRAY = ("drying", "drying_env", "drying_view", "drying_take")
STATUS = ("active", "choose_one", "covered", "guide", "low_light", "no_ingredient", "no_recipes",
          "rain", "slot_pickup", "slot_progress", "status", "sunny")
# The Common GUI only supplies fallback strings outside zh_cn for these keys.
FALLBACK = {
    "en_us": ("Drying", "Use any one of these ingredients", "Paused · Sky obstructed above the tray",
              "Using the drying tray", "Paused · Low daylight", "No available ingredient for %s",
              "No drying recipes", "Paused · Raining", "%s. %s ×%s · can be taken",
              "%s. %s · %s/%s sec", "%s · %s/%s slots occupied", "Enough sunlight to dry"),
    "ja_jp": ("乾燥中", "いずれか1つを使用", "一時停止 · 上に障害物あり", "薬草干しの使い方", "一時停止 · 日照不足",
              "%s に使える素材なし", "乾燥レシピなし", "一時停止 · 雨", "%s. %s ×%s · 取り出し可能",
              "%s. %s · %s/%s 秒", "%s · %s/%s 枠使用中", "乾燥に十分な日差し"),
    "zh_tw": ("曬製中", "原料任選其一，每次放入一份", "暫停 · 上方遮擋", "曬藥竹匾用法", "暫停 · 日照不足",
              "找不到符合 %s 的原料", "暫無可用的曬藥配方", "暫停 · 下雨", "%s. %s ×%s · 可取回",
              "%s. %s · %s/%s 秒", "%s · 已佔用 %s/%s", "日照充足"),
}


def station(path, variants):
    key = f"{MOD}:{path}"
    stone = path == "stone_mill"
    material = "stone" if stone else "wood"
    tool = "axe" if path == "herb_drying_tray" else "pickaxe"
    settings = {"item": key, "hardness": 1.5 if stone else 2, "resistance": 6 if stone else 3,
                "can_occlude": False, "is_suffocating": False, "is_redstone_conductor": False,
                "is_view_blocking": False, "push_reaction": "block", "light_block": 0,
                "sounds": {name: f"minecraft:block.{material}.{name}" for name in ("break", "fall", "hit", "place", "step")},
                "tags": [f"minecraft:mineable/{tool}"]}
    if stone:
        settings["correct_tools"] = ["#minecraft:pickaxes"]
    appearances, states = {}, {}
    for index, direction in enumerate(DIRECTIONS):
        facing = "facing=" + direction
        data = variants[facing]
        model = {"path": data["model"]}
        if data.get("y"):
            model["y"] = data["y"]
        if data["model"] != f"{MOD}:block/set2/{path}" or data.get("y", 0) != index * 90 or data.keys() - {"model", "y"}:
            raise ValueError(f"Review workshop facing {key}/{facing}")
        # Only unused client states from the pinned internal mappings. The two light stations have no collision.
        if stone:
            visual = {"state": f"cactus[age={index + 1}]"}
        elif path == "yagen":
            visual = {"auto_state": "higher_tripwire"}
        else:
            visual = {"state": f"heavy_weighted_pressure_plate[power={index + 2}]"}
        appearances[direction] = {**visual, "model": model}
        states[facing] = {"appearance": direction}
    return {"settings": settings, "behavior": {"type": MOD + ":workshop", "station": path},
            "states": {"properties": {"facing": {"type": "horizontal_direction", "default": "north"}},
                       "appearances": appearances, "variants": states},
            "loot": {"pools": [{"rolls": 1, "entries": [{"type": "item", "item": key}],
                                "conditions": [{"type": "survives_explosion"}]}]}}


def ingredient_data(common, key, entry):
    registry = (common / f"main/java/cc/thonly/{MOD}/registry/content/item/RDIngredientItems.java").read_text("utf-8")
    path = key.split(":", 1)[1]
    values = re.findall(r'registerIngredient\("' + re.escape(path) + r'",\s*(\d+),\s*(\d+\.\d+)f\)', registry)
    if len(values) != 1:
        raise ValueError(f"Review ingredient properties of {key}")
    nutrition, saturation = values[0]
    entry["data"]["food"] = {"nutrition": int(nutrition), "saturation": float(saturation), "can_always_eat": False}
    entry["data"]["components"] = {"minecraft:max_stack_size": 64, "minecraft:consumable": {
        "consume_seconds": 1.6, "animation": "eat", "sound": "minecraft:entity.generic.eat",
        "has_consume_particles": True, "on_consume_effects": []}}
    tags = common / f"generated/resources/data/{MOD}/tags/item"
    names = [MOD + ":" + file.relative_to(tags).with_suffix("").as_posix() for file in sorted(tags.rglob("*.json"))
             if key in read_json(file)["values"]]
    if names:
        entry["settings"] = {"tags": names}
    if path == "ingredient/soybean":
        entry.setdefault("settings", {})["compost_probability"] = 0.6


def project(root, check):
    items = resources(root, "assets", "items")
    states = resources(root, "assets", "blockstates")
    models = resources(root, "assets", "models")
    languages = resources(root, "assets", "lang")
    common = root / "common/src"
    assets = {"models": [], "source_models": [], "textures": []}
    names, blocks, definitions = [], {}, {}
    textures, visited = set(), set()

    def link_model(key):
        if not key.startswith(MOD + ":") or key in visited:
            return
        visited.add(key)
        file = models[key]
        tree = "generated" if file.is_relative_to(common / "generated") else "main"
        assets["models" if tree == "generated" else "source_models"].append(
            file.relative_to(common / tree / "resources").as_posix())
        model = read_json(file)
        if "parent" in model:
            link_model(model["parent"])
        for value in model.get("textures", {}).values():
            if value.startswith(MOD + ":"):
                textures.add(value.split(":", 1)[1] + ".png")

    for path in (*STATIONS, "dried_herbs", "herbal_powder", "workshop/yagen_wheel", *UI, *SOY):
        key = f"{MOD}:{path}"
        selector = read_json(items[key])["model"]
        if path in UI and selector.pop("oversized_in_gui", False) is not True:
            raise ValueError(f"Review GUI dimensions for {key}")
        if set(selector) != {"type", "model"} or selector["type"] != "minecraft:model":
            raise ValueError(f"Review model selector for {key}")
        link_model(selector["model"])
        entry = {"material": "paper", "model": selector["model"]}
        definitions[key] = entry
        if path == "workshop/yagen_wheel" or path in UI:
            continue
        name = f"{'block' if path in STATIONS else 'item'}.{MOD}.{path.replace('/', '.')}"
        names.append(name)
        entry["data"] = {"item_name": f"<!i><lang:{name}>"}
        if path in SOY:
            ingredient_data(common, key, entry)
        if path in STATIONS:
            lore = TRAY if path == "herb_drying_tray" else MILL
            entry["data"]["lore"] = [f"<!i><gray><lang:{TIPS}{tip}>" for tip in lore]
            entry["behavior"] = {"type": "block_item", "block": key}
            blocks[key] = station(path, read_json(states[key])["variants"])
            link_model(f"{MOD}:block/set2/{path}")
            textures.add(f"gui/workshop_{path}.png")
            kind = STATIONS[path]
            assets[kind + "RecipeIds"] = sorted(resources(root, "data", kind + "_recipe"))
    assets["textures"] = [f"assets/{MOD}/textures/{file}" for file in sorted(textures)]
    for path in assets["textures"]:
        if not (common / "main/resources" / path).is_file():
            raise FileNotFoundError(path)

    translations = {}
    for locale in ("en_us", "zh_cn", "zh_tw", "ja_jp"):
        original = read_json(languages[MOD + ":" + locale])
        if locale != "zh_cn":
            beans, milk = {"ja_jp": ("大豆", "豆乳"), "zh_tw": ("大豆", "豆漿"),
                           "en_us": ("Soybean", "Soy Milk")}[locale]
            original.setdefault(f"item.{MOD}.ingredient.soybean", beans)
            original.setdefault(f"item.{MOD}.ingredient.soy_milk", milk)
        if locale == "ja_jp":
            original.setdefault(TIPS + "drying_view", "素手で使用するとレシピと乾燥状況を表示。")
            original.setdefault(TIPS + "drying_take", "素手でスニークして使用すると、乾燥途中でも後ろの枠から取り出せる。")
        if locale == "zh_tw":
            original.setdefault(TIPS + "drying_view", "空手右鍵查看配方和曬製狀態。")
            original.setdefault(TIPS + "drying_take", "空手潛行右鍵從後往前取回，也可取回未曬完的材料。")
        keys = names + [TIPS + key for key in MILL + TRAY]
        keys += [WORK + key for key in ("previous", "next", "close", "dry_conditions", "dry_work", "ingredient", "click_work")]
        translated = {key: original[key] for key in keys}
        for index, name in enumerate(STATUS):
            key = WORK + "drying." + name
            text = original[key] if key in original else FALLBACK[locale][index]
            translated[key] = text
        translations[locale] = translated
    sync_fragments(root, "workshop", {"items": definitions, "blocks": blocks}, assets, translations, check=check)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    project(ROOT, parser.parse_args().check)
