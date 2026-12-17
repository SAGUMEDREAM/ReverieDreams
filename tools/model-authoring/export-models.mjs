import fs from 'node:fs/promises';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
import sources from './sources.mjs';

const directory=path.dirname(fileURLToPath(import.meta.url));
const root=path.resolve(directory,'../..');
const port=Number(process.argv.find(arg=>arg.startsWith('--port='))?.slice(7)??9437);
const family=process.argv.find(arg=>arg.startsWith('--family='))?.slice(9);
const check=process.argv.includes('--check');
if(!Number.isInteger(port)||port<1024||port>65535) throw new Error('Invalid local Blockbench debug port');
const pages=await(await fetch(`http://127.0.0.1:${port}/json/list`)).json();
const page=pages.find(page=>page.type==='page');
if(!page) throw new Error('Blockbench editor page unavailable');
const socket=new WebSocket(page.webSocketDebuggerUrl);
await new Promise((resolve,reject)=>{socket.onopen=resolve;socket.onerror=reject;});
let nextId=0;
const pending=new Map();
socket.onmessage=event=>{
  const message=JSON.parse(event.data),request=pending.get(message.id);
  if(request){pending.delete(message.id);message.error?request.reject(message.error):request.resolve(message.result);}
};
async function evaluate(expression){
  const id=++nextId;
  const response=new Promise((resolve,reject)=>pending.set(id,{resolve,reject}));
  socket.send(JSON.stringify({id,method:'Runtime.evaluate',params:{expression,awaitPromise:true,returnByValue:true}}));
  const result=await response;
  if(result.exceptionDetails) throw new Error(JSON.stringify(result.exceptionDetails));
  return result.result.value;
}
function withinRoot(file){
  const relative=path.relative(root,file);
  if(relative.startsWith('..')||path.isAbsolute(relative)) throw new Error(`Source outside project: ${file}`);
  return file;
}
function outputPath(id){
  if(!/^[a-z0-9_.-]+:(block|item)\/[a-z0-9_./-]+$/.test(id)||id.split('/').includes('..')) throw new Error(`Invalid model ID: ${id}`);
  const [namespace,model]=id.split(':');
  return withinRoot(path.join(root,'fabric/src/main/resources',namespace,'datagen/authored_models',model+'.json'));
}
// Check the complete manifest even when exporting a single family.
const declaredSources=new Set(),declaredOutputs=new Set();
for(const source of sources){
  const file=withinRoot(path.resolve(directory,source.source));
  if(declaredSources.has(file))throw new Error(`Duplicate editor source: ${source.source}`);
  declaredSources.add(file);
  for(const id of [source.model,source.item].filter(Boolean)){
    const target=outputPath(id);
    if(declaredOutputs.has(target))throw new Error(`Two editor sources export ${id}`);
    declaredOutputs.add(target);
  }
}
function canonical(value,key=''){
  // Blockbench decimal serialization can remove binary floating-point tails.
  // This affects comparison only: an unchanged export retains its original bytes.
  if(typeof value==='number')return Math.round(value*1e12)/1e12;
  if(Array.isArray(value)) return value.map(v=>canonical(v,key));
  if(value&&typeof value==='object'){
    if(key==='display')return canonical(Object.fromEntries(Object.entries(value).map(([context,t])=>[context,{
      rotation:(t.rotation??[0,0,0]).map(v=>((v%360)+360)%360),translation:t.translation??[0,0,0],scale:t.scale??[1,1,1]
    }])));
    return Object.fromEntries(Object.entries(value).sort(([a],[b])=>a.localeCompare(b)).map(([k,v])=>[k,canonical(v,k)]));
  }
  return typeof value==='string'&&value.startsWith('block/')?'minecraft:'+value:value;
}
const ownedPaths=new Set(),changes=[];
async function emit(id,model){
  const file=outputPath(id);
  if(ownedPaths.has(file)) throw new Error(`Two editor sources export ${id}`);
  ownedPaths.add(file);
  let existing;
  try{existing=JSON.parse(await fs.readFile(file,'utf8'));}catch(error){if(error.code!=='ENOENT')throw error;}
  if(existing&&JSON.stringify(canonical(existing))===JSON.stringify(canonical(model)))return;
  changes.push(id);
  if(!check){await fs.mkdir(path.dirname(file),{recursive:true});await fs.writeFile(file,JSON.stringify(model,null,2)+'\n');}
}
try{
  const selected=sources.filter(source=>!family||source.source.startsWith(family+'/'));
  if(!selected.length) throw new Error(`No model sources for family ${family}`);
  for(const source of selected){
    const file=withinRoot(path.resolve(directory,source.source));
    const project=JSON.parse(await fs.readFile(file,'utf8'));
    const textures=[];
    for(const texture of project.textures??[]) if(texture.relative_path){
      const image=withinRoot(path.resolve(path.dirname(file),texture.relative_path));
      textures.push({id:texture.id,source:'data:image/png;base64,'+(await fs.readFile(image)).toString('base64')});
    }
    const result=await evaluate(`(async()=>{const previous=Project;newProject(Formats.java_block);const owned=Project;try{
      Codecs.project.parse(${JSON.stringify(project)},${JSON.stringify(file)});Project.java_block_version='1.21.11';Project.credit='';
      for(const image of ${JSON.stringify(textures)}){const texture=Texture.all.find(t=>t.id===image.id);if(!texture)throw Error('Missing source texture '+image.id);texture.fromDataURL(image.source);}
      await new Promise(r=>setTimeout(r,20));return Codecs.java_block.compile({raw:true,cube_name:false});
    }finally{await owned.close(true);if(previous&&ModelProject.all.includes(previous))previous.select();}})()`);
    const model=typeof result==='string'?JSON.parse(result):result;
    // These are editor metadata; geometry, UVs and all rendering fields stay intact.
    for(const key of ['format_version','credit','texture_size','groups'])delete model[key];
    const display=model.display;
    delete model.display;
    await emit(source.model,model);
    if(source.item){if(!display)throw new Error(`Missing item display in ${source.source}`);await emit(source.item,{parent:source.model,display});}
  }
  console.log(JSON.stringify({mode:check?'check':'export',modelPaths:ownedPaths.size,changed:changes}));
  if(check&&changes.length)process.exitCode=1;
}finally{socket.close();}
