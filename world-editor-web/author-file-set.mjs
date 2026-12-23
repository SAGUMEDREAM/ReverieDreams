import { copyFile, mkdir, open, readFile, realpath, rm } from 'node:fs/promises';
import path from 'node:path';
import { randomUUID } from 'node:crypto';
import { clearAbandonedLock, containedFile, digest, exclusive, hashFile, jsonBytes, readJson, replaceJson } from './author-storage.mjs';

const markerName='.author-pending.json';
const assert=(ok,message)=>{if(!ok)throw new Error(message);};

async function hashOrMissing(file){
  try{return await hashFile(file);}catch(error){if(error.code==='ENOENT')return null;throw error;}
}

async function targetPath(root,relative){
  assert(typeof relative==='string' && relative.length>0 && !path.isAbsolute(relative),'Relative target required');
  const resolved=path.resolve(root,relative),rel=path.relative(root,resolved);
  assert(rel!=='' && rel!=='..' && !rel.startsWith('..'+path.sep) && !path.isAbsolute(rel),'Target escapes root');
  assert(!path.basename(resolved).startsWith('.author-'),'Reserved author transaction target');
  await containedFile(root,path.dirname(rel));
  try{await containedFile(root,rel);}catch(error){if(error.code!=='ENOENT')throw error;}
  return resolved;
}

async function durableFile(file,bytes){
  const handle=await open(file,'wx');
  try{await handle.writeFile(bytes);await handle.sync();}finally{await handle.close();}
}

export async function assertAuthorIdle(root){
  try{const pending=await readJson(path.join(root,markerName));throw new Error(`Pending author transaction: ${pending.journal}; recover it before reading or writing this map`);}
  catch(error){if(error.code!=='ENOENT')throw error;}
}

/** Prepare durable before/after payloads; no map file is changed here. Caller supplies optimistic hashes. */
export async function prepareFileSet({root,lockFile,journal,changes,guards={},metadata={}}){
  root=await realpath(root);lockFile=path.join(await realpath(path.dirname(lockFile)),path.basename(lockFile));journal=path.resolve(journal);
  try{await containedFile(root,path.relative(root,lockFile));}catch(error){if(error.code!=='ENOENT')throw error;}
  assert(path.dirname(lockFile)===root,'Writer lock must belong to map root');
  assert(Array.isArray(changes)&&changes.length>0,'File changes required');
  assert(new Set(changes.map(c=>path.resolve(root,c.path).toLowerCase())).size===changes.length,'Duplicate transaction target');
  return exclusive(lockFile,async()=>{
    await assertAuthorIdle(root);
    const id=randomUUID(),payloads=journal+'.'+id+'.payloads';
    const record={schema:1,id,root,lockFile,payloads,state:'prepared',files:[],guards,metadata};
    await mkdir(path.dirname(journal),{recursive:true});
    await mkdir(payloads);
    try{
      for(const [file,hash] of Object.entries(guards))assert(await hashOrMissing(file)===hash,`Guard conflict: ${file}`);
      for(const [i,change] of changes.entries()){
        const target=await targetPath(root,change.path),beforeHash=await hashOrMissing(target);
        assert(beforeHash===change.beforeHash,`Baseline conflict: ${target}`);
        assert(change.bytes===null||Buffer.isBuffer(change.bytes),'Candidate payload must be a Buffer or null deletion');
        const before=path.join(payloads,`${i}.before`),after=path.join(payloads,`${i}.after`);
        if(beforeHash!==null){
          await copyFile(target,before);
          const snapshot=await open(before,'r+');try{await snapshot.sync();}finally{await snapshot.close();}
          assert(await hashFile(before)===beforeHash,'Source changed during snapshot');
        }
        if(change.bytes!==null)await durableFile(after,change.bytes);
        record.files.push({path:change.path,before:beforeHash===null?null:before,after:change.bytes===null?null:after,
          beforeHash,afterHash:change.bytes===null?null:digest(change.bytes)});
      }
      await durableFile(journal,jsonBytes(record));
    }catch(error){await rm(payloads,{recursive:true,force:true});throw error;}
    return {id,journal,state:record.state,files:record.files.map(f=>f.path)};
  });
}

