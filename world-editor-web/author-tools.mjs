const integer={type:'integer'},bounds={type:'array',items:integer,minItems:6,maxItems:6},region={type:'array',items:integer,minItems:4,maxItems:4};
const string={type:'string'},id={type:'string',pattern:'^[a-zA-Z0-9_-]{1,80}$'};
const object=(properties,required=Object.keys(properties))=>({type:'object',properties,required,additionalProperties:false});
const operation=(type,properties,required=Object.keys(properties))=>object({key:id,type:{enum:[type]},...properties},['key','type',...required]);
const operations={type:'array',minItems:1,maxItems:128,items:{oneOf:[
  operation('anchor.set',{id:string,pos:{type:'array',items:integer,minItems:3,maxItems:3},rotation:{enum:['NONE','CLOCKWISE_90','CLOCKWISE_180','COUNTERCLOCKWISE_90']}},['id']),
  operation('height.set',{region,value:integer}),operation('height.offset',{region,delta:integer}),
  operation('height.smooth',{region,iterations:{type:'integer',minimum:1,maximum:8},blend:{type:'number',exclusiveMinimum:0,maximum:1}},['region']),
  operation('biome.paint',{region,value:string}),operation('surface.paint',{region,value:string}),
]}};
const definitions=[
  ['world_status','查询配置的作者源、地图版本、调色板、锚点、已有任务和传输计划。',object({}),'GET','status',true],
  ['region_query','查询有界区域的高程、群系、地表与锚点；最多262144列。',object({bounds}),'POST','region',true],
  ['task_create','创建持久化候选；必须声明范围、允许图层或锚点。不会修改作者源。',object({bounds,layers:{type:'array',items:{enum:['height','biome','surface']}},anchorIds:{type:'array',items:string},protectedRegions:{type:'array',items:bounds},maxColumns:{type:'integer',minimum:1,maximum:262144}},['bounds']),'POST','tasks',false],
  ['task_apply','对候选应用操作；重试必须复用相同key和参数。涂绘value使用已有注册ID。',object({id,operations}),'POST','tasks/:id/apply',false],
  ['task_preview','查看候选差异、填挖量、边界高差、变化平面图和采样。不是游戏验收。',object({id}),'GET','tasks/:id',true],
  ['task_validate','核对任务边界、模板及全文件基线。返回errors；不验证游戏碰撞。',object({id}),'POST','tasks/:id/validate',true],
  ['task_commit','显式保存候选到作者源；冲突或旧编辑器页面占用时拒绝。不会同步正式资源。',object({id}),'POST','tasks/:id/commit',false],
  ['task_revert','撤销本任务的作者源保存；保留后来修改，遇到冲突拒绝撤销。',object({id}),'POST','tasks/:id/revert',false],
  ['task_recover','恢复中断的保存/撤销；只清理由本工具创建且所属进程已退出的锁。',object({id}),'POST','tasks/:id/recover',false],
  ['transfer_plan','预览导入或正式资源同步。import=资源到作者副本；sync需显式更大mapVersion。只准备快照。',object({direction:{enum:['import','sync']},mapVersion:integer},['direction']),'POST','transfers',false],
  ['transfer_inspect','读取传输计划的目标、状态及各文件前后SHA256。',object({id}),'GET','transfers/:id',true],
  ['transfer_commit','显式执行已审阅的导入/同步计划。同步后仍需根datagen与定向原生验证；不改玩家存档或dist。',object({id}),'POST','transfers/:id/commit',false],
  ['transfer_revert','按快照撤销导入/资源同步；目标或依赖有后来修改时拒绝。',object({id}),'POST','transfers/:id/revert',false],
  ['transfer_recover','继续中断的文件传输，避免把半写文件集合当完整地图使用。',object({id}),'POST','transfers/:id/recover',false],
];
export const authorTools=definitions.map(([name,description,inputSchema,,,readOnlyHint])=>({name,description,inputSchema,
  annotations:{readOnlyHint,destructiveHint:false,openWorldHint:false}}));

function valid(value,s){
  if(s.oneOf)return s.oneOf.filter(option=>valid(value,option)).length===1;
  if(s.enum&&!s.enum.includes(value))return false;
  if(s.type==='object')return value!==null&&typeof value==='object'&&!Array.isArray(value)
    &&(s.required??[]).every(k=>Object.hasOwn(value,k))&&Object.entries(value).every(([k,v])=>s.properties[k]?valid(v,s.properties[k]):s.additionalProperties!==false);
  if(s.type==='array')return Array.isArray(value)&&value.length>=(s.minItems??0)&&value.length<=(s.maxItems??Infinity)&&value.every(v=>valid(v,s.items));
  if(s.type==='string')return typeof value==='string'&&(!s.pattern||new RegExp(s.pattern).test(value));
  if(s.type==='integer'||s.type==='number')return (s.type==='integer'?Number.isSafeInteger(value):Number.isFinite(value))&&value>=(s.minimum??-Infinity)&&value<=(s.maximum??Infinity)&&(s.exclusiveMinimum===undefined||value>s.exclusiveMinimum);
  return true;
}
export function toolRequest(name,args){
  const definition=definitions.find(d=>d[0]===name);if(!definition)throw new Error('Unknown author tool');
  if(!valid(args,definition[2]))throw new Error(`Invalid arguments for ${name}; inspect tools/list inputSchema`);
  const body={...args};delete body.id;
  return {method:definition[3],route:definition[4].replace(':id',args.id??''),body};
}
export function createAuthorClient({url=process.env.GENSOYO_AUTHOR_URL??'http://127.0.0.1:3210',password=process.env.GENSOYO_AUTHOR_PASSWORD,role=process.env.GENSOYO_AUTHOR_ROLE??'editor'}={}){
  const base=new URL(url);if(!['http:','https:'].includes(base.protocol)||base.username||base.password)throw new Error('Expected HTTP author URL without embedded credentials');
  let cookie='';
  async function request(route,method,body){
    const response=await fetch(new URL(route,base),{method,headers:{...(method==='POST'?{'content-type':'application/json'}:{}),...(cookie?{cookie}:{})},body:method==='POST'?JSON.stringify(body):undefined,signal:AbortSignal.timeout(120000)});
    return response;
  }
  return async(name,args={})=>{
    const {method,route,body}=toolRequest(name,args);
    if(password&&!cookie){const login=await request('/api/auth/login','POST',{password,role});if(!login.ok)throw new Error('Author room login failed');cookie=login.headers.get('set-cookie')?.split(';')[0]??'';}
    const response=await request('/api/author/'+route,method,body),result=await response.json();
    if(!response.ok||!result.ok)throw new Error(result.error??`Author HTTP ${response.status}`);
    return result.result;
  };
}
