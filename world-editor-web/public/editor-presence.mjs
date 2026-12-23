// The workbench refuses publication while a legacy editor holds a live browser lease.
// This also covers edits which have not yet produced a collaboration operation.
const clientId=crypto.randomUUID();
let timer;
function heartbeat(){void fetch('/api/author/presence',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({clientId}),keepalive:true}).catch(()=>{});}
function start(){clearInterval(timer);heartbeat();timer=setInterval(heartbeat,8000);}
addEventListener('pagehide',()=>{clearInterval(timer);navigator.sendBeacon('/api/author/presence',new Blob([JSON.stringify({clientId,leave:true})],{type:'application/json'}));});
addEventListener('pageshow',start);
start();
