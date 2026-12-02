const count = n => {
  if (!Number.isSafeInteger(n) || n < 0) throw new Error('Indicador no válido');
  return n;
};

export function calculateAggregatedMetrics(summary) {
  if (!summary) throw new Error('Resumen no disponible');
  const totalBeneficiaries = count(summary.beneficiariosUnicos);
  const withDisabilityCount = count(summary.conDiscapacidad);
  const lines = {
    humanitarian: { label: 'Asistencia humanitaria y protección', target: 6700, color: '#116C48', bg: '#E8F7F1' },
    health: { label: 'Salud y bienestar', target: 2911, color: '#1D6FBA', bg: '#EBF3FC' },
    economic: { label: 'Integración socioeconómica', target: 1836, color: '#096669', bg: '#E5F6F6' },
    other: { label: 'Otra línea o sin clasificar', target: null, color: '#475569', bg: '#F1F5F9' }
  };
  const linesBreakdown = Object.fromEntries(Object.entries(lines).map(([key, value]) => [key, {...value,count:count(summary.lineasIntervencion[key] ?? 0)}]));
  return {
    totalBeneficiaries,
    totalFamilyMembers: count(summary.familiaresUnicos),
    totalPeopleReached: totalBeneficiaries,
    municipalityCounts: summary.municipios,
    populationGroups: summary.gruposPoblacionales,
    withDisabilityCount,
    disabilityPercentage: totalBeneficiaries ? Math.round(100*withDisabilityCount/totalBeneficiaries) : 0,
    undocumentedCount: count(summary.sinDocumento),
    totalEnrollments: count(summary.vinculacionesActivas),
    linesBreakdown,
    programsBreakdown: summary.participacionesPorPrograma,
    totalAttentions: count(summary.atencionesActivas),
    attentionCategories: summary.tiposAtencion,
    totalFollowUps: count(summary.seguimientosActivos),
    pendingFollowUps: count(summary.seguimientosPendientes),
    trafficLightStats: summary.semaforo
  };
}

export function aggregateCsv(metrics) {
  const rows=[['Indicador','Cantidad'],['Beneficiarios únicos',metrics.totalBeneficiaries],['Vinculaciones activas',metrics.totalEnrollments],['Atenciones registradas activas',metrics.totalAttentions],['Seguimientos pendientes',metrics.pendingFollowUps]];
  for(const line of Object.values(metrics.linesBreakdown)) rows.push([line.label,line.count]);
  return rows.map(row=>row.join(',')).join('\r\n')+'\r\n';
}
