import { mkdir, open, readFile, realpath, rm } from 'node:fs/promises';
import path from 'node:path';
import { randomUUID } from 'node:crypto';
import { fileURLToPath } from 'node:url';
import { clearAbandonedLock, containedFile, digest, exclusive, hashFile, jsonBytes, readJson, replaceJson } from './author-storage.mjs';
import { readCompressedRuntimeLayers } from './map-layers.mjs';
import { readStructureSize } from './nbt.mjs';
import { planTerrainOperations, applyTerrainPatch } from './public/terrain-operations.mjs';
import { encodeMapLayers } from './map-layers.mjs';
import { prepareFileSet, executeFileSet, recoverFileSet, assertAuthorIdle } from './author-file-set.mjs';

const rotations = ['NONE', 'CLOCKWISE_90', 'CLOCKWISE_180', 'COUNTERCLOCKWISE_90'];
const same = (a, b) => JSON.stringify(a) === JSON.stringify(b);
const integer = n => Number.isSafeInteger(n);
const assert = (ok, message) => { if (!ok) throw new Error(message); };
const defaultTemplates = fileURLToPath(new URL('../common/src/main/resources/data/', import.meta.url));
const baseMap = j => JSON.parse(j.baseText.replace(/^\uFEFF/,''));

function mapContract(map) {
  assert(integer(map.width) && integer(map.depth) && map.width > 0 && map.depth > 0
    && map.width * map.depth <= 134217728, 'Invalid map size');
  assert(Array.isArray(map.origin) && map.origin.length === 2 && map.origin.every(integer), 'Invalid map origin');
  assert(integer(map.min_y) && integer(map.world_height) && map.world_height > 0, 'Invalid world height');
  assert(integer(map.map_version) && map.map_version > 0, 'Invalid map version');
  assert(Array.isArray(map.anchors) && new Set(map.anchors.map(a => a.id)).size === map.anchors.length, 'Invalid/duplicate anchors');
}

function boundsContract(bounds, map) {
  assert(Array.isArray(bounds) && bounds.length === 6 && bounds.every(integer), 'bounds must be [minX,minY,minZ,maxX,maxY,maxZ], inclusive');
  const [x,y,z,X,Y,Z] = bounds;
  assert(x <= X && y <= Y && z <= Z && x >= map.origin[0] && z >= map.origin[1]
    && X < map.origin[0] + map.width && Z < map.origin[1] + map.depth
    && y >= map.min_y && Y < map.min_y + map.world_height, 'Bounds outside map');
}
const inside = (p,b) => p.every((n,i) => n >= b[i] && n <= b[i+3]);

async function templateInfo(anchor, root) {
  assert(anchor.type === 'template' && typeof anchor.template === 'string', 'Only template anchors are supported');
  assert((anchor.scale ?? 1) === 1, 'Scaled anchors are not supported in this first release');
  const match = /^([a-z0-9_.-]+):([a-z0-9_/-]+)$/.exec(anchor.template);
  assert(match, 'Invalid template ID');
  const file = await containedFile(root, `${match[1]}/structure/${match[2]}.nbt`);
  const bytes = await readFile(file), size = readStructureSize(bytes);
  assert(size?.length === 3 && size.every(n => integer(n) && n > 0), 'Invalid template size');
  return { file, sha256: digest(bytes), size };
}

function footprint(anchor, size) {
  assert(anchor.pos?.length === 3 && anchor.pos.every(integer) && rotations.includes(anchor.rotation ?? 'NONE'), 'Invalid anchor transform');
  assert(['NONE','LEFT_RIGHT','FRONT_BACK'].includes(anchor.mirror ?? 'NONE'), 'Unsupported mirror');
  const points = [];
  for (const xx of [0,size[0]-1]) for (const yy of [0,size[1]-1]) for (const zz of [0,size[2]-1]) {
    let x = anchor.mirror === 'FRONT_BACK' ? -xx : xx, z = anchor.mirror === 'LEFT_RIGHT' ? -zz : zz;
    const r = rotations.indexOf(anchor.rotation ?? 'NONE');
    [x,z] = r === 1 ? [-z,x] : r === 2 ? [-x,-z] : r === 3 ? [z,-x] : [x,z];
    points.push([x+anchor.pos[0],yy+anchor.pos[1],z+anchor.pos[2]]);
  }
  return [0,1,2].map(i => Math.min(...points.map(p=>p[i])))
    .concat([0,1,2].map(i => Math.max(...points.map(p=>p[i]))));
}

