// Bundles src/ into dist/. Everything is served from our own site: no outside scripts, fonts or trackers.
import {build} from 'esbuild';
import {cp, readFile, rm, writeFile} from 'node:fs/promises';

process.chdir(import.meta.dirname);
// Vercel supplies the live address; it is needed for the picture shown when the link is shared
const host = process.env.VERCEL_PROJECT_PRODUCTION_URL;
const site = (process.env.SITE_URL || (host ? `https://${host}` : 'http://localhost:8080')).replace(/\/*$/, '/');
const {latest_version_name: version} = JSON.parse(await readFile('../manifest.json', 'utf8'));

await rm('dist', {recursive: true, force: true});
const out = await build({
  entryPoints: ['src/boot.js', 'src/style.css'], outdir: 'dist', entryNames: '[name]-[hash]', chunkNames: '[name]-[hash]', assetNames: '[name]-[hash]',
  bundle: true, splitting: true, format: 'esm', minify: true, metafile: true, target: ['chrome90', 'safari15', 'firefox100'], loader: {'.woff2': 'file'}, legalComments: 'linked',
});
const file = src => Object.entries(out.metafile.outputs).find(([, o]) => o.entryPoint === src)[0].replace('dist/', '');
const font = n => Object.keys(out.metafile.outputs).find(f => f.includes(n)).replace('dist/', '');
let html = await readFile('src/index.html', 'utf8');
for (const [k, v] of Object.entries({SITE: site, VERSION: version, BOOT: file('src/boot.js'), STYLE: file('src/style.css'), FONT: font('sour-gummy')})) html = html.replaceAll(`{{${k}}}`, v);
if (/\{\{/.test(html)) throw new Error('Unfilled placeholder in index.html');
await writeFile('dist/index.html', html);
await cp('src/img', 'dist/img', {recursive: true});
for (const [f, o] of Object.entries(out.metafile.outputs)) console.log(f, Math.round(o.bytes / 1024) + ' KB');
