"""Compare Mod resource IDs and recipe data with the Paper migration.

Matching a definition does not prove gameplay, visuals or survival acquisition.
Requires PyYAML. Prints a summary and writes details only with --output.
"""
import argparse
from collections import Counter
import json
import re
from pathlib import Path

from audit_special_items import audit_special_items
from sync_rifts import kanju_output
from sync_workshops import STATIONS as WORKSHOPS
from sync_spellcards import CARD, variants as spellcard_variants
from content_sources import MOD, RECIPE_ALIASES, ROOT, definitions, read_json, resources, write_report


# The runtime reads these rows in addition to CraftEngine's native recipe registry.
STATIONS = {
    **{kind + "_recipe": ("workshop-shared-assets", kind + "RecipeIds") for kind in WORKSHOPS.values()},
    "gensokyo_altar_recipe": ("altar-recipes", "altarRecipeIds"),
    "barrel_recipe": ("production-recipes", "barrel_recipes"),
    "kitchen_recipe": ("kitchen-recipes", "recipes"),
    "danmaku_recipe": ("danmakucrafting-domain", "tableRecipeIds"),
    "danmaku_shape_draw_recipe": ("danmakucrafting-domain", "shapeRecipeIds"),
}


def index_delta(root, source, configured):
    missing = [{"id": key, "source": source[key].relative_to(root).as_posix()}
               for key in sorted(source.keys() - configured)]
    return {"source": len(source), "matched": len(source.keys() & configured),
            "missing": missing, "extra": sorted(configured - source.keys())}


def trajectory_registry(root):
    """Read the exact enum used by the server. Never count unknown components as usable templates."""
    source = root / "paper/src/main/java/cc/thonly" / MOD / "paper/danmaku/PlayerTrajectoryType.java"
    text = source.read_text(encoding="utf-8").split("public enum PlayerTrajectoryType {", 1)[1].split(";", 1)[0]
    registry = {}
    for entry in text.split(","):
        match = re.fullmatch(r'\s*([A-Z][A-Z0-9_]*)(?:\("([a-z0-9_/]+)"\))?\s*', entry)
        if not match:
            raise ValueError(f"Unknown trajectory declaration {entry!r} in {source}")
        key = MOD + ":" + match[1].lower()
        if key in registry or (match[2] and match[2] in registry.values()):
            raise ValueError(f"Duplicate trajectory or chest {entry!r} in {source}")
        registry[key] = match[2]
    return registry


def recipe_fields(source, recipe):
    """Check CE equivalents of the fields exercised by CraftEnginePackTest."""
    kind = source["type"].removeprefix("minecraft:").removeprefix("crafting_")
    result = source["result"]
    output = recipe["result"]
    values = {
        "type": (kind, recipe["type"]),
        "group": (source.get("group"), recipe.get("group")),
        "result.id": (result["id"], output["id"]),
        "result.count": (result.get("count", 1), output.get("count", 1)),
        "pattern": (source.get("pattern"), recipe.get("pattern")),
        "ingredients": (source.get("key", source.get("ingredients", source.get("ingredient"))),
                        recipe.get("ingredients", recipe.get("ingredient"))),
        "time": (source.get("cookingtime"), recipe.get("time")),
        "experience": (source.get("experience", 0), recipe.get("experience", 0)),
    }
    components = result.get("components", {})
    processors = output.get("post_processors", [])
    if components or processors:
        # CE stores scalar rounds directly and the two structured components as JSON strings.
        mapped = None
        if len(processors) == 1 and processors[0]["type"] == "apply_data":
            data = processors[0]["data"].get("pdc", {})
            if set(data) == {MOD + ":magazine_rounds"}:
                mapped = data
            elif (result["id"] == MOD + ":danmaku_trajectory_template"
                  and set(data) == {MOD + ":danmaku_properties", MOD + ":danmaku_trajectory_config"}):
                try:
                    mapped = {key: json.loads(value) for key, value in data.items()}
                except (ValueError, TypeError):
                    mapped = None
        values["result.components"] = (components, mapped)
    return {field: {"mod": left, "paper": right}
            for field, (left, right) in values.items() if left != right}


