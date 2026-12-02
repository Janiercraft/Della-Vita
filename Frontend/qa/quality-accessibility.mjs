import { chromium } from 'playwright';
import { createRequire } from 'node:module';
import { mkdir, writeFile } from 'node:fs/promises';
import { randomUUID } from 'node:crypto';
import assert from 'node:assert/strict';
if (process.env.PORTFOLIO_QA !== 'true') throw Error('Isolated synthetic QA required');
const require = createRequire(import.meta.url);
const base='http://127.0.0.1:18080/api/v1', front='http://127.0.0.1:15173';
const evidence=process.env.PORTFOLIO_EVIDENCE||'./qa-evidence';
await mkdir(evidence,{recursive:true});
const pass='QaBrowserSynthetic123!', suffix=randomUUID().slice(0,8);
async function req(method,route,token,body){
 const r=await fetch(base+route,{method,headers:{'Content-Type':'application/json','X-Requested-With':'gestion-beneficiarios',...(token?{Authorization:'Bearer '+token}:{})},body:body===undefined?undefined:JSON.stringify(body)});
 assert.ok(r.ok,method+' '+route+' '+r.status);
 return {data:(await r.json()).datos,token:r.headers.get('x-auth-token')};
}
const admin=(await req('POST','/auth/login',null,{identificador:'qa_browser',clave:pass})).token;
const person=(await req('POST','/beneficiarios',admin,{primerNombre:'QA Accesibilidad',primerApellido:'Sintetico',municipio:'Turbo'})).data;
await req('PATCH','/beneficiarios/'+person.id+'/consentimiento',admin,{version:person.version,estado:'OTORGADO',motivo:'QA'});
const ben='qa_access_ben_'+suffix, op='qa_access_op_'+suffix;
await req('POST','/usuarios',admin,{nombreUsuario:ben,nombreCompleto:'QA Accesibilidad Beneficiario',clave:pass,rol:'CONSULTA',idBeneficiario:person.id});
await req('POST','/usuarios',admin,{nombreUsuario:op,nombreCompleto:'QA Accesibilidad Operador',clave:pass,rol:'OPERADOR',municipioAsignado:'Turbo'});
const browser=await chromium.launch({headless:true,...(process.env.CHROME_PATH?{executablePath:process.env.CHROME_PATH}:{})});
const results=[];
const roles=[['admin','qa_browser',['beneficiarios','programas','atenciones','reportes','eventos','usuarios']],['operador',op,['beneficiarios','programas','atenciones','reportes']],['beneficiario',ben,['portal']]];
try{
 for(const [role,user,routes] of roles){
  const context=await browser.newContext({viewport:{width:1440,height:900},reducedMotion:'reduce',serviceWorkers:'block'});
  const page=await context.newPage();
  await page.route('**/*',route=>route.request().url().startsWith(front)||route.request().url().startsWith(base)?route.continue():route.abort());
  await page.goto(front);
  await page.getByPlaceholder('Correo o nombre de usuario').fill(user);
  await page.locator('input[type=password]').fill(pass);
  await page.locator('button[type=submit]').click();
  await page.waitForFunction(()=>localStorage.getItem('jwt_token')&&document.querySelector('.app-container'));
  await page.addScriptTag({path:require.resolve('axe-core/axe.min.js')});
  for(const route of routes){
   await page.setViewportSize({width:1440,height:900});
   await page.evaluate(route=>location.hash='#/'+route,route);
   await page.waitForTimeout(650);
   assert.equal(new URL(page.url()).hash,'#/'+route);
   for(const [width,height,viewport] of [[1440,900,'desktop'],[390,844,'mobile']]){
    await page.setViewportSize({width,height});
    await page.waitForTimeout(150);
    const result=await page.evaluate(()=>window.axe.run({runOnly:{type:'tag',values:['wcag2a','wcag2aa','wcag21a','wcag21aa']}}));
    const violations=result.violations.map(({id,impact,nodes})=>({id,impact,nodes:nodes.map(n=>({target:n.target,summary:n.failureSummary}))}));
    const entry={role,route,viewport,violations,overflow:await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth+1)};
    results.push(entry);
    console.log(role,route,viewport,violations.map(v=>v.id+':'+v.nodes.length).join(',')||'PASS',entry.overflow?'OVERFLOW':'');
   }
  }
  await context.close();
 }
}finally{
 await writeFile(evidence+'/accessibility.json',JSON.stringify(results,null,2));
 await browser.close();
}
assert.equal(results.length,22);
assert.equal(results.filter(r=>r.violations.length||r.overflow).length,0,'Accessibility findings remain');
