"""Keep Paper food components and the runtime property index aligned with the main registries."""
import argparse
from dataclasses import dataclass
import json
import re

import yaml

from beverage_sources import add_tooltips, property_effects
from content_sources import CONFIGURATION, MOD, ROOT, UniqueLoader, definitions, read_json, resources

RICE = f"{MOD}:ingredient/rice"
SHOOT = f"{MOD}:large_bamboo_shoot"
WORKSHOP = {f"{MOD}:ingredient/{key}" for key in ("soybean", "soy_milk")}
CUISINE_BEHAVIOR = f"{MOD}:cuisine"


@dataclass(frozen=True)
class Food:
    category: str
    nutrition: int
    saturation: float
    factory: str

    def component(self):
        return {"nutrition": self.nutrition, "saturation": self.saturation,
                "can_always_eat": self.category == "beverage"}

    def consumable(self):
        beverage = self.category == "beverage"
        sound = "drink" if self.factory == "beverageFactory" else "eat"
        return {"consume_seconds": 1.6, "animation": "drink" if beverage else "eat",
                "sound": "minecraft:entity.generic." + sound, "has_consume_particles": not beverage,
                "on_consume_effects": []}


def registrations(root):
    source = root / "common/src/main/java/cc/thonly" / MOD / "registry/content"
    result = {}
    for kind, name, method, factory in (
            ("cuisine", "RDCuisineItems", "registerFoodItem", "foodFactory"),
            ("beverage", "RDBeverageItems", "registerBeverageItem", "beverageFactory"),
            ("ingredient", "RDIngredientItems", "registerIngredient", "ingredientFactory")):
        java = (source / "item" / (name + ".java")).read_text("utf8")
        if "new FoodProperties(nutrition, saturation, " + ("true" if kind == "beverage" else "false") + ")" not in java:
            raise ValueError(f"Review food construction in {name}")
        lines = [line.strip() for line in java.splitlines() if line.strip().startswith("public static ")
                 and "ItemDelegate " in line and "= " + method + "(" in line]
        if not lines:
            raise ValueError(f"No registrations in {name}")
        for line in lines:
            match = re.search(method + r'\("([a-z0-9_./-]+)", (?:(\w+Factory)\()?(\d+), ([\d.]+)[fF]?\)', line)
            if not match or match[2] not in (None, factory, "beverageEatFactory"):
                raise ValueError(f"Review {line}")
            path = match[1] if kind == "ingredient" else kind + "/" + match[1]
            key = MOD + ":" + path
            if key in result:
                raise ValueError(f"Duplicate food {key}")
            result[key] = Food(kind, int(match[3]), float(match[4]), match[2] or factory)
    bamboo = (source / "block/RDBambooBlocks.java").read_text("utf8")
    shoot = re.search(r'new FoodProperties\((\d+), ([\d.]+)f, false\)', bamboo)
    if not shoot or 'registerSimpleBlock("large_bamboo_shoot"' not in bamboo:
        raise ValueError("Review large bamboo shoot")
    result[SHOOT] = Food("ingredient", int(shoot[1]), float(shoot[2]), "ingredientFactory")
    return result


def validate_entry(key, food, entry):
    data = entry["data"]
    components = data["components"]
    if (data["food"] != food.component() or components["minecraft:consumable"] != food.consumable()
            or components.get("minecraft:max_stack_size", 64) != 64):
        raise ValueError(f"Stale food or consumable component for {key}")
    container = "glass_bottle" if food.category == "beverage" else "bowl" if key == MOD + ":ingredient/butter" else None
    if data.get("use_remainder") != ({"id": "minecraft:" + container, "count": 1} if container else None):
        raise ValueError(f"Review container for {key}")
    if food.category == "beverage" and entry["settings"].get("craft_remainder") != "minecraft:glass_bottle":
        raise ValueError(f"Review beverage craft remainder for {key}")
    if food.category == "cuisine" and entry.get("behavior") != {"type": CUISINE_BEHAVIOR}:
        raise ValueError(f"Missing food/placement behavior for {key}")


def update_yaml(text, foods):
    """Change only fields owned by the registry. Keep existing pack-specific settings, tags and comments."""
    def update(match):
        key = match[1]
        food = foods[key]
        block = match[0]
        for name, value in (("nutrition", food.nutrition), ("saturation", food.saturation)):
            block, replacements = re.subn(rf"(?m)^        {name}: [\d.]+$", f"        {name}: {value}", block)
            if replacements != 1:
                raise ValueError(f"Review {name} for {key}")
        if food.category == "cuisine" and "\n    behavior:" not in block:
            block = block.replace("\n    model:", f"\n    behavior:\n      type: {CUISINE_BEHAVIOR}\n    model:")
        if key == MOD + ":beverage/milk":
            block = block.replace("on_consume_effects:\n            - type: minecraft:clear_all_effects",
                                  "on_consume_effects: []")
        return block

    return re.sub(r"(?ms)^  (" + MOD + r":[a-z0-9_./-]+):\n.*?(?=^  " + MOD + r":|\Z)", update, text)


