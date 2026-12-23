import test from 'node:test';
import assert from 'node:assert/strict';
import { mkdtemp, mkdir, readFile, writeFile, rm, readdir } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import path from 'node:path';
import { execFile } from 'node:child_process';
import { promisify } from 'node:util';
import { gzipSync } from 'node:zlib';
import { beginChange, applyOperations, previewChange, inspectWorld, inspectRegion, publish, validateChange, recoverChange } from './author-workflow.mjs';
import { readCompressedRuntimeLayers, encodeMapLayers } from './map-layers.mjs';
import { digest, jsonBytes, readJson, replaceJson, exclusive } from './author-storage.mjs';

const exec=promisify(execFile);
// Vanilla compound containing size:[3,2,4], empty palette/blocks are sufficient for the size reader.
const template=Buffer.from('0a000009000473697a65030000000300000003000000020000000400','hex');
async function fixture(t) {
  const dir=await mkdtemp(path.join(process.env.REVERIE_AUTHOR_TEST_ROOT??tmpdir(),'author-workflow-'));
  t.after(()=>rm(dir,{recursive:true,force:true}));
  const templates=path.join(dir,'templates');await mkdir(path.join(templates,'test/structure'),{recursive:true});
  await writeFile(path.join(templates,'test/structure/house.nbt'),gzipSync(template));
  const map=path.join(dir,'map.json'),job=path.join(dir,'job.json');
  const data={format_version:1,map_version:7,width:32,depth:32,origin:[100,200],min_y:0,world_height:128,sea_level:20,
    biome_palette:['test:forest'],surface_palette:['minecraft:grass_block'],
    layers:{heightmap:'heightmap.bin',biomes:'biomes.bin',surfaces:'surfaces.bin'},
    anchors:[{id:'test:home',type:'template',template:'test:house',pos:[110,10,210],rotation:'NONE',mirror:'NONE',scale:1,custom:'preserve'},
      {id:'test:other',type:'tree',pos:[125,10,225]}]};
  await writeFile(map,jsonBytes(data));await writeFile(path.join(dir,'heightmap.bin'),Buffer.alloc(32*32*2,0));
  await writeFile(path.join(dir,'biomes.bin'),Buffer.alloc(32*32));await writeFile(path.join(dir,'surfaces.bin'),Buffer.alloc(32*32*2));
  const request={map,job,templates,bounds:[100,0,200,131,127,231],anchorIds:['test:home']};
  return {dir,map,job,data,request};
}
const move={key:'move-1',type:'anchor.set',id:'test:home',pos:[116,12,216],rotation:'CLOCKWISE_90'};

test('checkpoint survives CLI restarts, rotation preserves metadata, commit and revert are byte exact',async t=>{
  const f=await fixture(t),before=await readFile(f.map);
  await beginChange(f.request);await applyOperations(f.job,[move]);
  const again=await applyOperations(f.job,[move]);assert.equal(again.changes.length,1);
  await applyOperations(f.job,[Object.fromEntries(Object.entries(move).reverse())]);
  assert.deepEqual(again.changes[0].afterBounds,[113,12,216,116,13,218]);
  assert.equal(again.changes[0].after.custom,'preserve');assert.match(again.planSvg,/North/);
  const {stdout}=await exec(process.execPath,['world-editor-web/author-cli.mjs','preview',f.job]);
  assert.equal(JSON.parse(stdout).result.changes[0].after.pos[0],116);
  const result=await publish(f.job);assert.equal(result.state,'committed');
  assert.deepEqual((await readJson(f.map)).anchors[1],f.data.anchors[1]);
  assert.equal((await publish(f.job)).replayed,true);
  await publish(f.job,true);assert.deepEqual(await readFile(f.map),before);
  assert.equal((await publish(f.job,true)).replayed,true);
});

