import test from 'node:test';
import assert from 'node:assert/strict';
import { mkdir,mkdtemp,writeFile,rm } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import path from 'node:path';
import { execFile } from 'node:child_process';
import { promisify } from 'node:util';
import { encodeMapLayers,readCompressedRuntimeLayers } from './map-layers.mjs';
import { digest } from './author-storage.mjs';
const exec=promisify(execFile);
test('production Java decoder reads JS output: signed delta/void transitions, odd palette4 and wide surfaces',async t=>{
  const root=await mkdtemp(path.join(process.env.REVERIE_AUTHOR_TEST_ROOT??tmpdir(),'java-compat-'));t.after(()=>rm(root,{recursive:true,force:true}));
  await exec('javac',['-d',root,'common/src/main/java/cc/thonly/reverie_dreams/world/gensokyo/data/GensokyoLayerDecoder.java','world-editor-web/test-fixtures/LayerCompatibilityProbe.java']);
  for(const wide of [false,true]){
    const dir=path.join(root,wide?'wide':'compact');await mkdir(dir);
    const map={width:3,depth:3,biome_palette:Array.from({length:wide?17:16},(_,i)=>'test:b'+i),surface_palette:Array.from({length:wide?60001:16},(_,i)=>'test:s'+i)};
    const heightRaw=Buffer.alloc(18),biomeRaw=Buffer.from([0,1,2,3,4,5,6,7,wide?16:15]),surfaceRaw=Buffer.alloc(18);
    [0,-32768,32767,-32768,200,-100,20,10,1].forEach((value,i)=>heightRaw.writeInt16LE(value,i*2));
    for(let i=0;i<9;i++)surfaceRaw.writeUInt16LE(i===8?(wide?60000:15):i,i*2);
    const encoded=encodeMapLayers(map,{heightRaw,biomeRaw,surfaceRaw},{runtime:true});
    for(const [file,bytes]of Object.entries(encoded.files))await writeFile(path.join(dir,file),bytes);
    assert.deepEqual(await readCompressedRuntimeLayers(dir,encoded.map),{heightRaw,biomeRaw,surfaceRaw});
    const {stdout}=await exec('java',['-cp',root,'cc.thonly.reverie_dreams.world.gensokyo.data.LayerCompatibilityProbe',dir,encoded.map.layers.heightmap,encoded.map.layers.biomes,encoded.map.layers.surfaces,'9','3']);
    assert.deepEqual(stdout.trim().split(/\r?\n/),[heightRaw,biomeRaw,surfaceRaw].map(digest));
  }
});
