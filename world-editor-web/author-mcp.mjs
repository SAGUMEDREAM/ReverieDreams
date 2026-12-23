#!/usr/bin/env node
// MCP stdio: stdout contains JSON-RPC messages only. The editor remains the sole HTTP writer.
import { createInterface } from 'node:readline';
import { authorTools, createAuthorClient, toolRequest } from './author-tools.mjs';
const call=createAuthorClient(),versions=['2025-11-25','2025-06-18'];
let initialized=false,ready=false;
const send=message=>process.stdout.write(JSON.stringify(message)+'\n');
const error=(id,code,message)=>send({jsonrpc:'2.0',id,error:{code,message}});
async function handle(line){
  let m;try{if(Buffer.byteLength(line)>2*1024*1024)throw new Error();m=JSON.parse(line);}catch{error(null,-32700,'Invalid or oversized JSON message');return;}
  if(!m||Array.isArray(m)||m.jsonrpc!=='2.0'||typeof m.method!=='string'||(Object.hasOwn(m,'id')&&typeof m.id!=='string'&&!Number.isSafeInteger(m.id))){error(m?.id??null,-32600,'Invalid JSON-RPC request');return;}
  const hasId=Object.hasOwn(m,'id');
  if(!hasId){if(m.method==='notifications/initialized'&&initialized)ready=true;return;}
  const respond=result=>send({jsonrpc:'2.0',id:m.id,result});
  if(m.method==='ping'){respond({});return;}
  if(m.method==='initialize'){
    if(initialized){error(m.id,-32600,'Already initialized');return;}
    if(typeof m.params?.protocolVersion!=='string'||!m.params?.capabilities||typeof m.params?.clientInfo?.name!=='string'){error(m.id,-32602,'Invalid initialize parameters');return;}
    initialized=true;respond({protocolVersion:versions.includes(m.params.protocolVersion)?m.params.protocolVersion:versions[0],capabilities:{tools:{listChanged:false}},
      serverInfo:{name:'reverie-gensokyo-author',version:'1.0.0'},instructions:'Start with world_status. Edit candidates within explicit scopes; inspect and validate before task_commit. Resource sync is a separate reviewed transfer. Never treat static checks as native game acceptance.'});return;
  }
  if(!ready){error(m.id,-32002,'Initialize and send notifications/initialized first');return;}
  if(m.method==='tools/list'){respond({tools:authorTools});return;}
  if(m.method==='tools/call'){
    const name=m.params?.name,args=m.params?.arguments??{};
    try{toolRequest(name,args);}catch(e){error(m.id,-32602,e.message);return;}
    try{const result=await call(name,args);respond({content:[{type:'text',text:JSON.stringify(result)}],structuredContent:result,isError:false});}
    catch(e){respond({content:[{type:'text',text:e.message}],structuredContent:{ok:false,error:e.message},isError:true});}return;
  }
  error(m.id,-32601,'Method not found');
}
const input=createInterface({input:process.stdin,crlfDelay:Infinity});
let queue=Promise.resolve();
input.on('line',line=>{queue=queue.then(()=>handle(line)).catch(e=>{process.stderr.write(e.message+'\n');});});
input.on('close',()=>{void queue.then(()=>{process.exitCode=0;});});
