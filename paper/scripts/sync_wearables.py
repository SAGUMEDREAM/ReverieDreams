"""Export Paper CE references for the Mod's wearable registries and ritual ingredients.

No model or image is authored here. The plugin and CE assembly read the same
ordered list, and sync_native_recipes.py remains the only standard recipe exporter.
"""
import argparse
from pathlib import Path
import re

from content_sources import MOD, ROOT, read_json, resources
from pack_fragments import sync_fragments


SLOTS = {"wings": "chest/rd_wings", "horns": "head/rd_horns", "tails": "legs/rd_tails"}
MATERIALS = ("wing_blank", "omamori", "ofuda")


def registrations(root):
    registry = root / "common/src/main/java/cc/thonly" / MOD / "registry/content/item"
    wings = (registry / "WingAccessory.java").read_text(encoding="utf-8")
    ornaments = (registry / "Adornment.java").read_text(encoding="utf-8")
    workshop = (registry / "RDWorkshopItems.java").read_text(encoding="utf-8")
    if 'registerItem("wing_blank"' not in wings or any(f'register("{key}")' not in workshop for key in MATERIALS[1:]):
        raise ValueError("Wearable materials changed")
    output = {}
    rituals = set()
    for source, pattern in [
        (wings, r'^\s*([A-Z_]+)\((\d+), "([a-z_]+)", Rarity\.([A-Z]+)\)[,;]'),
        (ornaments, r'^\s*([A-Z_]+)\("([a-z_]+)", Slot\.(HORNS|TAILS)\)[,;]'),
    ]:
        declarations = source.split("public enum ", 1)[1].split("{", 1)[1].split(";", 1)[0] + ";"
        declarations = re.sub(r"//[^\n]*", "", declarations)
        rows = re.findall(pattern, declarations, re.M)
        if not rows or re.sub(pattern, "", declarations, flags=re.M).strip():
            raise ValueError("Unhandled wearable declaration")
        for row in rows:
            if source is wings:
                symbol, wire, key, rarity = row
                if int(wire) in rituals:
                    raise ValueError("Duplicate ritual ID")
                rituals.add(int(wire))
                detail = {"slot": "wings", "kind": symbol, "ritual": int(wire), "rarity": rarity.lower()}
            else:
                symbol, key, slot = row
                detail = {"slot": slot.lower(), "kind": symbol}
            if key in output:
                raise ValueError(f"Duplicate wearable {key}")
            output[key] = detail
    tags = resources(root, "data", "tags", "trinkets")
    slots = resources(root, "data", "slots", "trinkets")
    for slot, path in SLOTS.items():
        rule = read_json(slots["trinkets:" + path])
        if rule["amount"] != 1 or rule["max_stack_size"] != 1 or not rule["is_vanity"]:
            raise ValueError(f"Unexpected slot layout for {slot}")
        allowed = [MOD + ":" + key for key, detail in output.items() if detail["slot"] == slot]
        if not allowed or read_json(tags["trinkets:item/" + path]) != {"values": allowed}:
            raise ValueError(f"Unexpected slot membership for {slot}")
    return output


def collect(root):
    wearables = registrations(root)
    asset = Path("assets") / MOD
    original = root / "common/src/main/resources" / asset
    generated = root / "common/src/generated/resources" / asset
    altars = resources(root, "data", "gensokyo_altar_recipe")
    languages = resources(root, "assets", "lang")
    originals = {lang: read_json(languages[MOD + ":" + lang]) for lang in ("en_us", "zh_cn", "zh_tw", "ja_jp")}
    translations = {"trinkets.slot." + name.replace("/", ".") for name in SLOTS.values()}
    items, models, textures = {}, [], []
    for key in (*MATERIALS, *wearables):
        identifier = MOD + ":" + key
        model = f"{MOD}:item/{key}"
        if read_json(generated / f"items/{key}.json") != {"model": {"type": "minecraft:model", "model": model}}:
            raise ValueError(f"Unsupported item mapping for {key}")
        if read_json(generated / f"models/item/{key}.json") != {
                "parent": "minecraft:item/generated", "textures": {"layer0": model}}:
            raise ValueError(f"Unsupported item model for {key}")
        if not (original / f"textures/item/{key}.png").is_file():
            raise FileNotFoundError(key)
        models.append(str((asset / f"models/item/{key}.json").as_posix()))
        textures.append(str((asset / f"textures/item/{key}.png").as_posix()))
        name = f"item.{MOD}.{key}"
        translations.add(name)
        data = {"item_name": f"<!i><lang:{name}>"}
        if key in wearables:
            row = wearables[key]
            slot = row["slot"]
            if read_json(altars[identifier])["output"] != {"id": identifier, "count": 1}:
                raise ValueError(f"Unrecognised altar output for {key}")
            components = {"minecraft:max_stack_size": 1}
            if slot == "wings":
                rarity = row["rarity"]
                components["minecraft:rarity"] = rarity
                color = {"common": "white", "uncommon": "green", "rare": "blue", "epic": "light_purple"}[rarity]
                data["item_name"] = f"<!i><{color}><lang:{name}>"
                lore = [f"item.{MOD}.wings.description"]
            else:
                lore = [f"item.{MOD}.rd_{slot}.description", name + ".hint"]
            translations.update(lore)
            data["lore"] = [f"<!i><gray><lang:{label}>" for label in lore]
            data["components"] = components
        items[identifier] = {"material": "paper", "data": data, "model": model}
    # Only the additional Paper inventory controls need new text.
    controls = {
        "en_us": ["Accessories", "Click an accessory in your inventory to equip or swap", "Left-click to remove",
                  "Right-click to hide", "Right-click to show", "Make room in your inventory first",
                  "Accessories are unavailable. Your saved items have been preserved."],
        "zh_cn": ["饰品", "点击背包中的饰品穿戴或替换", "左键卸下", "右键隐藏", "右键显示", "请先腾出一个背包空位", "饰品数据暂不可用，已保留原数据"],
        "zh_tw": ["飾品", "點擊背包中的飾品穿戴或替換", "左鍵卸下", "右鍵隱藏", "右鍵顯示", "請先騰出一個背包空位", "飾品資料暫時無法使用，已保留原資料"],
        "ja_jp": ["装飾品", "持ち物の装飾品をクリックして装備・交換", "左クリックで外す", "右クリックで隠す", "右クリックで表示",
                  "持ち物に空きを作ってください", "装飾品を読み込めません。保存データは保持されています。"],
    }
    labels = ("title", "equip", "take", "hide", "show", "full", "unavailable")
    fragments = {}
    for lang, table in originals.items():
        fragment = {key: table[key] for key in sorted(translations)}
        fragment.update({f"gui.{MOD}.paper.wardrobe.{k}": value for k, value in zip(labels, controls[lang], strict=True)})
        fragments[lang] = dict(sorted(fragment.items()))
    return {"items": items}, {"models": sorted(models), "textures": sorted(textures), "wearables": wearables}, fragments


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=ROOT)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    root = args.root.resolve()
    sync_fragments(root, "wearables", *collect(root), check=args.check)


if __name__ == "__main__":
    main()