async function manifest(mapFile, map) {
  const directory = path.dirname(mapFile), files = [mapFile];
  for (const layer of ['heightmap','biomes','surfaces']) files.push(await containedFile(directory, map.layers?.[layer]));
  const entries=await Promise.all(files.map(async f=>[f,await hashFile(f)]));
  const underground=path.join(directory,'underground.json');
  try { entries.push([await containedFile(directory,'underground.json'),await hashFile(underground)]); }
  catch(error) { if(error.code!=='ENOENT')throw error; entries.push([underground,null]); }
  return Object.fromEntries(entries);
}

export async function inspectWorld(mapFile) {
  const file = await realpath(mapFile);await assertAuthorIdle(path.dirname(file));const map = await readJson(file); mapContract(map);
  return { map: file, version: map.map_version, size: [map.width,map.depth], origin: map.origin,
    y: [map.min_y,map.min_y+map.world_height-1], layers: map.layers,
    anchors: map.anchors.map(a=>({id:a.id,template:a.template,pos:a.pos,rotation:a.rotation})),
    manifest: await manifest(file,map) };
}

export async function inspectRegion(mapFile, bounds) {
  const file = await realpath(mapFile);await assertAuthorIdle(path.dirname(file));const map = await readJson(file); mapContract(map); boundsContract(bounds,map);
  const [x,,z,X,,Z] = bounds;
  assert((X-x+1)*(Z-z+1) <= 262144, 'Region query limit is 262144 columns');
  const {heightRaw,surfaceRaw,biomeRaw} = await readCompressedRuntimeLayers(path.dirname(file),map);
  let min = Infinity,max = -Infinity,voids=0,columns=0; const biomes={},surfaces={};
  for(let zz=z;zz<=Z;zz++) for(let xx=x;xx<=X;xx++) {
    const i=xx-map.origin[0]+(zz-map.origin[1])*map.width, h=heightRaw.readInt16LE(i*2);
    if(h===-32768) voids++; else {min=Math.min(min,h);max=Math.max(max,h);} columns++;
    const b=map.biome_palette[biomeRaw[i]],s=map.surface_palette[surfaceRaw.readUInt16LE(i*2)];
    assert(b !== undefined && s !== undefined,'Layer references an unknown palette entry');
    biomes[b]=(biomes[b]??0)+1; surfaces[s]=(surfaces[s]??0)+1;
  }
  return {bounds,columns,voids,height:min===Infinity?null:[min,max],biomes,surfaces,
    anchors:map.anchors.filter(a=>inside(a.pos,bounds)),
    limitations:['Anchor list uses origins, not intersecting footprints','This is a column summary, not collision or water-depth validation']};
}