test('operation batch is atomic; key conflicts, unknown fields and footprint overflow are rejected',async t=>{
  const f=await fixture(t);await beginChange(f.request);const original=await readFile(f.job);
  await assert.rejects(applyOperations(f.job,[move,{...move,key:'bad',id:'test:other'}]),/allowlist/);
  assert.deepEqual(await readFile(f.job),original);
  await assert.rejects(applyOperations(f.job,[{...move,pos:[131,10,231]}]),/Footprint/);
  await assert.rejects(applyOperations(f.job,[{...move,scale:2}]),/Unsupported/);
  await applyOperations(f.job,[{...move,key:'__proto__'}]);
  await assert.rejects(applyOperations(f.job,[{...move,key:'__proto__',pos:[117,12,216]}]),/Idempotency/);
});

for(const which of ['map','layer','template','new-underground'])test(`publication rejects concurrent ${which} modification`,async t=>{
  const f=await fixture(t);await beginChange(f.request);await applyOperations(f.job,[move]);
  const target=which==='map'?f.map:which==='layer'?path.join(f.dir,'heightmap.bin'):
    which==='template'?path.join(f.request.templates,'test/structure/house.nbt'):path.join(f.dir,'underground.json');
  await writeFile(target,'changed');const before=await readFile(f.map);
  await assert.rejects(publish(f.job),/conflict|Template changed/);assert.deepEqual(await readFile(f.map),before);
});

test('revert preserves later author changes by refusing a stale receipt',async t=>{
  const f=await fixture(t);await beginChange(f.request);await applyOperations(f.job,[move]);await publish(f.job);
  const later=await readJson(f.map);later.sea_level=22;await writeFile(f.map,jsonBytes(later));
  await assert.rejects(publish(f.job,true),/conflict/);assert.equal((await readJson(f.map)).sea_level,22);
});

for(const afterRename of [false,true])test(`interrupted commit recovery (${afterRename?'after':'before'} map rename)`,async t=>{
  const f=await fixture(t);await beginChange(f.request);await applyOperations(f.job,[move]);
  const j=await readJson(f.job);j.state='committing';await writeFile(f.job,jsonBytes(j));
  if(afterRename)await writeFile(f.map,jsonBytes(j.candidate));
  assert.equal((await publish(f.job)).state,'committed');
  assert.equal((await readJson(f.map)).anchors[0].pos[0],116);
});

test('read-only inventory and bounded region queries use world origin and validate palette references',async t=>{
  const f=await fixture(t),before=await readFile(f.map);assert.equal((await inspectWorld(f.map)).version,7);
  const r=await inspectRegion(f.map,[110,0,210,111,127,211]);assert.equal(r.columns,4);assert.deepEqual(r.height,[0,0]);
  assert.equal(r.biomes['test:forest'],4);assert.equal(r.anchors.length,1);
  await assert.rejects(inspectRegion(f.map,[0,0,0,1,10,1]),/outside/);
  await writeFile(path.join(f.dir,'biomes.bin'),Buffer.alloc(1024,1));
  await assert.rejects(inspectRegion(f.map,[110,0,210,111,127,211]),/palette/);
  assert.deepEqual(await readFile(f.map),before);
});

test('shared decoder supports delta heights, palette nibble ordering and unsigned 16-bit surfaces',async t=>{
  const f=await fixture(t),map={...f.data,width:2,depth:2,layers:{heightmap:'heightmap.delta.gz',biomes:'biomes.pal4.gz',surfaces:'surfaces.bin.gz'}};
  const delta=Buffer.alloc(8);[10,12,3,-2].forEach((n,i)=>delta.writeInt16LE(n,2*i));
  const surfaces=Buffer.alloc(8);[0,300,400,500].forEach((n,i)=>surfaces.writeUInt16LE(n,2*i));
  await writeFile(path.join(f.dir,map.layers.heightmap),gzipSync(delta));
  await writeFile(path.join(f.dir,map.layers.biomes),gzipSync(Buffer.from([0x12,0x34])));
  await writeFile(path.join(f.dir,map.layers.surfaces),gzipSync(surfaces));
  const layers=await readCompressedRuntimeLayers(f.dir,map);
  assert.deepEqual([0,1,2,3].map(i=>layers.heightRaw.readInt16LE(i*2)),[10,12,13,10]);
  assert.deepEqual([...layers.biomeRaw],[1,2,3,4]);assert.equal(layers.surfaceRaw.readUInt16LE(2),300);
  map.layers.heightmap='../escape';await assert.rejects(readCompressedRuntimeLayers(f.dir,map));
});

