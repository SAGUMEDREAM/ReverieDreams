import path from 'node:path';
import { mkdir, readdir, realpath } from 'node:fs/promises';
import { randomUUID } from 'node:crypto';
import { containedFile, readJson, exclusive } from './author-storage.mjs';
import { inspectWorld, inspectRegion, beginChange, applyOperations, previewChange, validateChange, publish, recoverChange } from './author-workflow.mjs';
import { planTransfer, runTransfer, transferDetails, hashOrMissing } from './author-transfer.mjs';

const idPattern=/^[a-zA-Z0-9_-]{1,80}$/;
export function createAuthorApi({sourceMap,runtimeMap,templates,beforeWrite=()=>{},onSaved=()=>{}}){
  const root=path.dirname(sourceMap),jobs=path.join(root,'.author-jobs'),transfers=path.join(root,'.author-transfers');
  const presence=new Map();
  function editors(){const now=Date.now();for(const [id,p] of presence)if(now-p.at>30000)presence.delete(id);return [...presence.values()];}
  async function writable(){await beforeWrite();if(editors().length)throw new Error('请先关闭或离开旧地图编辑器页面，再保存作者任务（防止覆盖浏览器内未保存的修改）');}
  async function fileFor(directory,id){
    if(!idPattern.test(id??''))throw new Error('Invalid task ID');
    const file=await containedFile(directory,`${id}.json`);
    if(directory===jobs){const j=await readJson(file);if(j.map!==await realpath(sourceMap))throw new Error('Task belongs to another author source');}
    return file;
  }
  async function listing(directory,kind){
    let entries;try{entries=await readdir(directory);}catch(e){if(e.code==='ENOENT')return [];throw e;}
    const result=[];
    for(const name of entries.filter(n=>/^[a-zA-Z0-9_-]+\.json$/.test(n))){
      try{const file=await fileFor(directory,name.slice(0,-5)),j=await readJson(file);
        result.push({id:name.slice(0,-5),state:j.state,kind,...(kind==='task'?{bounds:j.bounds}: {})});
      }catch(e){result.push({id:name.slice(0,-5),state:'unreadable',error:e.message,kind});}
    }
    return result;
  }
  return async function authorApi(method,route,body={}){
    const parts=route.split('/').filter(Boolean).slice(2); // /api/author/...
    if(parts[0]==='presence'&&method==='POST'){
      if(!idPattern.test(body.clientId??''))throw new Error('Invalid editor client ID');
      if(body.leave)presence.delete(body.clientId);else presence.set(body.clientId,{id:body.clientId,dirty:!!body.dirty,at:Date.now()});
      return {ok:true};
    }
    if(parts[0]==='status'&&method==='GET'){
      const exists=await hashOrMissing(sourceMap)!==null;
      let world=null,error=null,palettes=null;
      if(exists)try{await exclusive(sourceMap,async()=>{world=await inspectWorld(sourceMap);const map=await readJson(sourceMap);palettes={biome:map.biome_palette,surface:map.surface_palette};});}catch(e){error=e.message;}
      let runtimeVersion=null;try{runtimeVersion=(await readJson(runtimeMap)).map_version;}catch(e){if(e.code!=='ENOENT')error??=e.message;}
      return {source:sourceMap,runtime:runtimeMap,runtimeVersion,exists,world,palettes,error,editors:editors(),tasks:await listing(jobs,'task'),transfers:await listing(transfers,'transfer')};
    }
    if(parts[0]==='region'&&method==='POST')return exclusive(sourceMap,()=>inspectRegion(sourceMap,body.bounds));
    if(parts[0]==='tasks'&&parts.length===1&&method==='POST'){
      await mkdir(jobs,{recursive:true});const id=randomUUID();
      const result=await exclusive(sourceMap,()=>beginChange({map:sourceMap,job:path.join(jobs,`${id}.json`),templates,
        bounds:body.bounds,anchorIds:body.anchorIds??[],layers:body.layers??[],protectedRegions:body.protectedRegions??[],maxColumns:body.maxColumns??262144}));
      return {...result,id};
    }
    if(parts[0]==='tasks'&&parts[1]){
      const job=await fileFor(jobs,parts[1]),action=parts[2];
      if(method==='GET'&&!action)return {...await previewChange(job),id:parts[1]};
      if(method==='POST'&&action==='apply')return {...await applyOperations(job,body.operations),id:parts[1]};
      if(method==='POST'&&action==='validate')return validateChange(job);
      if(method==='POST'&&['commit','revert','recover'].includes(action)){
        await writable();const result=action==='recover'?await recoverChange(job):await publish(job,action==='revert');
        if(!result.replayed&&!result.validation&&['committed','reverted'].includes(result.state))await onSaved();return {...result,id:parts[1]};
      }
    }
    if(parts[0]==='transfers'&&parts.length===1&&method==='POST'){
      await writable();return planTransfer({direction:body.direction,sourceMap,runtimeMap,directory:transfers,mapVersion:body.mapVersion});
    }
    if(parts[0]==='transfers'&&parts[1]){
      const file=await fileFor(transfers,parts[1]);
      if(method==='GET'&&!parts[2])return transferDetails(file);
      if(method==='POST'&&['commit','revert','recover'].includes(parts[2])){
        await writable();const result=await runTransfer(file,parts[2]);if(!result.replayed)await onSaved();return {...result,id:parts[1]};
      }
    }
    throw new Error('Unknown author API operation');
  };
}
