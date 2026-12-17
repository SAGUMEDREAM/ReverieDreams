# ForestYoukai Polymer assets

The nine `polymer/src/main/resources/model/reverie_dreams/youkai_{cat,tanuki,fox}_female_0{1,2,3}.bbmodel`
files are reproducible compatibility assets. Their authoritative geometry,
textures and animations remain in Common's `assets/reverie_dreams/geckolib`
and `textures/entity` directories. The original editable models are unavailable;
these files reconstruct them from the checked-in GeckoLib exports with the
owner's authorization. Do not redesign these derived files independently.

Run from the repository root:

```powershell
python tools/model-authoring/import-forest-youkai.py
python tools/model-authoring/import-forest-youkai.py --check
python tools/model-authoring/test_forest_youkai.py
```

The converter writes only these custom models and `forest-youkai-sources.json`,
which records exact input/output SHA-256 hashes. It does not produce datagen-owned
blockstates, item definitions or standard resource JSON. PNG bytes, cube order,
inflation, signed per-face UV rectangles, pivots, hierarchy, keyframe times and
linear/Catmull-Rom interpolation are preserved. Unsupported source constructs fail
before output writes. UUIDs are deterministic and model-specific.

Coordinates follow Blockbench's Bedrock import conventions: reflect X positions;
negate X/Y rotations; reverse both UV endpoints on the up/down faces. Hand locators
are attached exactly at Common's `right_hand`/`left_hand` pivots. Explicit group
scale 1 also covers empty root and hand bones in BIL's loader.

BIL bakes a complete model-space pose for each animation. The Polymer adapter
therefore caches local pose samples per appearance and combines only channels
authored by the native locomotion and action controllers. It reconstructs the
hierarchy so attacks preserve walking legs and body translation. Equipment uses
the same composed hand poses. Walking follows Common's distance-driven phase;
action time follows the source entity's token, not viewer join time.

These checks demonstrate asset preservation and server-side behavior. They do not
replace native vanilla-client visual acceptance, especially transition blending,
held-item appearance, and simultaneous viewers.
