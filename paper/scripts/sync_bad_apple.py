"""Import the edible Bad Apple and its existing resources. The album has a different item ID."""
import argparse
from pathlib import Path

from content_sources import MOD, ROOT, read_json, resources
from pack_fragments import sync_fragments

ITEM = f"{MOD}:bad_apple"
MODEL = f"{MOD}:item/bad_apple"
SOUND = f"{MOD}:records/badapple"
TITLE = f"item.{MOD}.bad_apple"
HINT = TITLE + ".description.0"
SUBTITLE = f"sound.{MOD}.records/badapple"
HINTS = {"en_us": "Eat to play Bad Apple.", "ja_jp": "食べると Bad Apple が再生される。", "zh_tw": "吃下後播放 Bad Apple。"}


def collect(root):
    common = root / "common/src"
    registry = common / "main/java/cc/thonly" / MOD / "registry/content/item/RDItems.java"
    definition = 'registerItem("bad_apple", props -> new BadAppleItem(props.food(Foods.GOLDEN_APPLE).stacksTo(16).rarity(Rarity.EPIC))'
    if definition not in registry.read_text(encoding="utf8"):
        raise ValueError("Review edible Bad Apple registration")
    if read_json(resources(root, "data", "gensokyo_altar_recipe")[ITEM])["output"] != {"count": 1, "id": ITEM}:
        raise ValueError("Review Bad Apple altar output")
    if read_json(resources(root, "assets", "items")[ITEM]) != {"model": {"type": "minecraft:model", "model": MODEL}}:
        raise ValueError("Review Bad Apple item dispatch")
    model = resources(root, "assets", "models")[MODEL]
    if read_json(model) != {"parent": "minecraft:item/generated", "textures": {"layer0": MODEL}}:
        raise ValueError("Review Bad Apple model")
    base = f"assets/{MOD}"
    event = read_json(common / f"generated/resources/{base}/sounds.json")["records/badapple"]
    if event != {"sounds": [{"name": SOUND}], "subtitle": SUBTITLE}:
        raise ValueError("Review Bad Apple sound")
    texture = f"{base}/textures/item/bad_apple.png"
    sound = f"{base}/sounds/records/badapple.ogg"
    for asset in (texture, sound, f"other/{MOD}/badapple.bav"):
        if not (common / "main/resources" / asset).is_file():
            raise FileNotFoundError(asset)
    assets = {"models": [model.relative_to(common / "generated/resources").as_posix()],
              "textures": [texture], "sounds": [sound]}
    labels = {}
    langs = resources(root, "assets", "lang")
    for lang in ("zh_cn", "en_us", "ja_jp", "zh_tw"):
        local = read_json(langs[f"{MOD}:{lang}"])
        labels[lang] = {key: local[key] for key in (TITLE, SUBTITLE, "dialog.text.back")}
        labels[lang][HINT] = local.get(HINT) or HINTS[lang]

    # FoodProperties from Foods.GOLDEN_APPLE, with the default food consumable (no potion effects).
    data = {"item_name": f"<!i><lang:{TITLE}>", "lore": [f"<!i><gray><lang:{HINT}>"],
            "food": {"nutrition": 4, "saturation": 9.6, "can_always_eat": True},
            "components": {"minecraft:max_stack_size": 16, "minecraft:rarity": "epic",
                           "minecraft:use_cooldown": {"seconds": 0.75, "cooldown_group": ITEM},
                           "minecraft:consumable": {"consume_seconds": 1.6, "animation": "eat",
                                                    "sound": "minecraft:entity.generic.eat",
                                                    "has_consume_particles": True, "on_consume_effects": []}}}
    return {"items": {ITEM: {"material": "paper", "data": data, "model": MODEL}},
            "sounds": {SOUND: event}}, assets, labels


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=ROOT)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    root = args.root.resolve()
    sync_fragments(root, "bad-apple", *collect(root), check=args.check)


if __name__ == "__main__":
    main()
