import test from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { gzipSync, gunzipSync } from "node:zlib";
import { bridgeProfile, repairOakBridges } from "./road-bridges.mjs";
import { validateRoadNetwork } from "./road-network.mjs";

test("unequal landings use half steps and a level upper span in either direction", () => {
  const span = new Set(Array.from({ length: 32 }, (_, i) => i + 1));
  for (const [start, end] of [[664, 669], [669, 664]]) {
    const levels = bridgeProfile(span, new Map([[0, start], [33, end]]), i => [i - 1, i + 1]);
    assert.equal(levels.get(1), start);
    assert.equal(levels.get(32), end);
    for (let i = 2; i <= 32; i++) {
      const step = levels.get(i) - levels.get(i - 1);
      assert.ok(step === 0 || step === Math.sign(end - start) / 2);
    }
  }
});

// Offset the fixture across a chunk boundary. Role 1 is a bank path,
// role 2 the walking surface, role 4 the outer rail.
function fixture(rows) {
  const width = rows[0].length, depth = rows.length;
  const map = { width, depth, origin: [14, -2], min_y: 0, world_height: 1280,
    surface_palette: ["minecraft:water", "minecraft:dirt_path",
      "reverie_dreams:dirt_path_slab[type=bottom,waterlogged=false]"] };
  const underground = { blocks: [] };
  const heightRaw = Buffer.alloc(width * depth * 2), surfaceRaw = Buffer.alloc(heightRaw.length);
  const data = Buffer.alloc(24 + 11 * width * depth);
  data.write("RDR1");
  [width, depth, ...map.origin].forEach((v, j) => data.writeInt32BE(v, 4 + 4 * j));
  let columns = 0;
  for (const [i, role] of rows.join("").split("").map(Number).entries()) {
    heightRaw.writeInt16LE(role === 1 ? 664 : 662, i * 2);
    if (!role) continue;
    const y = role === 1 ? 664 : 663;
    const at = 24 + columns++ * 11;
    data.writeInt32BE(i, at);
    [y, y + role, y + 5].forEach((value, j) => data.writeInt16BE(value, at + 4 + 2 * j));
    data[at + 10] = role;
    const pos = h => [14 + i % width, h, -2 + Math.floor(i / width)];
    if (role === 1) surfaceRaw.writeUInt16LE(1, i * 2);
    else underground.blocks.push({ pos: pos(y), block: "minecraft:oak_planks" });
    if (role === 4) underground.blocks.push({ pos: pos(y + 1), block: "minecraft:oak_fence[north=true]" });
  }
  data.writeInt32BE(columns, 20);
  map.road_network = { version: 1, encoding: "gzip-base64-rdr1", columns,
    data: gzipSync(data.subarray(0, 24 + 11 * columns)).toString("base64") };
  const layers = { heightRaw, surfaceRaw };
  const report = repairOakBridges(map, underground, layers);
  assert.deepEqual(validateRoadNetwork(map), []);
  return { map, underground, layers, report };
}

test("a bank fringe loses the fence but retains every path column", () => {
  const { map, underground, layers, report } = fixture(["11111", "02220", "44444"]);
  assert.equal(report[0].removed, 5);
  assert.equal(map.road_network.columns, 8);
  assert.equal(underground.blocks.length, 0);
  for (const i of [6, 7, 8]) {
    assert.equal(layers.heightRaw.readInt16LE(i * 2), 664);
    assert.equal(layers.surfaceRaw.readUInt16LE(i * 2), 1, "level shore matches the adjacent full path");
  }
});

test("a rail ends at the bank, not four columns short of it", () => {
  const { map, underground, report } = fixture(["04400000", "12222221", "04444440"]);
  assert.equal(report[0].added, 4);
  assert.equal(map.road_network.columns, 20);
  const edge = underground.blocks.filter(b => b.pos[2] === -2 && b.pos[1] === 665);
  assert.equal(edge.length, 6);
  assert.match(edge.find(b => b.pos[0] === 16).block, /east=true/);
  assert.match(edge.find(b => b.pos[0] === 20).block, /west=true,east=false/);
});

test("paired rails survive a short crossing and the deck clears the water", () => {
  const { map, underground, report, layers } = fixture(["04440", "12221", "04440"]);
  assert.equal(report[0].deck, 3);
  assert.equal(underground.blocks.filter(b => b.pos[1] === 665).length, 6);
  const data = gunzipSync(Buffer.from(map.road_network.data, "base64"));
  for (let at = 24; at < data.length; at += 11) {
    assert.equal(data.readInt16BE(at + 4), 664);
    assert.ok(data.readInt16BE(at + 6) > (data[at + 10] === 4 ? 665 : 664));
  }
  assert.deepEqual(repairOakBridges(map, underground, layers), []);
});

test("the sunflower lake crossing is straight and its shore path stays on land", async () => {
  const root = new URL("../common/src/main/resources/data/reverie_dreams/gensokyo/", import.meta.url);
  const map = JSON.parse(await readFile(new URL("map.json", root), "utf8"));
  assert.deepEqual(validateRoadNetwork(map), []);
  const data = gunzipSync(Buffer.from(map.road_network.data, "base64"));
  const index = (x, z) => (z - map.origin[1]) * map.width + x - map.origin[0];
  const roles = new Map();
  for (let at = 24; at < data.length; at += 11) {
    roles.set(data.readInt32BE(at), data[at + 10]);
  }

  const underground = JSON.parse(await readFile(new URL("underground.json", root), "utf8"));
  const planks = new Set();
  for (const { pos: [x, , z], block } of underground.blocks) {
    if (x < 7578 || x > 7682 || z < 7789 || z > 7945) continue;
    const floor = block === "minecraft:oak_planks" || block.startsWith("minecraft:oak_slab[");
    if (floor) planks.add(index(x, z));
    if (z >= 7796 && (floor || block.startsWith("minecraft:oak_fence["))) {
      assert.fail(`Leftover bridge block at ${x},${z}`);
    }
  }

  // The old route turned twice over open water, then continued beside the
  // land path as a single connected bridge. Check both parts of the same route.
  const rail = 4, deck = 2;
  for (let x = 7587; x <= 7679; x++) {
    const section = Array.from({ length: 7 }, (_, i) => roles.get(index(x, 7789 + i)));
    assert.deepEqual(section, [rail, deck, deck, deck, deck, deck, rail], `Crossing at x=${x}`);
    for (let z = 7790; z <= 7794; z++) {
      assert.ok(planks.has(index(x, z)), `Missing deck at ${x},${z}`);
    }
  }
  for (let z = 7796; z <= 7945; z++) {
    const path = [];
    for (let x = 7578; x <= 7596; x++) {
      const role = roles.get(index(x, z));
      assert.ok(role !== deck && role !== rail, `Stray bridge at ${x},${z}`);
      if (role === 1 || role === 3) path.push(x);
    }
    assert.ok(path.length >= 5 && path.at(-1) - path[0] + 1 === path.length, `Broken path at z=${z}`);
  }
});