test('exclusive writers refuse contention; failed rename never deletes the previous destination',async t=>{
  const f=await fixture(t);
  await exclusive(f.map,async()=>assert.rejects(exclusive(f.map,async()=>{}),/Busy/));
  const target=path.join(f.dir,'directory');await mkdir(target);
  await assert.rejects(replaceJson(target,Buffer.from('candidate')));
  assert.deepEqual(await readdir(target),[]);
  assert.equal((await readdir(f.dir)).some(n=>n.endsWith('.tmp')),false);
});

test('BOM input and no-op publication preserve bytes; validation detects changes before commit',async t=>{
  const f=await fixture(t),before=Buffer.concat([Buffer.from([0xef,0xbb,0xbf]),await readFile(f.map)]);
  await writeFile(f.map,before);await beginChange(f.request);
  assert.equal((await previewChange(f.job)).changes.length,0);
  await publish(f.job);assert.deepEqual(await readFile(f.map),before);
  const map=await readJson(f.map);map.sea_level=23;await writeFile(f.map,jsonBytes(map));
  assert.match((await validateChange(f.job)).errors[0],/conflict/);
});

for(const afterRename of [false,true])test(`interrupted revert recovery (${afterRename?'after':'before'} map rename)`,async t=>{
  const f=await fixture(t);await beginChange(f.request);await applyOperations(f.job,[move]);await publish(f.job);
  const j=await readJson(f.job);j.state='reverting';await writeFile(f.job,jsonBytes(j));
  if(afterRename)await writeFile(f.map,j.baseText);
  assert.equal((await publish(f.job,true)).state,'reverted');
  assert.equal(digest(await readFile(f.map)),j.baseline[j.map]);
});

test('recover clears locks left by an exited child and finishes the persisted commit journal',async t=>{
  const f=await fixture(t);await beginChange(f.request);await applyOperations(f.job,[move]);
  const j=await readJson(f.job);j.state='committing';await writeFile(f.job,jsonBytes(j));
  const module=new URL('./author-storage.mjs',import.meta.url).href;
  await exec(process.execPath,['--input-type=module','-e',
    `import {exclusive} from ${JSON.stringify(module)};await exclusive(process.argv[1],()=>exclusive(process.argv[2],async()=>{process.exit(0)}));`,f.job,f.map]);
  await assert.rejects(publish(f.job),/Busy/);
  assert.equal((await recoverChange(f.job)).state,'committed');
  assert.equal((await readJson(f.map)).anchors[0].pos[0],116);
});

test('recover never removes a live writer or an unrecognized lock',async t=>{
  const f=await fixture(t);await beginChange(f.request);
  await exclusive(f.job,async()=>assert.rejects(recoverChange(f.job),/still running/));
  await writeFile(f.job+'.author-lock',JSON.stringify({pid:123}));
  await assert.rejects(recoverChange(f.job),/Unrecognized/);
  assert.equal((await readJson(f.job+'.author-lock')).pid,123);
});

