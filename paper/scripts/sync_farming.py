"""Project Mod crop registrations, generated assets and mature-only drops into the Paper pack."""
import argparse
import json
import re

from content_sources import MOD, ROOT, definitions, read_json, resources
from pack_fragments import sync_fragments

PADDY = MOD + ":paddy_field"
TAGS = ("minecraft:villager_plantable_seeds", "c:seeds")
RICE_NAMES = {"en_us": ("Rice Seeds", "Rice"), "zh_tw": ("水稻種子", "水稻"), "ja_jp": ("イネの種", "イネ")}
REGISTRATION = re.compile(
    r"CropBlockBundle\.Entry (\w+)\s*=\s*CropBlockBundle\s*"
    r'\.create\(ReverieDreams.id\("(\w+)"\)\)\s*'
    r"\.setFactory\((\w+)::new\)\s*\.setMaxAge\((\d+)\)\s*"
    r"\.setGain\(RDIngredientItems\.(\w+)\)\s*\.setModelType\(CropBlockBundle.ModelType\.(CROP|CROSS)\)\s*\.build\(\);"
)


def registrations(root):
    java = root / f"common/src/main/java/cc/thonly/{MOD}"
    bundle = (java / "block/bundle/CropBlockBundle.java").read_text("utf-8")
    if not all(text in bundle for text in ('"_seeds"', "seedCompostingLevel = 0.3f", "cropCompostingLevel = 0.6f")):
        raise ValueError("Review crop bundle seed/compost defaults")
    registry = (java / "registry/content/block/RDCropBlocks.java").read_text("utf-8")
    ingredients = (java / "registry/content/item/RDIngredientItems.java").read_text("utf-8")
    gains = dict(re.findall(r'ItemDelegate (\w+) = registerIngredient\("([^"]+)"', ingredients))
    crops, names = {}, {}
    for field, path, factory, age, gain, model in REGISTRATION.findall(registry):
        block = f"{MOD}:{path}"
        source = (java / f"block/crop/{factory}.java").read_text("utf-8")
        if block in crops or field in names or not re.search(r"getMaxAge\(\)\s*\{\s*return " + age + ";", source):
            raise ValueError(f"Duplicate registration or mismatched age for {block} in {factory}")
        names[field] = block + "_seeds"
        crops[block] = dict(seed=names[field], product=MOD + ":" + gains[gain], maxAge=int(age), model=model.lower())
    if not crops or registry.count("= CropBlockBundle") != len(crops):
        raise ValueError("Review unsupported crop registration")

    def pool(name):
        match = re.search(r"\b" + name + r"\.addAll\(List\.of\(([^()]+)\)\);", registry)
        if not match:
            raise ValueError(f"Missing {name}")
        return [names[key.strip()] for key in match[1].split(",")]

    return crops, dict(grass=pool("GRASS_DROPS"), rareGrass=pool("RARE_GRASS_DROPS"), chests=pool("CHEST_DROPS"))


def sounds(base, broken=None):
    return {action: f"minecraft:block.{broken if action == 'break' and broken else base}.{action}"
            for action in ("break", "fall", "hit", "place", "step")}


def field(items, states, loot):
    model = "minecraft:block/farmland_moist"
    if (read_json(items[PADDY]) != {"model": {"type": "minecraft:model", "model": model}}
            or read_json(states[PADDY]) != {"variants": {"": {"model": model}}}
            or read_json(loot[MOD + ":blocks/paddy_field"]) != {
                "type": "minecraft:block", "pools": [{"bonus_rolls": 0, "rolls": 1,
                "entries": [{"type": "minecraft:item", "name": "minecraft:dirt"}],
                "conditions": [{"condition": "minecraft:survives_explosion"}]}]}):
        raise ValueError("Review paddy field appearance or drops")
    item = dict(material="paper", data=dict(item_name=f"<!i><lang:block.{MOD}.paddy_field>"),
                model=model, behavior=dict(type="block_item", block=PADDY))
    block = dict(settings=dict(item=PADDY, hardness=0.6, resistance=0.6, is_suffocating=True, is_view_blocking=True,
                               is_redstone_conductor=False, use_shape_for_light_occlusion=True,
                               is_randomly_ticking=True, can_occlude=True, sounds=sounds("gravel")),
                 behavior=dict(type=PADDY),
                 state=dict(properties=dict(moisture=dict(type="int", min=0, max=7, default=7)),
                            appearances=dict(moist=dict(state="minecraft:farmland[moisture=7]"))),
                 loot=dict(pools=[dict(rolls=1, entries=[dict(type="item", item="minecraft:dirt")],
                                       conditions=[dict(type="survives_explosion")])]))
    return {PADDY: item}, {PADDY: block}


def mature_loot(file, block, row):
    source = read_json(file)
    pools = []
    for raw, item, maximum in zip(source["pools"], (row["seed"], row["product"], row["seed"]), (1, 3, 2), strict=True):
        age = {"age": str(row["maxAge"])}
        count = 1 if maximum == 1 else dict(type="minecraft:uniform", min=1, max=maximum)
        if source.keys() != {"type", "pools"} or source["type"] != "minecraft:block" or raw != {
                "bonus_rolls": 0, "rolls": 1, "conditions": [dict(condition="minecraft:block_state_property",
                                                                  block=block, properties=age)],
                "entries": [dict(type="minecraft:item", name=item, functions=[
                    dict(add=False, count=count, function="minecraft:set_count")])]}:
            raise ValueError(f"Review harvest rules for {block}: {file}")
        if maximum > 1:
            count["type"] = "uniform"
        pools.append(dict(rolls=1, conditions=[dict(type="match_block_property", properties=age)],
                          entries=[dict(type="item", item=item, functions=[dict(type="set_count", count=count)])]))
    return dict(pools=pools)


