import { validateRoadNetwork } from "./road-network.mjs";
const LAYER_NAMES=["heightmap","biomes","surfaces"];
const asInt=value=>Number.isInteger(value)?value:null;

export function validateAuthorMap(map, {maxMapSize=32768,maxMapCells=134217728}={}) {
  const MAX_MAP_SIZE=maxMapSize,MAX_MAP_CELLS=maxMapCells;
  const errors = [];
  const fail = (message) => errors.push(message);

  if (!map || typeof map !== "object" || Array.isArray(map)) {
    return ["map 必须是一个 JSON 对象"];
  }

  if (map.format_version !== 1) {
    fail(`不支持的 format_version: ${map.format_version}`);
  }
  if (asInt(map.map_version) === null || map.map_version < 1) {
    fail("map_version 必须是 >= 1 的整数");
  }
  if (typeof map.id !== "string" || map.id.length === 0) {
    fail("id 必须是非空字符串");
  }

  const width = asInt(map.width);
  const depth = asInt(map.depth);
  if (width === null || width <= 0) fail("width 必须是正整数");
  if (depth === null || depth <= 0) fail("depth 必须是正整数");
  if (width !== null && width > MAX_MAP_SIZE) fail(`width 不能超过 ${MAX_MAP_SIZE}`);
  if (depth !== null && depth > MAX_MAP_SIZE) fail(`depth 不能超过 ${MAX_MAP_SIZE}`);
  if (errors.length > 0) return errors;

  const cells = width * depth;
  if (!Number.isSafeInteger(cells) || cells > MAX_MAP_CELLS) {
    return [`地图太大: ${width}x${depth}，总格数上限 ${MAX_MAP_CELLS}`];
  }

  if (!Array.isArray(map.origin) || map.origin.length !== 2 || map.origin.some((v) => asInt(v) === null)) {
    fail("origin 必须是 2 个整数");
  }

  const minY = asInt(map.min_y);
  const worldHeight = asInt(map.world_height);
  const seaLevel = asInt(map.sea_level);
  if (minY === null) fail("min_y 必须是整数");
  if (worldHeight === null || worldHeight <= 0) fail("world_height 必须是正整数");
  if (seaLevel === null) fail("sea_level 必须是整数");
  if (minY !== null && worldHeight !== null && seaLevel !== null) {
    if (seaLevel < minY || seaLevel >= minY + worldHeight) {
      fail("sea_level 必须在地图高度范围内");
    }
  }
  if (map.biome_transition !== undefined) {
    const transition = asInt(map.biome_transition);
    if (transition === null || transition < 0 || transition > 64) {
      fail("biome_transition 必须是 0..64 的整数");
    }
  }
  if (Array.isArray(map.anchors)) {
    for (const anchor of map.anchors) {
      if (anchor?.scale !== undefined
          && (!Number.isFinite(Number(anchor.scale)) || Number(anchor.scale) < 0.25 || Number(anchor.scale) > 4)) {
        fail("anchor.scale 必须在 0.25..4 之间");
      }
    }
  }

  const hasLayers = map.layers !== null && typeof map.layers === "object" && !Array.isArray(map.layers);
  const checkLayer = (name, value, maxValue, allowNegativeSentinel = false) => {
    if (!Array.isArray(value)) {
      fail(`${name} 必须是数组`);
      return;
    }
    if (value.length !== cells) {
      fail(`${name} 长度应为 ${cells}，实际为 ${value.length}`);
      return;
    }
    for (let i = 0; i < value.length; i++) {
      const v = value[i];
      if (!Number.isInteger(v)) {
        fail(`${name}[${i}] 不是整数`);
        return;
      }
      if (allowNegativeSentinel && v === -32768) continue;
      if (v < 0 || v > maxValue) {
        fail(`${name}[${i}] 超出范围 0..${maxValue}`);
        return;
      }
    }
  };

  if (Array.isArray(map.biome_palette)) {
    if (map.biome_palette.length === 0) fail("biome_palette 不能为空");
    if (!hasLayers) {
      checkLayer("biomes", map.biomes, Math.max(0, map.biome_palette.length - 1));
    }
  } else {
    fail("biome_palette 必须是数组");
  }

  if (Array.isArray(map.surface_palette)) {
    if (map.surface_palette.length === 0) fail("surface_palette 不能为空");
    if (!hasLayers) {
      checkLayer("surfaces", map.surfaces, Math.max(0, map.surface_palette.length - 1));
    }
  } else {
    fail("surface_palette 必须是数组");
  }

  if (hasLayers) {
    for (const name of LAYER_NAMES) {
      const filename = map.layers[name];
      if (typeof filename !== "string" || filename.length === 0) {
        fail(`layers.${name} 必须是非空文件名`);
      } else if (filename.includes("..") || filename.startsWith("/")) {
        fail(`layers.${name} 包含非法路径: ${filename}`);
      }
    }
  } else if (minY !== null && worldHeight !== null) {
    if (!Array.isArray(map.heights)) {
      fail("heights 必须是数组");
    } else if (map.heights.length !== cells) {
      fail(`heights 长度应为 ${cells}，实际为 ${map.heights.length}`);
    } else {
      const maxY = minY + worldHeight - 1;
      for (let i = 0; i < map.heights.length; i++) {
        const v = map.heights[i];
        if (!Number.isInteger(v)) {
          fail(`heights[${i}] 不是整数`);
          break;
        }
        if (v !== -32768 && (v < minY || v > maxY)) {
          fail(`heights[${i}]=${v} 超出 ${minY}..${maxY}`);
          break;
        }
      }
    }
  }

  const originX = Array.isArray(map.origin) ? asInt(map.origin[0]) : null;
  const originZ = Array.isArray(map.origin) ? asInt(map.origin[1]) : null;
  const inside = (x, z) =>
    originX !== null &&
    originZ !== null &&
    x >= originX &&
    x < originX + width &&
    z >= originZ &&
    z < originZ + depth;

  const spawnPos = map.spawn && Array.isArray(map.spawn.pos) ? map.spawn.pos : null;
  if (!spawnPos || spawnPos.length !== 3 || spawnPos.some((v) => asInt(v) === null)) {
    fail("spawn.pos 必须是 3 个整数");
  } else {
    if (!inside(spawnPos[0], spawnPos[2])) {
      fail("spawn 必须在地图范围内");
    }
    if (minY !== null && worldHeight !== null) {
      const maxY = minY + worldHeight;
      if (spawnPos[1] < minY || spawnPos[1] > maxY) {
        fail(`spawn Y 必须在 ${minY}..${maxY} 内`);
      }
    }
  }

  if (map.anchors !== undefined) {
    if (!Array.isArray(map.anchors)) {
      fail("anchors 必须是数组");
    } else {
      map.anchors.forEach((anchor, index) => {
        if (!anchor || typeof anchor !== "object") {
          fail(`anchors[${index}] 必须是对象`);
          return;
        }
        if (typeof anchor.id !== "string" || anchor.id.length === 0) {
          fail(`anchors[${index}].id 必须是非空字符串`);
        }
        const pos = Array.isArray(anchor.pos) ? anchor.pos : null;
        if (!pos || pos.length !== 3 || pos.some((v) => asInt(v) === null)) {
          fail(`anchors[${index}].pos 必须是 3 个整数`);
          return;
        }
        if (!inside(pos[0], pos[2])) {
          fail(`anchors[${index}] 必须在地图范围内`);
        }
      });
    }
  }

  errors.push(...validateRoadNetwork(map));
  return errors;
}

