#!/usr/bin/env node
import { readJson } from './author-storage.mjs';
import { inspectWorld, inspectRegion, beginChange, applyOperations, previewChange, validateChange, publish, recoverChange } from './author-workflow.mjs';

const help=`Gensokyo author CLI (offline author checkpoints; close editors before commit/revert)
  inspect-world <map.json>
  inspect-region <map.json> <minX,minY,minZ,maxX,maxY,maxZ>
  begin <request.json>    request: {map,job,bounds,anchorIds?,layers?,protectedRegions?,templates?}
  apply <job.json> <operations.json>   anchor.set / height.set / height.offset / height.smooth / biome.paint / surface.paint
  preview <job.json>
  validate <job.json>
  commit <job.json>       saves the selected author map, not a player world
  revert <job.json>       rejects changes made since this job's commit
  recover <job.json>      removes only this tool's locks whose owner PID has exited
All responses are JSON; validation failure or exception exits nonzero.
Terrain scopes use layers ["height","biome","surface"]. Paint values are IDs already in the map palette.
For the live web/MCP workflow use author-client.mjs / author-mcp.mjs; see WORKBENCH.md.
This offline CLI does not check browser presence; close editors before commit/revert.`;

try {
  const [command,...args]=process.argv.slice(2);
  if(!command||command==='--help'){console.log(help);}
  else {
    const arity={ 'inspect-world':1,'inspect-region':2,begin:1,apply:2,preview:1,validate:1,commit:1,revert:1,recover:1 };
    if(arity[command]!==args.length)throw new Error('Unknown command or wrong argument count; use --help');
    let result;
    switch(command){
      case 'inspect-world':result=await inspectWorld(args[0]);break;
      case 'inspect-region':result=await inspectRegion(args[0],args[1].split(',').map(Number));break;
      case 'begin':result=await beginChange(await readJson(args[0]));break;
      case 'apply':result=await applyOperations(args[0],await readJson(args[1]));break;
      case 'preview':result=await previewChange(args[0]);break;
      case 'validate':result=await validateChange(args[0]);if(result.errors.length)process.exitCode=2;break;
      case 'commit':result=await publish(args[0]);break;
      case 'revert':result=await publish(args[0],true);break;
      case 'recover':result=await recoverChange(args[0]);break;
    }
    console.log(JSON.stringify({ok:!process.exitCode,result},null,2));
  }
}catch(error){console.error(JSON.stringify({ok:false,error:error.message}));process.exitCode=1;}
