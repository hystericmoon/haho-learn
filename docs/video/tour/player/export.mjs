// node export.mjs <film.json> <out dir | out.mp4> [--fps 60] [--from s] [--to s] [--scale 1] [--workers 1] [--stills t1,t2] [--plates dir[,dir]] [--part 4]
import {spawn, execFileSync} from 'node:child_process';
import {readFileSync, writeFileSync, mkdirSync, existsSync, renameSync} from 'node:fs';
import {createHash} from 'node:crypto';
import {fileURLToPath} from 'node:url';
import {dirname, join, resolve} from 'node:path';
import {chromium} from 'playwright-core';
import * as esbuild from 'esbuild';
import {serve} from './server.mjs';

const here = dirname(fileURLToPath(import.meta.url)), filmDir = resolve(here, '..');
const args = process.argv.slice(2), opt = {fps: 60, from: 0, scale: 1, workers: 1, part: 4}, pos = [];
for (let i = 0; i < args.length; i++) if (args[i].startsWith('--')) opt[args[i].slice(2)] = args[++i]; else pos.push(args[i]);
const [filmFile, out] = pos; if (!out) { console.error('usage: node export.mjs <film.json> <out dir|mp4> [options]'); process.exit(2); }
for (const k of ['fps', 'from', 'to', 'scale', 'workers', 'part']) if (opt[k] !== undefined) opt[k] = +opt[k];
const text = readFileSync(filmFile, 'utf8'), film = JSON.parse(text), scenes = JSON.parse(readFileSync(join(filmDir, 'scenes.json'), 'utf8'));
const length = film.scenes.reduce((a, s) => a + s.len, 0), to = Math.min(opt.to ?? length, length);
const plates = String(opt.plates ?? join(filmDir, 'out')).split(',').map(p => resolve(p));
await esbuild.build({entryPoints: [join(here, 'player.js')], bundle: true, minify: false, outfile: join(here, 'bundle.js'), nodePaths: [join(here, 'node_modules')], logLevel: 'warning'});
const W = Math.round(1080 * opt.scale), H = Math.round(1920 * opt.scale), mp4 = out.endsWith('.mp4');
const exe = process.env.CHROME || '/opt/pw-browsers/chromium';

async function open() {
  let sink = null;
  const site = await serve({film: filmDir, player: here, plates, onFrame: b => sink(b)});
  const browser = await chromium.launch({executablePath: exe, args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist']});
  const page = await browser.newPage({viewport: {width: W, height: H}}), errors = [];
  page.on('pageerror', e => errors.push(e.message));
  page.on('console', m => { if (m.type() === 'warning' && !/GPU stall|GL Driver/.test(m.text())) console.warn('page:', m.text()); if (m.type() === 'error' && !/404/.test(m.text())) { errors.push(m.text()); console.error('page:', m.text().slice(0, 2000)); } });
  await page.goto(site.url + '/p/page.html');
  await page.evaluate(([f, s, k]) => window.__init(f, s, k), [film, scenes, opt.scale]);
  const frame = async (t, on, jpeg = false) => { sink = on; await page.evaluate(([t, j]) => window.__export(t, j), [t, jpeg]); if (errors.length) throw new Error(errors.join('\n').slice(0, 3000)); };
  return {page, frame, close: async () => { await browser.close(); site.close(); }};
}
function ffmpeg(args) {
  const p = spawn('ffmpeg', ['-y', '-loglevel', 'error', ...args], {stdio: ['pipe', 'inherit', 'inherit']});
  const done = new Promise((ok, no) => p.on('close', c => c ? no(new Error('ffmpeg ' + c)) : ok()));
  return {p, done, write: async b => { if (!p.stdin.write(b)) await new Promise(ok => p.stdin.once('drain', ok)); }, end: () => { p.stdin.end(); return done; }};
}
const raw = ['-f', 'rawvideo', '-pix_fmt', 'rgba', '-s', `${W}x${H}`];
async function png(b, t, file) { await b.frame(t, async px => { const f = ffmpeg([...raw, '-i', '-', '-vf', 'vflip,format=rgb24', '-frames:v', '1', file]); await f.write(px); await f.end(); }); }

const t0 = Date.now();
if (opt.stills !== undefined) {
  mkdirSync(out, {recursive: true}); const b = await open();
  for (const s of String(opt.stills).split(',')) { const t1 = Date.now(), file = join(out, `t${(+s).toFixed(3)}.png`); await png(b, +s, file); console.log(file, ((Date.now() - t1) / 1000).toFixed(2) + 's'); }
  await b.close();
} else {
  const first = Math.round(opt.from * opt.fps), last = Math.round(to * opt.fps), per = Math.max(1, Math.round(opt.part * opt.fps)), parts = [];
  for (let a = first; a < last; a += per) parts.push([a, Math.min(a + per, last)]);
  const dir = mp4 ? out + '.parts' : out; mkdirSync(dir, {recursive: true});
  // a part is reused only if film, player and settings are unchanged
  const tag = createHash('sha1').update(text + readFileSync(join(here, 'player.js')) + [opt.fps, opt.scale, plates].join()).digest('hex').slice(0, 8);
  const todo = [...parts]; let count = 0;
  const worker = async () => {
    let b;
    for (let part; (part = todo.shift());) {
      const [a, z] = part, file = join(dir, mp4 ? `part_${tag}_${String(a).padStart(6, '0')}_${z}.mp4` : `done_${tag}_${a}_${z}`);
      if (existsSync(file)) continue;
      b ||= await open();
      const enc = mp4 && ffmpeg(['-f', 'image2pipe', '-c:v', 'mjpeg', '-framerate', String(opt.fps), '-i', '-', '-vf', 'scale=in_range=full:in_color_matrix=bt601:out_color_matrix=bt709:out_range=tv,format=yuv420p', '-c:v', 'libx264', '-preset', 'veryfast', '-crf', '10', '-threads', '2',
        '-color_range', 'tv', '-colorspace', 'bt709', '-color_primaries', 'bt709', '-color_trc', 'bt709', '-f', 'mp4', file + '.tmp']);
      const t1 = Date.now();
      for (let i = a; i < z; i++, count++) if (mp4) await b.frame(i / opt.fps, px => enc.write(px), true); else await png(b, i / opt.fps, join(dir, `f_${String(i).padStart(6, '0')}.png`));
      if (mp4) { await enc.end(); renameSync(file + '.tmp', file); } else writeFileSync(file, '');
      console.log(`frames ${a}-${z}: ${((Date.now() - t1) / 1000 / (z - a)).toFixed(3)} s/frame`);
    }
    await b?.close();
  };
  await Promise.all(Array.from({length: opt.workers}, worker));
  if (mp4) {
    writeFileSync(join(dir, 'list.txt'), parts.map(([a, z]) => `file 'part_${tag}_${String(a).padStart(6, '0')}_${z}.mp4'`).join('\n'));
    execFileSync('ffmpeg', ['-y', '-loglevel', 'error', '-f', 'concat', '-safe', '0', '-i', join(dir, 'list.txt'), '-c', 'copy', '-movflags', '+faststart', out], {stdio: 'inherit'});
  }
  console.log(`done ${out}: ${count} new frames in ${((Date.now() - t0) / 1000).toFixed(1)}s`);
}
