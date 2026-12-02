import {chromium} from 'playwright';
import assert from 'node:assert/strict';
import {mkdir,writeFile} from 'node:fs/promises';
if(process.env.PORTFOLIO_QA!=='true')throw Error('Use only isolated synthetic QA');
const evidence=process.env.PORTFOLIO_EVIDENCE||'./qa-evidence';
await mkdir(evidence,{recursive:true});
const browser=await chromium.launch({headless:true,...(process.env.CHROME_PATH?{executablePath:process.env.CHROME_PATH}:{})});
const results=[];
try {
 const page=await browser.newPage({viewport:{width:390,height:844},reducedMotion:'reduce'});
 await page.goto('http://127.0.0.1:15173');
 await page.getByPlaceholder('Correo o nombre de usuario').fill('qa_browser');
 await page.locator('input[type=password]').fill('QaBrowserSynthetic123!');
 await page.locator('button[type=submit]').click();
 await page.waitForFunction(()=>document.querySelector('.app-container'));
 const open=page.getByRole('button',{name:'Abrir menú'});
 const drawer=page.locator('#navigation-drawer');
 assert.equal(await drawer.isVisible(),false);
 for(const reducedMotion of ['reduce','no-preference','reduce']){
  await page.emulateMedia({reducedMotion});
  await open.focus();await page.keyboard.press('Enter');
  await drawer.waitFor({state:'visible'});
  assert.equal(await open.getAttribute('aria-expanded'),'true');
  await page.waitForFunction(()=>document.querySelector('#navigation-drawer').contains(document.activeElement));
  assert.equal(await drawer.evaluate(e=>e.contains(document.activeElement)),true);
  for(let i=0;i<12;i++){
   await page.keyboard.press('Tab');
   assert.equal(await drawer.evaluate(e=>e.contains(document.activeElement)),true);
  }
  await page.keyboard.press('Escape');
  await drawer.waitFor({state:'hidden'});
  await page.waitForFunction(()=>document.querySelector(".hamburger-btn")===document.activeElement);
  assert.equal(await open.evaluate(e=>e===document.activeElement),true);
  assert.equal(await open.getAttribute('aria-expanded'),'false');
 }
 results.push({control:'mobile menu hidden from keyboard, trapped focus, Escape and restoration',pass:true});
 await page.setViewportSize({width:1440,height:900});
 for(const route of ['beneficiarios','programas','atenciones','reportes','eventos','usuarios']){
  await page.evaluate(route=>location.hash='#/'+route,route);
  await page.waitForTimeout(800);
  const active=drawer.locator('[aria-current="page"]');
  assert.equal(await active.count(),1);
  const snapshot=await page.locator('main').ariaSnapshot();
  assert.ok(snapshot.trim().length>20);
  assert.equal(await page.locator('main').count(),1);
  results.push({control:'active page and Chromium accessibility snapshot',route,pass:true});
 }
 console.log('QA_KEYBOARD '+JSON.stringify(results));
}finally{await writeFile(evidence+'/keyboard.json',JSON.stringify(results,null,2));await browser.close();}
assert.equal(results.length,7);
