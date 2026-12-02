import React, {useEffect, useState} from 'react';
import {apiAdapter} from '../../../core/adapters/apiAdapter';

const style = {padding: '0.5rem 0.75rem', border: '1px solid #A77A31', borderRadius: 8, background: '#fff', color: '#684710'};
const fullName = p => [p?.primerNombre, p?.segundoNombre, p?.primerApellido, p?.segundoApellido].filter(Boolean).join(' ') || 'Nombre no disponible';
const parse = value => { try { return JSON.parse(value) || {}; } catch { return {}; } };
const candidateIds = row => [...new Set(String(row.candidatos || '').split(',').map(x=>x.trim()).filter(x=>/^\d+$/.test(x)))];

export function ImportReviewPanel({batch, onResolved, onBusyChange}) {
  const [page, setPage] = useState(0);
  const [result, setResult] = useState(null);
  const [selected, setSelected] = useState(null);
  const [candidates, setCandidates] = useState(null);
  const [action, setAction] = useState('');
  const [target, setTarget] = useState('');
  const [reason, setReason] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [revision, setRevision] = useState(0);
  const requestKey = batch.id + ':' + page + ':' + revision;
  const [previousRequestKey, setPreviousRequestKey] = useState(requestKey);
  if (previousRequestKey !== requestKey) {
    setPreviousRequestKey(requestKey);
    setResult(null);
    setError('');
  }
  useEffect(() => {
    let alive = true;
    apiAdapter.getFilasImportacion(batch.id, page, 10, 'PENDIENTE').then(data => {
      if (!alive) return;
      if (page > 0 && !(data?.content || []).length) { setPage(page-1); return; }
      setResult(data);
    }).catch(e => { if (alive) setError(e.message || 'No se pudieron consultar las filas.'); });
    return () => {alive = false;};
  }, [batch.id, page, revision]);
  const choose = async row => {
    setSelected(row); setCandidates(null); setAction(''); setTarget(''); setReason(''); setError('');
    setBusy(true); onBusyChange(true);
    try {
      const ids = candidateIds(row);
      if (!ids.length) throw new Error('No hay candidatos identificados. Consulte el reporte antes de decidir.');
      const list = await Promise.all(ids.map(id => apiAdapter.getBeneficiarioImportacion(id)));
      if (list.some(p => !p?.id)) throw new Error('No se pudo verificar uno de los candidatos.');
      setCandidates(list);
    } catch(e) { setError(e.message || 'No fue posible consultar las coincidencias.'); }
    finally { setBusy(false); onBusyChange(false); }
  };
  const resolve = async () => {
    if (!selected || !candidates || !action || !reason.trim() || (action === 'VINCULAR' && !target) || busy) return;
    const labels = {CREAR:'crear una persona diferente', VINCULAR:'vincular al beneficiario seleccionado sin modificar su ficha', OMITIR:'omitir esta fila'};
    if (!window.confirm('¿Confirmas ' + labels[action] + ' para la fila ' + selected.numeroFila + '?')) return;
    setBusy(true); onBusyChange(true); setError('');
    try {
      const updated = await apiAdapter.resolverFilaImportacion(batch.id, selected.id, {
        accion: action, motivo: reason.trim(), ...(action === 'VINCULAR' ? {idBeneficiario: Number(target)} : {})
      });
      setSelected(null); setCandidates(null); setAction(''); setTarget(''); setReason('');
      setRevision(v=>v+1);
      await onResolved(updated);
    } catch(e) { setError(e.message || 'No fue posible registrar la decisión.'); }
    finally {setBusy(false); onBusyChange(false);}
  };
  const source = parse(selected?.normalizados);
  return <section aria-label="Revisión de importación" style={{marginTop:'0.8rem', padding:'0.9rem', background:'#fffdf5', border:'1px solid #E7CF9B', borderRadius:10}}>
    <strong>Revisar posibles coincidencias</strong>
    <p style={{fontSize:'0.82rem'}}>Una coincidencia de nombre no demuestra que sea la misma persona. Compara los datos y registra tu decisión. No se fusionan fichas automáticamente.</p>
    {error && <p role="alert" style={{color:'#991B1B'}}>{error}</p>}
    {!result && !error && <p role="status">Cargando filas pendientes…</p>}
    {!result && error && <button type="button" style={style} onClick={()=>setRevision(v=>v+1)}>Reintentar consulta</button>}
    {result && <div style={{display:'grid', gap:6}}>
      {(result.content || []).map(row=><button key={row.id} type="button" style={{...style,textAlign:'left',background:selected?.id===row.id?'#FFF0CC':'#fff'}} disabled={busy} onClick={()=>choose(row)}>Fila {row.numeroFila} · {fullName(parse(row.normalizados))} — {row.motivo}</button>)}
      {!result.content?.length && <p>No quedan filas pendientes en esta página.</p>}
      <div style={{display:'flex',gap:8,alignItems:'center',flexWrap:'wrap'}}>
        <button type="button" style={style} disabled={busy||page===0} onClick={()=>{setSelected(null);setPage(p=>p-1);}}>Anterior</button>
        <span>{page+1} / {Math.max(1,result.totalPages||0)}</span>
        <button type="button" style={style} disabled={busy||page+1>=(result.totalPages||0)} onClick={()=>{setSelected(null);setPage(p=>p+1);}}>Siguiente</button>
      </div>
    </div>}
    {selected && <div style={{marginTop:'1rem',display:'grid',gap:8}}>
      <strong>Fila {selected.numeroFila}: {fullName(source)}</strong>
      <div>Documento: {source.numeroDocumento ? [source.tipoDocumento,source.numeroDocumento].filter(Boolean).join(' ') : 'Sin documento'} · Municipio: {source.municipio || 'No informado'} · Nacimiento: {source.fechaNacimiento || 'No informado'}</div>
      <strong>Registros existentes que podrían coincidir</strong>
      {busy && !candidates && <p role="status">Consultando candidatos…</p>}
      {candidates?.map(p=><div key={p.id} style={{padding:8,border:'1px solid #E7CF9B',borderRadius:6}}>
        <strong>{fullName(p)}</strong> · ID {p.id} · {p.codigoInterno || 'Sin código'}
        <div>Documento: {p.numeroDocumento ? [p.tipoDocumento,p.numeroDocumento].filter(Boolean).join(' ') : 'Sin documento'} · Municipio: {p.municipio || 'No informado'} · Nacimiento: {p.fechaNacimiento || 'No informado'} · {p.activo===false?'Inactivo':'Activo'}</div>
      </div>)}
      {candidates && <div style={{display:'grid',gap:8}}>
        <label>Decisión <select value={action} disabled={busy} onChange={e=>{setAction(e.target.value);setTarget('');}}>
          <option value="">Seleccionar decisión</option><option value="CREAR">Crear: son personas diferentes</option><option value="VINCULAR">Vincular: es la misma persona</option><option value="OMITIR">Omitir: no corresponde importar</option>
        </select></label>
        {action==='VINCULAR' && <label>Beneficiario existente <select value={target} disabled={busy} onChange={e=>setTarget(e.target.value)}>
          <option value="">Seleccionar candidato</option>{candidates.map(p=><option key={p.id} value={p.id}>{fullName(p)} — ID {p.id}</option>)}
        </select></label>}
        <label>Motivo de la decisión <textarea style={{display:'block',width:'100%',maxWidth:650}} value={reason} maxLength={500} disabled={busy} onChange={e=>setReason(e.target.value)} placeholder="Indica qué evidencia permitió confirmar la identidad o justificar la omisión." /></label>
        <button type="button" style={style} disabled={busy||!action||!reason.trim()||(action==='VINCULAR'&&!target)} onClick={resolve}>Guardar decisión</button>
      </div>}
    </div>}
  </section>;
}
