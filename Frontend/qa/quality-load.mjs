import assert from 'node:assert/strict';
import { performance } from 'node:perf_hooks';
import { mkdir, writeFile } from 'node:fs/promises';
if (process.env.PORTFOLIO_QA !== 'true') throw Error('Isolated synthetic QA required');
const origin = 'http://127.0.0.1:18080/api/v1';
const login = await fetch(origin + '/auth/login', { method: 'POST', headers: { 'Content-Type': 'application/json', 'X-Requested-With': 'gestion-beneficiarios' }, body: JSON.stringify({ identificador: 'qa_browser', clave: 'QaBrowserSynthetic123!' }) });
assert.equal(login.status, 200);
const token = login.headers.get('x-auth-token');
assert.ok(token);
const routes = ['/beneficiarios', '/programas', '/reportes/resumen', '/auth/me'];
const evidence = process.env.PORTFOLIO_EVIDENCE || './qa-evidence';
await mkdir(evidence, { recursive: true });
const duration = Number(process.env.QA_LOAD_SECONDS || 120);
assert.ok(Number.isInteger(duration) && duration >= 120 && duration <= 1800);
const start = performance.now(), samples = [], failures = [];
let count = 0;
await Promise.all(Array.from({length: 8}, (_, worker) => (async () => {
  let i = worker;
  while (performance.now() - start < duration * 1000) {
    const route = routes[i++ % routes.length], t = performance.now();
    try {
      const response = await fetch(origin + route, { headers: { Authorization: 'Bearer ' + token, 'X-Requested-With': 'gestion-beneficiarios' }, signal: AbortSignal.timeout(5000) });
      await response.arrayBuffer();
      if (response.status !== 200) failures.push({route,status:response.status});
    } catch (error) { failures.push({route,error:error.name}); }
    samples.push({route,ms:performance.now()-t});
    count++;
    await new Promise(resolve => setTimeout(resolve, 100));
  }
})()));
const sorted = samples.map(s=>s.ms).sort((a,b)=>a-b);
const percentile = (p) => Math.round(sorted[Math.min(sorted.length-1,Math.ceil(sorted.length*p)-1)]*10)/10;
const result = {durationSeconds:Math.round((performance.now()-start)/1000), concurrency:8, requests:count, requestsPerSecond:Math.round(count/((performance.now()-start)/1000)*10)/10, failures:failures.length, p50Ms:percentile(.5), p95Ms:percentile(.95), p99Ms:percentile(.99), maxMs:percentile(1), routes:Object.fromEntries(routes.map(r=>[r,samples.filter(s=>s.route===r).length])), failureDetails:failures.slice(0,20), scope:'synthetic read-only loopback; no external IA; not capacity certification'};
await writeFile(evidence+'/load.json',JSON.stringify(result,null,2));
console.log(JSON.stringify(result));
assert.equal(failures.length,0);
assert.ok(result.p95Ms < 1000);
assert.ok(result.durationSeconds >= duration);
