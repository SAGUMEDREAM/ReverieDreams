import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { createBorderTerrain, substrate } from './public/border-terrain.js';

const settings = JSON.parse(await readFile(new URL('../common/src/main/resources/data/reverie_dreams/gensokyo/border-settings.json', import.meta.url), 'utf8'));
const vectors = JSON.parse(await readFile(new URL('../common/src/test/resources/data/reverie_dreams/gensokyo/border-parity.json', import.meta.url), 'utf8'));

test('editor matches 2400 production Java samples across edges, corners, water, cold and negative coordinates', () => {
  let count = 0;
  for (const f of vectors.fixtures) {
    const terrain = createBorderTerrain(f.map, f.heights, f.surfaces, f.biomes, settings);
    for (const expected of f.samples) {
      const result = terrain.sample(expected.x, expected.z);
      for (const key of ['groundY', 'waterY', 'surface', 'biome']) assert.equal(result[key], expected[key], `${key} at ${expected.x},${expected.z}`);
      count++;
    }
  }
  assert.equal(count, 2400);
});

test('Higan continues red flowers and low plains across both edges and the corner', () => {
  const map = {width: 12800, depth: 10240, min_y: 0, world_height: 1280, sea_level: 640,
    surface_palette: ['minecraft:poppy'], biome_palette: ['minecraft:forest']};
  const constant = value => new Proxy({}, {get: () => value});
  const t = createBorderTerrain(map, constant(667), constant(0), constant(0), settings);
  assert.equal(t.sample(-1, 5200).flower, 'minecraft:short_grass');
  assert.equal(t.sample(-1, 5200).surface, 'minecraft:grass_block');
  assert.equal(t.sample(1540, -1).flower, 'minecraft:poppy');
  assert.equal(t.sample(-1, 175).flower, 'reverie_dreams:red_spider_lily');
  assert.equal(t.sample(-128, -128).flower, 'reverie_dreams:red_spider_lily');
  assert.equal(t.sample(1540, -128).flower, null);
  assert.equal(t.sample(-1, 5200).visibleY, 667);
  for (const [x, z] of [[-128, 5200], [1540, -128], [-128, -128]]) {
    const c = t.sample(x, z);
    assert.equal(c.biome, 'minecraft:plains');
    assert.ok(Math.abs(c.groundY - 666) <= 7);
  }
  assert.ok(t.sample(-1024, 8000).groundY > 750);
});

test('fixed-map lowlands, gravel and connected river mouths retain their identity', () => {
  const map = {width: 12800, depth: 10240, min_y: 0, world_height: 1280, sea_level: 640,
    surface_palette: ['minecraft:grass_block', 'minecraft:water'], biome_palette: ['reverie_dreams:gensokyo_phantom_meadow']};
  const heights = new Proxy({}, {get: () => 662});
  const surfaces = new Proxy({}, {get: (_, index) => {
    const x = index % map.width;
    return index >= 10239 * map.width && x >= 7500 && x <= 7540 && x !== 7514 ? 1 : 0;
  }});
  const t = createBorderTerrain(map, heights, surfaces, [], settings);
  assert.equal(t.sample(7514, 10240).water, false);
  assert.equal(t.sample(7513, 10240).waterY, 662);
  assert.equal(t.sample(7514, 10287).water, true);
  assert.equal(t.sample(7514, 10440).water, false);
  assert.equal(t.sample(3500, -128).surface, 'minecraft:gravel');
  assert.ok(Math.abs(t.sample(11700, 10367).groundY - 665) <= 8);
});

test('peripheral preview never changes authored layers or metadata', () => {
  for (const fixture of vectors.fixtures) {
    const before = JSON.stringify(fixture);
    const terrain = createBorderTerrain(fixture.map, fixture.heights, fixture.surfaces, fixture.biomes, settings);
    for (const { x, z } of fixture.samples) terrain.sample(x, z);
    assert.equal(JSON.stringify(fixture), before);
  }
});

test('farmland and flowers are not terrain surfaces; settings must match the supported schema', () => {
  assert.equal(substrate('minecraft:poppy'), 'minecraft:grass_block');
  assert.equal(substrate('reverie_dreams:paddy_field'), 'minecraft:grass_block');
  assert.throws(() => createBorderTerrain({}, [], [], [], { version: 1 }), /版本/);
});
