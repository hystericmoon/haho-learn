import {build} from 'esbuild'; import {chromium} from 'playwright-core'; import {writeFileSync, mkdirSync} from 'node:fs';
await build({entryPoints: ['exp.js'], bundle: true, format: 'iife', outfile: 'dist/exp.out.js', logLevel: 'error'});
const b = await chromium.launch({executablePath: '/opt/pw-browsers/chromium'}), p = await b.newPage(); p.on('pageerror', e => console.log(e.message)); p.on('console', m => m.type() === 'error' && console.log(m.text()));
await p.goto('about:blank'); await p.addScriptTag({path: 'dist/exp.out.js'}); const r = await p.evaluate(() => __go()); mkdirSync('../../bl/glb', {recursive: true});
for (const [k, v] of Object.entries(r)) { writeFileSync(`../../bl/glb/${k}.glb`, Buffer.from(v, 'base64')); console.log(k, v.length); } await b.close();
