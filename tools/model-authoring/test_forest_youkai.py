"""Lossless-source regression checks for the Polymer GeckoLib conversions."""
import base64
import importlib.util
import json
import sys
from pathlib import Path
import unittest

sys.dont_write_bytecode = True

SPEC = importlib.util.spec_from_file_location("forest_importer", Path(__file__).with_name("import-forest-youkai.py"))
IMPORTER = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(IMPORTER)


class ForestYoukaiConversionTest(unittest.TestCase):
    def test_geometry_uv_texture_and_animation_round_trip(self):
        for name in IMPORTER.NAMES + IMPORTER.HEAVEN:
            with self.subTest(model=name):
                base = IMPORTER.skeleton(name)
                payload, _ = IMPORTER.convert(name)
                derived = json.loads(payload)
                self.assertEqual(payload, (IMPORTER.OUTPUT / (name + ".bbmodel")).read_bytes())
                geometry = json.loads((IMPORTER.ASSETS / f"geckolib/models/entity/{base}.geo.json").read_bytes())["minecraft:geometry"][0]
                groups = {g["name"]: g for g in derived["groups"]}
                cubes = [e for e in derived["elements"] if e["type"] == "cube"]
                index = 0
                for bone in geometry["bones"]:
                    group = groups[bone["name"]]
                    self.assertEqual(1, group["scale"])
                    self.assertEqual(bone.get("pivot", [0, 0, 0]), [-group["origin"][0], *group["origin"][1:]])
                    self.assertEqual(bone.get("rotation", [0, 0, 0]), [-group["rotation"][0], -group["rotation"][1], group["rotation"][2]])
                    for original in bone.get("cubes", []):
                        cube = cubes[index]
                        index += 1
                        for expected, actual in zip(original["origin"], [-cube["to"][0], *cube["from"][1:]], strict=True):
                            self.assertAlmostEqual(expected, actual, places=12)
                        for expected, a, b in zip(original["size"], cube["from"], cube["to"], strict=True):
                            self.assertAlmostEqual(expected, b - a, places=12)
                        self.assertEqual(original.get("inflate", 0), cube["inflate"])
                        self.assertEqual(original.get("pivot", [0, 0, 0]), [-cube["origin"][0], *cube["origin"][1:]])
                        self.assertEqual(original.get("rotation", [0, 0, 0]), [-cube["rotation"][0], -cube["rotation"][1], cube["rotation"][2]])
                        for face, values in original["uv"].items():
                            uv = cube["faces"][face]["uv"]
                            if face in ("up", "down"):
                                uv = uv[2:] + uv[:2]
                            self.assertEqual(values["uv"], uv[:2])
                            self.assertEqual(values["uv_size"], [uv[2] - uv[0], uv[3] - uv[1]])
                self.assertEqual(len(cubes), index)
                self.assertEqual((IMPORTER.ASSETS / f"textures/entity/{name}.png").read_bytes(),
                                 base64.b64decode(derived["textures"][0]["source"].split(",", 1)[1]))
                original_clips = json.loads((IMPORTER.ASSETS / f"geckolib/animations/entity/{base}.animation.json").read_bytes())["animations"]
                self.assertEqual(list(original_clips), [a["name"] for a in derived["animations"]])
                for clip in derived["animations"]:
                    original = original_clips[clip["name"]]
                    self.assertEqual(original["animation_length"], clip["length"])
                    self.assertEqual(bool(original.get("loop", False)), clip["loop"] == "loop")
                    for animator in clip["animators"].values():
                        tracks = original["bones"][animator["name"]]
                        self.assertEqual(sum(map(len, tracks.values())), len(animator["keyframes"]))
                        for key in animator["keyframes"]:
                            frame = next(v for t, v in tracks[key["channel"]].items() if float(t) == key["time"])
                            self.assertEqual(frame.get("lerp_mode", "linear"), key["interpolation"])
                            value = frame.get("vector", frame.get("post"))
                            if isinstance(value, dict):
                                value = value["vector"]
                            point = key["data_points"][0]
                            signs = (-1, -1, 1) if key["channel"] == "rotation" else (-1, 1, 1)
                            self.assertEqual(value, [point[axis] * sign for axis, sign in zip(("x", "y", "z"), signs)])


if __name__ == "__main__":
    unittest.main()
