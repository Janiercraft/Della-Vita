import {chromium} from 'playwright';
import assert from 'node:assert/strict';
import {mkdir} from 'node:fs/promises';
import {randomUUID} from 'node:crypto';
if(process.env.PORTFOLIO_QA !== 'true') throw Error('Use only the isolated synthetic browser environment.');
const base='http://127.0.0.1:18080/api/v1';
const front='http://127.0.0.1:15173';
const evidence=process.env.PORTFOLIO_EVIDENCE || './qa-evidence';
await mkdir(evidence,{recursive:true});
const suffix=randomUUID().slice(0,8);
const pass='QaBrowserSynthetic123!';
async function request(method,path,token,body){
 const res=await fetch(base+path,{method,headers:{'Content-Type':'application/json','X-Requested-With':'gestion-beneficiarios',...(token?{Authorization:'Bearer '+token}:{})},body:body===undefined?undefined:JSON.stringify(body)});
 if(!res.ok)throw Error(method+' '+path+' status '+res.status);
 const json=await res.json();return {data:json.datos,token:res.headers.get('x-auth-token')};
}
const login=(name)=>request('POST','/auth/login',null,{identificador:name,clave:pass});
const admin=(await login('qa_browser')).token;
const person=(await request('POST','/beneficiarios',admin,{primerNombre:'QA Demo '+suffix,primerApellido:'Sintetico',municipio:'Turbo'})).data;
await request('PATCH','/beneficiarios/'+person.id+'/consentimiento',admin,{version:person.version,estado:'OTORGADO',motivo:'QA sintetica'});
const ben='qa_ben_'+suffix, op='qa_op_'+suffix;
await request('POST','/usuarios',admin,{nombreUsuario:ben,nombreCompleto:'QA Beneficiario',clave:pass,rol:'CONSULTA',idBeneficiario:person.id});
await request('POST','/usuarios',admin,{nombreUsuario:op,nombreCompleto:'QA Funcionario',clave:pass,rol:'OPERADOR',municipioAsignado:'Turbo'});
const programa=(await request('POST','/programas',admin,{nombre:'Programa QA '+suffix})).data;
const browser=await chromium.launch({headless:true,...(process.env.CHROME_PATH?{executablePath:process.env.CHROME_PATH}:{})});
async function abrir(nombre,viewport={width:1440,height:900}){
 const context=await browser.newContext({viewport,serviceWorkers:'block'});
 const page=await context.newPage();
 await page.goto(front);
 await page.getByPlaceholder('Correo o nombre de usuario').fill(nombre);
 await page.locator('input[type=password]').fill(pass);
 await page.locator('button[type=submit]').click();
 await page.waitForFunction(()=>localStorage.getItem('jwt_token') && document.querySelector('.app-container'),{},{timeout:20000});
 return {context,page};
}
try{
 const a=await abrir('qa_browser');
 await a.page.screenshot({path:evidence+'/01-administrador.png',fullPage:true});
 const f=await abrir(op);
 await f.page.screenshot({path:evidence+'/02-funcionario.png',fullPage:true});
 const b=await abrir(ben);
 const token=await b.page.evaluate(()=>localStorage.getItem('jwt_token'));
 const applied=(await request('POST','/eventos/postularme/'+programa.id,token)).data.participacion;
 await b.page.getByText('Postulado, a la espera de confirmación',{exact:true}).first().waitFor({timeout:30000});
 await b.page.screenshot({path:evidence+'/03-postulacion.png',fullPage:true});
 const t=Date.now();
 await request('POST','/eventos/programas/participaciones/'+applied.id+'/decision',admin,{accion:'ACEPTAR',version:applied.version,motivo:'Prueba browser'});
 await b.page.getByText('Inscrito',{exact:true}).first().waitFor({timeout:10000});
 assert.equal(await b.page.getByRole('button',{name:'Cancelar postulación',exact:true}).count(),0);
 console.log('QA_BROWSER realtime_ms='+ (Date.now()-t));
 await b.page.screenshot({path:evidence+'/04-aprobado.png',fullPage:true});
 await b.page.setViewportSize({width:390,height:844});
 await b.page.screenshot({path:evidence+'/05-movil.png',fullPage:true});
 await b.page.reload();await b.page.waitForFunction(()=>document.querySelector('.app-container'));
 await b.page.getByText('Inscrito',{exact:true}).first().waitFor({timeout:20000});
 console.log('QA_BROWSER THREE_ROLES APPROVAL_RELOAD MOBILE PASS');
}finally{await browser.close();}