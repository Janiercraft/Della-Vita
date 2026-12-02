import test from 'node:test';
import assert from 'node:assert/strict';
import {calculateAggregatedMetrics,aggregateCsv} from './reportRules.js';

test('indicadores oficiales preservan identidades, grupos y líneas sin sumar familiares',()=>{
  const data={beneficiariosUnicos:101,familiaresUnicos:12,conDiscapacidad:3,sinDocumento:4,vinculacionesActivas:8,atencionesActivas:5,seguimientosActivos:6,seguimientosPendientes:2,municipios:{Turbo:90,'Otro municipio':11},gruposPoblacionales:{'Sin registrar':101},lineasIntervencion:{health:4,economic:3,other:1},participacionesPorPrograma:{'Programa A':4,'Programa B':3,'Otro':1},tiposAtencion:{'Otras atenciones':5},semaforo:{urgentCount:2,upcomingCount:2,onTrackCount:1,noDateCount:1}};
  const m=calculateAggregatedMetrics(data);
  assert.equal(m.totalBeneficiaries,101);
  assert.equal(m.totalPeopleReached,101);
  assert.equal(m.linesBreakdown.humanitarian.count,0);
  assert.equal(m.linesBreakdown.health.count,4);
  assert.equal(m.linesBreakdown.other.count,1);
  assert.equal(m.pendingFollowUps,2);
  assert.ok(!aggregateCsv(m).includes('Programa A'));
  assert.throws(()=>calculateAggregatedMetrics(null));
});
