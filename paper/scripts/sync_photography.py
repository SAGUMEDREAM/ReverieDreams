"""Project the camera, photo album and flash attack into the CraftEngine content pack."""
import argparse
from pathlib import Path

from content_sources import MOD, ROOT, read_json, resources
from pack_fragments import sync_fragments

CAMERA = "tengu_camera"
PHONE = "himekaidou_hatates_phone"
ALBUM = "photo_album"
CAMERA_HINTS = {
    "en_us": ("Use to take a photo while carrying a blank photo.", "Sneak and use to adjust the field of view."),
    "ja_jp": ("空白の写真を持って右クリックで撮影。", "スニーク中に右クリックで視野を調整。"),
    "zh_tw": ("右鍵拍照，需要攜帶空白照片。", "潛行右鍵調整視野。"),
}


def collect(root):
    base = root / "common/src/main/java/cc/thonly" / MOD / "registry/content/item"
    registry = (base / "RDItems.java").read_text("utf8")
    tengu = (base / "RDTenguItems.java").read_text("utf8")
    items = resources(root, "assets", "items")
    models = resources(root, "assets", "models")
    langs = resources(root, "assets", "lang")
    tags = resources(root, "data", "tags")
    altar = resources(root, "data", "gensokyo_altar_recipe")
    recipe = resources(root, "data", "recipe")
    if read_json(tags[f"{MOD}:item/replaceable_blank_photos"])["values"] != [f"{MOD}:empty_photo"]:
        raise ValueError("Review camera film tags")
    if read_json(altar[f"{MOD}:{CAMERA}"])["output"] != {"id": f"{MOD}:{CAMERA}", "count": 1}:
        raise ValueError("Review camera altar recipe")
    if ('registerItem("photo_album", PhotoAlbum::new, new Item.Properties().stacksTo(1))' not in tengu or
            read_json(recipe[f"{MOD}:{ALBUM}"])["result"] != {"id": f"{MOD}:{ALBUM}"}):
        raise ValueError("Review album registration and recipe")
    textures = []
    assets = {"models": [], "source_models": [], "textures": textures}
    translations = {lang: read_json(langs[f"{MOD}:{lang}"]) for lang in ("zh_cn", "en_us", "ja_jp", "zh_tw")}
    labels = {lang: {} for lang in translations}
    results = {}
    for path, factory, texture in ((CAMERA, "TenguCameraItem", CAMERA),
                                   (PHONE, "HimekaidouHatatesPhone", "texturehimekaidou_hatates_phone"),
                                   (ALBUM, None, ALBUM)):
        key = f"{MOD}:{path}"
        model = f"{MOD}:item/{path}"
        if read_json(items[key]) != {"model": {"type": "minecraft:model", "model": model}}:
            raise ValueError(f"Review {key} dispatch")
        src = read_json(models[model])
        name = f"item.{MOD}.{path}"
        data = {"item_name": f"<!i><lang:{name}>"}
        components = {"minecraft:max_stack_size": 1}
        for lang in labels:
            labels[lang][name] = translations[lang][name]
        if factory:
            line = next((row for row in registry.splitlines() if f'registerItem("{path}", props -> new {factory}(' in row), "")
            if ".stacksTo(1).durability(250).repairable(ItemTags.REPAIRS_IRON_ARMOR)" not in line:
                raise ValueError(f"Review repair and durability for {key}")
            if not src.get("elements") or set(src["textures"].values()) != {f"{MOD}:item/{texture}"}:
                raise ValueError(f"Review source geometry for {key}")
            assets["source_models"].append(models[model].relative_to(root / "common/src/main/resources").as_posix())
            components.update({"minecraft:max_damage": 250, "minecraft:damage": 0,
                               "minecraft:repairable": {"items": "#minecraft:repairs_iron_armor"}})
            if path == PHONE:
                components["minecraft:use_cooldown"] = {"seconds": 6.0, "cooldown_group": key}
            lines = [f"{name}.description.{i}" for i in range(2)]
            data["lore"] = [f"<!i><gray><lang:{line}>" for line in lines]
            for lang in labels:
                for i, line in enumerate(lines):
                    text = translations[lang].get(line)
                    if not text and path == CAMERA and lang in CAMERA_HINTS:
                        text = CAMERA_HINTS[lang][i]
                    if not text:
                        raise ValueError(f"Missing {lang} {line}")
                    labels[lang][line] = text
        else:
            if src != {"parent": "minecraft:item/generated", "textures": {"layer0": model}}:
                raise ValueError("Review album model")
            assets["models"].append(models[model].relative_to(root / "common/src/generated/resources").as_posix())
            components["minecraft:container"] = []
        data["components"] = components
        # The Mod disallows nesting an album in a shulker or bundle. Keep vanilla's slot checks.
        results[key] = {"material": "shulker_box" if path == ALBUM else "paper", "data": data, "model": model}
        if path == ALBUM:
            # Let the protected Paper event handle rotation. BlockPlaceEvent and BlockDispenseEvent
            # still prohibit the vanilla carrier from becoming a block.
            results[key]["settings"] = {"disable_vanilla_behavior": False}
        asset = f"assets/{MOD}/textures/item/{texture}.png"
        if not (root / "common/src/main/resources" / asset).is_file():
            raise FileNotFoundError(asset)
        textures.append(asset)

    sound = f"{MOD}:photo"
    subtitle = f"sound.{MOD}.photo"
    event = read_json(root / f"common/src/generated/resources/assets/{MOD}/sounds.json")["photo"]
    source = f"assets/{MOD}/sounds/photo.ogg"
    if event != {"sounds": [sound], "subtitle": subtitle} or not (root / "common/src/main/resources" / source).is_file():
        raise ValueError("Review shutter sound")
    assets["sounds"] = [source]
    for lang, local in labels.items():
        for key in (subtitle, f"tengu.{MOD}.album"):
            local[key] = translations[lang][key]
    return {"items": results, "sounds": {sound: event}}, assets, labels


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=ROOT)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    root = args.root.resolve()
    sync_fragments(root, "photography", *collect(root), check=args.check)


if __name__ == "__main__":
    main()
