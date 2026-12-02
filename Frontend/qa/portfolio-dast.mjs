import {readdir,readFile} from 'node:fs/promises';
import assert from 'node:assert/strict';
if(process.env.PORTFOLIO_QA!=='true')throw Error('Isolated QA only');
const origin='http://127.0.0.1:18080';
const controller='../Backend/src/main/java/com/proyecto/controller/';
let total=0;
for(const file of await readdir(controller)){
 if(!file.endsWith('.java'))continue;
 const text=await readFile(controller+file,'utf8');
 const prefix=text.match(/@RequestMapping\("\$\{application\.api\.path\}([^"]*)"\)/)?.[1];
 if(prefix===undefined)continue;
 for(const m of text.matchAll(/@(Get|Post|Put|Patch|Delete)Mapping(?:\("([^"]*)"\))?/g)){
  const path=(prefix+(m[2]||'')).replace(/\{[^}]+\}/g,'1');
  if(path==='/auth/login')continue;
  const method=m[1].toUpperCase();
  const r=await fetch(origin+'/api/v1'+path,{method,headers:{'X-Requested-With':'gestion-beneficiarios','Content-Type':'application/json'},body:method==='GET'?undefined:'{}'});
  assert.equal(r.status,401,method+' '+path);
  total++;
 }
}
for(const path of ['/swagger-ui/index.html','/v3/api-docs','/actuator/env']){
 const r=await fetch(origin+path);assert.ok([401,403,404].includes(r.status),path+' exposed');
}
const cors=await fetch(origin+'/api/v1/beneficiarios',{method:'OPTIONS',headers:{Origin:'https://untrusted.invalid','Access-Control-Request-Method':'GET'}});
assert.equal(cors.status,403);
assert.equal(cors.headers.get('access-control-allow-origin'),null);
let limited=false;
for(let i=0;i<61;i++){
 const r=await fetch(origin+'/api/v1/auth/login',{method:'POST',headers:{'Content-Type':'application/json','X-Requested-With':'gestion-beneficiarios'},body:'{}'});
 if(r.status===429){assert.ok(r.headers.get('retry-after'));limited=true;break}
 assert.equal(r.status,400);
}
assert.ok(limited,'login request limit not enforced');
console.log('QA_DAST unauthenticated_endpoints='+total+' swagger_hidden=true cors_denied=true login_429=true PASS');