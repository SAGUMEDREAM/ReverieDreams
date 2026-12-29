// Companion to GensokyoBorderTerrain.java. Shared settings and Java-exported parity vectors prevent drift.
const clamp = (v, low, high) => Math.max(low, Math.min(high, v));
const lerp = (a, b, t) => a + (b - a) * t;
const smooth = (v) => { const t = clamp(v, 0, 1); return t * t * (3 - 2 * t); };
function hash(x, z) {
  let h = (Math.imul(x, 374761393) + Math.imul(z, 668265263)) | 0;
  h = Math.imul(h ^ (h >>> 13), 1274126177);
  h ^= h >>> 16;
  return (h & 0xffffff) / 8388607.5 - 1;
}
function noise(x, z) {
  const x0 = Math.floor(x), z0 = Math.floor(z);
  return lerp(lerp(hash(x0, z0), hash(x0 + 1, z0), smooth(x - x0)),
    lerp(hash(x0, z0 + 1), hash(x0 + 1, z0 + 1), smooth(x - x0)), smooth(z - z0));
}
function fbm(x, z) {
  let sum = 0, amplitude = 1, frequency = 1, total = 0;
  for (let i = 0; i < 4; i++) {
    sum += noise(x * frequency, z * frequency) * amplitude;
    total += amplitude; amplitude *= .5; frequency *= 2.03;
  }
  return sum / total;
}
// Mirror the Higan cover rules in GensokyoBorderTerrain.
function higanGrassAt(x, z, outside) {
  if (outside >= 32) return false;
  const clearing = noise((.8 * x + .6 * z) / 21 + 27, (.8 * z - .6 * x) / 14 - 11);
  const tufts = noise((x - .45 * z) / 5.5 - 7, (z + .45 * x) / 6.8 + 43);
  const cover = .07 + .88 * smooth((.60 * clearing + .40 * tufts + .05) / .42);
  return (hash(z + 809, x - 251) + 1) * .5 < cover * (1 - smooth(outside / 32));
}
function spiderLilyAt(x, z, flowerAboveSea) {
  const u = x + 10 * noise(x / 26 + 47, z / 26 - 41);
  const v = z + 10 * noise(x / 24 - 16, z / 24 - 76);
  const drift = noise((u + .55 * v) / 33 + 17, (v - .55 * u) / 56 - 21);
  const clump = noise((.8 * u - .6 * v) / 11 - 63, (.6 * u + .8 * v) / 7 + 19);
  const fringe = noise(x / 3.1 + 8, z / 3.1 - 39);
  const bank = smooth((28.5 - flowerAboveSea) / 5.5);
  return .48 * drift + .34 * clump + .18 * fringe + .13 * hash(x + 83, z - 127) > .13 - .365 * bank;
}
function riverHash(x, z, salt) {
  let v = BigInt.asUintN(64, BigInt(x) * 341873128712n ^ BigInt(z) * 132897987541n ^ salt);
  v = BigInt.asUintN(64, (v ^ v >> 30n) * 0xbf58476d1ce4e5b9n);
  v = BigInt.asUintN(64, (v ^ v >> 27n) * 0x94d049bb133111ebn);
  v ^= v >> 31n;
  return Number(v >> 11n) * 2 ** -53 * 2 - 1;
}
function riverNoise(x, z, scale, salt) {
  const px = x / scale, pz = z / scale, ix = Math.floor(px), iz = Math.floor(pz);
  return lerp(lerp(riverHash(ix, iz, salt), riverHash(ix + 1, iz, salt), smooth(px - ix)),
    lerp(riverHash(ix, iz + 1, salt), riverHash(ix + 1, iz + 1, salt), smooth(px - ix)), smooth(pz - iz));
}
function riverDepth(x, z) {
  return clamp(Math.round(5 + riverNoise(x, z, 32, 0x6a09e667f3bcc909n) * 2.1
    + riverNoise(x, z, 10, 0xbb67ae8584caa73bn) * .65 + riverNoise(x, z, 3, 0x3c6ef372fe94f82bn) * .2), 3, 8);
}
function riverMaterial(x, z) {
  const deposit = riverNoise(x, z, 23, 0xa54ff53a5f1d36f1n);
  if (deposit < -.38) return 'minecraft:sand';
  if (deposit > .45) return 'minecraft:clay';
  return riverNoise(x, z, 9, 0x510e527fade682d1n) > .58 ? 'minecraft:stone' : 'minecraft:gravel';
}
export function substrate(surface) {
  if (new Set(['minecraft:stone', 'minecraft:andesite', 'minecraft:granite', 'minecraft:diorite', 'minecraft:gravel',
    'minecraft:sand', 'minecraft:red_sand', 'minecraft:podzol', 'minecraft:mycelium', 'minecraft:coarse_dirt',
    'minecraft:rooted_dirt', 'minecraft:snow_block', 'minecraft:basalt', 'minecraft:calcite', 'minecraft:moss_block']).has(surface)) return surface;
  if (surface === 'minecraft:snow') return 'minecraft:snow_block';
  return surface === 'minecraft:lava' ? 'minecraft:basalt' : 'minecraft:grass_block';
}
const coldBiome = (biome) => biome.includes('snow') || biome.includes('frozen') || biome.includes('ice_spikes') || biome.endsWith(':grove');
const terrestrial = (biome) => !['ocean', 'river', 'swamp', 'nether', 'end_'].some(v => biome.includes(v))
  && !biome.endsWith(':the_end') && !biome.endsWith(':the_void');

