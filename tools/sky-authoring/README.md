# Lunar sky source

`export-earth.ps1` authors the 32x32 earth texture directly on its native pixel grid,
with editable integer polygons, row spans and an explicit palette. Run from any directory:

```powershell
./tools/sky-authoring/export-earth.ps1
```

The output is `common/src/main/resources/assets/reverie_dreams/textures/environment/earth.png`.
This is a source bitmap, not datagen-owned JSON. The renderer uses nearest sampling.
Optional `-Preview <absolute-path.png>` writes a nearest-neighbour inspection board.
The view is a stylized Pacific/Asia-facing earth with a square 28x28 silhouette inside
the 32x32 texture, as requested by the user, not a mapped or physically simulated globe.
Vegetation/white-cloud colours extend the project's vegetation and clean-white palette roles;
ocean/atmosphere blues are a dedicated celestial extension. This asset is a new proposal,
not a previously user-approved baseline. Sun texture comes directly from Minecraft resources.

The lunar-ocean apparition reuses Minecraft's square full-moon texture with a cool-white
tint and additive halo. Its opacity follows the same spatial ocean weight as the sky
atmosphere. It is an authored fantasy effect, not an assertion of Touhou canon or a second
physical moon. Its fixed direction and radius are also in `MoonSkyProfile`.

The client-only renderer keeps celestial directions and sizes in `MoonSkyProfile`. It does not
change server clocks, lunar phase mechanics, light levels, world generation or saved worlds.
