
export function pause(ms, signal) {
  return new Promise(resolve => {
    if (signal.aborted) { resolve(); return; }
    const done = () => { clearTimeout(timer); signal.removeEventListener('abort', done); resolve(); };
    const timer = setTimeout(done, ms);
    signal.addEventListener('abort', done, {once:true});
  });
}

export async function watchProgramChanges({wait, refresh, signal, onError = () => {}, delay = pause}) {
  let revision = '';

  while (!signal.aborted) {
    try {
      await refresh();
      break;
    } catch (error) {
      if (signal.aborted) return;
      onError(error);
      await delay(3000, signal);
    }
  }
  while (!signal.aborted) {
    try {
      const update = await wait(revision, signal);
      if (signal.aborted) return;
      if (!update || typeof update.cambio !== 'boolean' ||
          (typeof update.revision !== 'string' && !update.cambio)) throw new Error('Aviso de actualización inválido');

      await refresh();
      if (signal.aborted) return;
      if (typeof update.revision === 'string') revision = update.revision;
    } catch (error) {
      if (signal.aborted) return;
      onError(error);

      try { await refresh(); } catch (refreshError) { if (!signal.aborted) onError(refreshError); }
      if (!signal.aborted) await delay(3000, signal);
    }
  }
}
