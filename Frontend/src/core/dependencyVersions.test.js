import { readFileSync } from 'node:fs';
import assert from 'node:assert/strict';
import { test } from 'node:test';

const lock = JSON.parse(readFileSync(new URL('../../package-lock.json', import.meta.url), 'utf8'));
const manifest = JSON.parse(readFileSync(new URL('../../package.json', import.meta.url), 'utf8'));

test('React and React DOM share an exact runtime version', () => {
  assert.equal(manifest.dependencies.react, manifest.dependencies['react-dom']);
  assert.equal(lock.packages['node_modules/react'].version, lock.packages['node_modules/react-dom'].version);
  assert.equal(lock.packages['node_modules/react'].version, manifest.dependencies.react);
});