test('runtime candidate encoding round trips real shared formats without writing the author source',async t=>{
  const f=await fixture(t),map={...f.data,width:3,depth:3},heightRaw=Buffer.alloc(18),surfaceRaw=Buffer.alloc(18),biomeRaw=Buffer.alloc(9);
  [10,12,14,13,14,15,12,16,20].forEach((v,i)=>heightRaw.writeInt16LE(v,i*2));
  for(let i=0;i<9;i++){surfaceRaw.writeUInt16LE(i%2,i*2);biomeRaw[i]=i%2;}
  const encoded=encodeMapLayers(map,{heightRaw,surfaceRaw,biomeRaw},{runtime:true}),target=path.join(f.dir,'candidate');
  await mkdir(target);for(const [name,bytes] of Object.entries(encoded.files))await writeFile(path.join(target,name),bytes);
  const decoded=await readCompressedRuntimeLayers(target,encoded.map);
  assert.deepEqual(decoded,{heightRaw,surfaceRaw,biomeRaw});
  assert.equal(encoded.map.surface_bits,16);assert.equal((await readJson(f.map)).width,32);
});

test('candidate encoding rejects ambiguous filenames and preserves signed-short delta wrapping',()=>{
  const map={width:1,depth:2,layers:{heightmap:'heightmap.delta.gz',biomes:'b.bin',surfaces:'s.bin'},biome_palette:['x'],surface_palette:['x']};
  const layers={heightRaw:Buffer.alloc(4),surfaceRaw:Buffer.alloc(4),biomeRaw:Buffer.alloc(2)};
  layers.heightRaw.writeInt16LE(-32768,0);layers.heightRaw.writeInt16LE(100,2);
  assert.doesNotThrow(()=>encodeMapLayers(map,layers));
  assert.throws(()=>encodeMapLayers({...map,layers:{heightmap:'same',biomes:'same',surfaces:'other'}},layers),/Duplicate/);
});

test('terrain author task plans by ID, commits multiple layers, validates committed state and restores exact bytes',async t=>{
  const f=await fixture(t),heightFile=path.join(f.dir,'heightmap.bin'),biomeFile=path.join(f.dir,'biomes.bin');
  const [oldMap,oldHeight,oldBiome]=await Promise.all([readFile(f.map),readFile(heightFile),readFile(biomeFile)]);
  await beginChange({...f.request,anchorIds:[],layers:['height','biome']});
  const ops=[{key:'grade',type:'height.set',region:[110,210,111,211],value:12},
    {key:'paint',type:'biome.paint',region:[110,210,110,210],value:'test:forest'}];
  const preview=await applyOperations(f.job,ops);assert.equal(preview.terrain.changedCells,4);
  assert.equal(preview.untouchedLayers.includes(heightFile),false);assert.deepEqual(await readFile(heightFile),oldHeight);
  await applyOperations(f.job,ops);await publish(f.job);
  const height=await readFile(heightFile);assert.equal(height.readInt16LE((10+10*32)*2),12);
  assert.equal(height.readInt16LE(0),0);assert.deepEqual(await readFile(f.map),oldMap);
  assert.equal((await validateChange(f.job)).errors.length,0);
  await publish(f.job,true);assert.deepEqual(await readFile(heightFile),oldHeight);assert.deepEqual(await readFile(biomeFile),oldBiome);
});

test('terrain candidate batch rejects protected and manually corrupted patches before disk writes',async t=>{
  const f=await fixture(t),file=path.join(f.dir,'heightmap.bin'),before=await readFile(file);
  await beginChange({...f.request,anchorIds:[],layers:['height'],protectedRegions:[[110,0,210,110,20,210]]});
  await assert.rejects(applyOperations(f.job,[{key:'blocked',type:'height.set',region:[110,210,110,210],value:10}]),/Protected/);
  assert.equal((await readJson(f.job)).terrainPatch.length,0);
  const j=await readJson(f.job);j.terrainPatch=[{layer:'height',index:10+10*32,before:0,after:10}];await writeFile(f.job,jsonBytes(j));
  await assert.rejects(publish(f.job),/Protected/);assert.deepEqual(await readFile(file),before);
});
