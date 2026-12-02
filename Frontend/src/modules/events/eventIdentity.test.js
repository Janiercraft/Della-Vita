import test from 'node:test';
import assert from 'node:assert/strict';
import { eventTitle } from './eventIdentity.js';
test('event and participant identities remain distinct', () => {
  assert.equal(eventTitle({nombre:'Taller de emprendimiento',nombreBeneficiario:'Beneficiario Sintetico'}),'Taller de emprendimiento');
  assert.equal(eventTitle({nombre:'Beneficiario Sintetico',nombreEvento:'Taller de salud'},true),'Taller de salud');
  assert.equal(eventTitle({nombreBeneficiario:'Beneficiario Sintetico'}),'Evento sin nombre');
  assert.equal(eventTitle({nombre:'Beneficiario Sintetico'},true),'Evento sin nombre');
});
