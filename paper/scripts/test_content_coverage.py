"""Regression tests for the read-only audit. Run with python -B paper/scripts/test_content_coverage.py."""
import io
import json
import sys
import unittest
from contextlib import redirect_stdout
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest.mock import patch

import yaml

from audit_content_coverage import native_recipes, recipe_fields, unresolved_references
from content_sources import CONFIGURATION, MOD, UniqueLoader, definitions, resources
import sync_native_recipes


class CoverageTest(unittest.TestCase):
    def setUp(self):
        tmp = TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)

    def write(self, relative, content):
        path = self.root / relative
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content, encoding="utf-8")
        return path

    def source(self, tree, recipe_id, data):
        namespace, path = recipe_id.split(":", 1)
        return self.write(f"common/src/{tree}/resources/data/{namespace}/recipe/{path}.json", json.dumps(data))

    def test_namespaces_nested_paths_and_duplicate_producers(self):
        ids = ["addon:food/soup", "addon:food-soup", "minecraft:food/soup"]
        for key in ids:
            self.source("main", key, {})
        self.assertEqual(set(ids), set(resources(self.root, "data", "recipe", "*")))
        self.source("generated", ids[0], {})
        with self.assertRaisesRegex(ValueError, "Two sources for addon:food/soup"):
            resources(self.root, "data", "recipe", "*")

    def test_duplicate_yaml_keys_are_not_silently_overwritten(self):
        with self.assertRaisesRegex(ValueError, "Duplicate YAML key"):
            yaml.load("items:\n  id: 1\n  id: 2\n", Loader=UniqueLoader)
        for name in ("one.yml", "two.yml"):
            self.write(CONFIGURATION / name, 'items: {example: {}}')
        with self.assertRaisesRegex(ValueError, "Duplicate items"):
            definitions(self.root)

    def test_native_alias_dye_and_compatibility_are_counted_once(self):
        key = "lunar_type_3_magazine"
        raw = {"type": "minecraft:crafting_shapeless", "ingredients": ["minecraft:iron_ingot"],
               "result": {"id": MOD + ":" + key, "components": {MOD + ":magazine_rounds": 0}}}
        self.source("generated", "minecraft:" + key, raw)
        ce = {"type": "shapeless", "ingredients": raw["ingredients"], "result": {"id": raw["result"]["id"]}}
        self.assertIn("result.components", recipe_fields(raw, ce))
        ce["result"]["post_processors"] = [{"type": "apply_data", "data": {"pdc": raw["result"]["components"]}}]
        report = native_recipes(self.root, {MOD + ":" + key: ce, MOD + ":compat/a": ce, MOD + ":dye": {"type": "dye"}})
        self.assertEqual((1, [], {"compatibility": 1, "dye": 1}),
                         (report["matched"], report["differences"], report["adapters"]))
        ce["result"]["count"] = 2
        self.assertEqual({"mod": 1, "paper": 2}, recipe_fields(raw, ce)["result.count"])

    def test_altar_card_requires_a_matching_adapter(self):
        role = MOD + ":example"
        card = MOD + ":role_card"
        row = {"core": {"id": card}, "slots": [], "output": {"id": card, "components": {MOD + ":role_card_id": role}}}
        self.assertEqual(["role card " + role], unresolved_references("gensokyo_altar_recipe", row, {card}, set()))
        self.assertEqual([], unresolved_references("gensokyo_altar_recipe", row, {card}, {role}))

    def test_check_only_detects_stale_output_and_leaves_it_untouched(self):
        self.write(CONFIGURATION / "base.yml", "items: {item: {}}\nblocks: {block: {}}\nrecipes: {recipe: {}}\n")
        target = self.write(CONFIGURATION / "standard-extra.yml", "unchanged\n")
        self.source("main", MOD + ":item", {"type": "minecraft:crafting_shapeless",
                    "ingredients": ["minecraft:paper"], "result": {"id": "minecraft:paper"}})
        args = ["sync_native_recipes", "--root", str(self.root), "--check"]
        with patch.object(sys, "argv", args), redirect_stdout(io.StringIO()):
            with self.assertRaisesRegex(SystemExit, "Stale CE recipes"):
                sync_native_recipes.main()
        self.assertEqual("unchanged\n", target.read_text(encoding="utf-8"))


if __name__ == "__main__":
    unittest.main()