def native_recipes(root, configured):
    source = resources(root, "data", "recipe", "*")
    direct, adapters, differences = set(), Counter(), []
    mapped = {}
    for key, recipe in configured.items():
        if key.startswith(MOD + ":compat/"):
            adapters["compatibility"] += 1
            continue
        if recipe.get("type") == "dye":
            adapters["dye"] += 1
            continue
        original = RECIPE_ALIASES.get(key, key)
        if original in direct:
            raise ValueError(f"Multiple CE recipes claim {original}")
        direct.add(original)
        if original != key:
            mapped[key] = original
        if original in source:
            fields = recipe_fields(read_json(source[original]), recipe)
            if fields:
                differences.append({"id": key, "fields": fields})
    return {**index_delta(root, source, direct), "aliases": mapped, "adapters": dict(adapters),
            "differences": differences}


def workshop_references(row, items, herbs):
    """Reject unsupported rows even if the ID is present in the shared asset manifest."""
    missing = set()
    if set(row) - {"ingredient", "work", "output"}:
        missing.add("unsupported workshop fields")
    work = row.get("work", 8)
    if type(work) is not int or not 1 <= work <= 72000:
        missing.add("invalid work")
    output = row.get("output", {})
    if not isinstance(output, dict) or set(output) - {"id", "count"}:
        missing.add("unsupported workshop output")
        output = output if isinstance(output, dict) else {}
    count = output.get("count", 0)
    if type(count) is not int or not 1 <= count <= 64:
        missing.add("invalid count")
    ingredient = row.get("ingredient")
    inputs = [ingredient]
    if ingredient == f"#{MOD}:workshop_fresh_herbs":
        inputs = herbs
        if not inputs:
            missing.add(ingredient)
    for key in [*inputs, output.get("id")]:
        if not isinstance(key, str) or not re.fullmatch(r"[a-z0-9_.-]+:[a-z0-9_./-]+", key):
            missing.add("unsupported item or tag " + str(key))
        elif key == "minecraft:air" or not (key.startswith("minecraft:") or key in items):
            missing.add(key)
    return sorted(missing)


def fresh_herbs(root):
    path = f"resources/data/{MOD}/tags/item/workshop_fresh_herbs.json"
    files = [root / "common/src" / tree / path for tree in ("generated", "main")]
    tags = [read_json(file) for file in files if file.is_file()]
    if len(tags) > 1:
        raise ValueError("Duplicate workshop_fresh_herbs tag")
    if not tags:
        return []
    values = tags[0].get("values")
    if (not isinstance(values, list) or set(tags[0]) - {"replace", "values"}
            or type(tags[0].get("replace", False)) is not bool):
        raise ValueError("Unsupported workshop_fresh_herbs tag")
    return values


def unresolved_references(folder, row, items, cards, trajectories=()):
    """Only detect missing item definitions and unsupported altar components, not actual playability."""
    if folder == "gensokyo_altar_recipe":
        inputs, output = [row["core"], *row["slots"]], row["output"]
    elif folder == "barrel_recipe":
        inputs, output = row["materials"], row["output"]
    elif folder == "kitchen_recipe":
        inputs, output = row["ingredients"], row["output"]
    elif folder == "danmaku_recipe":
        inputs, output = [row[key] for key in ("dye", "power", "point", "core", "material")], row["output"]
    else:
        inputs, output = [], row["result"]
    missing = {v["id"] for v in [*inputs, output]
               if v.get("count", 1) > 0 and not v["id"].startswith("minecraft:") and v["id"] not in items}
    components = output.get("components", {})
    if folder == "gensokyo_altar_recipe" and components:
        role = components.get(MOD + ":role_card_id")
        trajectory = (output["id"] == MOD + ":danmaku_trajectory_template"
                      and set(components) == {MOD + ":danmaku_properties", MOD + ":danmaku_trajectory_config"}
                      and isinstance(components[MOD + ":danmaku_trajectory_config"], dict)
                      and isinstance(components[MOD + ":danmaku_properties"], dict)
                      and components[MOD + ":danmaku_properties"].get("templateId") in trajectories)
        if not trajectory and not kanju_output(output) and role not in cards:
            missing.add("role card " + role if role else "unsupported output components")
    if folder in ("danmaku_recipe", "danmaku_shape_draw_recipe"):
        blueprint = row.get("material", output)
        shape = blueprint["components"][MOD + ":shape"]["id"]
        if shape not in items:
            missing.add(shape)
    return sorted(missing)


