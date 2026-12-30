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

from audit_special_items import compare_lunar, declarations, maintenance, registrations
from audit_content_coverage import (native_recipes, recipe_fields, route_differences, trajectory_registry,
                                    trajectory_sources, unresolved_references, station_recipes, workshop_references)
from content_sources import CONFIGURATION, MOD, UniqueLoader, definitions, resources
import sync_medicine
import sync_spellcards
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

    def test_spellcard_variant_ids_cannot_shadow_or_escape_the_dispatch(self):
        key = MOD + ":touhou/th06/s01_000_hard"
        row = {"when": key, "model": {"type": "minecraft:model"}}
        selector = {"type": "minecraft:select", "property": "minecraft:component",
                    "component": MOD + ":danmaku_pattern", "cases": [row]}
        self.assertEqual(sync_spellcards.cases(selector), {MOD + ":spellcard/touhou/th06/s01_000_hard": row["model"]})
        with self.assertRaisesRegex(ValueError, "Duplicate"):
            sync_spellcards.cases({**selector, "cases": [row, row]})
        for other in ("addon:touhou/th06/s01_000_hard", MOD + ":touhou/../s01_000_hard", MOD + ":other"):
            with self.assertRaisesRegex(ValueError, "Unexpected"):
                sync_spellcards.cases({**selector, "cases": [{**row, "when": other}]})
        with self.assertRaisesRegex(ValueError, "dispatch"):
            sync_spellcards.cases({**selector, "component": MOD + ":wrong"})

    def test_medicine_registry_and_duration_drift_are_detected(self):
        java = sync_medicine.ROOT / "common/src/main/java/cc/thonly" / MOD
        registry = (java / "registry/content/item/RDMedicineItems.java").read_text("utf-8")
        source = (java / "item/medicine/HerbalMedicineItem.java").read_text("utf-8")
        self.assertEqual(len(sync_medicine.validate_source(registry, source)), 6)
        with self.assertRaisesRegex(ValueError, "kinds"):
            sync_medicine.validate_source(registry.replace("Kind.SALVE", "Kind.COOLING"), source)
        with self.assertRaisesRegex(ValueError, "durations"):
            sync_medicine.validate_source(registry, source.replace("3600", "3601"))
        with self.assertRaisesRegex(ValueError, "animations"):
            sync_medicine.validate_source(registry, source.replace("BRUSH", "EAT"))

    def test_workshop_linked_rows_require_usable_inputs_and_results(self):
        recipe = {"ingredient": f"#{MOD}:workshop_fresh_herbs", "work": 1200,
                  "output": {"id": MOD + ":dried_herbs", "count": 1}}
        herbs = ["minecraft:fern", MOD + ":addon_herb"]
        items = {MOD + ":dried_herbs"}
        self.assertEqual(workshop_references(recipe, items, herbs), [herbs[1]])
        for invalid in ({"work": 0}, {"work": 72001}, {"work": True}, {"ingredient": "#other:tag"},
                        {"output": {"id": "minecraft:paper"}},
                        {"output": {"id": "minecraft:paper", "count": 1, "components": {}}},
                        {"output": {"id": "minecraft:paper", "count": 65}}):
            self.assertTrue(workshop_references({**recipe, **invalid}, items, herbs[:1]))
        base = f"common/src/generated/resources/data/{MOD}"
        self.write(base + "/herb_drying_recipe/herbs.json", json.dumps(recipe))
        self.write("paper/src/main/craftengine/workshop-shared-assets.json",
                   json.dumps({"herb_dryingRecipeIds": [MOD + ":herbs"]}))
        args = (self.root, "herb_drying_recipe", "workshop-shared-assets", "herb_dryingRecipeIds", items, {})
        self.assertEqual(station_recipes(*args)["resolved"], 0)
        self.write(base + "/tags/item/workshop_fresh_herbs.json", json.dumps({"values": herbs[:1]}))
        self.assertEqual(station_recipes(*args)["resolved"], 1)

    def test_weapon_audit_tracks_literal_and_numbered_registrations(self):
        for name in ("prop/Knife", "weapon/WeaponOfTheMoon", "weapon/MagazineItem"):
            self.write("item/" + name + ".java", "")
        registry = '''
            registerItem("prop/knife", props -> new Knife(1, 2, props), settings);
            registerSimpleItem("knife", Knife::new, settings);
            // registerSimpleItem("old", Knife::new, settings);
            registerLunarWeapon(LunarWeaponType.SMG);
            registerLunarMagazine(LunarWeaponType.SMG);
        '''
        fields = declarations('SMG(4, "smg", 40, 1, 36, 1.75f, 1, 3f, 1.8f, .8f, 18, true);')
        self.assertEqual(set(registrations(self.root, registry, fields)),
                         {f"{MOD}:{key}" for key in ("prop/knife", "knife", "lunar_type_4_smg", "lunar_type_4_magazine")})
        with self.assertRaisesRegex(ValueError, "Duplicate special item"):
            registrations(self.root, registry + registry, fields)
        self.assertEqual(compare_lunar(fields, fields), [])
        changed = declarations('SMG(4, "smg", 30, 2, 36, 1.75f, 1, 3f, 1.8f, .8f, 18, true);')
        self.assertEqual([r["field"] for r in compare_lunar(fields, changed)], ["capacity", "shotInterval"])

    def test_maintenance_distinguishes_missing_content_from_a_wrong_policy(self):
        source = """
        boolean keepsBrokenItem(Item item) { return item instanceof Mallet || item instanceof Unknown; }
        boolean canRepair(Item item) { return keepsBrokenItem(item) || item instanceof Broom; }
        """
        server = """
        boolean keepsBroken(String path) {
            return switch (path) {
                case "retired" -> true;
                default -> LunarWeaponType.weapon(path) != null;
            };
        }
        if (!keepsBroken(path) && !path.equals("broom")) return List.of();
        """
        mallet, broom = f"{MOD}:tools/mallet", f"{MOD}:broom"
        rows = {mallet: Path("Mallet.java"), broom: Path("Broom.java")}
        result = maintenance(rows, {mallet}, source, server, {})
        self.assertEqual([{"id": mallet, "mod": {"keep": True, "repair": True},
                           "paper": {"keep": False, "repair": False}}], result["maintenanceDifferences"])
        self.assertEqual([broom], result["maintenancePending"])
        self.assertEqual(["Unknown"], result["maintenanceUnmappedClasses"])
        self.assertEqual([f"{MOD}:retired"], result["maintenanceUnknownIds"])
        self.assertEqual([], maintenance(rows, rows, source, server.replace("retired", "tools/mallet"),
                                         {})["maintenanceDifferences"])
        with self.assertRaisesRegex(ValueError, "policy"):
            maintenance(rows, rows, source.replace("item instanceof Unknown", "helper(item)"), server, {})
        with self.assertRaisesRegex(ValueError, "Paper"):
            maintenance(rows, rows, source, server.replace("case", "other"), {})

    def test_lunar_types_match_current_mod_and_catalogue(self):
        repo = Path(__file__).resolve().parents[2]
        main = repo / "paper/src/main"
        mod = declarations((repo / "common/src/main/java/cc/thonly" / MOD /
                            "item/weapon/LunarWeaponType.java").read_text("utf8"))
        server = declarations((main / "java/cc/thonly" / MOD /
                               "paper/specialweapons/LunarWeaponType.java").read_text("utf8"))
        self.assertEqual(5, len(mod))
        self.assertEqual([], compare_lunar(mod, server))
        catalogue = json.loads((main / "resources/migration/specialweapons-domain.json").read_text("utf8"))
        fields = ("capacity", "shotIntervalTicks", "reloadCooldownTicks", "damage", "pellets", "speed",
                  "spread", "recoil", "lifetimeTicks")
        for number, kind, *values in mod.values():
            prefix = f"{MOD}:lunar_type_{number}_"
            gun = catalogue["implemented"][prefix + kind]
            for field, value in zip(fields, values[:-1], strict=True):
                self.assertEqual(float(value.removesuffix("f")), gun[field], (kind, field))
            self.assertEqual(values[-1] == "true", gun["automatic"])
            self.assertEqual(gun["capacity"], catalogue["implemented"][prefix + "magazine"]["capacity"])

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

    def test_trajectory_data_preserves_both_structured_components(self):
        template = MOD + ":danmaku_trajectory_template"
        props, settings = MOD + ":danmaku_properties", MOD + ":danmaku_trajectory_config"
        components = {props: {"templateId": MOD + ":beat_burst", "speed": .5}, settings: {}}
        raw = {"type": "minecraft:crafting_shapeless", "ingredients": ["minecraft:paper"],
               "result": {"id": template, "components": components}}
        pdc = {key: json.dumps(value) for key, value in components.items()}
        ce = {"type": "shapeless", "ingredients": raw["ingredients"], "result": {"id": template,
              "post_processors": [{"type": "apply_data", "data": {"pdc": pdc}}]}}
        self.assertEqual({}, recipe_fields(raw, ce))
        pdc[settings] = "malformed"
        self.assertIn("result.components", recipe_fields(raw, ce))
        del pdc[settings]
        self.assertIn("result.components", recipe_fields(raw, ce))

    def test_unknown_trajectory_is_an_unresolved_altar_output(self):
        template = MOD + ":danmaku_trajectory_template"
        components = {MOD + ":danmaku_properties": {"templateId": MOD + ":star_fork"},
                      MOD + ":danmaku_trajectory_config": {}}
        row = {"core": {"id": "minecraft:paper"}, "slots": [], "output": {"id": template, "components": components}}
        args = ("gensokyo_altar_recipe", row, {template}, set())
        self.assertEqual(["unsupported output components"], unresolved_references(*args))
        self.assertEqual([], unresolved_references(*args, {MOD + ":star_fork"}))
        components[MOD + ":unknown"] = True
        self.assertEqual(["unsupported output components"], unresolved_references(*args, {MOD + ":star_fork"}))

    def test_player_templates_report_both_drift_and_missing_acquisition(self):
        self.write(f"common/src/main/java/cc/thonly/{MOD}/data/danmaku/trajectory/PlayerTrajectoryType.java",
                   'public enum PlayerTrajectoryType { A("a", "a", "A"), B("b", "b", "B", BuiltInLootTables.EXAMPLE), '
                   'C("c", "c", "C"), D("d", "d", "D"); }')

        def template(path):
            return {"id": MOD + ":danmaku_trajectory_template",
                    "components": {MOD + ":danmaku_properties": {"templateId": MOD + ":" + path}}}

        self.source("main", MOD + ":example", {"result": template("a")})
        self.write(f"common/src/generated/resources/data/{MOD}/gensokyo_altar_recipe/example.json",
                   json.dumps({"output": template("c")}))
        result = trajectory_sources(self.root, {MOD + ":" + key for key in ("a", "b", "c", "e")})
        self.assertEqual(3, result["matched"])
        self.assertEqual([MOD + ":d"], result["missing"])
        self.assertEqual([MOD + ":e"], result["extra"])
        self.assertEqual([MOD + ":d"], result["missingSourceRoutes"])
        self.assertEqual([{"chest": "EXAMPLE"}], result["sourceRoutes"][MOD + ":b"])

    def test_route_comparison_checks_loot_paths_and_recipe_availability(self):
        source = f"paper/src/main/java/cc/thonly/{MOD}/paper/danmaku/PlayerTrajectoryType.java"
        self.write(source, 'public enum PlayerTrajectoryType { A, B("trial_chambers/supply"), C; }')
        registry = trajectory_registry(self.root)
        a, b, c = (MOD + ":" + key for key in "abc")
        routes = {a: [{"recipe": a}], b: [{"chest": "TRIAL_CHAMBERS_SUPPLY"}], c: [{"gensokyo_altar_recipe": c}]}
        native = {"missing": [], "differences": [], "aliases": {}}
        altar = {"missing": [], "differences": [], "unresolvedReferences": []}
        self.assertEqual([], route_differences(routes, registry, native, altar))
        registry[b] = "trial_chambers_supply"
        native["differences"].append({"id": a})
        altar["unresolvedReferences"].append({"id": c})
        self.assertEqual([a, b, c], [gap["id"] for gap in route_differences(routes, registry, native, altar)])

    def test_duplicate_chest_cannot_hide_an_unreachable_template(self):
        source = f"paper/src/main/java/cc/thonly/{MOD}/paper/danmaku/PlayerTrajectoryType.java"
        self.write(source, 'public enum PlayerTrajectoryType { A("one"), B("one"); }')
        with self.assertRaisesRegex(ValueError, "Duplicate trajectory or chest"):
            trajectory_registry(self.root)

    def test_kanju_potion_is_an_exact_component_adapter(self):
        potion = {"potion": MOD + ":kanju_kusuri"}
        output = {"id": "minecraft:potion", "count": 1, "components": {"minecraft:potion_contents": potion}}
        row = {"core": {"id": "minecraft:glass_bottle"}, "slots": [], "output": output}
        args = ("gensokyo_altar_recipe", row, set(), set())
        self.assertEqual([], unresolved_references(*args))
        for fields in ({"id": "minecraft:splash_potion"}, {"count": 2}, {"components": {"minecraft:potion_contents": {
                "potion": MOD + ":kanju_kusuri", "custom_color": 1}}},
                {"components": {"minecraft:potion_contents": {"potion": MOD + ":other"}}}):
            with self.subTest(fields=fields):
                row["output"] = output | fields
                self.assertEqual(["unsupported output components"], unresolved_references(*args))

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
