import assert from 'node:assert/strict';
import { mkdir } from 'node:fs/promises';
import { createRequire } from 'node:module';
import { preview } from 'vite';
import { chromium } from 'playwright';

const require = createRequire(import.meta.url);
const evidence = process.env.PORTFOLIO_EVIDENCE || './qa-evidence';
await mkdir(evidence, { recursive: true });
const server = await preview({ preview: { host: '127.0.0.1', port: 0 } });
let browser;
try {
  const origin = 'http://127.0.0.1:' + server.httpServer.address().port;
  browser = await chromium.launch({ headless: true, ...(process.env.CHROME_PATH ? { executablePath: process.env.CHROME_PATH } : {}) });
  const page = await browser.newPage({ viewport: { width: 1440, height: 900 }, reducedMotion: 'reduce', serviceWorkers: 'block' });
  const errors = [];
  page.on('pageerror', error => errors.push(error.message));
  // The smoke test never uses a live API or external network.
  await page.route('**/*', route => route.request().url().startsWith(origin + '/') ? route.continue() : route.abort());
  await page.goto(origin, { waitUntil: 'networkidle' });
  await page.locator('.login-bg-img').waitFor();
  assert.ok(await page.locator('.login-bg-img').evaluate(image => image.complete && image.naturalWidth > 0));
  assert.equal(await page.locator('.logo-carousel-track').evaluate(element => getComputedStyle(element).animationName), 'none');
  assert.equal(await page.locator('.logo-carousel-nav-btn').first().getAttribute('aria-label'), 'Anterior');
  const files = ['favicon.svg', 'login-hero.svg', 'icon-192.png', 'icon-512.png',
    ...[1, 2, 3].map(n => 'hero/slide' + n + '.svg'),
    ...[1, 2, 3, 4, 5].map(n => 'programs/prog-00' + n + '.svg')];
  for (const file of files) {
    const decoded = await page.evaluate(async file => {
      const img = new Image();
      img.src = '/' + file;
      try { await img.decode(); return img.naturalWidth > 0; } catch { return false; }
    }, file);
    assert.ok(decoded, 'Asset failed to decode: ' + file);
  }
  const manifest = await (await page.request.get(origin + '/manifest.webmanifest')).json();
  assert.deepEqual(manifest.icons.map(icon => icon.src), ['/icon-192.png', '/icon-512.png']);
  await page.addScriptTag({ path: require.resolve('axe-core/axe.min.js') });
  for (const [width, height, label] of [[1440, 900, 'desktop'], [390, 844, 'mobile']]) {
    await page.setViewportSize({ width, height });
    assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1), label + ' horizontal overflow');
    await page.screenshot({ path: evidence + '/login-' + label + '.png', fullPage: true });
    const result = await page.evaluate(() => window.axe.run({ runOnly: { type: 'tag', values: ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'] } }));
    const violations = result.violations.map(({ id, impact, nodes }) => ({ id, impact, targets: nodes.map(node => node.target) }));
    console.log(label + ' accessibility:', JSON.stringify(violations));
    assert.equal(violations.length, 0, label + ' accessibility violations');
  }
  assert.equal(errors.length, 0, errors.join('; '));
  console.log('PASS: 12 visual assets, PWA manifest, desktop/mobile login, reduced motion, axe and runtime.');
} finally {
  if (browser) await browser.close();
  await new Promise(resolve => server.httpServer.close(resolve));
}
