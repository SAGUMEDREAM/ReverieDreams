import path from 'node:path';
import { mkdir, readFile, realpath } from 'node:fs/promises';
import { randomUUID } from 'node:crypto';
import { inspectWorld } from './author-workflow.mjs';
import { readCompressedRuntimeLayers, encodeMapLayers } from './map-layers.mjs';
import { hashFile, jsonBytes, readJson } from './author-storage.mjs';
import { prepareFileSet, executeFileSet, recoverFileSet } from './author-file-set.mjs';
import { validateAuthorMap, validateUnderground } from './author-validation.mjs';

export function validateDecodedLayers(map,{heightRaw,biomeRaw,surfaceRaw}){
  const errors=validateAuthorMap(map);if(errors.length)throw new Error(errors.join('; '));
  const cells=map.width*map.depth;
  if(heightRaw.length!==cells*2||biomeRaw.length!==cells||surfaceRaw.length!==cells*2)throw new Error('Invalid decoded layer size');
  for(let i=0;i<cells;i++){
    const h=heightRaw.readInt16LE(i*2);
    if(h!==-32768&&(h<map.min_y||h>=map.min_y+map.world_height))throw new Error(`Invalid terrain height at column ${i}: ${h}`);
    if(biomeRaw[i]>=map.biome_palette.length||surfaceRaw.readUInt16LE(i*2)>=map.surface_palette.length)throw new Error(`Unknown palette index at column ${i}`);
  }
}

export async function hashOrMissing(file){try{return await hashFile(file);}catch(e){if(e.code==='ENOENT')return null;throw e;}}

/** Planning snapshots both ends. Only execute/recover changes the configured destination. */
export async function planTransfer({direction,sourceMap,runtimeMap,directory,mapVersion}){
  if(!['import','sync'].includes(direction))throw new Error('Invalid transfer direction');
  await mkdir(path.dirname(sourceMap),{recursive:true});
  const sourceRoot=await realpath(path.dirname(sourceMap)),runtimeRoot=await realpath(path.dirname(runtimeMap));
  if(sourceRoot===runtimeRoot)throw new Error('Author source and runtime must be separate directories');
  const input=direction==='import'?runtimeMap:sourceMap,target=direction==='import'?sourceMap:runtimeMap;
  const inventory=await inspectWorld(input),map=await readJson(input);
  const contractErrors=validateAuthorMap(map);if(contractErrors.length)throw new Error(contractErrors.join('; '));
  let targetInventory=null;
  if(await hashOrMissing(target)!==null)targetInventory=await inspectWorld(target);
  const layers=await readCompressedRuntimeLayers(path.dirname(input),map);
  validateDecodedLayers(map,layers);
  let candidate=structuredClone(map);
  if(direction==='import'){
    candidate.layers={heightmap:'heightmap.bin',biomes:'biomes.bin',surfaces:'surfaces.bin'};candidate.surface_bits=16;
  }else{
    if(!Number.isSafeInteger(mapVersion)||mapVersion<=Math.max(map.map_version,targetInventory?.version??0))
      throw new Error('Resource sync requires an explicit mapVersion greater than both source and runtime versions');
    candidate.map_version=mapVersion;
  }
  const encoded=encodeMapLayers(candidate,layers,{runtime:direction==='sync'}),files={...encoded.files};
  files[path.basename(target)]=jsonBytes(encoded.map);
  const underground=path.join(path.dirname(input),'underground.json');
  files['underground.json']=await hashOrMissing(underground)===null?null:await readFile(underground);
  if(files['underground.json']){
    const errors=validateUnderground(map,await readJson(underground));if(errors.length)throw new Error(errors.join('; '));
  }
  const changes=[];
  for(const [name,bytes] of Object.entries(files))changes.push({path:name,bytes,beforeHash:await hashOrMissing(path.join(path.dirname(target),name))});
  // Old layer filenames are kept as historical files, never silently deleted. map.json selects the active files.
  const guards={...inventory.manifest,...targetInventory?.manifest};
  const id=randomUUID(),journal=path.join(directory,`${id}.json`);
  const metadata={direction,input,target,sourceVersion:map.map_version,targetVersion:encoded.map.map_version,
    followUp:direction==='sync'?['Run root gradlew datagen for map-dependent metadata and farmland','Compile and perform targeted native game validation; player saves and dist are unchanged']:[]};
  const prepared=await prepareFileSet({root:path.dirname(target),lockFile:target,journal,changes,guards,metadata});
  return {...prepared,id,journal,direction,sourceVersion:map.map_version,targetVersion:encoded.map.map_version,
    destination:target,followUp:direction==='sync'?['Run root gradlew datagen for map-dependent metadata and farmland','Compile and perform targeted native game validation; player saves and dist are unchanged']:[]};
}

export async function transferDetails(journal){
  const j=await readJson(journal);
  return {id:path.basename(journal,'.json'),state:j.state,files:j.files.map(f=>({path:f.path,before:f.beforeHash,after:f.afterHash})),
    destination:j.root,finishedAt:j.finishedAt,...j.metadata};
}
export async function runTransfer(journal,action='commit'){
  if(action==='recover')return recoverFileSet(journal);
  if(!['commit','revert'].includes(action))throw new Error('Invalid transfer action');
  return executeFileSet(journal,{revert:action==='revert'});
}
