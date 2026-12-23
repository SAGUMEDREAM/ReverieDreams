const $=id=>document.getElementById(id);
let status=null,taskId=localStorage.getItem('gensokyo-author-task')??'',imageUrl=null;
const numbers=(value,length)=>{const n=value.trim().split(/[\s,，]+/).map(Number);if(n.length!==length||!n.every(Number.isSafeInteger))throw new Error(`请输入 ${length} 个整数坐标`);return n;};
const notice=(message,error=false)=>{$('notice').textContent=message;$('notice').classList.toggle('error',error);};
const pretty=value=>JSON.stringify(value,null,2);
async function api(route,body){
  const response=await fetch('/api/author/'+route,body===undefined?{cache:'no-store'}:{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(body)});
  const result=await response.json();if(!response.ok||!result.ok)throw new Error(result.error??response.statusText);return result.result;
}
async function run(action){
  const buttons=[...document.querySelectorAll('button')];buttons.forEach(b=>b.disabled=true);
  try{await action();}catch(e){notice(e.message,true);}finally{buttons.forEach(b=>b.disabled=false);}
}
function selectItems(select,entries,selected){
  select.replaceChildren(new Option('请选择',''),...entries.map(e=>new Option(`${e.id} · ${e.state}`,e.id)));select.value=selected??'';
}
async function refresh(){
  status=await api('status');
  $('sourceInfo').textContent=`作者源：${status.source}\n正式资源：${status.runtime}\n${status.error??(status.world?`作者版本 ${status.world.version} · 正式版本 ${status.runtimeVersion??'未知'} · ${status.world.size.join(' × ')} · ${status.world.anchors.length} 个锚点`:'尚未导入作者副本')}`;
  $('sourceInfo').style.whiteSpace='pre-wrap';
  selectItems($('tasks'),status.tasks,taskId);selectItems($('transfers'),status.transfers,$('transfers').value);
  const latestVersion=Math.max(status.world?.version??0,status.runtimeVersion??0);
  if(Number($('mapVersion').value)<=latestVersion)$('mapVersion').value=latestVersion+1;
  if(!$('bounds').value&&status.world){const w=status.world;const b=[w.origin[0],w.y[0],w.origin[1],w.origin[0]+Math.min(w.size[0],128)-1,w.y[1],w.origin[1]+Math.min(w.size[1],128)-1];$('bounds').value=b.join(',');$('opRegion').value=[b[0],b[2],b[3],b[5]].join(',');}
  updateOperation();notice(status.error??(status.editors.length?`检测到 ${status.editors.length} 个旧编辑器页面；保存任务前请先离开这些页面。`:'已连接。候选任务和预览可继续编辑；保存与同步会再次核对基线。'),!!status.error);
  if($('tasks').value)await preview();
}
function updateOperation(){
  const type=$('opType').value,paint=type.endsWith('.paint'),smooth=type==='height.smooth',anchor=type==='anchor.set';
  $('terrainFields').hidden=anchor;$('anchorFields').hidden=!anchor;$('numberField').hidden=paint||smooth;$('paletteField').hidden=!paint;$('smoothFields').hidden=!smooth;
  if(paint){const palette=status?.palettes?.[type.split('.')[0]]??[];$('palette').replaceChildren(...palette.map((name,id)=>new Option(`${id} · ${name}`,name)));}
  for(const field of document.querySelectorAll('#operation input,#operation select'))field.disabled=!!field.closest('[hidden]');
}
function drawProfile(samples){
  const canvas=$('profile'),ctx=canvas.getContext('2d');ctx.clearRect(0,0,canvas.width,canvas.height);
  ctx.font='13px sans-serif';ctx.fillStyle='#536558';
  if(!samples.length){ctx.fillText('当前任务没有高程变化',20,30);return;}
  const values=samples.flatMap(s=>[s.before,s.after]),min=Math.min(...values),max=Math.max(...values),span=Math.max(1,max-min);
  ctx.fillText(`Y ${min}–${max} · ${samples.length} 个采样点（按变化列顺序）`,18,22);
  for(const [key,color] of [['before','#2563eb'],['after','#d97706']]){ctx.strokeStyle=color;ctx.beginPath();samples.forEach((s,i)=>{const x=30+i/Math.max(1,samples.length-1)*(canvas.width-60),y=canvas.height-24-(s[key]-min)/span*(canvas.height-65);i?ctx.lineTo(x,y):ctx.moveTo(x,y);});ctx.stroke();}
}
async function preview(){
  if(!taskId)throw new Error('请先选择或创建任务');const p=await api(`tasks/${taskId}`);
  $('taskState').textContent=p.state;const labels={changedCells:'图层变化格',heightCells:'高程列',fill:'填方',cut:'挖方',maxHeightDelta:'最大抬降',maxAdjacentStep:'相邻高差',maxBoundaryStep:'边界高差'};
  $('metrics').replaceChildren(...Object.entries(p.terrain).filter(([k])=>labels[k]).map(([k,v])=>{const div=document.createElement('div');div.className='metric';const strong=document.createElement('strong');strong.textContent=v;div.append(strong,labels[k]);return div;}));
  if(imageUrl)URL.revokeObjectURL(imageUrl);imageUrl=URL.createObjectURL(new Blob([p.planSvg],{type:'image/svg+xml'}));$('plan').src=imageUrl;
  drawProfile(p.samples??[]);$('validation').textContent=pretty(p.validation);$('details').textContent=pretty({...p,planSvg:undefined,samples:undefined});
}
$('refresh').onclick=()=>run(refresh);$('opType').onchange=updateOperation;
$('tasks').onchange=()=>run(async()=>{taskId=$('tasks').value;localStorage.setItem('gensokyo-author-task',taskId);await preview();});
$('preview').onclick=()=>run(preview);
$('query').onclick=()=>run(async()=>{$('regionInfo').textContent=pretty(await api('region',{bounds:numbers($('bounds').value,6)}));});
$('newTask').onsubmit=e=>{e.preventDefault();run(async()=>{const result=await api('tasks',{bounds:numbers($('bounds').value,6),layers:[...document.querySelectorAll('[name=layer]:checked')].map(n=>n.value),anchorIds:$('anchorIds').value.split(/[,，]/).map(s=>s.trim()).filter(Boolean),protectedRegions:$('protected').value.trim()?$ ('protected').value.trim().split('\n').map(s=>numbers(s,6)):[]});taskId=result.id;localStorage.setItem('gensokyo-author-task',taskId);await refresh();notice('候选任务已创建；作者源尚未改变。');});};
$('operation').onsubmit=e=>{e.preventDefault();run(async()=>{if(!taskId)throw new Error('请先选择任务');const type=$('opType').value,op={key:crypto.randomUUID(),type};
  if(type==='anchor.set'){op.id=$('anchorId').value.trim();op.pos=numbers($('anchorPos').value,3);op.rotation=$('rotation').value;}
  else{op.region=numbers($('opRegion').value,4);if(type==='height.smooth'){op.iterations=Number($('iterations').value);op.blend=Number($('blend').value);}else if(type==='height.offset')op.delta=Number($('opValue').value);else op.value=type.endsWith('.paint')?$('palette').value:Number($('opValue').value);}
  await api(`tasks/${taskId}/apply`,{operations:[op]});await preview();notice('操作已写入候选；作者源尚未改变。');});};