export function validateUnderground(map, data) {
  const errors = [];
  if (!data || typeof data !== "object" || Array.isArray(data)) {
    return ["underground 必须是一个 JSON 对象"];
  }
  if (data.format_version !== 1) {
    errors.push(`不支持的 underground format_version: ${data.format_version}`);
  }
  if (!Array.isArray(data.blocks)) {
    return [...errors, "underground.blocks 必须是数组"];
  }
  if (data.blocks.length > 5000000) {
    return [...errors, "underground.blocks 数量过大（上限 5,000,000）"];
  }
  const minY = map.min_y;
  const maxY = map.min_y + map.world_height - 1;
  for (let i = 0; i < data.blocks.length; i++) {
    const entry = data.blocks[i];
    if (!entry || typeof entry !== "object") {
      errors.push(`blocks[${i}] 不是对象`);
      break;
    }
    if (typeof entry.block !== "string" || entry.block.length === 0) {
      errors.push(`blocks[${i}].block 必须是非空方块 ID`);
      break;
    }
    const pos = entry.pos;
    if (!Array.isArray(pos) || pos.length !== 3 || pos.some((value) => !Number.isInteger(value))) {
      errors.push(`blocks[${i}].pos 必须是 3 个整数`);
      break;
    }
    if (pos[0] < 0 || pos[0] >= map.width || pos[2] < 0 || pos[2] >= map.depth) {
      errors.push(`blocks[${i}] 在地图水平范围外`);
      break;
    }
    if (pos[1] < minY || pos[1] > maxY) {
      errors.push(`blocks[${i}] Y 超出维度高度`);
      break;
    }
  }
  return errors;
}
