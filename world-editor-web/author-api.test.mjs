import test from 'node:test';
import assert from 'node:assert/strict';
import { mkdir, mkdtemp, writeFile, readFile, rm, utimes } from 'node:fs/promises';
import path from 'node:path';
import { tmpdir } from 'node:os';
import { spawn } from 'node:child_process';
import { once } from 'node:events';
import { createInterface } from 'node:readline';
import { createAuthorApi } from './author-api.mjs';
import { encodeMapLayers, readCompressedRuntimeLayers } from './map-layers.mjs';
import { jsonBytes, readJson } from './author-storage.mjs';

async function fixture(t){
  const root=await mkdtemp(path.join(process.env.REVERIE_AUTHOR_TEST_ROOT??tmpdir(),'author-api-')),disposers=[];t.after(async()=>{for(const dispose of disposers.reverse())await dispose();await rm(root,{recursive:true,force:true});});
  const sourceMap=path.join(root,'source/map.json'),runtimeMap=path.join(root,'runtime/map.json'),templates=path.join(root,'templates');
  await mkdir(path.dirname(runtimeMap),{recursive:true});await mkdir(templates);
  const map={format_version:1,id:'test:gensokyo',spawn:{pos:[105,21,205]},map_version:7,width:16,depth:16,origin:[100,200],min_y:0,world_height:128,sea_level:20,
    biome_palette:['minecraft:forest','minecraft:plains'],surface_palette:['minecraft:grass_block','minecraft:stone'],anchors:[],
    layers:{heightmap:'heightmap.bin',biomes:'biomes.bin',surfaces:'surfaces.bin'},surface_bits:16};
  const heightRaw=Buffer.alloc(512);for(let i=0;i<256;i++)heightRaw.writeInt16LE(10,i*2);
  const encoded=encodeMapLayers(map,{heightRaw,biomeRaw:Buffer.alloc(256),surfaceRaw:Buffer.alloc(512)},{runtime:true});
  await writeFile(runtimeMap,jsonBytes(encoded.map));for(const [name,bytes]of Object.entries(encoded.files))await writeFile(path.join(root,'runtime',name),bytes);
  const options={sourceMap,runtimeMap,templates},api=createAuthorApi(options);
  return {root,sourceMap,runtimeMap,templates,options,api,disposers};
}
const request={bounds:[100,0,200,115,127,215],layers:['height','biome','surface']};
const operations=[{key:'height',type:'height.set',region:[101,201,102,202],value:12},
  {key:'biome',type:'biome.paint',region:[101,201,102,202],value:'minecraft:plains'},
  {key:'surface',type:'surface.paint',region:[101,201,102,202],value:'minecraft:stone'}];
async function importSource(f){const plan=await f.api('POST','/api/author/transfers',{direction:'import'});await f.api('POST',`/api/author/transfers/${plan.id}/commit`,{});return plan;}

