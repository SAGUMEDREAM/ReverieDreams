"""Compare Mod resource IDs and recipe data with the Paper migration.

Matching a definition does not prove gameplay, visuals or survival acquisition.
Requires PyYAML. Prints a summary and writes details only with --output.
"""
import argparse
from collections import Counter
import json
from pathlib import Path

from content_sources import MOD, RECIPE_ALIASES, ROOT, definitions, read_json, resources, write_report


# The runtime reads these rows in addition to CraftEngine's native recipe registry.
STATIONS = {
    "gensokyo_altar_recipe": ("altar-recipes", "recipes"),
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
        # Only magazine_rounds has a verified CE result-data adapter.
        mapped = None
        if len(processors) == 1 and processors[0]["type"] == "apply_data":
            data = processors[0]["data"].get("pdc", {})
            if set(data) == {MOD + ":magazine_rounds"}:
                mapped = data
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


def unresolved_references(folder, row, items, cards):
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
        if role not in cards:
            missing.add("role card " + role if role else "unsupported output components")
    if folder in ("danmaku_recipe", "danmaku_shape_draw_recipe"):
        blueprint = row.get("material", output)
        shape = blueprint["components"][MOD + ":shape"]["id"]
        if shape not in items:
            missing.add(shape)
    return sorted(missing)


def station_recipes(root, folder, domain, group, items, cards):
    source = resources(root, "data", folder)
    rows = read_json(root / "paper/src/main/resources/migration" / (domain + ".json"))[group]
    ids, differences, unresolved = set(), [], []
    linked = group.endswith("RecipeIds")
    for row in rows:
        key = row if linked else row["id"]
        if key in ids:
            raise ValueError(f"Duplicate {domain}/{group} ID {key}")
        ids.add(key)
        if key not in source:
            continue
        expected = read_json(source[key])
        missing = unresolved_references(folder, expected if linked else row, items, cards)
        if missing:
            unresolved.append({"id": key, "references": missing})
        if linked:
            continue
        actual = {k: v for k, v in row.items() if k != "id"}
        changed = [k for k in sorted(expected.keys() | actual.keys())
                   if k not in actual or k not in expected or expected[k] != actual[k]]
        if changed:
            differences.append({"id": key, "fields": changed})
    return {**index_delta(root, source, ids), "dataSource": "linked" if linked else "snapshot",
            "differences": differences, "unresolvedReferences": unresolved}


def audit(root):
    ce = definitions(root)
    items = resources(root, "assets", "items")
    blocks = resources(root, "assets", "blockstates")
    npc = read_json(root / "paper/src/main/resources/migration/npc-domain.json")
    cards = {role for item, role in npc["interaction"]["roleCardItems"].items() if item in ce["items"]}
    return {
        "basis": "main + generated, reverie_dreams assets, all recipe namespaces. Definition/data comparison only.",
        "configured": {k: len(v) for k, v in ce.items()},
        "items": index_delta(root, items, set(ce["items"])),
        "blocksOrFurniture": index_delta(root, blocks, ce["blocks"].keys() | ce["furniture"].keys()),
        "recipes": native_recipes(root, ce["recipes"]),
        "stations": {folder: station_recipes(root, folder, *domain, ce["items"], cards)
                     for folder, domain in STATIONS.items()},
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
    summary = {key: counts(report[key]) for key in ("configured", "items", "blocksOrFurniture", "recipes")}
    summary["stations"] = {key: counts(data) for key, data in report["stations"].items()}
    print(json.dumps(summary, indent=2))


if __name__ == "__main__":
    main()
