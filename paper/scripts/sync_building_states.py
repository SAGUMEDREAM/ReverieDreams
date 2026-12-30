"""CE state templates for existing Mod models. No model or texture is generated here."""
import argparse
import json
from pathlib import Path

import yaml

from content_sources import CONFIGURATION, MOD, ROOT, UniqueLoader, read_json, resources

PREFIX = f"{MOD}:block_state/"
PROPERTIES = {
    "door": dict(facing="horizontal_direction", half="double_block_half", hinge="hinge", open=False, powered=False),
    "trapdoor": dict(waterlogged=False, open=False, powered=False, facing="horizontal_direction", half="single_block_half"),
    "fence_gate": dict(facing="horizontal_direction", in_wall=False, open=False, powered=False),
    "pressure_plate": dict(powered=False),
}
VARIANTS = {"door": 32, "trapdoor": 16, "fence_gate": 16, "pressure_plate": 2}


def project(kind, model, variants):
    if len(variants) != VARIANTS[kind]:
        raise ValueError(f"Review {model} variants")
    properties = {key: {"type": "boolean", "default": value} if isinstance(value, bool) else {"type": value}
                  for key, value in PROPERTIES[kind].items()}
    appearances, states = {}, {}
    for key, variant in variants.items():
        if not isinstance(variant, dict) or variant.keys() - {"model", "x", "y", "uvlock"}:
            raise ValueError(f"Review variant {model} {key}")
        ref = variant["model"]
        if ref != model and not ref.startswith(model + "_"):
            raise ValueError(f"Unexpected {model} model {ref}")
        path = "${" + kind + "_model}" + ref[len(model):]
        display = {"path": path, **{k: v for k, v in variant.items() if k != "model"}}
        if kind == "pressure_plate":
            appearances[key] = {"auto_state": "pressure_plate", "model": display}
            states[key] = {"appearance": key}
            continue
        # CE reserves powered vanilla carriers. The custom powered property stays independent.
        for water in ("",) if kind != "trapdoor" else (",waterlogged=false", ",waterlogged=true"):
            name = key + water
            carrier = "${" + kind + "_base_block}[" + key + ",powered=true" + water + "]"
            appearances[name] = {"state": carrier, "model": dict(display)}
            state = {"appearance": name}
            if water == ",waterlogged=true":
                state["settings"] = {"fluid_state": "water", "resistance": 1200.0, "burnable": False}
            states[name] = state
    return {"properties": properties, "appearances": appearances, "variants": states}


def collect(root):
    folder = root / CONFIGURATION
    blocks = yaml.load((folder / "building.yml").read_text("utf8"), Loader=UniqueLoader)["blocks"]
    source = resources(root, "assets", "blockstates")
    models = resources(root, "assets", "models")
    manifest = read_json(root / "paper/src/main/craftengine/building-shared-assets.json")
    templates, expected = {}, {}
    for item, row in blocks.items():
        states = row.get("states", {})
        name = states.get("template", "")
        kind = name.rsplit("/", 1)[-1]
        if kind not in PROPERTIES:
            continue
        args = states["arguments"]
        model = args[kind + "_model"]
        if name != PREFIX + kind or model != item.replace(":", ":block/"):
            raise ValueError(f"Review CE building template {item}")
        variants = read_json(source[item])["variants"]
        mapping = project(kind, model, variants)
        if templates.setdefault(name, mapping) != mapping:
            raise ValueError(f"Different {kind} layout for {item}")
        for variant in variants.values():
            path = models[variant["model"]]
            asset = path.relative_to(root / "common/src/generated/resources").as_posix()
            if asset not in manifest["models"]:
                raise ValueError(f"Missing building model {asset}")
            expected[asset] = path
    if templates.keys() != {PREFIX + kind for kind in PROPERTIES}:
        raise ValueError(f"Review building templates {sorted(templates)}")
    return templates, expected


def resolve(variants, values):
    matches = [variant for key, variant in variants.items() if
               all(values.get(name) == value for name, value in
                   (part.split("=", 1) for part in key.split(",") if part))]
    if len(matches) != 1:
        raise ValueError(f"Expected one model for {values}, found {len(matches)}")
    model = matches[0]
    if isinstance(model, list) and len(model) == 1:
        model = model[0]
    if not isinstance(model, dict) or model.keys() - {"model", "x", "y", "uvlock", "weight"}:
        raise ValueError(f"Unexpected model {model}")
    return {"x": 0, "y": 0, "uvlock": False, "weight": 1, **model}


def verify_bindings(root, archive, rows):
    source = resources(root, "assets", "blockstates")
    blocks = yaml.load((root / CONFIGURATION / "building.yml").read_text("utf8"), Loader=UniqueLoader)["blocks"]
    expected = {}
    for key, block in blocks.items():
        template = block["states"].get("template", "")
        if not template.startswith(PREFIX):
            continue
        kind = template[len(PREFIX):]
        variants = read_json(source[key])["variants"]
        expected[key] = (variants, len(variants) * {"door": 2, "trapdoor": 4, "fence_gate": 2, "pressure_plate": 1}[kind])
    assigned = {key: set() for key in expected}
    carriers = {}
    for row in rows:
        key, carrier = row["id"], row["carrier"]
        if carrier not in carriers:
            namespace, path = carrier.split(":")
            data = json.loads(archive.read(f"assets/{namespace}/blockstates/{path}.json"))
            if "variants" not in data:
                raise ValueError(f"Review {carrier} dispatch {list(data)}")
            carriers[carrier] = data["variants"]
        assigned[key].add(tuple(sorted(row["custom"].items())))
        try:
            original = resolve(expected[key][0], row["custom"])
            actual = resolve(carriers[carrier], row["visual"])
        except ValueError as error:
            raise ValueError(f"{key} via {carrier}: {error}") from error
        if actual != original:
            raise ValueError(f"Model mismatch for {row}: expected {original}, got {actual}")
    for key, (_, count) in expected.items():
        if len(assigned[key]) != count:
            raise ValueError(f"Incomplete {key} states: {len(assigned[key])} of {count}")
    return {"blocks": len(assigned), "states": sum(map(len, assigned.values())), "carriers": len(carriers)}


def verify_pack(root, archive):
    templates, expected = collect(root)
    actual = yaml.load((root / CONFIGURATION / "building-states.yml").read_text("utf8"), Loader=UniqueLoader)
    if actual != {"templates": templates}:
        raise ValueError("Stale building templates, run sync_building_states.py")
    names = archive.namelist()
    for asset, source in expected.items():
        if names.count(asset) != 1 or json.loads(archive.read(asset)) != read_json(source):
            raise ValueError(f"Missing, duplicate or changed building model {asset}")
    return len(expected)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=ROOT)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    root = args.root.resolve()
    templates, models = collect(root)
    output = "# CE bindings from sync_building_states.py. Models belong to the Mod.\n"
    output += yaml.safe_dump({"templates": templates}, allow_unicode=True, sort_keys=False, width=160)
    path = root / CONFIGURATION / "building-states.yml"
    changed = not path.is_file() or path.read_text("utf8") != output
    if changed:
        if args.check:
            raise SystemExit("Stale CE building templates, run sync_building_states.py")
        path.write_text(output, encoding="utf8", newline="\n")
    print(f"Building templates={len(templates)} original models={len(models)} changed={int(changed)}")
