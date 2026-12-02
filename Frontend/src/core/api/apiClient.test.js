import test from 'node:test';
import assert from 'node:assert/strict';
import {apiFetch,normalizeApiBaseUrl} from './apiClient.js';

function setup(t) {
  const storage = new Map();
  const events = [];
  const previous = {localStorage:globalThis.localStorage,window:globalThis.window,fetch:globalThis.fetch};
  Object.defineProperty(globalThis,'localStorage',{configurable:true,value:{
    getItem:key=>storage.get(key)??null, setItem:(key,value)=>storage.set(key,value), removeItem:key=>storage.delete(key)
  }});
  globalThis.window = {dispatchEvent:event=>events.push(event.type)};
  const token = 'test.' + Buffer.from(JSON.stringify({exp: Math.floor(Date.now()/1000)+3600})).toString('base64url') + '.sig';
  apiFetch.setToken(token);
  t.after(()=>{
    Object.defineProperty(globalThis,'localStorage',{configurable:true,writable:true,value:previous.localStorage});
    globalThis.window=previous.window; globalThis.fetch=previous.fetch;
  });
  return {token,events};
}
const json = (status,body={mensaje:'test'})=>new Response(JSON.stringify(body),{status,headers:{'Content-Type':'application/json'}});
const endpoint = '/eventos/mis-participaciones/cambios';

test('notification 401 with valid authenticated session does not log out', async t=>{
  const {token,events}=setup(t);
  const calls=[];
  globalThis.fetch=async url=>{
    calls.push(url);
    return url.endsWith('/auth/me')?json(200,{datos:{id:1}}):json(401);
  };
  await assert.rejects(apiFetch.get(endpoint,{verifySessionOn401:true}));
  assert.equal(calls.length,2);
  assert.ok(calls[1].endsWith('/auth/me'));
  assert.equal(apiFetch.getToken(),token);
  assert.deepEqual(events,[]);
});
test('confirmed invalid session still logs out',async t=>{
  const {events}=setup(t);
  globalThis.fetch=async()=>json(401);
  await assert.rejects(apiFetch.get(endpoint,{verifySessionOn401:true}));
  assert.equal(apiFetch.getToken(),null);
  assert.deepEqual(events,['uraba:auth-expired']);
});
test('late unauthorized response does not clear a replacement login',async t=>{
  const {token,events}=setup(t);
  let complete;
  globalThis.fetch=()=>new Promise(resolve=>{complete=resolve;});
  const pending=apiFetch.get(endpoint,{verifySessionOn401:true});
  apiFetch.setToken(token+'-replacement');
  complete(json(401));
  await assert.rejects(pending);
  assert.equal(apiFetch.getToken(),token+'-replacement');
  assert.deepEqual(events,[]);
});
test('already cancelled background request never invalidates authentication',async t=>{
  const {token,events}=setup(t);
  const controller=new AbortController();
  controller.abort();
  globalThis.fetch=async()=>{throw new Error('must not fetch');};
  await assert.rejects(apiFetch.get(endpoint,{signal:controller.signal,verifySessionOn401:true}),{name:'AbortError'});
  assert.equal(apiFetch.getToken(),token);
  assert.deepEqual(events,[]);
});

test('base API configurada no acepta redirección por almacenamiento del navegador',async t=>{
  setup(t);
  localStorage.setItem('uraba_api_base_url','https://untrusted.invalid/api/v1');
  let called;
  globalThis.fetch=async url=>{called=url;return json(200);};
  await apiFetch.get('/auth/me');
  assert.equal(called,'http://localhost:8080/api/v1/auth/me');
  assert.equal(apiFetch.setBaseUrl,undefined);
  assert.equal(apiFetch.resetBaseUrl,undefined);
});
test('normaliza URL del entorno y rechaza configuraciones inválidas',()=>{
  assert.equal(normalizeApiBaseUrl('https://api.example.org/'),'https://api.example.org/api/v1');
  assert.equal(normalizeApiBaseUrl('https://api.example.org/api/v1/'),'https://api.example.org/api/v1');
  for(const url of ['javascript:alert(1)','https://user:pass@api.example.org','https://api.example.org?q=x','https://api.example.org/#x']) assert.throws(()=>normalizeApiBaseUrl(url));
});
