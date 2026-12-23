// DOM/Node independent: the browser and author service use the same integer-cell operations.
const fail=(ok,message)=>{if(!ok)throw new Error(message);};
const integral=Number.isSafeInteger;
const VOID=-32768;
const inBox=(x,y,z,b)=>x>=b[0]&&y>=b[1]&&z>=b[2]&&x<=b[3]&&y<=b[4]&&z<=b[5];

export function planTerrainOperations(map,layers,operations,scope){
  fail(Array.isArray(operations)&&operations.length>0,'Terrain operations required');
  fail(scope?.bounds?.length===6&&scope.bounds.every(integral),'Integer task bounds required');
  const cells=map.width*map.depth;
  for(const name of ['height','biome','surface'])fail(layers[name]?.length===cells,`Invalid ${name} layer length`);
  const edits=new Map(),get=(layer,i)=>edits.get(`${layer}:${i}`)?.after??layers[layer][i];
  const minY=map.min_y,maxY=map.min_y+map.world_height-1;
  const set=(layer,i,value)=>{
    const key=`${layer}:${i}`,original=layers[layer][i];
    if(value===original)edits.delete(key);else edits.set(key,{layer,index:i,before:original,after:value});
  };
  for(const op of operations){
    fail(op&&Array.isArray(op.region)&&op.region.length===4&&op.region.every(integral),'region must be inclusive [minX,minZ,maxX,maxZ]');
    const [x,z,X,Z]=op.region;
    fail(x<=X&&z<=Z&&x>=map.origin[0]&&z>=map.origin[1]&&X<map.origin[0]+map.width&&Z<map.origin[1]+map.depth,'Terrain operation outside map');
    fail(x>=scope.bounds[0]&&z>=scope.bounds[2]&&X<=scope.bounds[3]&&Z<=scope.bounds[5],'Terrain operation outside task');
    fail((X-x+1)*(Z-z+1)<=(scope.maxColumns??262144),'Terrain operation exceeds column budget');
    const type=op.type,layer=type?.startsWith('height.')?'height':type==='biome.paint'?'biome':type==='surface.paint'?'surface':null;
    fail(layer&&scope.layers?.includes(layer),'Unsupported or unauthorized terrain layer');
    const keys=['type','region',...(type==='height.smooth'?['iterations','blend']:type==='height.offset'?['delta']:['value'])];
    fail(Object.keys(op).every(k=>keys.includes(k)),'Unknown terrain operation property');
    let value=op.value;
    if(type==='height.set')fail(integral(value)&&value>=minY&&value<=maxY,'Invalid target height');
    else if(type==='height.offset')fail(integral(op.delta)&&Math.abs(op.delta)<=512,'Height delta must be an integer within ±512');
    else if(type==='height.smooth')fail(integral(op.iterations??1)&&(op.iterations??1)>=1&&(op.iterations??1)<=8
      &&Number.isFinite(op.blend??1)&&(op.blend??1)>0&&(op.blend??1)<=1,'Invalid smoothing parameters');
    else if(type==='biome.paint'||type==='surface.paint'){
      fail(typeof value==='string','Paint requires a registered ID, not a palette index');
      value=(layer==='biome'?map.biome_palette:map.surface_palette).indexOf(value);
      fail(value>=0,'ID is absent from the map palette');
    }else throw new Error('Unsupported height operation');
    const rounds=type==='height.smooth'?(op.iterations??1):1;
    for(let round=0;round<rounds;round++){
      const pending=[];
      // Read a stable pass: smoothing must not depend on left/right traversal order.
      for(let zz=z;zz<=Z;zz++)for(let xx=x;xx<=X;xx++){
        const i=xx-map.origin[0]+(zz-map.origin[1])*map.width,height=get('height',i);
        if(height===VOID)continue;
        fail(height>=scope.bounds[1]&&height<=scope.bounds[4],'Existing terrain outside task Y bounds');
        let next=value;
        if(type==='height.offset')next=height+op.delta;
        if(type==='height.smooth'){
          let sum=0,count=0;
          for(let dz=-1;dz<=1;dz++)for(let dx=-1;dx<=1;dx++){
            const nx=xx+dx-map.origin[0],nz=zz+dz-map.origin[1];
            if(nx<0||nz<0||nx>=map.width||nz>=map.depth)continue;
            const v=get('height',nx+nz*map.width);if(v!==VOID){sum+=v;count++;}
          }
          next=Math.round(height+(sum/count-height)*(op.blend??1));
        }
        if(layer==='height')fail(next>=minY&&next<=maxY&&next>=scope.bounds[1]&&next<=scope.bounds[4],'Result height outside task/world bounds');
        const current=get(layer,i);if(next===current)continue;
        fail(!(scope.protected??[]).some(b=>inBox(xx,height,zz,b)||(layer==='height'&&xx>=b[0]&&xx<=b[3]&&zz>=b[2]&&zz<=b[5]
          &&Math.max(height,next)>=b[1]&&Math.min(height,next)<=b[4])),'Protected terrain intersects operation');
        pending.push([i,next]);
      }
      for(const [i,next] of pending)set(layer,i,next);
    }
  }
  const patch=[...edits.values()].sort((a,b)=>a.layer.localeCompare(b.layer)||a.index-b.index);
  fail(patch.length<=(scope.maxColumns??262144)*(scope.layers?.length??0),'Combined patch exceeds task budget');
  fail(new Set(patch.map(p=>p.index)).size<=(scope.maxColumns??262144),'Combined columns exceed task budget');
  let fill=0,cut=0,maxHeightDelta=0,maxAdjacentStep=0,maxBoundaryStep=0;
  for(const edit of patch)if(edit.layer==='height'){
    const delta=edit.after-edit.before;fill+=Math.max(0,delta);cut+=Math.max(0,-delta);maxHeightDelta=Math.max(maxHeightDelta,Math.abs(delta));
    const x=edit.index%map.width,z=Math.floor(edit.index/map.width);
    for(const [dx,dz] of [[1,0],[-1,0],[0,1],[0,-1]]){
      const nx=x+dx,nz=z+dz;if(nx<0||nz<0||nx>=map.width||nz>=map.depth)continue;
      const index=nx+nz*map.width,neighbor=get('height',index);if(neighbor===VOID)continue;
      const step=Math.abs(edit.after-neighbor);maxAdjacentStep=Math.max(maxAdjacentStep,step);
      if(!edits.has(`height:${index}`))maxBoundaryStep=Math.max(maxBoundaryStep,step);
    }
  }
  return {patch,summary:{changedCells:patch.length,heightCells:patch.filter(p=>p.layer==='height').length,fill,cut,maxHeightDelta,maxAdjacentStep,maxBoundaryStep},
    limitations:['Height values are terrain columns, not block/entity collision validation','Void columns are preserved; palette additions require a separate catalogue operation']};
}

export function applyTerrainPatch(layers,patch,{reverse=false}={}){
  const seen=new Set();
  for(const edit of patch){
    fail(['height','biome','surface'].includes(edit.layer)&&integral(edit.index)&&edit.index>=0&&edit.index<layers[edit.layer].length,'Invalid terrain patch entry');
    fail(!seen.has(`${edit.layer}:${edit.index}`),'Duplicate terrain patch cell');seen.add(`${edit.layer}:${edit.index}`);
    fail(layers[edit.layer][edit.index]===(reverse?edit.after:edit.before),'Terrain patch baseline conflict');
    const next=reverse?edit.before:edit.after;
    fail(integral(next)&&(edit.layer==='height'?next>=-32768&&next<=32767:next>=0&&next<=(edit.layer==='biome'?255:65535)),'Invalid terrain patch value');
  }
  for(const edit of patch)layers[edit.layer][edit.index]=reverse?edit.before:edit.after;
}
