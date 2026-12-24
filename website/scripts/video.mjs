// Exports the #video run as an mp4, frame by frame, so the result does not depend on how fast this machine is.
// Usage: node scripts/video.mjs <wide|tall> <out.mp4> [sharpness 1.5] [height 1080] [fps 60, or a divisor of it for a preview]
import {execFileSync, spawn} from 'node:child_process';
import {mkdir, writeFile} from 'node:fs/promises';
import {existsSync, renameSync} from 'node:fs';
import {open} from './browser.mjs';

const [shape, out, sharp = 1.5, small = 1080, fps = 60] = process.argv.slice(2), LEN = 27.5, WORKERS = 4, PARTS = 12;
const long = Math.round(small * 16 / 9 / 2) * 2, [width, height] = shape === 'tall' ? [+small, long] : [long, +small], frames = Math.round(LEN * fps), tmp = out + '.parts';
await mkdir(tmp, {recursive: true});
// phone apps cover the bottom of tall videos, so captions sit higher there
const css = `header,#film,#line,#act,#hot,#poster{display:none!important}body.film #stage{inset:0!important;transform:none!important;border-radius:0!important;width:100vw!important;height:100vh!important;aspect-ratio:auto!important}#cap{font-size:${shape === 'tall' ? '9vw' : '5.6vw'}!important;bottom:${shape === 'tall' ? 21 : 7}%!important}`;

async function film(first) {
  const b = await open({width, height, query: '?test#video'}), {page} = b;
  await page.addStyleTag({content: css}); await page.waitForTimeout(400);
  await page.evaluate(([sharp, len]) => { const fps = 60; // motion always runs at 60 steps a second
    let s = 7, now = 0; const later = [];
    Math.random = () => { s = s + 0x6D2B79F5 | 0; let t = Math.imul(s ^ s >>> 15, 1 | s); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; };
    performance.now = () => now * 1000; window.setTimeout = (f, ms = 0) => { later.push([now + ms / 1000, f]); return 0; };
    window.AudioContext = class extends OfflineAudioContext { constructor() { super(2, len * 48000, 48000); window.__ac = this; } get currentTime() { return now; } get state() { return 'running'; } resume() {} };
    window.__step = skip => { now += 1 / fps; for (let i = later.length; i--;) if (later[i][0] <= now) later.splice(i, 1)[0][1](); __skip = skip; __haho.tick(1 / fps);
      for (const a of document.getAnimations()) { if (!a.held) { a.pause(); a.held = 1; a.currentTime = 0; } else if ((a.currentTime += 1000 / fps) >= a.effect.getComputedTiming().endTime) a.finish(); } };
    __haho.sharp(sharp); document.getElementById('again').click();
  }, [+sharp, LEN]);
  await page.evaluate(n => { for (let i = 0; i < n; i++) __step(1); }, first * 60 / fps);
  return b;
}
const encode = (file, args) => { const p = spawn('ffmpeg', ['-y', '-loglevel', 'error', '-f', 'image2pipe', '-framerate', fps, '-c:v', 'mjpeg', '-i', '-', ...args, file], {stdio: ['pipe', 'inherit', 'inherit']}); return {p, done: new Promise((ok, no) => p.on('close', c => c ? no(new Error('ffmpeg ' + c)) : ok()))}; };

async function sound() {
  const b = await film(frames), wav = await b.page.evaluate(async () => {
    const a = await OfflineAudioContext.prototype.startRendering.call(__ac), n = a.length, v = new DataView(new ArrayBuffer(44 + n * 4)), t = (o, s) => [...s].forEach((c, i) => v.setUint8(o + i, c.charCodeAt(0)));
    t(0, 'RIFF'); v.setUint32(4, 36 + n * 4, true); t(8, 'WAVEfmt '); v.setUint32(16, 16, true); v.setUint16(20, 1, true); v.setUint16(22, 2, true); v.setUint32(24, 48000, true); v.setUint32(28, 192000, true); v.setUint16(32, 4, true); v.setUint16(34, 16, true); t(36, 'data'); v.setUint32(40, n * 4, true);
    const c = [a.getChannelData(0), a.getChannelData(1)]; let top = 0; for (const d of c) for (const x of d) top = Math.max(top, Math.abs(x)); for (let i = 0; i < n; i++) for (let k = 0; k < 2; k++) v.setInt16(44 + i * 4 + k * 2, c[k][i] / top * .75 * 32767, true);
    let s = ''; const u = new Uint8Array(v.buffer); for (let i = 0; i < u.length; i += 32768) s += String.fromCharCode(...u.subarray(i, i + 32768)); return btoa(s);
  });
  await writeFile(tmp + '/sound.wav', Buffer.from(wav, 'base64')); if (b.errors.length) throw new Error(b.errors.join('\n')); await b.close();
}

const cuts = Array.from({length: PARTS + 1}, (_, i) => Math.round(frames * i / PARTS)), todo = [...Array(PARTS).keys()], t0 = Date.now();
async function worker() {
  for (let k; (k = todo.shift()) !== undefined;) {
    const file = `${tmp}/${k}.mp4`; if (existsSync(file)) continue; // finished parts survive a restart
    const b = await film(cuts[k]), {p, done} = encode(file + '.tmp.mp4', ['-vf', 'scale=in_range=full:out_range=tv:out_color_matrix=bt709,format=yuv420p', '-c:v', 'libx264', '-preset', 'veryfast', '-crf', '10']);
    for (let i = cuts[k]; i < cuts[k + 1]; i++) {
      await b.page.evaluate(n => { while (--n) __step(1); __step(0); const g = document.querySelector('canvas').getContext('webgl2'); g.readPixels(0, 0, 1, 1, g.RGBA, g.UNSIGNED_BYTE, new Uint8Array(4)); }, 60 / fps);
      if (!p.stdin.write(await b.page.screenshot({type: 'jpeg', quality: 96, timeout: 120000}))) await new Promise(ok => p.stdin.once('drain', ok));
    }
    p.stdin.end(); await done; if (b.errors.length) throw new Error(b.errors.join('\n')); await b.close(); renameSync(file + '.tmp.mp4', file); console.log(shape, `part ${k + 1}/${PARTS}`, Math.round((Date.now() - t0) / 1000) + 's');
  }
}
await sound(); await Promise.all(Array.from({length: WORKERS}, worker));
await writeFile(tmp + '/list.txt', [...Array(PARTS).keys()].map(k => `file '${k}.mp4'`).join('\n'));
execFileSync('ffmpeg', ['-y', '-loglevel', 'error', '-f', 'concat', '-safe', '0', '-i', tmp + '/list.txt', '-i', tmp + '/sound.wav', '-c:v', 'libx264', '-preset', 'slow', '-crf', '18', '-maxrate', '16M', '-bufsize', '32M', '-pix_fmt', 'yuv420p', '-color_range', 'tv', '-colorspace', 'bt709', '-color_primaries', 'bt709', '-color_trc', 'bt709',
  '-af', `afade=t=in:d=0.4,afade=t=out:st=${LEN - 1}:d=1`, '-c:a', 'aac', '-b:a', '192k', '-shortest', '-movflags', '+faststart', out], {stdio: 'inherit'});
console.log('done', out);
