import { test } from 'node:test';
import assert from 'node:assert/strict';
import { existsSync } from 'node:fs';
import { programIllustration } from './programIllustration.js';
import { PROGRAMS_CATALOG } from '../../core/domain/programRules.js';

test('canonical and legacy program identifiers resolve to distinct local illustrations', () => {
  const paths = PROGRAMS_CATALOG.map(({ id }) => programIllustration(id));
  assert.equal(new Set(paths).size, 5);
  for (let i = 0; i < paths.length; i++) {
    assert.equal(paths[i], programIllustration('prog-00' + (i + 1)));
    assert.equal(paths[i], programIllustration(900 + i, PROGRAMS_CATALOG[i].code));
    assert.ok(existsSync(new URL('../../../public' + paths[i], import.meta.url)));
  }
});
test('unknown identifiers resolve to a safe local fallback', () => {
  assert.equal(programIllustration('https://example.test/image'), '/programs/prog-001.svg');
  assert.equal(programIllustration(null), '/programs/prog-001.svg');
});