export async function beginChange({map:mapFile,job,bounds,anchorIds=[],layers=[],protectedRegions=[],maxColumns=262144,templates=defaultTemplates}) {
  const file=await realpath(mapFile), bytes=await readFile(file), map=JSON.parse(bytes.toString('utf8').replace(/^\uFEFF/,''));
  mapContract(map); boundsContract(bounds,map);
  assert(Array.isArray(anchorIds) && new Set(anchorIds).size===anchorIds.length,'Explicit unique anchorIds required');
  assert(Array.isArray(layers)&&layers.every(l=>['height','biome','surface'].includes(l))&&new Set(layers).size===layers.length,'Invalid terrain layer allowlist');
  assert(anchorIds.length>0||layers.length>0,'An anchor or terrain layer allowlist is required');
  assert(Number.isSafeInteger(maxColumns)&&maxColumns>0&&maxColumns<=262144,'Invalid column budget');
  assert(Array.isArray(protectedRegions),'Invalid protected regions');
  for(const box of protectedRegions)boundsContract(box,map);
  await assertAuthorIdle(path.dirname(file));
  const templateRoot=await realpath(templates), selected=Object.create(null);
  for(const id of anchorIds) {
    const anchor=map.anchors.find(a=>a.id===id); assert(anchor,`Unknown anchor ${id}`);
    selected[id]=await templateInfo(anchor,templateRoot);
    const box=footprint(anchor,selected[id].size);
    assert(inside(box.slice(0,3),bounds)&&inside(box.slice(3),bounds),`Original footprint outside task bounds: ${id}`);
  }
  const baseline=await manifest(file,map); assert(baseline[file]===digest(bytes),'Map changed while creating baseline');
  const record={schema:1,id:randomUUID(),map:file,templates:templateRoot,bounds,selected,baseline,
    baseText:bytes.toString('utf8'),candidate:map,operations:{},state:'draft',
    terrainScope:{bounds,layers,protected:protectedRegions,maxColumns},terrainPatch:[]};
  await mkdir(path.dirname(path.resolve(job)),{recursive:true});
  const handle=await open(job,'wx'); try{await handle.writeFile(jsonBytes(record));await handle.sync();}finally{await handle.close();}
  return {id:record.id,state:record.state,job:path.resolve(job),anchorIds};
}

async function loadJob(file) {
  const j=await readJson(file); assert(j.schema===1 && j.map && j.baseline && j.candidate,'Invalid author job'); return j;
}

export async function applyOperations(job, operations) {
  return exclusive(job,async()=>{
    const j=await loadJob(job); assert(j.state==='draft','Job is not a draft');
    j.operations=Object.assign(Object.create(null),j.operations);
    assert(Array.isArray(operations)&&operations.length>0,'Nonempty operations array required');
    let terrain=null;
    for(const op of operations) {
      assert(typeof op.key==='string'&&/^[a-zA-Z0-9_-]{1,80}$/.test(op.key),'Operation requires an idempotency key');
      const hash=digest(jsonBytes(Object.fromEntries(Object.keys(op).sort().map(key=>[key,op[key]]))));
      if(Object.hasOwn(j.operations,op.key)) {assert(j.operations[op.key]===hash,'Idempotency key reused with different parameters');continue;}
      if(op.type!=='anchor.set'){
        assert(j.terrainScope?.layers?.length,'No terrain layers authorized');
        if(!terrain){
          await assertAuthorIdle(path.dirname(j.map));await checkFiles(j,j.baseline[j.map]);
          terrain=await materializeTerrain(j);
        }
        const operation=Object.fromEntries(Object.entries(op).filter(([key])=>key!=='key'));
        const result=planTerrainOperations(j.candidate,terrain.arrays,[operation],j.terrainScope);
        const merged=new Map((j.terrainPatch??[]).map(p=>[`${p.layer}:${p.index}`,p]));
        for(const p of result.patch){
          const key=`${p.layer}:${p.index}`,original=merged.get(key)?.before??p.before;
          if(p.after===original)merged.delete(key);else merged.set(key,{...p,before:original});
        }
        applyTerrainPatch(terrain.arrays,result.patch);
        j.terrainPatch=[...merged.values()].sort((a,b)=>a.layer.localeCompare(b.layer)||a.index-b.index);
        j.terrainSummary=summarizeTerrain(j.terrainPatch,terrain.arrays,j.candidate);j.operations[op.key]=hash;continue;
      }
      assert(op.type==='anchor.set' && Object.keys(op).every(k=>['key','type','id','pos','rotation'].includes(k)), 'Unsupported operation or property');
      assert(Object.hasOwn(j.selected,op.id),'Anchor outside task allowlist');
      const anchor=j.candidate.anchors.find(a=>a.id===op.id);
      if(op.pos!==undefined) {assert(op.pos.length===3&&op.pos.every(integer),'Invalid position');anchor.pos=op.pos;}
      if(op.rotation!==undefined) {assert(rotations.includes(op.rotation),'Invalid rotation');anchor.rotation=op.rotation;}
      j.operations[op.key]=hash;
    }
    const validation=validateRecord(j); assert(validation.errors.length===0,validation.errors.join('; '));
    if(terrain)await checkFiles(j,j.baseline[j.map]);
    await replaceJson(job,jsonBytes(j)); return previewRecord(j);
  });
}

