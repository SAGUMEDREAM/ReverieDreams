"""Shared inputs for the Paper definition audit and CE recipe exporter."""
from pathlib import Path
import json

import yaml


ROOT = Path(__file__).resolve().parents[2]
CONFIGURATION = Path("paper/src/main/craftengine/reverie_dreams/configuration")
MOD = "reverie_dreams"
# LunarArsenalRecipes preserves four old unlock keys. CE keeps its own namespace.
RECIPE_ALIASES = {
    f"{MOD}:lunar_type_{number}_magazine": f"minecraft:lunar_type_{number}_magazine"
    for number in range(2, 6)
}


class UniqueLoader(getattr(yaml, "CSafeLoader", yaml.SafeLoader)):
    def construct_mapping(self, node, deep=False):
        mapping = super().construct_mapping(node, deep)
        if len(mapping) != len(node.value):
            raise ValueError(f"Duplicate YAML key in {node.start_mark}")
        return mapping


def definitions(root, exclude=None):
    required = ("items", "blocks", "recipes")
    configured = {name: {} for name in (*required, "sounds", "templates")}
    for path in sorted((root / CONFIGURATION).rglob("*.yml")):
        if path == exclude:
            continue
        with path.open(encoding="utf-8") as stream:
            document = yaml.load(stream, Loader=UniqueLoader) or {}
        for category, entries in configured.items():
            incoming = document.get(category, {})
            duplicates = entries.keys() & incoming.keys()
            if duplicates:
                raise ValueError(f"Duplicate {category} in {path}: {sorted(duplicates)}")
            entries.update(incoming)
    if not all(configured[key] for key in required):
        raise ValueError(f"Incomplete CraftEngine configuration under {root / CONFIGURATION}")
    configured["furniture"] = {k: v for k, v in configured["items"].items()
                               if v.get("behavior", {}).get("type") == "furniture_item"}
    return configured


def resources(root, pack, folder, namespace=MOD):
    """Index full IDs from both source sets, rejecting duplicate ownership."""
    result = {}
    for tree in ("generated", "main"):
        base = root / "common/src" / tree / "resources" / pack
        for directory in sorted(base.glob(f"{namespace}/{folder}")):
            for path in sorted(directory.rglob("*.json")):
                key = f"{directory.parent.name}:{path.relative_to(directory).with_suffix('').as_posix()}"
                if key in result:
                    raise ValueError(f"Two sources for {key}: {result[key]} and {path}")
                result[key] = path
    if not result:
        raise ValueError(f"No {pack}/{namespace}/{folder} inputs under {root}")
    return dict(sorted(result.items()))


def read_json(path):
    return json.loads(path.read_text(encoding="utf-8"))


def write_report(output, report):
    if output is not None:
        output.parent.mkdir(parents=True, exist_ok=True)
        output.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
