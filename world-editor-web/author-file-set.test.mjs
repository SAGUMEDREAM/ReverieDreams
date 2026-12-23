import test from 'node:test';
import assert from 'node:assert/strict';
import { mkdtemp, writeFile, readFile, rm, readdir } from 'node:fs/promises';
import path from 'node:path';
import { tmpdir } from 'node:os';
import { prepareFileSet,executeFileSet,recoverFileSet,assertAuthorIdle } from './author-file-set.mjs';
import { digest } from './author-storage.mjs';

async function fixture(t){
  const root=await mkdtemp(path.join(process.env.REVERIE_AUTHOR_TEST_ROOT??tmpdir(),'author-file-set-'));
  t.after(()=>rm(root,{recursive:true,force:true}));
  const lockFile=path.join(root,'map.json'),journal=path.join(root,'journal.json');
  await writeFile(lockFile,'old map');await writeFile(path.join(root,'layer.bin'),'old layer');
  const changes=[{path:'layer.bin',beforeHash:digest(Buffer.from('old layer')),bytes:Buffer.from('new layer')},
    {path:'map.json',beforeHash:digest(Buffer.from('old map')),bytes:Buffer.from('new map')}];
  return {root,lockFile,journal,changes};
}

test('multi-file source checkpoint and reverse restore preserve bytes',async t=>{
  const f=await fixture(t);await prepareFileSet(f);await assertAuthorIdle(f.root);
  assert.equal((await executeFileSet(f.journal)).state,'committed');
  assert.equal(await readFile(f.lockFile,'utf8'),'new map');
  assert.equal(await readFile(path.join(f.root,'layer.bin'),'utf8'),'new layer');
  assert.equal((await executeFileSet(f.journal)).replayed,true);
  assert.equal((await executeFileSet(f.journal,{revert:true})).state,'reverted');
  assert.equal(await readFile(f.lockFile,'utf8'),'old map');
  assert.equal(await readFile(path.join(f.root,'layer.bin'),'utf8'),'old layer');
  await assertAuthorIdle(f.root);
});

for(const index of [0,1])test(`publication interrupted after file ${index} is detectable and recoverable`,async t=>{
  const f=await fixture(t);await prepareFileSet(f);
  await assert.rejects(executeFileSet(f.journal,{onProgress:p=>{if(p.index===index)throw new Error('injected interruption');}}),/interruption/);
  await assert.rejects(assertAuthorIdle(f.root),/Pending/);
  assert.equal((await recoverFileSet(f.journal)).state,'committed');
  assert.equal(await readFile(f.lockFile,'utf8'),'new map');await assertAuthorIdle(f.root);
});

test('interrupted revert resumes in reverse order and protects the pending map',async t=>{
  const f=await fixture(t);await prepareFileSet(f);await executeFileSet(f.journal);
  await assert.rejects(executeFileSet(f.journal,{revert:true,onProgress:()=>{throw new Error('stop');}}),/stop/);
  await assert.rejects(assertAuthorIdle(f.root),/Pending/);
  assert.equal((await recoverFileSet(f.journal)).state,'reverted');
  assert.equal(await readFile(f.lockFile,'utf8'),'old map');await assertAuthorIdle(f.root);
});

test('all baselines are checked before touching the first layer',async t=>{
  const f=await fixture(t);await prepareFileSet(f);await writeFile(f.lockFile,'later map');
  await assert.rejects(executeFileSet(f.journal),/conflict/);
  assert.equal(await readFile(path.join(f.root,'layer.bin'),'utf8'),'old layer');
  await assertAuthorIdle(f.root);
});

test('new runtime file can be undone; later modifications refuse undo without partial restore',async t=>{
  const f=await fixture(t);f.changes.push({path:'new.bin',beforeHash:null,bytes:Buffer.from('new')});
  await prepareFileSet(f);await executeFileSet(f.journal);
  await writeFile(f.lockFile,'later');await assert.rejects(executeFileSet(f.journal,{revert:true}),/conflict/);
  assert.equal(await readFile(path.join(f.root,'new.bin'),'utf8'),'new');
  await writeFile(f.lockFile,'new map');await executeFileSet(f.journal,{revert:true});
  assert.equal((await readdir(f.root)).includes('new.bin'),false);
});

test('corrupt candidate payload and traversal targets fail before publication',async t=>{
  const f=await fixture(t);await prepareFileSet(f);
  const record=JSON.parse(await readFile(f.journal,'utf8'));
  await writeFile(record.files[1].after,'corrupt');
  await assert.rejects(executeFileSet(f.journal),/Corrupt/);
  assert.equal(await readFile(path.join(f.root,'layer.bin'),'utf8'),'old layer');
  await assert.rejects(prepareFileSet({...f,journal:path.join(f.root,'bad.json'),changes:[{path:'../outside',beforeHash:null,bytes:Buffer.from('bad')}]}),/escapes/);
});