async function loadTerrain(j){
  const buffers=await readCompressedRuntimeLayers(path.dirname(j.map),baseMap(j));
  const view=(b,Type)=>{if(b.byteOffset%Type.BYTES_PER_ELEMENT)b=Buffer.from(new Uint8Array(b));return new Type(b.buffer,b.byteOffset,b.byteLength/Type.BYTES_PER_ELEMENT);};
  return {buffers,arrays:{height:view(buffers.heightRaw,Int16Array),biome:view(buffers.biomeRaw,Uint8Array),surface:view(buffers.surfaceRaw,Uint16Array)}};
}

async function materializeTerrain(j){
  const terrain=await loadTerrain(j),heightEdits=new Map((j.terrainPatch??[]).filter(p=>p.layer==='height').map(p=>[p.index,p]));
  for(const p of j.terrainPatch??[]){
    const height=terrain.arrays.height[p.index],next=heightEdits.get(p.index)?.after??height;
    assert(height!==-32768&&height>=j.bounds[1]&&height<=j.bounds[4]&&next>=j.bounds[1]&&next<=j.bounds[4],'Terrain patch outside task Y range');
    const x=p.index%j.candidate.width+j.candidate.origin[0],z=Math.floor(p.index/j.candidate.width)+j.candidate.origin[1];
    assert(!(j.terrainScope.protected??[]).some(b=>x>=b[0]&&x<=b[3]&&z>=b[2]&&z<=b[5]&&Math.max(height,next)>=b[1]&&Math.min(height,next)<=b[4]),'Protected terrain patch');
  }
  applyTerrainPatch(terrain.arrays,j.terrainPatch??[]);return terrain;
}

function summarizeTerrain(patch,arrays,map){
  let fill=0,cut=0,maxHeightDelta=0;
  for(const p of patch)if(p.layer==='height'){const d=p.after-p.before;fill+=Math.max(0,d);cut+=Math.max(0,-d);maxHeightDelta=Math.max(maxHeightDelta,Math.abs(d));}
  let maxAdjacentStep=0,maxBoundaryStep=0;
  const heights=new Set(patch.filter(p=>p.layer==='height').map(p=>p.index));
  if(arrays)for(const index of heights){
    const x=index%map.width,z=Math.floor(index/map.width);
    for(const [dx,dz] of [[1,0],[-1,0],[0,1],[0,-1]]){
      if(x+dx<0||x+dx>=map.width||z+dz<0||z+dz>=map.depth)continue;
      const neighbor=index+dx+dz*map.width;if(arrays.height[neighbor]===-32768)continue;
      const step=Math.abs(arrays.height[index]-arrays.height[neighbor]);maxAdjacentStep=Math.max(maxAdjacentStep,step);
      if(!heights.has(neighbor))maxBoundaryStep=Math.max(maxBoundaryStep,step);
    }
  }
  return {changedCells:patch.length,heightCells:heights.size,fill,cut,maxHeightDelta,maxAdjacentStep,maxBoundaryStep};
}

