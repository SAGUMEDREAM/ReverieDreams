#!/usr/bin/env python3
"""Rebuild Polymer forest youkai or heaven fauna from the Common GeckoLib assets.

This is an asset-format conversion, not datagen or an art generator. Coordinate
and face-UV conversion follows Blockbench's Bedrock import codec. Unsupported
inputs fail instead of silently changing geometry or animation semantics.
"""
import argparse
import base64
import hashlib
import json
from pathlib import Path
import uuid

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "common/src/main/resources/assets/reverie_dreams"
OUTPUT = ROOT / "polymer/src/main/resources/model/reverie_dreams"
NAMES = [f"youkai_{species}_female_0{variant}"
         for species in ("cat", "tanuki", "fox") for variant in range(1, 4)]
HEAVEN = ["heaven/" + species for species in (
    "cloud_crane", "peach_hare", "cloud_sparrow", "mirror_koi", "mirror_koi_1", "mirror_koi_2",
    "scarlet_butterfly", "cloud_swimmer", "peach_stag", "dragon_palace_envoy", "scarlet_cloud_fairy",
    "thunder_wisp", "floating_crag", "temperament_spirit", "heaven_raiju")]


def uid(name):
    return str(uuid.uuid5(uuid.NAMESPACE_URL, "reverie-dreams/forest-youkai/" + name))


def vector(value, signs=(1, 1, 1)):
    if isinstance(value, dict) and set(value) == {"vector"}:
        value = value["vector"]
    if not isinstance(value, list) or len(value) != 3 or any(type(x) not in (int, float) for x in value):
        raise ValueError(f"Expected a numeric XYZ vector: {value!r}")
    return [x * s if x else 0 for x, s in zip(value, signs)]


def skeleton(name):
    return "heaven/mirror_koi" if name in ("heaven/mirror_koi_1", "heaven/mirror_koi_2") else name


