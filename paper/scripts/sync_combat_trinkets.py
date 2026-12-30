"""Project the active chest/cape trinkets and the existing flat item models into CraftEngine."""
import argparse
from pathlib import Path

from content_sources import MOD, ROOT, read_json, resources
from pack_fragments import sync_fragments

CAPES = ("hakurei_ribbon", "tengu_charm", "graze_bell")
SLOT = "trinkets.slot.chest.cape"
TIPS = {
    "zh_cn": ("披风栏", "锁定时在空中按住跳跃飞行，配合潜行缓降。每秒消耗 15 点灵力，累计最多 3 秒，落地恢复。仍需留意摔落。",
              None, None),
    "en_us": ("Cape", "Hold jump in the air while locked on. Sneak to descend. Costs 15 spirit/s for up to 3 s per landing. Beware of falls.",
              "Dash twice in the air with a 1.5 s cooldown.", "Recover 4 spirit per graze and 15 more for a precise dash while locked on."),
    "ja_jp": ("マント", "ロック中に空中でジャンプ長押しで飛行、スニークで緩降下。霊力を毎秒15消費、着地まで計3秒。落下に注意。",
              "空中で2回ダッシュ可能。クールタイムは1.5秒。", "ロック中のグレイズで霊力4、精密ダッシュでさらに15回復。"),
    "zh_tw": ("披風欄", "鎖定後在空中按住跳躍飛行，配合潛行緩降。每秒消耗 15 點靈力，累計最多 3 秒，落地恢復。仍需留意摔落。",
              "衝刺冷卻縮短至 1.5 秒，每次騰空可衝刺兩次。", "鎖定後每次擦彈恢復 4 點靈力，精準衝刺再返還 15 點。"),
}


def collect(root):
    common = root / "common/src"
    registry = (common / "main/java/cc/thonly" / MOD / "registry/content/item/RDItems.java").read_text("utf8")
    tags = resources(root, "data", "tags", "trinkets")
    ids = [f"{MOD}:{path}" for path in CAPES]
    if read_json(tags["trinkets:item/chest/cape"]) != {"values": ids}:
        raise ValueError("Review trinkets:chest/cape")
    items = resources(root, "assets", "items")
    models = resources(root, "assets", "models")
    langs = resources(root, "assets", "lang")
    recipes = resources(root, "data", "recipe")
    source = {lang: read_json(langs[f"{MOD}:{lang}"]) for lang in TIPS}
    labels = {lang: {SLOT: tips[0]} for lang, tips in TIPS.items()}
    config = {"items": {}}
    assets = {"models": [], "textures": []}
    for i, path in enumerate(CAPES):
        key = ids[i]
        model = f"{MOD}:item/{path}"
        texture = f"assets/{MOD}/textures/item/{path}.png"
        definition = f'registerItem("{path}", Item::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON))'
        if definition not in " ".join(registry.split()) or read_json(recipes[key])["result"] != {"id": key}:
            raise ValueError(f"Review registration and recipe for {key}")
        if read_json(items[key]) != {"model": {"type": "minecraft:model", "model": model}}:
            raise ValueError(f"Review {key} dispatch")
        if read_json(models[model]) != {"parent": "minecraft:item/generated", "textures": {"layer0": model}}:
            raise ValueError(f"Review {key} model")
        if not (common / "main/resources" / texture).is_file():
            raise FileNotFoundError(texture)
        assets["models"].append(models[model].relative_to(common / "generated/resources").as_posix())
        assets["textures"].append(texture)
        name = f"item.{MOD}.{path}"
        tip = name + ".description"
        for lang, texts in source.items():
            labels[lang][name] = texts[name]
            # The vanilla client has no Alt+click binding. Only describe the effect after locking on.
            line = TIPS[lang][1] if i == 0 else texts.get(tip) or TIPS[lang][i + 1]
            if not line:
                raise ValueError(f"Missing {lang} {tip}")
            labels[lang][tip] = line.removeprefix("披风栏。")
        data = {"item_name": f"<!i><lang:{name}>", "lore": [f"<!i><gray><lang:{SLOT}>", f"<!i><gray><lang:{tip}>"],
                "components": {"minecraft:max_stack_size": 1, "minecraft:rarity": "uncommon"}}
        config["items"][key] = {"material": "paper", "data": data, "model": model}
    return config, assets, labels


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=ROOT)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    root = args.root.resolve()
    sync_fragments(root, "combat-trinkets", *collect(root), check=args.check)


if __name__ == "__main__":
    main()