def station_recipes(root, folder, domain, group, items, cards):
    source = resources(root, "data", folder)
    workshop = domain == "workshop-shared-assets"
    herbs = fresh_herbs(root) if workshop else []
    location = "craftengine" if workshop else "resources/migration"
    rows = read_json(root / "paper/src/main" / location / (domain + ".json"))[group]
    ids, differences, unresolved = set(), [], []
    missing_inputs = Counter()
    input_rows = 0
    linked = group.endswith("RecipeIds")
    trajectories = trajectory_registry(root) if folder == "gensokyo_altar_recipe" else set()
    for row in rows:
        key = row if linked else row["id"]
        if key in ids:
            raise ValueError(f"Duplicate {domain}/{group} ID {key}")
        ids.add(key)
        if key not in source:
            continue
        expected = read_json(source[key])
        missing = (workshop_references(expected, items, herbs) if workshop else
                   unresolved_references(folder, expected if linked else row, items, cards, trajectories))
        if missing:
            entry = {"id": key, "references": missing}
            if folder == "gensokyo_altar_recipe":
                entry["missingInputs"] = sorted({part["id"] for part in [expected["core"], *expected["slots"]]
                                                  if part.get("count", 1) > 0 and part["id"] not in items
                                                  and not part["id"].startswith("minecraft:")})
                entry["outputId"] = expected["output"]["id"]
                missing_inputs.update(entry["missingInputs"])
                input_rows += bool(entry["missingInputs"])
            unresolved.append(entry)
        if linked:
            continue
        actual = {k: v for k, v in row.items() if k != "id"}
        changed = [k for k in sorted(expected.keys() | actual.keys())
                   if k not in actual or k not in expected or expected[k] != actual[k]]
        if changed:
            differences.append({"id": key, "fields": changed})
    resolved = ids.intersection(source) - {item["id"] for item in unresolved + differences}
    result = {**index_delta(root, source, ids), "dataSource": "linked" if linked else "snapshot",
              "resolved": len(resolved), "differences": differences, "unresolvedReferences": unresolved}
    if folder == "gensokyo_altar_recipe":
        result["missingInputRows"] = input_rows
        result["outputOnlyGaps"] = len(unresolved) - input_rows
        result["missingInputFrequency"] = dict(missing_inputs.most_common())
    return result


def trajectory_sources(root, server_ids):
    """Compare the Mod enum and all three acquisition paths, independently of raw item coverage."""
    path = root / "common/src/main/java/cc/thonly" / MOD / "data/danmaku/trajectory/PlayerTrajectoryType.java"
    text = path.read_text(encoding="utf-8").split("public enum PlayerTrajectoryType {", 1)[1].split(";", 1)[0]
    entries = re.findall(r'\b[A-Z_]+\("([a-z0-9_/]+)",\s*"[^"]+",\s*"[^"]+"(?:,\s*BuiltInLootTables\.([A-Z_]+))?\)', text)
    if not entries or len(entries) != len(re.findall(r'\b[A-Z_]+\(', text)):
        raise ValueError(f"Unrecognised trajectory declaration in {path}")
    mod_ids = {MOD + ":" + key for key, _ in entries}
    if len(mod_ids) != len(entries):
        raise ValueError(f"Duplicate trajectory in {path}")
    routes = {}
    for key, chest in entries:
        if chest:
            routes.setdefault(MOD + ":" + key, []).append({"chest": chest})
    for folder, field in (("recipe", "result"), ("gensokyo_altar_recipe", "output")):
        for key, source in resources(root, "data", folder).items():
            output = read_json(source).get(field, {})
            if not isinstance(output, dict) or output.get("id") != MOD + ":danmaku_trajectory_template":
                continue
            identifier = output["components"][MOD + ":danmaku_properties"]["templateId"]
            routes.setdefault(identifier, []).append({folder: key})
    return {"source": len(mod_ids), "matched": len(server_ids & mod_ids),
            "missing": sorted(mod_ids - server_ids), "extra": sorted(server_ids - mod_ids),
            "missingSourceRoutes": sorted(mod_ids - routes.keys()), "unknownSourceRoutes": sorted(routes.keys() - mod_ids),
            "sourceRoutes": dict(sorted(routes.items()))}