def update_domain(root, domain, foods):
    generated = root / "common/src/generated/resources/data" / MOD
    skip = read_json(generated / "tags/item/ingredient.json")["values"]
    if any(not isinstance(key, str) or key.startswith("#") for key in skip):
        raise ValueError("Review optional or nested ingredient tags")
    for category, field in (("food", "foodProperties"), ("beverage", "beverageProperties")):
        tables = domain[field]
        paths = resources(root, "data", category + "_property")
        if tables.keys() - paths.keys() != ({MOD + ":undefined"} if category == "food" else set()) or paths.keys() - tables.keys():
            raise ValueError(f"Review new {field} effect rules")
        for key, file in paths.items():
            values = read_json(file)["properties"]["values"]
            if not all(isinstance(value, str) for value in values):
                raise ValueError(f"Nested item membership for {key}")
            if set(values) != set(tables[key]["items"]):
                tables[key]["items"] = list(dict.fromkeys(values))

    # Native FoodProperties already supplies the full saturation amount. The common callback
    # applies effects (including SATURATION) but no longer adds a bonus per property.
    package = "common/src/main/java/cc/thonly/" + MOD
    source = root / package
    use = (source / "registry/content/FoodProperties.java").read_text("utf8").split(
        "void registerDefaultItemUsingProperty()", 1)[1].split("});", 1)[0]
    if any(key in use for key in ("getFoodData", "setSaturation", "setFoodLevel", ".eat(")):
        raise ValueError("Review food property nutrition bonuses")
    special = (source / "item/beverage/BeverageSpecialEffects.java").read_text("utf8")
    milk = special.split("register(RDBeverageItems.MILK,", 1)[1].split("});", 1)[0]
    duration = re.search(r"ANTI_ALCOHOL.builtInHolder\(\), (\d+) \* T, 0", milk)
    if not duration or "ctx.clearAllExistingBeforeApply()" not in milk or "ctx.clearTipsy()" not in milk:
        raise ValueError("Review milk processing")
    protection = domain["beverageConsumption"]["milkProtection"]
    protection["durationTicks"] = 20 * int(duration[1])
    property_effects(root, domain)
    protection.pop("nativeClearEffectsBeforeRuntimeProtection", None)
    domain["nativeFeatures"]["milkClearAllEffects"] = False
    domain["foodConsumption"]["skipIngredientItems"] = skip
    domain["foodConsumption"].pop("nutritionPerProperty", None)
    domain["foodConsumption"].pop("saturationPerProperty", None)
    domain["sources"]["callbacks"] = [package + "/" + path + ".java" for path in (
        "event/CommonEventHandlers", "registry/content/FoodProperties", "registry/content/BeverageProperties",
        "item/beverage/BeverageSpecialEffects", "item/beverage/BeverageConsumeContext")]
    domain["sources"]["registrations"] = [package + "/registry/content/" + path + ".java" for path in (
        "item/RDIngredientItems", "item/RDCuisineItems", "item/RDBeverageItems", "block/RDBambooBlocks")]
    if domain["items"].keys() - foods.keys():
        raise ValueError("Review removed or renamed food IDs")
    for key, food in foods.items():
        rows = {name: [prop for prop, data in domain[name].items() if key in data["items"]]
                for name in ("foodProperties", "beverageProperties")}
        row = {"category": food.category, **rows, "skipFoodPropertyEffects": key in skip,
               "nativeNutrition": food.nutrition, "nativeSaturation": food.saturation, "nativeConsumableEffects": []}
        if food.category == "beverage":
            settings = domain["beverageConsumption"]
            row["beveragePrice"] = settings["priceBase"] + settings["pricePerProperty"] * len(rows["beverageProperties"])
        domain["items"][key] = row
    domain["notes"] = [note for note in domain["notes"] if not note.startswith(
        ("Property tables preserve", "Milk native", "Default property order"))]


def project(root, check):
    foods = registrations(root)
    path = root / CONFIGURATION / "foods.yml"
    changed = update_yaml(path.read_text("utf8"), foods)
    pack = yaml.load(changed, Loader=UniqueLoader)["items"]
    if set(pack) != foods.keys() - WORKSHOP - {RICE}:
        raise ValueError(f"Review food IDs: {sorted(set(pack) ^ (foods.keys() - WORKSHOP - {RICE}))}")
    existing = definitions(root)["items"]
    for key, food in foods.items():
        validate_entry(key, food, pack.get(key, existing.get(key)))
    domain_path = root / "paper/src/main/resources/migration/food-domain.json"
    domain = read_json(domain_path)
    update_domain(root, domain, foods)
    changed, translations = add_tooltips(root, domain, changed)
    pending = {path: changed, domain_path: json.dumps(domain, indent=2, ensure_ascii=False) + "\n"}
    for file, entries in translations.items():
        pending[file] = json.dumps(entries, indent=2, ensure_ascii=False) + "\n"
    pending = {file: value for file, value in pending.items() if file.read_text("utf8") != value}
    print(f"Food components={len(foods)} changed={len(pending)}")
    if check and pending:
        raise SystemExit(f"Stale food definitions: {list(pending)}")
    for file, value in pending.items():
        file.write_text(value, encoding="utf8", newline="\n")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    project(ROOT, parser.parse_args().check)
