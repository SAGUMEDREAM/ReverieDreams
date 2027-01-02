import { gunzipSync, gzipSync } from "node:zlib";
import { validateRoadNetwork } from "./road-network.mjs";

const DECK = 2, RAIL = 4;
const slab = "minecraft:oak_slab[type=bottom,waterlogged=false]";
const beam = "minecraft:stripped_oak_log[axis=y]";
const plank = "minecraft:oak_planks";
const directions = ["north", "south", "west", "east"];

// Work on decoded author layers only. The caller owns the isolated checkpoint
// and publishes it through the normal author transfer (including map version).
export function repairOakBridges(map, underground, { heightRaw, surfaceRaw }) {
  if (!map.road_network) return [];
  const errors = validateRoadNetwork(map);
  if (errors.length) throw new Error(errors.join("; "));
  const { width, depth, origin: [ox, oz], surface_palette: palette } = map;
  if (heightRaw.length !== width * depth * 2 || surfaceRaw.length !== width * depth * 2) {
    throw new Error("Expected decoded 16-bit terrain layers");
  }
  const pathSlab = palette.indexOf("reverie_dreams:dirt_path_slab[type=bottom,waterlogged=false]");
  if (pathSlab < 0) throw new Error("Missing path slab");
  const height = i => heightRaw.readInt16LE(i * 2);
  const surface = i => surfaceRaw.readUInt16LE(i * 2);
  const adjacent = i => [i - width, i + width, i % width ? i - 1 : -1, (i + 1) % width ? i + 1 : -1];
  const raw = gunzipSync(Buffer.from(map.road_network.data, "base64"));
  const roads = new Map(), pending = new Set();
  for (let at = 24; at < raw.length; at += 11) {
    const i = raw.readInt32BE(at), role = raw[at + 10];
    const bridge = role === DECK || role === RAIL;
    roads.set(i, { at, role, y: raw.readInt16BE(at + 4), blocks: bridge ? new Map() : null });
    if (bridge) pending.add(i);
  }
  function index({ pos: [x, , z] }) {
    x -= ox;
    z -= oz;
    return x < 0 || z < 0 || x >= width || z >= depth ? -1 : z * width + x;
  }
  const occupied = new Set();
  for (const block of underground.blocks) {
    const i = index(block);
    occupied.add(i);
    if (!pending.has(i)) continue;
    const { blocks } = roads.get(i);
    if (blocks.has(block.pos[1])) throw new Error("Duplicate bridge block " + block.pos);
    blocks.set(block.pos[1], block.block);
  }
  const changed = new Set(), removed = new Set(), output = [], report = [], shore = new Set();
  function put(i, y, block) {
    output.push({ pos: [ox + i % width, y, oz + Math.floor(i / width)], block });
  }
  function reserve(i, y, role) {
    const column = roads.get(i);
    column.record = Buffer.alloc(11);
    column.record.writeInt32BE(i);
    column.record.writeInt16BE(y, 4);
    column.record.writeInt16BE(y + (role === RAIL ? 2 : 1), 6);
    column.record.writeInt16BE(y + 5, 8);
    column.record[10] = role;
  }
  function oakColumn(i) {
    const { blocks, y, role } = roads.get(i);
    return (blocks.get(y) === plank || blocks.get(y) === slab)
      && (role !== RAIL || blocks.get(y + 1)?.startsWith("minecraft:oak_fence["))
      && [...blocks.values()].every(b => /^minecraft:(?:oak_planks|oak_slab|oak_fence|stripped_oak_log|oak_log|cobblestone)(?:\[|$)/.test(b));
  }
  for (const start of pending) {
    const span = new Set([start]);
    pending.delete(start);
    for (const i of span) {
      for (const n of adjacent(i)) if (pending.delete(n)) span.add(n);
    }
    const cells = [...span];
    if (!cells.every(oakColumn)) continue;
    const deck = cells.filter(i => roads.get(i).role === DECK);
    const rails = cells.filter(i => roads.get(i).role === RAIL);
    if (!rails.length && (deck.length > 8 || !deck.every(i => palette[surface(i)] === "minecraft:water" && roads.get(i).blocks.size === 1))) continue;
    const banks = new Map();
    for (const i of deck) {
      for (const n of adjacent(i)) {
        const road = roads.get(n);
        if (road?.role !== 1 && road?.role !== 3) continue;
        const cover = palette[surface(n)];
        if (cover === "minecraft:dirt_path" || cover.includes("_slab[")) {
          banks.set(n, road.y - (cover.includes("_slab[") ? 0.5 : 0));
        }
      }
    }
    // A single unpaired fringe following a path is not a crossing. Keep
    // every walking column, but return the outer fence row to the river.
    const edge = new Set(rails.slice(0, 1));
    for (const i of edge) {
      for (const n of adjacent(i)) if (span.has(n) && roads.get(n).role === RAIL) edge.add(n);
    }
    const fringe = cells.length <= 120 && edge.size === rails.length
      && cells.every(i => {
        const { y, blocks } = roads.get(i);
        return height(i) <= y && [...blocks.keys()].every(at => at >= y - 1);
      }) && deck.every(i => {
        const [n, s, w, e] = adjacent(i);
        const rail = j => span.has(j) && roads.get(j).role === RAIL;
        return !(rail(n) && rail(s) || rail(w) && rail(e));
      });
    const low = Math.min(...banks.values()), high = Math.max(...banks.values());
    const location = [ox + start % width, oz + Math.floor(start / width)];
    if (fringe && (!deck.length || (banks.size && high - low <= 1))) {
      const y = deck.length ? Math.ceil(high) : null;
      if (deck.length && deck.some(i => Math.abs(height(i) - y) > 2)) continue;
      for (const i of rails) removed.add(i);
      for (const i of deck) {
        shore.add(i);
        heightRaw.writeInt16LE(y, i * 2);
        surfaceRaw.writeUInt16LE(pathSlab, i * 2);
        reserve(i, y, 1);
      }
      report.push({ location, bank: deck.length, removed: rails.length });
    } else {
      // Only rebuild spans that sag below BOTH approaches. Leave engineered
      // level bridges, hillside stairs and unrelated road reservations alone.
      if (!banks.size || !deck.some(i => roads.get(i).y < low - 0.5
        || (roads.get(i).y < low && roads.get(i).blocks.get(roads.get(i).y) === slab))) continue;
      const levels = bridgeProfile(span, banks, adjacent);
      // A short crossing may have too little run to meet the upper road.
      // Refuse to publish a cliff at the exit or a submerged walking surface.
      for (const i of deck) {
        const level = levels.get(i);
        if (Math.ceil(level) < height(i)
          || adjacent(i).some(n => banks.has(n) && Math.abs(level - banks.get(n)) > 0.5)) {
          throw new Error("Incompatible bridge landing near " + location);
        }
      }
      // At a fork the old outer rail can stop before the actual bank.
      // Extend it over empty water only, never across an entrance or a pier.
      const exposed = new Map();
      for (const i of deck) {
        for (const n of adjacent(i)) {
          if (n < 0 || n >= width * depth || roads.has(n) || occupied.has(n)) continue;
          if (palette[surface(n)] === "minecraft:water" && levels.get(i) - height(n) > 1) {
            exposed.set(n, Math.ceil(levels.get(i)));
          }
        }
      }
      const extensions = new Set(rails);
      for (const i of extensions) {
        for (const n of adjacent(i)) {
          if (!exposed.has(n) || extensions.has(n)) continue;
          const y = exposed.get(n);
          extensions.add(n);
          span.add(n);
          cells.push(n);
          levels.set(n, y);
          const axis = Math.abs(i - n) === 1 ? "x" : "z";
          roads.set(n, { role: RAIL, y, blocks: new Map([[y - 1, "minecraft:stripped_oak_log[axis=" + axis + "]"]]) });
        }
      }
      // A rail can connect an isolated scrap of decking to a large bridge
      // in the reservation mask even when only paths lead to the scrap.
      const scraps = new Set(), remaining = new Set(deck);
      for (const seed of remaining) {
        const group = new Set([seed]);
        for (const i of group) {
          remaining.delete(i);
          for (const n of adjacent(i)) if (remaining.has(n)) group.add(n);
        }
        if (group.size <= 8 && [...group].every(i => roads.get(i).blocks.size === 1
          && adjacent(i).some(n => banks.has(n)))) {
          for (const i of group) scraps.add(i);
        }
      }
      for (const i of cells) {
        const { y: old, blocks, role } = roads.get(i);
        const top = levels.get(i), y = Math.ceil(top);
        if (scraps.has(i)) {
          shore.add(i);
          heightRaw.writeInt16LE(y, i * 2);
          surfaceRaw.writeUInt16LE(pathSlab, i * 2);
          reserve(i, y, 1);
          continue;
        }
        const below = blocks.get(old - 1);
        for (const [at, block] of blocks) if (at < old - 1 && at < y - 1) put(i, at, block);
        // Keep pile feet anchored to the riverbed, even where the old
        // crossbeam was separated from the pile by an air block.
        const pile = Math.max(...[...blocks.keys()].filter(at => at < old - 1));
        if (Number.isFinite(pile)) {
          for (let at = pile + 1; at < y - 1; at++) put(i, at, beam);
        }
        if (below || Number.isFinite(pile)) put(i, y - 1, below ?? beam);
        put(i, y, role === DECK && top < y ? slab : plank);
        reserve(i, y, role);
        if (role !== RAIL) continue;
        const neighbors = adjacent(i).map(n => span.has(n) && roads.get(n).role === RAIL
          ? Math.ceil(levels.get(n)) : null);
        // Extend the low post to the upper rail. Only connect actual
        // neighbors at each level, including corners across chunk seams.
        for (let dy = 0; dy <= Number(neighbors.includes(y + 1)); dy++) {
          const links = directions.map((dir, j) => dir + "=" + (neighbors[j] !== null
            && (dy ? neighbors[j] === y + 1 : neighbors[j] <= y)));
          put(i, y + 1 + dy, "minecraft:oak_fence[" + links.join(",") + ",waterlogged=false]");
        }
      }
      report.push({ location, deck: deck.length - scraps.size, bank: scraps.size,
        rails: extensions.size, added: extensions.size - rails.length, low, high });
    }
    for (const i of cells) changed.add(i);
  }
  if (!changed.size) return [];
  // A former ramp can leave a half-block bump in an otherwise level path.
  // Only flatten small patches bounded by one road height. Keep real steps.
  const path = palette.indexOf("minecraft:dirt_path");
  const seen = new Set();
  for (const start of shore) {
    if (seen.has(start)) continue;
    const patch = new Set([start]), border = new Set();
    for (const i of patch) {
      seen.add(i);
      for (const n of adjacent(i)) {
        if (!roads.has(n) || removed.has(n)) continue;
        if (shore.has(n) || ([1, 3].includes(roads.get(n).role) && surface(n) === pathSlab && !occupied.has(n))) patch.add(n);
        else border.add(n);
      }
    }
    if (!border.size || patch.size > 64 || path < 0) continue;
    const y = height(border.values().next().value);
    if (![...border].every(i => surface(i) === path && height(i) === y && !occupied.has(i))
      || ![...patch].every(i => height(i) === y || height(i) === y + 1)) continue;
    for (const i of patch) {
      heightRaw.writeInt16LE(y, i * 2);
      surfaceRaw.writeUInt16LE(path, i * 2);
      reserve(i, y, shore.has(i) ? 1 : roads.get(i).role);
    }
  }
  underground.blocks = underground.blocks.filter(b => !changed.has(index(b))).concat(output);
  const packed = Buffer.alloc(24 + (roads.size - removed.size) * 11);
  raw.copy(packed, 0, 0, 24);
  let end = 24;
  for (const i of [...roads.keys()].sort((a, b) => a - b)) {
    if (removed.has(i)) continue;
    const { at, record } = roads.get(i);
    if (record) record.copy(packed, end);
    else raw.copy(packed, end, at, at + 11);
    end += 11;
  }
  map.road_network.columns = roads.size - removed.size;
  packed.writeInt32BE(map.road_network.columns, 20);
  map.road_network.data = gzipSync(packed).toString("base64");
  return report;
}

// Heights are measured relative to a full block top. Spread a half-step
// every three columns from the lower bank, capped at the higher landing.
export function bridgeProfile(span, banks, adjacent) {
  const ceiling = Math.max(...banks.values());
  const levels = new Map();
  for (const bank of new Set(banks.values())) {
    const queue = [...banks].filter(([, y]) => y === bank).map(([i]) => i);
    const distance = new Map(queue.map(i => [i, 0]));
    for (const i of queue) {
      const d = distance.get(i) + 1;
      for (const n of adjacent(i)) {
        if (!span.has(n) || distance.has(n)) continue;
        distance.set(n, d);
        queue.push(n);
        levels.set(n, Math.min(levels.get(n) ?? ceiling, bank + Math.floor((d + 1) / 3) / 2));
      }
    }
  }
  return levels;
}
