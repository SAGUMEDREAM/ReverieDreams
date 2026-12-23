import test from 'node:test';
import assert from 'node:assert/strict';
import {planTerrainOperations,applyTerrainPatch} from './public/terrain-operations.mjs';

function fixture(){
  return {map:{width:5,depth:5,origin:[100,200],min_y:0,world_height:128,
    biome_palette:['test:forest','test:river'],surface_palette:['minecraft:grass_block','minecraft:stone']},
    layers:{height:new Int16Array(25).fill(10),biome:new Uint8Array(25),surface:new Uint16Array(25)},
    scope:{bounds:[100,0,200,104,127,204],layers:['height','biome','surface']}};
}

test('one pure operation plan supports world coordinates, mixed layers, undo, and exact volume accounting',()=>{
  const {map,layers,scope}=fixture(),before=structuredClone(layers);
  const result=planTerrainOperations(map,layers,[
    {type:'height.set',region:[101,201,103,203],value:12},
    {type:'height.offset',region:[102,202,102,202],delta:-5},
    {type:'biome.paint',region:[100,200,101,200],value:'test:river'},
    {type:'surface.paint',region:[104,204,104,204],value:'minecraft:stone'}],scope);
  assert.deepEqual(layers,before);assert.deepEqual(result.summary,{changedCells:12,heightCells:9,fill:16,cut:3,maxHeightDelta:3,maxAdjacentStep:5,maxBoundaryStep:2});
  applyTerrainPatch(layers,result.patch);assert.equal(layers.height[12],7);assert.equal(layers.height[0],10);
  assert.equal(layers.biome[0],1);assert.equal(layers.surface[24],1);
  applyTerrainPatch(layers,result.patch,{reverse:true});assert.deepEqual(layers,before);
});

test('smoothing uses stable neighboring samples, preserves voids and is deterministic',()=>{
  const {map,layers,scope}=fixture();layers.height[12]=100;layers.height[0]=-32768;
  const op={type:'height.smooth',region:[100,200,104,204],iterations:2,blend:1};
  const a=planTerrainOperations(map,layers,[op],scope),b=planTerrainOperations(map,layers,[op],scope);
  assert.deepEqual(a,b);assert.equal(layers.height[12],100);assert.equal(a.patch.some(p=>p.index===0),false);
  applyTerrainPatch(layers,a.patch);assert.equal(layers.height[0],-32768);assert.ok(layers.height[12]<100);
});

test('column budget counts the union across different terrain layers',()=>{
  const {map,layers,scope}=fixture();
  assert.throws(()=>planTerrainOperations(map,layers,[
    {type:'height.offset',region:[100,200,101,200],delta:1},
    {type:'biome.paint',region:[102,200,103,200],value:'test:river'},
  ],{...scope,maxColumns:2}),/Combined columns/);
  assert.equal(layers.height[0],10);assert.equal(layers.biome[2],0);
});

test('protected columns, vertical crossings, unauthorized layers and bounds reject the whole candidate',()=>{
  const {map,layers,scope}=fixture(),original=structuredClone(layers);
  const op={type:'height.set',region:[102,202,102,202],value:50};
  assert.throws(()=>planTerrainOperations(map,layers,[op],{...scope,protected:[[102,20,202,102,30,202]]}),/Protected/);
  assert.throws(()=>planTerrainOperations(map,layers,[op],{...scope,layers:['surface']}),/unauthorized/);
  assert.throws(()=>planTerrainOperations(map,layers,[op],{...scope,bounds:[100,0,200,104,20,204]}),/height/);
  assert.throws(()=>planTerrainOperations(map,layers,[{...op,region:[99,200,100,201]}],scope),/outside/);
  assert.deepEqual(layers,original);
});

test('paint accepts IDs rather than arbitrary palette indices and never silently appends',()=>{
  const {map,layers,scope}=fixture();
  for(const value of [1,'test:missing'])assert.throws(()=>planTerrainOperations(map,layers,[{type:'biome.paint',region:[100,200,100,200],value}],scope));
  assert.equal(map.biome_palette.length,2);
});

test('patch apply verifies every entry before touching any array',()=>{
  const {layers}=fixture();
  const patch=[{layer:'height',index:0,before:10,after:20},{layer:'height',index:1,before:11,after:20}];
  assert.throws(()=>applyTerrainPatch(layers,patch),/conflict/);assert.equal(layers.height[0],10);
  assert.throws(()=>applyTerrainPatch(layers,[{layer:'biome',index:0,before:0,after:256}]),/value/);
});