document.querySelectorAll('[data-action]').forEach(button=>button.onclick=()=>run(async()=>{if(!taskId)throw new Error('请选择任务');const action=button.dataset.action,result=await api(`tasks/${taskId}/${action}`,{});await refresh();$('validation').textContent=pretty(result);notice(action==='validate'?(result.errors.length?'静态检查存在问题':'静态检查通过；游戏行为仍需定向验证'):`任务状态：${result.state}。正式资源与玩家存档未因此自动更新。`,!!result.errors?.length);}));
async function plan(direction){const p=await api('transfers',{direction,mapVersion:Number($('mapVersion').value)});await refresh();$('transfers').value=p.id;$('transferPanel').open=true;$('transferInfo').textContent=pretty(p);notice('计划已生成。请核对目标、版本与文件后点击“执行计划”。');}
$('importPlan').onclick=()=>run(()=>plan('import'));$('syncPlan').onclick=()=>run(()=>plan('sync'));
document.querySelectorAll('[data-transfer]').forEach(button=>button.onclick=()=>run(async()=>{const id=$('transfers').value;if(!id)throw new Error('请选择传输计划');const action=button.dataset.transfer;const result=await api(`transfers/${id}`+(action==='show'?'':`/${action}`),action==='show'?undefined:{});await refresh();$('transfers').value=id;$('transferInfo').textContent=pretty(result);notice(action==='show'?'已读取计划':'传输状态已更新。资源同步后仍须根 datagen、相关编译及游戏验证。');}));
$('loginForm').onsubmit=e=>{e.preventDefault();run(async()=>{const r=await fetch('/api/auth/login',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({role:$('role').value,password:$('password').value})});const j=await r.json();if(!r.ok||!j.ok)throw new Error(j.error);$('login').hidden=true;await refresh();});};
run(async()=>{const auth=await(await fetch('/api/auth/status')).json();if(auth.required&&!auth.authenticated){$('login').hidden=false;$('role').replaceChildren(...auth.roles.map(role=>new Option(role,role)));notice('请先登录协作房间。');}else await refresh();});
