import { readFile } from "node:fs/promises";
import { gunzipSync, gzipSync } from "node:zlib";
import { decodeRawSurfaceLayer, runtimeLayerFilesFor } from "./runtime-layer-format.mjs";
import { containedFile } from "./author-storage.mjs";
const LAYER_NAMES = ["heightmap", "biomes", "surfaces"];
function unpackPalette4(packed, expected) {
  if (packed.length !== ((expected + 1) >> 1)) {
    throw new Error(`palette4 size mismatch: expected ${(expected + 1) >> 1}, got ${packed.length}`);
  }
  const out = Buffer.alloc(expected);
  for (let i = 0; i < expected; i++) {
    const value = packed[i >> 1];
    out[i] = (i & 1) === 0 ? (value >> 4) & 15 : value & 15;
  }
  return out;
}

export async function readCompressedRuntimeLayers(directory, map) {
  const width = map.width;
  const depth = map.depth;
  const expected = width * depth;
  const names = {};
  for (const name of LAYER_NAMES) {
    names[name] = map.layers?.[name];
  }

  const heightPacked = await readFile(await containedFile(directory, names.heightmap));
  let heightRaw;
  if (names.heightmap.endsWith(".gz") && names.heightmap.includes("delta")) {
    const delta = gunzipSync(heightPacked);
    if (delta.length !== expected * 2) {
      throw new Error(`delta heightmap size mismatch: ${delta.length}`);
    }
    heightRaw = Buffer.alloc(expected * 2);
    for (let z = 0; z < depth; z++) {
      for (let x = 0; x < width; x++) {
        const i = z * width + x;
        const value = z === 0
          ? delta.readInt16LE(i * 2)
          : heightRaw.readInt16LE((i - width) * 2) + delta.readInt16LE(i * 2);
        // Java's decoder casts the cumulative sum to short (including void transitions).
        heightRaw.writeInt16LE((value << 16) >> 16, i * 2);
      }
    }
  } else {
    if (names.heightmap.endsWith(".gz")) heightRaw = gunzipSync(heightPacked);
    else heightRaw = heightPacked;
    if (heightRaw.length !== expected * 2) {
      throw new Error(`heightmap size mismatch: ${heightPacked.length}`);
    }
  }

  const surfacePacked = await readFile(await containedFile(directory, names.surfaces));
  let surfaceRaw;
  if (names.surfaces.includes(".pal4")) {
    const indices = unpackPalette4(gunzipSync(surfacePacked), expected);
    surfaceRaw = Buffer.alloc(expected * 2);
    for (let i = 0; i < expected; i++) {
      surfaceRaw.writeUInt16LE(indices[i], i * 2);
    }
  } else {
    surfaceRaw = decodeRawSurfaceLayer(surfacePacked, expected, names.surfaces);
  }

  const biomePacked = await readFile(await containedFile(directory, names.biomes));
  const biomeRaw = names.biomes.includes(".pal4")
    ? unpackPalette4(gunzipSync(biomePacked), expected)
    : names.biomes.endsWith(".gz")
      ? gunzipSync(biomePacked)
      : biomePacked;
  if (biomeRaw.length !== expected) {
    throw new Error(`biomes size mismatch: ${biomeRaw.length}`);
  }
  return { heightRaw, surfaceRaw, biomeRaw };
}

/** Encode candidates in memory. Publication belongs to the durable file-set transaction. */
export function encodeMapLayers(map,{heightRaw,surfaceRaw,biomeRaw},{runtime=false}={}){
  const cells=map.width*map.depth;
  if(!Number.isSafeInteger(cells)||cells<1||cells>134217728)throw new Error('Invalid map cell count');
  if(heightRaw.length!==cells*2||surfaceRaw.length!==cells*2||biomeRaw.length!==cells)throw new Error('Layer size mismatch');
  const names=runtime?runtimeLayerFilesFor(map):map.layers;
  if(new Set(LAYER_NAMES.map(name=>names?.[name])).size!==3)throw new Error('Duplicate layer filename');
  const files={};
  for(const name of LAYER_NAMES){
    const filename=names?.[name];
    if(typeof filename!=='string'||!filename.length)throw new Error('Missing layer filename');
    let bytes=name==='heightmap'?heightRaw:name==='surfaces'?surfaceRaw:biomeRaw;
    if(name==='heightmap'&&filename.endsWith('.gz')&&filename.includes('delta')){
      bytes=Buffer.alloc(cells*2);
      for(let i=0;i<cells;i++){
        const value=heightRaw.readInt16LE(i*2)-(i<map.width?0:heightRaw.readInt16LE((i-map.width)*2));
        bytes.writeInt16LE((value << 16) >> 16,i*2);
      }
    }else if(filename.includes('.pal4')){
      if(name==='heightmap')throw new Error('Palette4 heightmaps are unsupported');
      bytes=Buffer.alloc(Math.ceil(cells/2));
      for(let i=0;i<cells;i++){
        const value=name==='surfaces'?surfaceRaw.readUInt16LE(i*2):biomeRaw[i];
        if(value>15)throw new Error(`Palette4 overflow in ${name}`);
        bytes[i>>1]|=value<<(i%2===0?4:0);
      }
    }else if(name==='surfaces'&&!runtime&&map.surface_bits===8){
      bytes=Buffer.alloc(cells);
      for(let i=0;i<cells;i++){
        const value=surfaceRaw.readUInt16LE(i*2);if(value>255)throw new Error('Legacy surface index overflow');bytes[i]=value;
      }
    }
    files[filename]=filename.endsWith('.gz')?gzipSync(bytes,{level:6}):bytes;
  }
  return {map:{...map,layers:{...names},surface_bits:runtime?16:(map.surface_bits??16)},files};
}