def convert(name):
    base = skeleton(name)
    sources = [ASSETS / f"geckolib/models/entity/{base}.geo.json",
               ASSETS / f"geckolib/animations/entity/{base}.animation.json",
               ASSETS / f"textures/entity/{name}.png"]
    geometry = json.loads(sources[0].read_bytes())["minecraft:geometry"]
    if len(geometry) != 1:
        raise ValueError(f"{name}: expected one geometry")
    geo = geometry[0]
    animations = json.loads(sources[1].read_bytes())["animations"]
    bones = geo["bones"]
    by_name = {b["name"]: b for b in bones}
    if len(by_name) != len(bones):
        raise ValueError(f"{name}: duplicate bone")
    groups, elements, outlines = [], [], {}
    for bone in bones:
        if set(bone) - {"name", "parent", "pivot", "rotation", "cubes"}:
            raise ValueError(f"{name}: unsupported bone properties: {bone['name']}")
        key = uid(name + "/bone/" + bone["name"])
        pivot = vector(bone.get("pivot", [0, 0, 0]), (-1, 1, 1))
        groups.append(dict(name=bone["name"], uuid=key, origin=pivot,
                           rotation=vector(bone.get("rotation", [0, 0, 0]), (-1, -1, 1)),
                           scale=1, export=True, visibility=True, children=[]))
        outline = dict(uuid=key, isOpen=True, children=[])
        outlines[bone["name"]] = outline
        for index, cube in enumerate(bone.get("cubes", [])):
            if set(cube) - {"origin", "size", "uv", "pivot", "rotation", "inflate"}:
                raise ValueError(f"{name}: unsupported cube properties")
            origin, size = vector(cube["origin"]), vector(cube["size"])
            start = [-origin[0] - size[0], origin[1], origin[2]]
            faces = {}
            if not isinstance(cube["uv"], dict):
                raise ValueError(f"{name}: expected explicit face UVs")
            for face, data in cube["uv"].items():
                if face not in ("north", "south", "east", "west", "up", "down") or set(data) - {"uv", "uv_size"}:
                    raise ValueError(f"{name}: unsupported face {face}: {data}")
                u, v = data["uv"]
                width, height = data["uv_size"]
                uv = [u, v, u + width, v + height]
                if face in ("up", "down"):
                    uv = uv[2:] + uv[:2]
                faces[face] = dict(uv=uv, texture=0)
            cube_id = uid(name + f"/cube/{bone['name']}/{index}")
            elements.append(dict(name=f"{bone['name']}_{index}", type="cube", uuid=cube_id,
                                 box_uv=False, **{"from": start},
                                 to=[x + s for x, s in zip(start, size)],
                                 origin=vector(cube.get("pivot", [0, 0, 0]), (-1, 1, 1)),
                                 rotation=vector(cube.get("rotation", [0, 0, 0]), (-1, -1, 1)),
                                 inflate=cube.get("inflate", 0), faces=faces, export=True, visibility=True))
            outline["children"].append(cube_id)
        # Common's ItemInHandGeoLayer attaches to these exact bone pivots.
        if bone["name"] in ("right_hand", "left_hand"):
            locator_id = uid(name + "/locator/" + bone["name"])
            elements.append(dict(name=bone["name"].replace("hand", "item_locator"), type="locator",
                                 uuid=locator_id, position=pivot, rotation=[0, 0, 0],
                                 ignore_inherited_scale=False, visibility=True, locked=False))
            outline["children"].append(locator_id)
    roots = []
    for bone in bones:
        node = outlines[bone["name"]]
        parent = bone.get("parent")
        if parent:
            if parent not in outlines:
                raise ValueError(f"{name}: missing parent {parent}")
            seen, ancestor = {bone["name"]}, parent
            while ancestor:
                if ancestor in seen:
                    raise ValueError(f"{name}: cyclic bone hierarchy")
                seen.add(ancestor)
                ancestor = by_name[ancestor].get("parent")
            outlines[parent]["children"].append(node)
        else:
            roots.append(node)
    clips = []
    for clip_name, clip in animations.items():
        if set(clip) - {"loop", "animation_length", "bones"}:
            raise ValueError(f"{name}: unsupported animation {clip_name}")
        animators = {}
        for bone_name, tracks in clip["bones"].items():
            if bone_name not in by_name:
                raise ValueError(f"{name}: unknown animated bone {bone_name}")
            frames = []
            for channel, track in tracks.items():
                if channel not in ("rotation", "position", "scale"):
                    raise ValueError(f"{name}: unsupported channel {channel}")
                for time, frame in sorted(track.items(), key=lambda entry: float(entry[0])):
                    if set(frame) - {"vector", "post", "lerp_mode"}:
                        raise ValueError(f"{name}: unsupported keyframe {frame}")
                    interpolation = frame.get("lerp_mode", "linear")
                    if interpolation not in ("linear", "catmullrom"):
                        raise ValueError(f"{name}: unsupported interpolation {interpolation}")
                    signs = (-1, -1, 1) if channel == "rotation" else (-1, 1, 1) if channel == "position" else (1, 1, 1)
                    point = vector(frame.get("vector", frame.get("post")), signs)
                    frames.append(dict(uuid=uid(name + f"/frame/{clip_name}/{bone_name}/{channel}/{time}"),
                                       channel=channel, time=float(time), interpolation=interpolation,
                                       data_points=[dict(zip(("x", "y", "z"), point))]))
            animators[uid(name + "/bone/" + bone_name)] = dict(name=bone_name, type="bone", keyframes=frames)
        clips.append(dict(name=clip_name, uuid=uid(name + "/animation/" + clip_name),
                          loop="loop" if clip.get("loop", False) else "once", override=False,
                          length=clip["animation_length"], snapping=100, animators=animators))
    width, height = geo["description"]["texture_width"], geo["description"]["texture_height"]
    png = sources[2].read_bytes()
    result = dict(meta=dict(format_version="5.0", model_format="geckolib_model", box_uv=False),
                  name=name, model_identifier=name, geckolib_modid="reverie_dreams", geckolib_model_type="entity",
                  resolution=dict(width=width, height=height), elements=elements, groups=groups, outliner=roots,
                  textures=[dict(name=sources[2].name, path=sources[2].name, id="0", uuid=uid(name + "/texture"),
                                 width=width, height=height, uv_width=width, uv_height=height,
                                 source="data:image/png;base64," + base64.b64encode(png).decode("ascii"))],
                  animations=clips)
    if name in HEAVEN:
        if set(animations) != {"animation.idle", "animation.move", "animation.action"}:
            raise ValueError(f"{name}: unexpected heaven animation set")
        result["textures"][0]["frame_time"] = 1
    payload = (json.dumps(result, ensure_ascii=False, indent=2) + "\n").encode("utf-8")
    record = dict(model=name, sources={str(p.relative_to(ROOT)).replace("\\", "/"): hashlib.sha256(p.read_bytes()).hexdigest()
                                     for p in sources}, output=f"polymer/src/main/resources/model/reverie_dreams/{name}.bbmodel",
                  sha256=hashlib.sha256(payload).hexdigest(), bones=len(bones),
                  cubes=sum(len(b.get("cubes", [])) for b in bones), animations=len(clips))
    return payload, record


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="Check committed derived assets without writing")
    parser.add_argument("--heaven", action="store_true", help="Select the heaven fauna and all three koi patterns")
    args = parser.parse_args()
    converted = [(name, *convert(name)) for name in (HEAVEN if args.heaven else NAMES)]
    manifest = (json.dumps(dict(format=1, converter="tools/model-authoring/import-forest-youkai.py",
                               models=[r for _, _, r in converted]), indent=2) + "\n").encode()
    files = [(OUTPUT / (name + ".bbmodel"), data) for name, data, _ in converted]
    files.append((Path(__file__).with_name("heaven-fauna-sources.json" if args.heaven else "forest-youkai-sources.json"), manifest))
    for path, data in files:
        if args.check:
            if not path.is_file() or path.read_bytes() != data:
                raise SystemExit(f"Derived asset differs; rerun converter: {path}")
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(data)
    print(f"{'Checked' if args.check else 'Converted'} {len(converted)} models: "
          f"{sum(r['cubes'] for _, _, r in converted)} cubes, "
          f"{sum(r['animations'] for _, _, r in converted)} animations; PNG bytes preserved")


if __name__ == "__main__":
    main()