function previewRecord(j) {
  const original=baseMap(j),changes=[];
  for(const id of Object.keys(j.selected)) {
    const before=original.anchors.find(a=>a.id===id),after=j.candidate.anchors.find(a=>a.id===id);
    if(!same(before,after)) changes.push({id,before,after,beforeBounds:footprint(before,j.selected[id].size),afterBounds:footprint(after,j.selected[id].size)});
  }
  const changedFiles=new Set((j.terrainPatch??[]).map(p=>path.join(path.dirname(j.map),j.candidate.layers[{height:'heightmap',biome:'biomes',surface:'surfaces'}[p.layer]])));
  return {id:j.id,state:j.state,bounds:j.bounds,scope:{anchorIds:Object.keys(j.selected),...j.terrainScope},changes,untouchedLayers:Object.keys(j.baseline).filter(p=>p!==j.map&&!changedFiles.has(p)),
    terrain:j.terrainSummary??summarizeTerrain([]),samples:(j.terrainPatch??[]).filter(p=>p.layer==='height').filter((_,i,a)=>i%Math.max(1,Math.ceil(a.length/256))===0)
      .map(p=>({x:p.index%j.candidate.width+j.candidate.origin[0],z:Math.floor(p.index/j.candidate.width)+j.candidate.origin[1],before:p.before,after:p.after})),
    validation:validateRecord(j),planSvg:planSvg(j,changes)};
}

function planSvg(j, changes) {
  const [x,,z,X,,Z]=j.bounds,scale=500/Math.max(X-x+1,Z-z+1);
  const escape=s=>String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&apos;'}[c]));
  let svg=`<svg xmlns="http://www.w3.org/2000/svg" width="640" height="620" viewBox="0 0 640 620"><rect width="640" height="620" fill="white"/><g font-family="sans-serif" font-size="13"><text x="40" y="24">North ↑ (-Z) | +X → | map ${j.candidate.map_version}</text><text x="40" y="46">XZ ${x},${z} .. ${X},${Z}; Y ${j.bounds[1]}..${j.bounds[4]}</text>`;
  svg+=`<rect x="40" y="65" width="${(X-x+1)*scale}" height="${(Z-z+1)*scale}" fill="none" stroke="#888"/>`;
  const bins=new Map(),stride=Math.max(1,Math.ceil(Math.max(X-x+1,Z-z+1)/64));
  for(const p of j.terrainPatch??[]){
    const xx=p.index%j.candidate.width+j.candidate.origin[0],zz=Math.floor(p.index/j.candidate.width)+j.candidate.origin[1];
    const bx=Math.floor((xx-x)/stride)*stride,bz=Math.floor((zz-z)/stride)*stride,key=`${bx}:${bz}`;
    const color=p.layer==='height'?(p.after>p.before?'#d97706':'#2563eb'):p.layer==='biome'?'#16a34a':'#a855f7';bins.set(key,{bx,bz,color});
  }
  for(const {bx,bz,color} of bins.values())svg+=`<rect x="${40+bx*scale}" y="${65+bz*scale}" width="${Math.min(stride,X-x+1-bx)*scale}" height="${Math.min(stride,Z-z+1-bz)*scale}" fill="${color}" fill-opacity="0.55"/>`;
  for(const c of changes)for(const [box,color,label] of [[c.beforeBounds,'#2864b4','before'],[c.afterBounds,'#218348','after']]){
    svg+=`<rect x="${40+(box[0]-x)*scale}" y="${65+(box[2]-z)*scale}" width="${(box[3]-box[0]+1)*scale}" height="${(box[5]-box[2]+1)*scale}" fill="none" stroke="${color}"/><text x="${40+(box[0]-x)*scale}" y="${62+(box[2]-z)*scale}" fill="${color}">${escape(c.id)} ${label}</text>`;
  }
  return svg+'<text x="40" y="585">Change bins: orange fill / blue cut / green biome / purple surface.</text><text x="40" y="607">Plan only; terrain contact, collision and gameplay unverified.</text></g></svg>';
}