def languages(root, crops):
    keys = [f"block.{MOD}.paddy_field"]
    keys.extend("item." + row["seed"].replace(":", ".") for row in crops.values())
    keys.extend("block." + block.replace(":", ".") for block in crops)
    files = resources(root, "assets", "lang")
    result = {}
    for lang in ("en_us", "zh_cn", "zh_tw", "ja_jp"):
        table = read_json(files[MOD + ":" + lang])
        if lang in ("zh_tw", "ja_jp"):
            table.setdefault(keys[0], "水田")
        if lang in RICE_NAMES:
            seeds, plant = RICE_NAMES[lang]
            table.setdefault(f"item.{MOD}.rice_seeds", seeds)
            table.setdefault(f"block.{MOD}.rice", plant)
        result[lang] = {key: table[key] for key in keys}
    return result


def crop_carrier(path, age):
    # CE 26.8.2 reserves 126 tripwire mappings shared by crops, plants, the workshop and ofuda.
    # Use a taller, still non-colliding outline once the rice stalks grow. Keep all five Mod models.
    if path == "rice" and age > 0:
        return "higher_tripwire" if age == 1 else "sugar_cane"
    return "tripwire"


def check_capacity(blocks):
    counts = dict(tripwire=0, higher_tripwire=0, sugar_cane=0)
    for block in blocks.values():
        state = block.get("state", block.get("states", {}))
        for variant in [state, *state.get("appearances", {}).values()]:
            carrier = variant.get("auto_state")
            if carrier in counts:
                counts[carrier] += 1
    if counts["tripwire"] > 63 or counts["higher_tripwire"] > 63 or counts["sugar_cane"] > 15:
        raise ValueError(f"CE 26.8.2 non-colliding block state capacity exceeded: {counts}")


def project(root):
    crops, pools = registrations(root)
    items = resources(root, "assets", "items")
    states = resources(root, "assets", "blockstates")
    models = resources(root, "assets", "models")
    loot = resources(root, "data", "loot_table")
    configured = definitions(root)
    products = configured["items"]
    for tag in TAGS:
        ns, path = tag.split(":")
        data = read_json(resources(root, "data", "tags", ns)[ns + ":item/" + path])
        if not all(row["seed"] in data["values"] for row in crops.values()):
            raise ValueError(f"Review missing seed tag {tag}")
    seeds, blocks = field(items, states, loot)
    assets = dict(models=[], textures=[])

    def use_model(model, parent, layer):
        path = model.split(":")[1]
        texture = f"assets/{MOD}/textures/{path}.png"
        if (read_json(models[model]) != {"parent": "minecraft:" + parent, "textures": {layer: model}}
                or not (root / "common/src/main/resources" / texture).is_file()):
            raise ValueError(f"Review model or texture {model}")
        assets["models"].append(models[model].relative_to(root / "common/src/generated/resources").as_posix())
        assets["textures"].append(texture)

    for block, row in crops.items():
        path = block.split(":")[1]
        seed, product, age = row["seed"], row["product"], row["maxAge"]
        if products[product]["settings"].get("compost_probability") != 0.6:
            raise ValueError(f"Check CE product compost probability for {product}")
        models_by_age = [f"{MOD}:block/{path}_stage{n}" for n in range(age + 1)]
        if read_json(states[block]) != {"variants": {f"age={n}": {"model": m} for n, m in enumerate(models_by_age)}}:
            raise ValueError(f"Review source growth stages for {block}")
        for model in models_by_age:
            use_model(model, "block/" + row["model"], row["model"])
        icon = f"{MOD}:item/{path}_seeds"
        if read_json(items[seed]) != {"model": {"type": "minecraft:model", "model": icon}}:
            raise ValueError(f"Review seed item for {block}")
        use_model(icon, "item/generated", "layer0")
        seeds[seed] = dict(material="paper", data=dict(item_name=f"<!i><lang:item.{MOD}.{path}_seeds>"),
                           model=icon, settings=dict(compost_probability=0.3, tags=list(TAGS)),
                           behavior=dict(type="block_item", block=block))
        blocks[block] = dict(
            settings=dict(item=seed, hardness=0, resistance=0, can_occlude=False, is_suffocating=False,
                          is_redstone_conductor=False, is_randomly_ticking=True, sounds=sounds("grass", "crop")),
            behavior=dict(type=MOD + ":crop", max_age=age, seed=seed, product=product),
            state=dict(properties=dict(age=dict(type="int", min=0, max=age, default=0)),
                       appearances={f"age_{n}": dict(auto_state=crop_carrier(path, n), model=dict(path=m))
                                    for n, m in enumerate(models_by_age)},
                       variants={f"age={n}": dict(appearance=f"age_{n}") for n in range(age + 1)}),
            loot=mature_loot(loot[MOD + ":blocks/" + path], block, row))
    check_capacity(configured["blocks"] | blocks)
    domain = dict(schemaVersion=2, crops=[dict(id=block, seed=row["seed"], product=row["product"], maxAge=row["maxAge"])
                                         for block, row in crops.items()], seedPools=pools)
    return dict(items=seeds, blocks=blocks), assets, languages(root, crops), domain


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    config, assets, translations, domain = project(ROOT)
    sync_fragments(ROOT, "farming", config, assets, translations, check=args.check)
    file = ROOT / "paper/src/main/resources/migration/farming-domain.json"
    output = json.dumps(domain, ensure_ascii=False, indent=2) + "\n"
    if not file.exists() or file.read_text("utf-8") != output:
        if args.check:
            raise SystemExit("Stale farming domain")
        file.write_text(output, encoding="utf-8", newline="\n")