test('isolated full workflow: import, three-layer task, restart, publish, resource sync, byte-exact undo',async t=>{
  const f=await fixture(t),runtimeBefore=await readFile(f.runtimeMap);assert.equal((await f.api('GET','/api/author/status')).exists,false);
  await importSource(f);const before=await readFile(f.sourceMap),task=await f.api('POST','/api/author/tasks',request);
  await f.api('POST',`/api/author/tasks/${task.id}/apply`,{operations});assert.deepEqual(await readFile(f.sourceMap),before);
  const restart=createAuthorApi(f.options),preview=await restart('GET',`/api/author/tasks/${task.id}`);
  assert.equal(preview.terrain.changedCells,12);assert.equal(preview.terrain.maxBoundaryStep,2);assert.equal(preview.samples.length,4);assert.match(preview.planSvg,/fill-opacity/);
  assert.deepEqual((await restart('POST',`/api/author/tasks/${task.id}/validate`,{})).errors,[]);
  await restart('POST',`/api/author/tasks/${task.id}/commit`,{});
  const actual=await readCompressedRuntimeLayers(path.dirname(f.sourceMap),await readJson(f.sourceMap));assert.equal(actual.heightRaw.readInt16LE(17*2),12);assert.equal(actual.biomeRaw[17],1);assert.equal(actual.surfaceRaw.readUInt16LE(17*2),1);
  await assert.rejects(restart('POST','/api/author/transfers',{direction:'sync',mapVersion:7}),/mapVersion/);
  const sync=await restart('POST','/api/author/transfers',{direction:'sync',mapVersion:8});assert.deepEqual(await readFile(f.runtimeMap),runtimeBefore);
  await restart('POST',`/api/author/transfers/${sync.id}/commit`,{});assert.equal((await readJson(f.runtimeMap)).map_version,8);
  await restart('POST',`/api/author/transfers/${sync.id}/revert`,{});assert.deepEqual(await readFile(f.runtimeMap),runtimeBefore);
  await restart('POST',`/api/author/tasks/${task.id}/revert`,{});assert.deepEqual(await readFile(f.sourceMap),before);
});
test('legacy editor presence blocks publication and releases explicitly; target conflicts retain later data',async t=>{
  const f=await fixture(t);await importSource(f);const job=await f.api('POST','/api/author/tasks',request);
  await f.api('POST',`/api/author/tasks/${job.id}/apply`,{operations});
  await f.api('POST','/api/author/presence',{clientId:'browser-1'});
  await assert.rejects(f.api('POST',`/api/author/tasks/${job.id}/commit`,{}),/旧地图编辑器/);
  await f.api('POST','/api/author/presence',{clientId:'browser-1',leave:true});await f.api('POST',`/api/author/tasks/${job.id}/commit`,{});
  const plan=await f.api('POST','/api/author/transfers',{direction:'sync',mapVersion:8});
  const changed=await readJson(f.runtimeMap);changed.sea_level=21;await writeFile(f.runtimeMap,jsonBytes(changed));
  await assert.rejects(f.api('POST',`/api/author/transfers/${plan.id}/commit`,{}),/conflict/);assert.equal((await readJson(f.runtimeMap)).sea_level,21);
  await assert.rejects(f.api('GET','/api/author/tasks/..'),/Invalid task/);
});
test('an initial import can be reversed to an absent author map',async t=>{
  const f=await fixture(t),plan=await importSource(f);await f.api('POST',`/api/author/transfers/${plan.id}/revert`,{});
  assert.equal((await f.api('GET','/api/author/status')).exists,false);
});
async function startServer(t,f,extra={}){
  const child=spawn(process.execPath,['world-editor-web/server.mjs'],{env:{...process.env,PORT:'0',HOST:'127.0.0.1',GENSOYO_EDITOR_SOURCE:f.sourceMap,GENSOYO_EDITOR_RUNTIME:f.runtimeMap,...extra},stdio:['ignore','pipe','pipe']});
  const exited=once(child,'exit');let stderr='';child.stderr.on('data',b=>stderr+=b);
  const stop=async()=>{if(child.exitCode===null&&child.signalCode===null)child.kill();await exited;};f.disposers.push(stop);f.stopServer=stop;
  return new Promise((resolve,reject)=>{let output='';const timer=setTimeout(()=>reject(new Error('Server startup timeout '+stderr)),15000);child.stdout.on('data',bytes=>{output+=bytes;const match=/http:\/\/127\.0\.0\.1:(\d+)/.exec(output);if(match){clearTimeout(timer);resolve(`http://127.0.0.1:${match[1]}`);}});child.once('exit',()=>{clearTimeout(timer);reject(new Error('Server exited '+stderr));});});
}
test('real HTTP server serves workbench, imports only by reviewed plan, enforces origin and shared map lock',async t=>{
  const f=await fixture(t),base=await startServer(t,f);
  const call=async(route,body)=>{const r=await fetch(base+'/api/author/'+route,body?{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify(body)}:{});const j=await r.json();assert.equal(r.status,200,prettyError(j));return j.result;};
  assert.match(await(await fetch(base+'/author.html')).text(),/作者工作台/);
  assert.match((await fetch(base+'/terrain-operations.mjs')).headers.get('content-type'),/javascript/);
  const plan=await call('transfers',{direction:'import'});await call(`transfers/${plan.id}/commit`,{});
  await fetch(base+'/api/layers/heightmap/overview?factor=2');await fetch(base+'/api/layers/heightmap');
  const future=new Date(Date.now()+60000);
  for(const suffix of ['.gz','.overview2.bin'])await utimes(path.join(path.dirname(f.sourceMap),'heightmap.bin'+suffix),future,future);
  const task=await call('tasks',request);await call(`tasks/${task.id}/apply`,{operations});await call(`tasks/${task.id}/commit`,{});
  assert.equal(Buffer.from(await(await fetch(base+'/api/layers/heightmap/overview?factor=2')).arrayBuffer()).readInt16LE(9*2),12);
  assert.equal(Buffer.from(await(await fetch(base+'/api/layers/heightmap')).arrayBuffer()).readInt16LE(17*2),12);
  assert.equal((await(await fetch(base+'/api/map')).json()).revision,2);
  assert.equal((await fetch(base+'/api/author/tasks',{method:'POST',headers:{origin:'https://example.invalid','content-type':'application/json'},body:JSON.stringify(request)})).status,403);
  await writeFile(f.sourceMap+'.author-lock','external CLI lock');t.after(()=>rm(f.sourceMap+'.author-lock',{force:true}));
  assert.equal((await fetch(base+'/api/map')).status,500);
  await rm(f.sourceMap+'.author-lock');await f.stopServer();
  const heightFile=path.join(path.dirname(f.sourceMap),'heightmap.bin'),height=await readFile(heightFile);height.writeInt16LE(13,17*2);await writeFile(heightFile,height);
  const restarted=await startServer(t,f);assert.equal((await(await fetch(restarted+'/api/map')).json()).revision,3);
});
function prettyError(j){return JSON.stringify(j);}

