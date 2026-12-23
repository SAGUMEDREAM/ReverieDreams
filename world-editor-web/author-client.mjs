#!/usr/bin/env node
import { readJson } from './author-storage.mjs';
import { authorTools, createAuthorClient } from './author-tools.mjs';
try{
  const [tool,arg='{}']=process.argv.slice(2);
  if(!tool||tool==='--help'){console.log('Online author CLI: node author-client.mjs <tool> <JSON | @request.json>\nUses GENSOYO_AUTHOR_URL (default http://127.0.0.1:3210). --list returns tool schemas.');}
  else if(tool==='--list')console.log(JSON.stringify(authorTools,null,2));
  else{const result=await createAuthorClient()(tool,arg.startsWith('@')?await readJson(arg.slice(1)):JSON.parse(arg));console.log(JSON.stringify({ok:true,result},null,2));if(result.errors?.length)process.exitCode=2;}
}catch(e){console.error(JSON.stringify({ok:false,error:e.message}));process.exitCode=1;}
