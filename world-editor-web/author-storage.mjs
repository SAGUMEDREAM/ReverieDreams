import { createHash, randomUUID } from 'node:crypto';
import { createReadStream } from 'node:fs';
import { lstat, open, readFile, realpath, rename, rm } from 'node:fs/promises';
import path from 'node:path';

export const digest = bytes => createHash('sha256').update(bytes).digest('hex');
export const jsonBytes = value => Buffer.from(JSON.stringify(value, null, 2) + '\n');

export async function containedFile(directory, relative) {
  if (typeof relative !== 'string' || path.isAbsolute(relative)) throw new Error('Expected a relative resource path');
  const root = await realpath(directory), file = await realpath(path.resolve(root, relative));
  const rel = path.relative(root, file);
  if (rel.startsWith('..') || path.isAbsolute(rel)) throw new Error('Resource escapes map directory');
  return file;
}

export async function hashFile(file) {
  const hash = createHash('sha256');
  for await (const chunk of createReadStream(file)) hash.update(chunk);
  return hash.digest('hex');
}

// JSON publication must never fall back to deleting or overwriting the live file in place.
export async function replaceJson(file, bytes) {
  const temp = `${file}.${randomUUID()}.tmp`;
  try {
    const handle = await open(temp, 'wx');
    try { await handle.writeFile(bytes); await handle.sync(); }
    finally { await handle.close(); }
    await rename(temp, file);
  }
  finally { await rm(temp, { force: true }); }
}

export async function exclusive(file, action) {
  const lock = `${file}.author-lock`;
  const handle = await open(lock, 'wx').catch(error => {
    if (error.code === 'EEXIST') throw new Error(`Busy or interrupted writer: ${lock}; inspect before removing this lock`);
    throw error;
  });
  try {
    await handle.writeFile(JSON.stringify({ kind:'reverie.author-lock.v1',pid: process.pid, started: new Date().toISOString() }));
    return await action();
  } finally { await handle.close(); await rm(lock); }
}

export async function clearAbandonedLock(file) {
  const lock=`${file}.author-lock`;
  let bytes;
  try {assertRegular(await lstat(lock));bytes=await readFile(lock);}
  catch(error){if(error.code==='ENOENT')return false;throw error;}
  const owner=JSON.parse(bytes.toString('utf8'));
  if(owner.kind!=='reverie.author-lock.v1'||!Number.isSafeInteger(owner.pid)||owner.pid<=0)
    throw new Error(`Unrecognized lock; left intact: ${lock}`);
  try {process.kill(owner.pid,0);}
  catch(error){
    if(error.code!=='ESRCH')throw new Error(`Cannot establish lock owner's exit: ${lock}`);
    if(!(await readFile(lock)).equals(bytes))throw new Error(`Lock changed during recovery: ${lock}`);
    await rm(lock);return true;
  }
  throw new Error(`Lock owner is still running: ${owner.pid}`);
}

function assertRegular(stat) {if(!stat.isFile()||stat.isSymbolicLink())throw new Error('Refusing non-regular author lock');}

export async function readJson(file) {
  return JSON.parse((await readFile(file, 'utf8')).replace(/^\uFEFF/, ''));
}
