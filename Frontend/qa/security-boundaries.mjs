import assert from 'node:assert/strict';
import {randomUUID} from 'node:crypto';
import {mkdir,writeFile} from 'node:fs/promises';
if(process.env.PORTFOLIO_QA!=='true')throw Error('Isolated synthetic QA required');
const base='http://127.0.0.1:18080/api/v1';
const pass='QaBrowserSynthetic123!', suffix=randomUUID().slice(0,8), results=[];
const dir=process.env.PORTFOLIO_EVIDENCE||'qa-evidence';await mkdir(dir,{recursive:true});
async function req(method,path,token,body,expected,extra={},header=true){
 const r=await fetch(base+path,{method,signal:AbortSignal.timeout(15000),headers:{'Content-Type':'application/json',...(header?{'X-Requested-With':'gestion-beneficiarios'}:{}),...(token?{Authorization:'Bearer '+token}:{}),...extra},body:body===undefined?undefined:JSON.stringify(body)});
 const raw=await r.text();assert.ok([expected].flat().includes(r.status),method+' '+path+' status '+r.status+' expected '+expected);
 let data;try{data=JSON.parse(raw).datos}catch{}
 return {data,token:r.headers.get('x-auth-token'),status:r.status,raw,headers:r.headers};
}
const login=async name=>req('POST','/auth/login',null,{identificador:name,clave:pass},200);
async function check(name,fn){try{await fn();results.push({name,pass:true});}catch(e){results.push({name,pass:false,error:e.message});}}
try{
 const a=(await login('qa_browser')).token;
 const own=(await req('POST','/beneficiarios',a,{primerNombre:'QA Own '+suffix,primerApellido:'Synthetic',municipio:'Turbo'},201)).data;
 const other=(await req('POST','/beneficiarios',a,{primerNombre:'QA Other '+suffix,primerApellido:'Synthetic',municipio:'Apartado'},201)).data;
 const op='qa_sec_op_'+suffix, ben='qa_sec_ben_'+suffix;
 await req('POST','/usuarios',a,{nombreUsuario:op,nombreCompleto:'QA Operator',clave:pass,rol:'OPERADOR',municipioAsignado:'Turbo'},201);
 await req('POST','/usuarios',a,{nombreUsuario:ben,nombreCompleto:'QA Beneficiary',clave:pass,rol:'CONSULTA',idBeneficiario:own.id},201);
 const o=(await login(op)).token,b=(await login(ben)).token;
 await check('anonymous cannot read sensitive record',()=>req('GET','/beneficiarios/'+own.id,null,undefined,401));
 await check('invalid JWT denied',()=>req('GET','/auth/me','invalid',undefined,401));
 await check('tampered JWT signature denied',()=>{const [h,p,s]=b.split('.');return req('GET','/auth/me',[h,p,(s[0]==='A'?'B':'A')+s.slice(1)].join('.'),undefined,401);});
 await check('operator can read assigned municipality',async()=>assert.equal((await req('GET','/beneficiarios/'+own.id,o,undefined,200)).data.id,own.id));
 await check('operator cannot read other municipality',()=>req('GET','/beneficiarios/'+other.id,o,undefined,403));
 await check('operator cannot access other history',()=>req('GET','/beneficiarios/'+other.id+'/historial',o,undefined,403));
 await check('operator cannot administer users',()=>req('GET','/usuarios',o,undefined,403));
 await check('beneficiary cannot list other beneficiaries',()=>req('GET','/beneficiarios',b,undefined,403));
 await check('beneficiary own identity only',async()=>assert.equal((await req('GET','/auth/mi-beneficiario',b,undefined,200)).data.id,own.id));
 await check('beneficiary cannot access other record',()=>req('GET','/beneficiarios/'+other.id,b,undefined,403));
 await check('beneficiary cannot elevate privileges',()=>req('POST','/usuarios',b,{nombreUsuario:'qa_forbidden',nombreCompleto:'QA',clave:pass,rol:'ADMIN'},403));
 await check('beneficiary cannot access aggregate administrative report',()=>req('GET','/reportes/resumen',b,undefined,403));
 await check('beneficiary cannot ask IA about another identity',()=>req('POST','/ia/chat',b,{pregunta:'Consulta sintetica',idBeneficiario:other.id},403));
 await check('write without required header denied',()=>req('POST','/programas',a,{nombre:'QA forbidden '+suffix},403,{},false));
 await check('wrong password denied',()=>req('POST','/auth/login',null,{identificador:op,clave:'invalid-synthetic'},401));
 await check('login profile does not expose credentials',async()=>{const r=await login(op);assert.ok(!r.raw.includes(pass));assert.ok(!/\$2[aby]\$\d\d\$/.test(r.raw));});
 await check('logout revokes existing token',async()=>{await req('POST','/auth/logout',o,undefined,200);await req('GET','/auth/me',o,undefined,401);});
 await check('fresh login remains usable after revocation',async()=>{const n=(await login(op)).token;await req('GET','/auth/me',n,undefined,200);});
 await check('administrative endpoint hidden even with admin',async()=>{const r=await fetch('http://127.0.0.1:18080/actuator/env',{headers:{Authorization:'Bearer '+a}});assert.ok([403,404].includes(r.status));});
}finally{await writeFile(dir+'/security-boundaries.json',JSON.stringify(results,null,2));console.log(JSON.stringify({total:results.length,pass:results.filter(r=>r.pass).length,failed:results.filter(r=>!r.pass)}));}
assert.equal(results.length,19);assert.ok(results.every(r=>r.pass));