async function loadRecord(journal){
  const record=await readJson(journal);
  assert(record.schema===1 && record.root && Array.isArray(record.files),'Invalid file transaction');
  // Payloads are bounded to this journal's private directory, including after recovery.
  assert(path.dirname(await realpath(record.payloads))===await realpath(path.dirname(journal)),'Invalid payload root');
  for(const f of record.files){
    for(const file of [f.before,f.after].filter(Boolean))await containedFile(record.payloads,path.relative(record.payloads,file));
  }
  return record;
}

async function markerFor(record,journal){
  const file=path.join(record.root,markerName);
  try{const marker=await readJson(file);assert(marker.id===record.id,'Another file transaction is pending');}
  catch(error){if(error.code!=='ENOENT')throw error;await durableFile(file,jsonBytes({id:record.id,journal:path.resolve(journal)}));}
  return file;
}

/** Restartable publication; readers must call assertAuthorIdle while a transaction is pending. */
export async function executeFileSet(journal,{revert=false,onProgress}={}){
  return exclusive(journal,async()=>{
    const r=await loadRecord(journal);
    return exclusive(r.lockFile,async()=>{
      const pending=revert?'reverting':'writing',complete=revert?'reverted':'committed';
      if(r.state===complete){
        try{const marker=await readJson(path.join(r.root,markerName));if(marker.id===r.id)await rm(path.join(r.root,markerName));}
        catch(error){if(error.code!=='ENOENT')throw error;}
        return {id:r.id,state:r.state,replayed:true};
      }
      assert(r.state===(revert?'committed':'prepared')||r.state===pending,'Invalid file transaction state');
      const changedTargets=new Set(await Promise.all(r.files.map(f=>targetPath(r.root,f.path))));
      for(const [file,hash] of Object.entries(r.guards??{}))if(!changedTargets.has(file))assert(await hashOrMissing(file)===hash,`Guard conflict: ${file}`);
      // Check every file and payload before the first write; do not partly overwrite a conflicting newer edit.
      for(const f of r.files){
        const actual=await hashOrMissing(await targetPath(r.root,f.path));
        const source=revert?f.afterHash:f.beforeHash,destination=revert?f.beforeHash:f.afterHash;
        assert(actual===source||(r.state===pending&&actual===destination),`Baseline conflict: ${f.path}`);
        const payload=revert?f.before:f.after;
        if(payload)assert(await hashFile(payload)===destination,`Corrupt transaction payload: ${f.path}`);
      }
      const marker=await markerFor(r,journal);
      r.state=pending;await replaceJson(journal,jsonBytes(r));
      const files=revert?[...r.files].reverse():r.files;
      for(const [index,f] of files.entries()){
        const target=await targetPath(r.root,f.path),destination=revert?f.beforeHash:f.afterHash;
        const source=revert?f.afterHash:f.beforeHash,actual=await hashOrMissing(target);
        assert(actual===source||actual===destination,`File changed during publication: ${f.path}`);
        if(actual!==destination){
          if(destination===null)await rm(target);
          else await replaceJson(target,await readFile(revert?f.before:f.after));
        }
        if(onProgress)await onProgress({index,path:f.path,total:files.length});
      }
      r.state=complete;r.finishedAt=new Date().toISOString();await replaceJson(journal,jsonBytes(r));
      await rm(marker);
      return {id:r.id,state:r.state,files:r.files.map(f=>f.path)};
    });
  });
}

export async function recoverFileSet(journal){
  await clearAbandonedLock(journal);const r=await loadRecord(journal);await clearAbandonedLock(r.lockFile);
  if(r.state==='reverting')return executeFileSet(journal,{revert:true});
  if(['prepared','writing','committed'].includes(r.state))return executeFileSet(journal);
  if(r.state==='reverted')return executeFileSet(journal,{revert:true});
  throw new Error('Unknown transaction state');
}
