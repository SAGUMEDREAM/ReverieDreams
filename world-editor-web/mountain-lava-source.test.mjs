import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import test from 'node:test';
import { decodeRawSurfaceLayer } from './runtime-layer-format.mjs';

test('tengu-facing mountain slope has no stray lava sources; the crater lake remains', async () => {
  const root = new URL('../common/src/main/resources/data/reverie_dreams/gensokyo/', import.meta.url);
  const map = JSON.parse(await readFile(new URL('map.json', root), 'utf8'));
  const surfaces = decodeRawSurfaceLayer(
    await readFile(new URL(map.layers.surfaces, root)), map.width * map.depth, map.layers.surfaces);
  const at = (x, z) => map.surface_palette[surfaces.readUInt16LE(
    ((z - map.origin[1]) * map.width + x - map.origin[0]) * 2)];

  // A single source here produces a lava curtain down the snowy slope into the settlement.
  for (let z = 5350; z <= 5450; z++) {
    for (let x = 4350; x <= 4450; x++) {
      assert.notEqual(at(x, z), 'minecraft:lava', `Unexpected slope lava at ${x},${z}`);
    }
  }
  assert.equal(at(4050, 5250), 'minecraft:lava', 'Do not remove the authored crater lake');
});