test('MCP stdio negotiates lifecycle and calls the same live HTTP author workflow',async t=>{
  const f=await fixture(t),base=await startServer(t,f);
  const child=spawn(process.execPath,['world-editor-web/author-mcp.mjs'],{env:{...process.env,GENSOYO_AUTHOR_URL:base},stdio:['pipe','pipe','pipe'],windowsHide:true});
  const exited=once(child,'exit');f.disposers.push(async()=>{child.stdin.end();if(child.exitCode===null)child.kill();await exited;});
  const pending=new Map();let seq=0;
  createInterface({input:child.stdout}).on('line',line=>{const m=JSON.parse(line);pending.get(m.id)?.(m);pending.delete(m.id);});
  const rpc=(method,params)=>new Promise((resolve,reject)=>{const id=++seq;const timer=setTimeout(()=>reject(new Error('MCP response timeout')),10000);pending.set(id,m=>{clearTimeout(timer);resolve(m);});child.stdin.write(JSON.stringify({jsonrpc:'2.0',id,method,params})+'\n');});
  assert.equal((await rpc('tools/list')).error.code,-32002);
  assert.equal((await rpc('initialize',{protocolVersion:'2025-06-18',capabilities:{},clientInfo:{name:'regression',version:'1'}})).result.protocolVersion,'2025-06-18');
  child.stdin.write(JSON.stringify({jsonrpc:'2.0',method:'notifications/initialized'})+'\n');
  const tools=(await rpc('tools/list')).result.tools;assert.equal(tools.length,14);
  const call=async(name,args={})=>{const m=await rpc('tools/call',{name,arguments:args});assert.equal(m.result?.isError,false,JSON.stringify(m));return m.result.structuredContent;};
  assert.equal((await call('world_status')).exists,false);
  const transfer=await call('transfer_plan',{direction:'import'});await call('transfer_commit',{id:transfer.id});
  const job=await call('task_create',request);await call('task_apply',{id:job.id,operations});
  assert.equal((await call('task_preview',{id:job.id})).terrain.changedCells,12);
  assert.equal((await call('task_commit',{id:job.id})).id,job.id);
  assert.equal((await call('task_revert',{id:job.id})).state,'reverted');
  assert.equal((await rpc('tools/call',{name:'task_apply',arguments:{id:job.id,operations:[{}]}})).error.code,-32602);
  assert.equal((await rpc('tools/call',{name:'task_preview',arguments:{id:'missing'}})).result.isError,true);
});

test('room viewer can query/validate but cannot create or publish author changes',async t=>{
  const f=await fixture(t);await importSource(f);const base=await startServer(t,f,{GENSOYO_EDITOR_PASSWORD:'test-editor',GENSOYO_EDITOR_VIEWER_PASSWORD:'test-viewer'});
  assert.equal((await fetch(base+'/api/author/status')).status,401);
  const login=await fetch(base+'/api/auth/login',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({role:'viewer',password:'test-viewer'})});
  const cookie=login.headers.get('set-cookie').split(';')[0];
  const query=await fetch(base+'/api/author/region',{method:'POST',headers:{'content-type':'application/json',cookie},body:JSON.stringify({bounds:request.bounds})});assert.equal(query.status,200);
  const create=await fetch(base+'/api/author/tasks',{method:'POST',headers:{'content-type':'application/json',cookie},body:JSON.stringify(request)});assert.equal(create.status,403);
});