def route_differences(routes, registry, native, altar):
    """A matching ID alone cannot detect a missing recipe or a template put in the wrong chest."""
    # Vanilla constants do not always have the same path (notably trial_chambers/supply).
    chests = {"ABANDONED_MINESHAFT": "abandoned_mineshaft", "SHIPWRECK_TREASURE": "shipwreck_treasure",
              "END_CITY_TREASURE": "end_city_treasure", "TRIAL_CHAMBERS_SUPPLY": "trial_chambers/supply",
              "PILLAGER_OUTPOST": "pillager_outpost"}
    blocked = {"recipe": {native["aliases"].get(row["id"], row["id"])
                          for row in native["missing"] + native["differences"]},
               "gensokyo_altar_recipe": {row["id"] for row in altar["missing"] + altar["differences"]
                                         + altar["unresolvedReferences"]}}
    differences = []
    for key in sorted(routes.keys() | registry.keys()):
        expected_chests = []
        for route in routes.get(key, []):
            if "chest" in route:
                expected_chests.append(chests.get(route["chest"], "unknown:" + route["chest"]))
            else:
                kind, recipe = next(iter(route.items()))
                if key not in registry or recipe in blocked[kind]:
                    differences.append({"id": key, "unavailable": route})
        actual = [registry[key]] if registry.get(key) else []
        if expected_chests != actual:
            differences.append({"id": key, "expectedChests": expected_chests, "paperChests": actual})
    return differences


def audit(root):
    ce = definitions(root)
    items = resources(root, "assets", "items")
    blocks = resources(root, "assets", "blockstates")
    # A card changes its vanilla item_model, not its CE registry ID. Do not advertise
    # its individual artwork as an item, recipe ingredient or functioning spell.
    model_variants = set(spellcard_variants(root, items)) if CARD in ce["items"] else set()
    duplicate = model_variants & ce["items"].keys()
    if duplicate:
        raise ValueError(f"Standalone model IDs also registered as CE items: {sorted(duplicate)}")
    npc = read_json(root / "paper/src/main/resources/migration/npc-domain.json")
    cards = {key for key, card in npc["roleCards"].items()
             if card["roles"] and set(card["roles"]) <= npc["roles"].keys() and MOD + ":role_card" in ce["items"]}
    registry = trajectory_registry(root)
    trajectories = trajectory_sources(root, set(registry))
    native = native_recipes(root, ce["recipes"])
    stations = {folder: station_recipes(root, folder, *domain, ce["items"], cards)
                for folder, domain in STATIONS.items()}
    trajectories["routeDifferences"] = route_differences(trajectories["sourceRoutes"], registry, native,
                                                          stations["gensokyo_altar_recipe"])
    return {
        "basis": "main + generated, reverie_dreams assets, all recipe namespaces. Definition/data comparison only.",
        "configured": {k: len(v) for k, v in ce.items()},
        "npc": {"roles": len(npc["roles"]), "groups": len(cards),
                "publicTextures": sum(role["skin"]["publicTexture"] for role in npc["roles"].values()),
                "outfitSets": sum("outfits" in role for role in npc["roles"].values()),
                "alternateSkins": sum(len(role.get("outfits", [])) for role in npc["roles"].values())},
        "specialItems": audit_special_items(root, ce["items"]),
        "playerTrajectories": trajectories,
        "items": index_delta(root, items, set(ce["items"])),
        "itemDefinitions": {
            **index_delta(root, items, ce["items"].keys() | model_variants),
            "standaloneSpellcardModels": sorted(model_variants),
        },
        "blocksOrFurniture": index_delta(root, blocks, ce["blocks"].keys() | ce["furniture"].keys()),
        "recipes": native,
        "stations": stations,
    }


def counts(section):
    return {k: len(v) if isinstance(v, list) else v for k, v in section.items()}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=ROOT)
    parser.add_argument("--output", type=Path, help="Optional JSON file for per-ID results")
    args = parser.parse_args()
    report = audit(args.root.resolve())
    write_report(args.output, report)
    summary = {key: counts(report[key]) for key in ("configured", "items", "itemDefinitions", "blocksOrFurniture", "recipes")}
    summary["npc"] = report["npc"]
    summary["specialItems"] = counts({k: v for k, v in report["specialItems"].items() if k != "rows"})
    summary["playerTrajectories"] = counts({k: v for k, v in report["playerTrajectories"].items() if k != "sourceRoutes"})
    summary["stations"] = {key: counts(data) for key, data in report["stations"].items()}
    print(json.dumps(summary, indent=2))


if __name__ == "__main__":
    main()
