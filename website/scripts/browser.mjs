// Chrome without a graphics chip, with a stepped clock so results do not depend on machine speed.
import {existsSync} from 'node:fs';
import {chromium} from 'playwright-core';
import {serve} from './serve.mjs';

const local = '/opt/pw-browsers/chromium';
export async function open({width, height, query = '?test', still = true, args = [], ...ctx}) {
  const site = await serve(), exe = process.env.CHROME || (existsSync(local) ? local : undefined);
  const browser = await chromium.launch({...(exe ? {executablePath: exe} : {channel: 'chrome'}), args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist', ...args]});
  const page = await browser.newPage({viewport: {width, height}, ...ctx}), errors = [], outside = [];
  page.on('pageerror', e => errors.push(e.message)); page.on('console', m => { if (m.type() === 'error') errors.push(m.text()); });
  page.on('request', r => { if (!/^(http:\/\/localhost|data:|blob:)/.test(r.url())) outside.push(r.url()); });
  if (still) await page.addInitScript(() => { window.__still = 1; });
  await page.goto(site.url + query);
  if (query.includes('test')) await page.waitForFunction(() => window.__haho, null, {timeout: 60000});
  const run = n => page.evaluate(n => { window.__skip = 1; for (let i = 0; i < n; i++) __haho.tick(1 / 30); window.__skip = 0; }, n);
  const snap = async o => { await page.evaluate(() => { __haho.tick(1 / 60); const g = document.querySelector('canvas').getContext('webgl2'); g.readPixels(0, 0, 1, 1, g.RGBA, g.UNSIGNED_BYTE, new Uint8Array(4)); }); return page.screenshot({timeout: 60000, ...o}); };
  return {page, run, snap, errors, outside, close: async () => { await browser.close(); site.close(); }};
}
