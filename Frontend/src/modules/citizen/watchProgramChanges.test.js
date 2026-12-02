import test from 'node:test';
import assert from 'node:assert/strict';
import {watchProgramChanges, pause} from './watchProgramChanges.js';

test('refreshes immediately on an acceptance or rejection signal and preserves cursor', async () => {
  const controller = new AbortController();
  const snapshots = [], cursors = [];
  let state = 'postulado';
  await watchProgramChanges({
    signal:controller.signal,
    refresh:async()=>{snapshots.push(state);},
    wait:async cursor=>{
      cursors.push(cursor);
      if (cursors.length===1) return {revision:'r1',cambio:true};
      if (cursors.length===2) {state='inscrito';return {cambio:true};}
      if (cursors.length===3) {state='rechazado';return {revision:'r2',cambio:true};}
      controller.abort();return {cambio:false,revision:'r2'};
    }
  });
  assert.deepEqual(cursors,['','r1','r1','r2']);
  assert.deepEqual(snapshots,['postulado','postulado','inscrito','rechazado']);
});

test('falls back to refreshing and reconnects after a network error', async () => {
  const controller = new AbortController();
  let calls=0, refreshes=0, delays=0, errors=0;
  await watchProgramChanges({
    signal:controller.signal,
    refresh:async()=>{refreshes++;},
    wait:async()=>{if(++calls===1)throw Error('offline');controller.abort();return {cambio:true};},
    delay:async ms=>{assert.equal(ms,3000);delays++;},
    onError:()=>{errors++;}
  });
  assert.equal(refreshes,2);
  assert.equal(delays,1);
  assert.equal(errors,1);
});

test('abort prevents refresh from a response belonging to a closed session', async () => {
  const controller = new AbortController();
  let refreshes=0;
  await watchProgramChanges({
    signal:controller.signal,
    refresh:async()=>{refreshes++;},
    wait:async()=>{controller.abort();return {cambio:true,revision:'r1'};}
  });
  assert.equal(refreshes,1);
  await pause(3000,controller.signal);
});