function validateRecord(j) {
  const errors=[];
  try {
    mapContract(j.candidate); boundsContract(j.bounds,j.candidate);
    const original=baseMap(j),expected=structuredClone(original);
    for(const id of Object.keys(j.selected)) {
      const next=j.candidate.anchors.find(a=>a.id===id),base=original.anchors.find(a=>a.id===id);
      assert(next&&base,`Missing anchor ${id}`);
      const allowed={...base,pos:next.pos}; if(next.rotation!==undefined)allowed.rotation=next.rotation;
      assert(same(allowed,next),`Unexpected anchor properties ${id}`);
      expected.anchors[expected.anchors.findIndex(a=>a.id===id)]=next;
      const box=footprint(next,j.selected[id].size);
      assert(inside(box.slice(0,3),j.bounds)&&inside(box.slice(3),j.bounds),`Footprint outside task bounds: ${id}`);
    }
    assert(same(expected,j.candidate),'Candidate changed fields outside the allowed anchor transforms');
    const patch=j.terrainPatch??[];
    assert(patch.length<=(j.terrainScope?.maxColumns??0)*(j.terrainScope?.layers?.length??0),'Terrain patch exceeds scope');
    assert(new Set(patch.map(p=>p.index)).size<=(j.terrainScope?.maxColumns??0),'Combined terrain columns exceed task budget');
    const seen=new Set();
    for(const p of patch){
      assert(j.terrainScope?.layers?.includes(p.layer)&&integer(p.index)&&p.index>=0&&p.index<j.candidate.width*j.candidate.depth,'Invalid terrain patch');
      const x=p.index%j.candidate.width+j.candidate.origin[0],z=Math.floor(p.index/j.candidate.width)+j.candidate.origin[1];
      assert(x>=j.bounds[0]&&x<=j.bounds[3]&&z>=j.bounds[2]&&z<=j.bounds[5],'Terrain patch outside task bounds');
      assert(!seen.has(`${p.layer}:${p.index}`),'Duplicate terrain patch entry');seen.add(`${p.layer}:${p.index}`);
      assert(integer(p.before)&&integer(p.after),'Invalid terrain patch values');
      if(p.layer==='height')assert(p.after>=j.bounds[1]&&p.after<=j.bounds[4]&&p.before>=j.candidate.min_y&&p.before<j.candidate.min_y+j.candidate.world_height,'Invalid height patch range');
      else{const palette=p.layer==='biome'?j.candidate.biome_palette:j.candidate.surface_palette;assert(p.before>=0&&p.before<palette.length&&p.after>=0&&p.after<palette.length,'Invalid palette patch index');}
    }
  } catch(error){errors.push(error.message);}
  return {errors,unverified:['Terrain contact, overlap with other structures, collision and gameplay need placement review'],
    publication:'Author checkpoint only; editor sync/datagen and game acceptance remain separate'};
}

export async function previewChange(job) {return previewRecord(await loadJob(job));}
export async function validateChange(job) {
  const j=await loadJob(job),result=validateRecord(j);
  try{await checkFiles(j,j.state==='committed'?j.publishedHash:j.baseline[j.map]);}
  catch(error){result.errors.push(error.message);}
  if(j.state==='draft'&&j.terrainPatch?.length&&!result.errors.length){try{await materializeTerrain(j);}catch(error){result.errors.push(error.message);}}
  return result;
}

async function checkFiles(j, mapHash) {
  for(const [file,hash] of Object.entries(j.baseline)) {
    let actual; try {actual=await hashFile(file);}catch(error){if(error.code!=='ENOENT')throw error;actual=null;}
    const expected=file===j.map?mapHash:j.state==='committed'&&j.publishedFiles&&Object.hasOwn(j.publishedFiles,file)?j.publishedFiles[file]:hash;
    assert(actual===expected,`Baseline conflict: ${file}`);
  }
  for(const info of Object.values(j.selected)) assert(await hashFile(info.file)===info.sha256,`Template changed: ${info.file}`);
}