export function createBorderTerrain(map, heights, surfaces, biomes, settings) {
  if (!settings || settings.version !== 2) throw new Error('缺少匹配版本的外围地形参数');
  const [ox, oz] = map.origin ?? [0, 0], sea = map.sea_level, minY = map.min_y;
  const width = clamp(Math.floor(Math.min(map.width, map.depth) / settings.width_divisor), settings.min_width, settings.max_width);
  const ex = x => clamp(x, ox, ox + map.width - 1), ez = z => clamp(z, oz, oz + map.depth - 1);
  const index = (x, z) => (ez(z) - oz) * map.width + ex(x) - ox;
  const height = (x, z) => { const h = heights[index(x, z)]; return h === -32768 ? sea : h; };
  const surface = (x, z) => map.surface_palette[surfaces[index(x, z)]] ?? 'minecraft:grass_block';
  const biome = (x, z) => map.biome_palette[biomes[index(x, z)]] ?? 'minecraft:plains';
  function distance(x, z) {
    return Math.hypot(Math.max(0, ox - x, x - (ox + map.width - 1)), Math.max(0, oz - z, z - (oz + map.depth - 1)));
  }
  // Fixed map profiles mirror GensokyoBorderTerrain. A short break at a
  // mouth remains a sandbar at the seam, then the channels join.
  function mouths(x, z, dx, dz, size) {
    const spans = new Array(size);
    for (let first = 0; first < size;) {
      if (surface(x + dx * first, z + dz * first) !== 'minecraft:water') { first++; continue; }
      let last = first, count = 0, sum = 0;
      for (let i = first; i < size && i <= last + 9; i++) {
        if (surface(x + dx * i, z + dz * i) === 'minecraft:water') {
          last = i;
          sum += height(x + dx * i, z + dz * i);
          count++;
        }
      }
      spans.fill({ first, last, level: sum / count }, first, last + 1);
      first = last + 1;
    }
    // Record the closest bank for columns just outside a channel.
    for (let gap = 1; gap <= 18; gap++) {
      for (let i = 0; i < size; i++) {
        if (spans[i]) continue;
        const left = spans[i - gap], right = spans[i + gap];
        if (left && left.last === i - gap) spans[i] = left;
        else if (right && right.first === i + gap) spans[i] = right;
      }
    }
    return spans;
  }
  const rivers = map.width === 12800 && map.depth === 10240 ? [
    mouths(ox, oz, 1, 0, map.width), mouths(ox, oz + map.depth - 1, 1, 0, map.width),
    mouths(ox, oz, 0, 1, map.depth), mouths(ox + map.width - 1, oz, 0, 1, map.depth)
  ] : null;

  function channel(x, z, d, edge, wet, spans, k) {
    if (d >= 212) return null;
    const u = k + noise(x / 54 + 49, z / 54) * Math.min(16, d * .24);
    const mouth = spans[Math.round(u)];
    if (!mouth) return null;
    const size = mouth.last - mouth.first + 1;
    const reach = Math.min(192, 2 + size * 2.25);
    const radial = Math.hypot((2 * u - mouth.first - mouth.last) / size, d / reach);
    const shore = (1 - radial) * Math.min(size * .5, reach);
    if (shore <= -16 || d > reach + 18) return null;
    const level = Math.round(lerp(edge, mouth.level, smooth(d / 16)));
    if (shore <= 0 || (!wet && (d < 1 || size === 1))) {
      const gap = Math.max(0, -shore, (d - reach) * 1.5);
      return { level: level + .8, blend: smooth(1 - gap / 16) };
    }
    const depth = 1 + (riverDepth(x, z) - 1) * smooth(shore / 8) * smooth((reach - d) / 12);
    return { level, bed: level - Math.round(lerp(3, depth, smooth(d / 12))) };
  }
  const band = (k, start, end, fade) => smooth(1 + Math.min(k - start, end - k) / fade);
  function landscape(x, z, edgeX, edgeZ, d, edge, edgeSurface, edgeBiome, terrain, broad) {
    const u = edgeX - ox, v = edgeZ - oz;
    const north = v === 0, south = v === map.depth - 1, west = u === 0, east = u === map.width - 1;
    const wet = edgeSurface === 'minecraft:water';
    const span = rivers[north ? 0 : south ? 1 : west ? 2 : 3];
    const stream = channel(x, z, d, edge, wet, span, north || south ? u : v);
    if (stream?.bed !== undefined) return { groundY: stream.bed, waterY: stream.level, surface: riverMaterial(x, z),
      biome: coldBiome(edgeBiome) ? 'minecraft:frozen_river' : 'minecraft:river', visibleY: stream.level, water: true };
    const meadow = smooth((u - 8820) / 660) * smooth((v - 8630) / 610);
    const gravel = north ? band(u, 3263, 4503, 440) : 0;
    const magic = east ? band(v, 2112, 4200, 520) : 0;
    const valley = north ? band(u, 2388, 3262, 420) : west ? band(v, 6326, 7284, 420)
      : south ? Math.max(band(u, 3654, 3760, 440), band(u, 7504, 7740, 440)) : magic;
    const ax = north || south ? 1 : 0, az = 1 - ax;
    let mean = 0, snow = 0, stone = 0;
    const drift = Math.round(noise(x / 46 - 11, z / 46 + 7) * Math.min(32, d * .52));
    for (let i = -6; i <= 6; i++) {
      const sx = ex(edgeX + ax * i), sz = ez(edgeZ + az * i);
      mean += height(sx, sz);
      const cover = surface(sx + ax * drift, sz + az * drift);
      if (cover === 'minecraft:snow_block') snow++;
      if (cover === 'minecraft:stone') stone++;
    }
    mean /= 13;
    mean = lerp(edge, mean, smooth(Math.max(Math.min(u, map.width - 1 - u), Math.min(v, map.depth - 1 - v)) / 8));
    const ripple = fbm(x / 82, z / 82);
    const low = sea + 25 + broad * 5 + ripple * 3;
    const plain = lerp(sea + 23.5 + ripple * 1.8, low, smooth((d - 160) / 190));
    const hinterland = lerp(mean + ripple * 9, terrain, smooth((d - 55) / 430));
    let relief = lerp(hinterland, low, Math.max(meadow, gravel));
    relief = lerp(relief, plain, valley * (1 - smooth((d - 215) / 490)));
    const bank = lerp(edge, mean, smooth(d / 12));
    terrain = lerp(bank, relief, smooth(d / 48));

    const margin = Math.min(2473 - u, 6326 - v);
    const higan = smooth(1 + margin / 540);
    if (higan > 0) {
      const red = edgeSurface === 'minecraft:poppy' || edgeSurface === 'minecraft:red_tulip';
      const field = sea + 26 + broad * 5 + fbm(x / 68, z / 68) * 2;
      const shore = smooth((160 - margin) / 160);
      const lip = lerp(sea + 26.12 + noise(x / 9, z / 9) * .65, sea + 22, shore);
      const soil = lerp(red ? edge - 1 : edge, lip, smooth(d / (3 + 15 * shore)));
      terrain = lerp(terrain, lerp(soil, field, smooth(d / (38 + 100 * shore))), higan);
      if (stream && d > 0 && higan >= .5) terrain = lerp(terrain, stream.level, stream.blend);
      if (higan >= .5) {
        if (d === 0 && red && stream && stream.blend > .96)
          return { groundY: edge, waterY: -2147483648, surface: "minecraft:grass_block", biome: "minecraft:plains", visibleY: edge, water: false };
        const patches = fbm(x / 36 + 43, z / 36 - 17);
        const density = lerp(.78, clamp(.48 + patches * .85, .06, .92), smooth(d / 26));
        const coverage = smooth((margin + 12 + patches * 34) / 64);
        let flower = null;
        if (d === 0 && red) flower = edgeSurface;
        else if (d > 0 && (hash(x, z) + 1) * .5 < density * coverage)
          flower = hash(z + 71, x - 37) < -.76 ? 'minecraft:red_tulip' : 'minecraft:poppy';
        const groundY = Math.round(terrain);
        const flowerAboveSea = groundY + 1 - sea;
        if (flower && flowerAboveSea > 23) {
          if (higanGrassAt(x, z, d)) flower = 'minecraft:short_grass';
          else if (spiderLilyAt(x, z, flowerAboveSea)) flower = 'reverie_dreams:red_spider_lily';
        }
        return { groundY, waterY: -2147483648, surface: 'minecraft:grass_block', biome: 'minecraft:plains',
          flower, visibleY: groundY + (flower ? 1 : 0), water: false };
      }
    }

    if (stream && d > 0) terrain = lerp(terrain, stream.level, stream.blend);
    const groundY = clamp(Math.round(terrain), minY + 1, minY + map.world_height - 13);
    const patch = fbm(x / 28 + 12, z / 28 - 8);
    const blend = smooth(d / 5);
    let frost = lerp(edgeSurface === 'minecraft:snow_block' ? 1 : 0, snow / 13, blend);
    const inner = biome(edgeX + (west ? 12 : east ? -12 : 0), edgeZ + (north ? 12 : south ? -12 : 0));
    const taiga = inner === 'reverie_dreams:gensokyo_taiga';
    if (taiga) frost *= smooth((d + 42 * patch) / 105);
    let rock = lerp(edgeSurface === 'minecraft:stone' ? 1 : 0, stone / 13, blend);
    rock *= 1 - smooth(d / (18 + 12 * patch)) * (1 - smooth((groundY - sea - 35) / 55));
    const snowy = (frost > 0 && frost + patch * .68 > .5) || groundY > sea + 300 + broad * 25;
    const shoal = north && u >= 3263 && u <= 4503;
    const beach = lerp(shoal ? 1 : 0, band(u, 3320, 4440, 135), smooth(d / 34));
    let top;
    if (d === 0 && !wet && !taiga) top = substrate(edgeSurface);
    else if (north && beach + patch * .55 > .53) top = 'minecraft:gravel';
    else if (snowy) top = 'minecraft:snow_block';
    else if (rock + patch * .57 > .58 || groundY > sea + 115 + broad * 45) top = 'minecraft:stone';
    else top = 'minecraft:grass_block';

    let selected = taiga && !snowy ? inner : edgeBiome;
    if (d > 0) {
      if (meadow > .5) selected = edgeBiome.endsWith(':gensokyo_phantom_meadow') ? edgeBiome : 'reverie_dreams:gensokyo_plains';
      else if (gravel > .6) selected = 'minecraft:plains';
      else if (magic > .65 && d < 285) selected = 'reverie_dreams:gensokyo_magic_forest';
      else if (d > 240 + patch * 65 || !terrestrial(edgeBiome)) {
        const progress = d / width + noise(x / 50 + 143, z / 50 - 71) * .07;
        if (groundY > sea + 300) selected = 'minecraft:frozen_peaks';
        else if (groundY > sea + 285 || progress > .76) selected = snowy ? 'minecraft:frozen_peaks' : 'minecraft:stony_peaks';
        else if (groundY > sea + 150 || progress > .45) selected = snowy ? 'minecraft:snowy_slopes' : 'minecraft:meadow';
        else selected = snowy ? 'minecraft:grove' : 'minecraft:windswept_forest';
      } else if (snowy && !coldBiome(edgeBiome)) selected = 'minecraft:snowy_plains';
      else if (!snowy && coldBiome(edgeBiome)) selected = 'reverie_dreams:gensokyo_taiga';
    }
    return { groundY, waterY: -2147483648, surface: top, biome: selected, visibleY: groundY, water: false };
  }

  function sample(x, z) {
    const edgeX = ex(x), edgeZ = ez(z), dist = distance(x, z), d = Math.max(0, dist - 1);
    const edge = height(edgeX, edgeZ), edgeSurface = surface(edgeX, edgeZ), edgeBiome = biome(edgeX, edgeZ);
    const edgeWater = edgeSurface === 'minecraft:water';
    const cold = coldBiome(edgeBiome) || ['minecraft:snow_block', 'minecraft:snow'].includes(edgeSurface);
    const alongX = x === edgeX || (z !== edgeZ && Math.abs(x - edgeX) < Math.abs(z - edgeZ));
    const ax = alongX ? 1 : 0, az = alongX ? 0 : 1;
    let smoothEdge = (height(edgeX - ax * 24, edgeZ - az * 24) + height(edgeX - ax * 12, edgeZ - az * 12) * 2
      + edge * 4 + height(edgeX + ax * 12, edgeZ + az * 12) * 2 + height(edgeX + ax * 24, edgeZ + az * 24)) / 10;
    const nx = x - edgeX, nz = z - edgeZ, length = Math.hypot(nx, nz);
    if (nx !== 0 && nz !== 0) {
      const sx = (height(edgeX - 24, edgeZ) + height(edgeX - 12, edgeZ) * 2 + edge * 4 + height(edgeX + 12, edgeZ) * 2 + height(edgeX + 24, edgeZ)) / 10;
      const sz = (height(edgeX, edgeZ - 24) + height(edgeX, edgeZ - 12) * 2 + edge * 4 + height(edgeX, edgeZ + 12) * 2 + height(edgeX, edgeZ + 24)) / 10;
      smoothEdge = (sx * Math.abs(nz) + sz * Math.abs(nx)) / (Math.abs(nx) + Math.abs(nz));
    }
    const ix = ex(edgeX - Math.round(length === 0 ? 0 : nx / length * settings.context_depth));
    const iz = ez(edgeZ - Math.round(length === 0 ? 0 : nz / length * settings.context_depth));
    const gradient = edgeWater ? 0 : clamp((edge - height(ix, iz)) / settings.context_depth, -.65, .65);
    const base = lerp(edge, smoothEdge, smooth(d / 96)) + gradient * d * Math.exp(-d / 80);
    const warpX = x + fbm(x / 340, z / 340) * 70, warpZ = z + fbm(x / 340 + 71, z / 340 - 29) * 70;
    const broad = fbm(warpX / 420, warpZ / 420);
    const ridge = (1 - Math.abs(fbm(warpX / 145 + 31, warpZ / 145 - 11))) ** 2;
    const localWidth = width * (1 + fbm(x / 650 + 93, z / 650) * .85);
    const exponent = clamp(1 + fbm(warpX / 260 + 19, warpZ / 260 - 59) * .8, .65, 1.35);
    const progress = Math.pow(smooth(d / localWidth), exponent);
    const target = clamp(sea + settings.mountain_offset + broad * settings.broad_relief + ridge * settings.ridge_relief, minY + 8, minY + map.world_height - 13);
    const foothills = fbm(warpX / 65, warpZ / 65) * 20 * smooth(d / 100) * (1 - progress * .5);
    let terrain = lerp(base, target, progress) + foothills, waterY = -2147483648;
    if (rivers && dist > 0) return landscape(x, z, edgeX, edgeZ, d, edge, edgeSurface, edgeBiome, terrain, broad);
    if (edgeWater) {
      let shore = 32;
      for (let step = 1; step <= 32; step++) {
        if (surface(edgeX - ax * step, edgeZ - az * step) !== 'minecraft:water' || surface(edgeX + ax * step, edgeZ + az * step) !== 'minecraft:water') { shore = step; break; }
      }
      const reach = clamp(width * settings.water_reach_fraction, 48, 192) * (.45 + .55 * smooth(shore / 24))
        * (1 + noise(x / 80 + 17, z / 80) * .18);
      if (d < reach) {
        const depth = 3 + Math.round((riverDepth(x, z) - 3) * smooth(d / 24));
        terrain = lerp(edge - depth, terrain, smooth((d / reach - .55) / .45));
        if (Math.round(terrain) < edge) waterY = edge;
      }
    }
    const groundY = clamp(Math.round(terrain), minY + 1, minY + map.world_height - 13), water = waterY > groundY;
    let top;
    if (water) top = riverMaterial(x, z);
    else {
      const carry = 1 - smooth(d / clamp(width * settings.surface_blend_fraction, 48, 192));
      const patch = (noise(x / 13, z / 13) + 1) * .5;
      const snowLine = sea + (cold ? 20 : 300) + broad * 25;
      if (groundY >= snowLine) top = 'minecraft:snow_block';
      else if (dist <= 1 || patch < carry) top = substrate(edgeSurface);
      else if (groundY >= sea + 115 + broad * 45 || noise(x / 24 + 51, z / 24) > .55) top = 'minecraft:stone';
      else top = 'minecraft:grass_block';
    }
    const band = d / width + noise(x / 50 + 143, z / 50 - 71) * .07;
    let selected;
    if (water) selected = cold ? 'minecraft:frozen_river' : 'minecraft:river';
    else if (band < .22 && !edgeWater && terrestrial(edgeBiome)) selected = edgeBiome;
    else if (groundY > sea + 300) selected = 'minecraft:frozen_peaks';
    else if (groundY > sea + 285 || band > .76) selected = cold ? 'minecraft:frozen_peaks' : 'minecraft:stony_peaks';
    else if (groundY > sea + 150 || band > .45) selected = cold ? 'minecraft:snowy_slopes' : 'minecraft:meadow';
    else selected = cold ? 'minecraft:grove' : 'minecraft:windswept_forest';
    return { groundY, waterY, surface: top, biome: selected, visibleY: water ? waterY : groundY, water };
  }
  return { width, distance, sample };
}