// The journal is saved before publishing. Retry safely resolves a crash on either side of rename.
export async function publish(job, revert=false) {
  return exclusive(job,async()=>{
    const j=await loadJob(job);
    if(j.terrainPatch?.length)return publishTerrainJob(job,j,revert);
    return exclusive(j.map,async()=>{
      await assertAuthorIdle(path.dirname(j.map));
      const finalState=revert?'reverted':'committed',pendingState=revert?'reverting':'committing';
      if(j.state===finalState)return {id:j.id,state:j.state,replayed:true};
      assert(j.state===(revert?'committed':'draft') || j.state===pendingState,'Invalid job state for publication');
      const errors=validateRecord(j).errors; assert(!errors.length,errors.join('; '));
      const bytes=revert||same(baseMap(j),j.candidate)?Buffer.from(j.baseText):jsonBytes(j.candidate);
      const beforeHash=revert?j.publishedHash:j.baseline[j.map],afterHash=digest(bytes);
      const actual=await hashFile(j.map);
      if(j.state===pendingState && actual===afterHash) {
        await checkFiles(j,afterHash);
      } else {
        await checkFiles(j,beforeHash);
        j.state=pendingState; await replaceJson(job,jsonBytes(j));
        await replaceJson(j.map,bytes);
      }
      j.state=finalState; if(!revert)j.publishedHash=afterHash;
      j.receipt={state:finalState,map:j.map,sha256:afterHash,at:new Date().toISOString()};
      await replaceJson(job,jsonBytes(j));
      return {...j.receipt,id:j.id,next:revert?[]:['Editor source saved; sync to runtime separately','Check map/structure/farmland versions before game delivery']};
    });
  });
}

async function publishTerrainJob(job,j,revert){
  const final=revert?'reverted':'committed',pending=revert?'reverting':'committing';
  if(j.state===final)return {id:j.id,state:j.state,replayed:true};
  assert(j.state===(revert?'committed':'draft')||j.state===pending,'Invalid terrain publication state');
  const journal=path.resolve(job)+'.files.json';
  if(j.state==='draft'){
    await checkFiles(j,j.baseline[j.map]);const validation=validateRecord(j);assert(!validation.errors.length,validation.errors.join('; '));
    const terrain=await materializeTerrain(j);
    const encoded=encodeMapLayers(j.candidate,terrain.buffers);
    const names={height:j.candidate.layers.heightmap,biome:j.candidate.layers.biomes,surface:j.candidate.layers.surfaces};
    const changedLayers=new Set(j.terrainPatch.map(p=>p.layer));
    const changes=[...changedLayers].map(layer=>({path:names[layer],beforeHash:j.baseline[path.join(path.dirname(j.map),names[layer])],bytes:encoded.files[names[layer]]}));
    changes.push({path:path.basename(j.map),beforeHash:j.baseline[j.map],bytes:same(baseMap(j),j.candidate)?Buffer.from(j.baseText):jsonBytes(j.candidate)});
    const guards={...j.baseline,...Object.fromEntries(Object.values(j.selected).map(t=>[t.file,t.sha256]))};
    try{await prepareFileSet({root:path.dirname(j.map),lockFile:j.map,journal,changes,guards});}
    catch(error){
      if(error.code!=='EEXIST')throw error;const prepared=await readJson(journal);
      assert(prepared.state==='prepared'&&prepared.files.length===changes.length&&prepared.files.every((f,i)=>f.path===changes[i].path
        &&f.beforeHash===changes[i].beforeHash&&f.afterHash===digest(changes[i].bytes)),'Prepared publication differs from candidate; use a new task');
    }
  }
  if(revert&&j.state==='committed')await checkFiles(j,j.publishedHash);
  j.state=pending;await replaceJson(job,jsonBytes(j));
  const result=await executeFileSet(journal,{revert});j.state=final;j.fileJournal=journal;
  j.receipt={...result,at:new Date().toISOString()};if(!revert){j.publishedHash=await hashFile(j.map);j.publishedFiles=await manifest(j.map,j.candidate);}
  await replaceJson(job,jsonBytes(j));return {id:j.id,...j.receipt};
}

export async function recoverChange(job) {
  await clearAbandonedLock(job);
  const j=await loadJob(job);
  await clearAbandonedLock(j.map);
  if(j.terrainPatch?.length&&['committing','reverting'].includes(j.state))await recoverFileSet(path.resolve(job)+'.files.json');
  if(j.state==='committing'||j.state==='reverting')return publish(job,j.state==='reverting');
  return {id:j.id,state:j.state,validation:await validateChange(job)};
}
