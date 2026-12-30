// Real taps, drags and keys on the built site. Run `npm run build` first.
import {open} from '../scripts/browser.mjs';

const TABLET = 'Mozilla/5.0 (Linux; Android 13; Tablet) AppleWebKit/537.36 Chrome/140 Safari/537.36';
let failed = 0;
const check = (name, ok, extra = '') => { if (!ok) failed++; console.log(ok ? 'PASS' : 'FAIL', name, ok ? '' : extra); };
const clean = (name, b) => { check(`${name}: no errors`, !b.errors.length, b.errors.join('\n')); check(`${name}: nothing loaded from other sites`, !b.outside.length, b.outside.join('\n')); };

async function world() {
  const b = await open({width: 760, height: 480, userAgent: TABLET}), {page: p, run} = b, st = () => p.evaluate(() => __haho.state);
  const at = q => p.evaluate(q => { const {w, cam, blobG} = __haho; cam.updateMatrixWorld(); const o = new Function('w', 'blobG', 'return ' + q)(w, blobG), v = o.getWorldPosition(cam.position.clone()).project(cam), r = document.querySelector('canvas').getBoundingClientRect(); return [r.left + (v.x + 1) / 2 * r.width, r.top + (1 - v.y) / 2 * r.height]; }, q);
  const right = () => p.evaluate(() => __haho.w.beads.filter(b => b.right).length), key = async (label, ...keys) => { await p.focus(`#hot [aria-label="${label}"]`); for (const k of keys) await p.keyboard.press(k); };
  const next = async (n, frames) => { await p.click('#next'); await run(frames); check(`arrow sails to island ${n}`, (await st()).docked === n, JSON.stringify(await st())); };
  await run(5);
  for (let i = 0; i < 3; i++) { await p.mouse.click(...await at('blobG')); await run(8); }
  check('three presses make the boat', (await st()).born);
  await next(1, 150);
  let [x, y] = await at('w.beads[4].s'); await p.mouse.move(x, y); await p.mouse.down(); await p.mouse.move(x + 30, y, {steps: 4}); await p.mouse.move(x + 90, y, {steps: 6}); await p.mouse.up(); await run(30);
  check('dragging slides one bead', await right() === 1, await right());
  await p.mouse.click(...await at('w.beads[5].s')); await run(30); check('tapping slides a row', await right() === 6, await right());
  await p.evaluate(() => __haho.w.reset()); await run(12); await key('Manik kuning', 'ArrowRight', 'ArrowRight', 'ArrowRight', 'ArrowLeft'); await run(20); check('keyboard slides beads one by one', await right() === 2 && (await st()).docked === 1, await right());
  await next(2, 240);
  await p.mouse.click(...await at('w.blocks[1].p.children[0]')); await run(60); check('tapping a letter sends it home', await p.evaluate(() => __haho.w.blocks[1].home === 1));
  await key('Huruf L', 'Enter'); await run(40); check('keyboard moves one letter', await p.evaluate(() => __haho.w.blocks[2].home === 1 && !__haho.w.blocks[0].home));
  await next(3, 330);
  await p.mouse.click(...await at('w.lamps[2].g.children[0]')); await run(10); check('tapping lights a lantern', await p.evaluate(() => __haho.w.lamps[2].on === 1));
  await key('Lentera 5', 'Space'); await run(12); check('keyboard lights one lantern', await p.evaluate(() => __haho.w.lamps[4].on === 1 && !__haho.w.lamps[3].on));
  await next(4, 300);
  await p.click('#go'); check('the last island opens the download sheet', await p.evaluate(() => document.getElementById('how').open)); await p.keyboard.press('Escape');
  const pos = () => p.evaluate(() => [__haho.bp.x, __haho.bp.z]), a = await pos(); await p.mouse.move(40, 465); await p.mouse.down(); await run(90); const c = await pos(); await p.mouse.up(); check('holding the sea steers', c[0] < a[0] - 3, JSON.stringify([a, c]));
  await p.evaluate(() => __haho.go(0)); await run(420); check('sails home', (await st()).docked === 0);
  await p.keyboard.down('ArrowRight'); await run(60); await p.keyboard.up('ArrowRight'); check('arrow keys steer', (await pos())[0] > 4);
  await p.evaluate(() => { const {bp, pick, tick} = __haho; __skip = 1; for (const s of pick) { bp.set(s.x, 0, s.z); tick(1 / 60); } __skip = 0; }); check('all stars can be collected', (await st()).got === 10);
  clean('world', b); await b.close();
}
async function phone() {
  const b = await open({width: 390, height: 780, userAgent: TABLET, hasTouch: true}), {page: p} = b; await b.run(3);
  await p.tap('#info'); check('parents sheet opens', await p.isVisible('#parents'));
  const pLink = await p.evaluate(() => { const a = document.querySelector('#parents .legal a'); const r = a?.getBoundingClientRect(); return a ? {href: a.getAttribute('href'), h: r.height, w: r.width} : null; });
  check('parents sheet links to privacy policy (>=48px)', pLink?.href === 'privasi.html' && pLink.h >= 48 && pLink.w >= 48, JSON.stringify(pLink));
  await p.tap('#get2'); check('it leads to the download', await p.isVisible('#how .cta') && !await p.isVisible('#parents'));
  const hLink = await p.evaluate(() => { const a = document.querySelector('#how .legal a'); const r = a?.getBoundingClientRect(); return a ? {href: a.getAttribute('href'), h: r.height, w: r.width} : null; });
  check('install sheet links to privacy policy (>=48px)', hLink?.href === 'privasi.html' && hLink.h >= 48 && hLink.w >= 48, JSON.stringify(hLink));
  check('download points at the latest release', await p.getAttribute('#how .cta', 'href') === 'https://github.com/hystericmoon/haho-learn/releases/latest/download/haho-learn-latest.apk'); await p.tap('#how .x');
  for (const w of [320, 390, 768]) { await p.setViewportSize({width: w, height: 780}); const out = await p.evaluate(() => [...document.querySelectorAll('header button,header a,#act button')].filter(e => { const r = e.getBoundingClientRect(); return r.width && (r.left < 0 || r.right > innerWidth || r.width < 44 || r.height < 44); }).map(e => e.id)); check(`buttons fit and are big enough at ${w}`, !out.length, out); }
  clean('phone', b); await b.close();
}
async function lowWindow() {
  const b = await open({width: 844, height: 390, userAgent: TABLET, hasTouch: true}), {page: p} = b;
  for (const [w, h] of [[667, 375], [844, 390], [900, 560], [1024, 600], [1280, 720]]) {
    await p.setViewportSize({width: w, height: h}); await b.run(3);
    const r = await p.evaluate(() => { const q = __haho.cam.position.clone(), bar = document.querySelector('header .right').getBoundingClientRect(); let l = 1e9, t = 1e9, hit = false;
      for (const {g, w: lw, base} of __haho.w.name) { const o = g.getWorldPosition(q.clone()), at = (x, y) => { const v = q.clone().set(o.x + x, o.y + y, o.z).project(__haho.cam); return [(v.x + 1) / 2 * innerWidth, (1 - v.y) / 2 * innerHeight]; };
        const [x0, y0] = at(-lw * base / 2, 1.036 * base), [x1] = at(lw * base / 2, 0); l = Math.min(l, x0); t = Math.min(t, y0); if (x1 > bar.left && y0 < bar.bottom) hit = true; }
      return {l: Math.round(l), t: Math.round(t), hit}; });
    check(`the name is whole and clear of the buttons at ${w}x${h}`, r.l > 0 && r.t > 0 && !r.hit, JSON.stringify(r));
  }
  for (const [w, h, end] of [[844, 390, 'low'], [1024, 600, 'low'], [1280, 720, 'wide'], [390, 780, 'tall']]) {
    await p.setViewportSize({width: w, height: h});
    check(`the still pictures fit ${w}x${h}`, await p.waitForFunction(end => document.querySelector('#poster img').currentSrc.endsWith(`start-${end}.webp`), end, {timeout: 5000}).then(() => true, () => false));
  }
  clean('low window', b); await b.close();
}
async function haho() {
  for (const [w, h] of [[1440, 900], [390, 844], [844, 390]]) {
    const b = await open({width: w, height: h, userAgent: TABLET}), {page: p} = b;
    await p.waitForFunction(() => __haho.haho, null, {timeout: 30000}); await p.evaluate(() => __haho.birth()); await b.run(70);
    const r = await p.evaluate(() => { const {haho, cam} = __haho; cam.updateMatrixWorld(); haho.body.updateWorldMatrix(true, false);
      const pts = [[-1, 1.9], [1, 1.9], [-1, 3.4], [1, 3.4]].map(([x, y]) => { const v = haho.body.localToWorld(cam.position.clone().set(x, y, 0)).project(cam); return [(v.x + 1) / 2 * innerWidth, (1 - v.y) / 2 * innerHeight]; });
      const xs = pts.map(q => q[0]), ys = pts.map(q => q[1]), box = {l: Math.min(...xs), r: Math.max(...xs), t: Math.min(...ys), b: Math.max(...ys)};
      const covered = [...document.querySelectorAll('header button,header a,#act button')].filter(e => { const q = e.getBoundingClientRect(); return q.width && q.left < box.r && q.right > box.l && q.top < box.b && q.bottom > box.t; }).map(e => e.id);
      return {...box, covered}; });
    check(`Haho's head is on screen and clear of the buttons at ${w}x${h}`, r.l > 0 && r.t > 0 && r.r < w && r.b < h && !r.covered.length, JSON.stringify(r));
    if (w === 1440) {
      const m = await p.evaluate(() => { const {haho} = __haho, boat = haho.g.parent, meshes = haho.body.children;
        return {inBoat: !!boat?.userData.flag && boat.visible, x: haho.g.position.x, z: haho.g.position.z, y: haho.g.position.y, meshes: meshes.length, tris: meshes.reduce((a, o) => a + o.geometry.index.count / 3, 0), names: [...haho.body.userData.parts, ...meshes.flatMap(o => [o.name, o.material.name])], label: document.querySelector('canvas').getAttribute('aria-label')}; });
      check('Haho stands in the boat, feet below the rim', m.inBoat && Math.abs(m.x) < 1.6 && Math.abs(m.z) < .6 && m.y < .85 && m.y > .2, JSON.stringify(m));
      check('Haho is two light meshes', m.meshes === 2 && m.tris > 5000 && m.tris < 12000, `${m.meshes} meshes, ${m.tris} triangles`);
      check('no part of Haho is a face feature', m.names.includes('skin') && !m.names.some(n => /face|eye|pupil|lash|brow|nose|mouth|lip|teeth|tongue|glasses|mata|alis|hidung|mulut/i.test(n)), m.names.join(' '));
      check('the picture has words for him', m.label.includes('Haho, anak berpeci'), m.label);
      const hop = await p.evaluate(() => { const {haho, tick} = __haho; haho.hop(); __skip = 1; let top = 0; for (let i = 0; i < 30; i++) { tick(1 / 30); top = Math.max(top, haho.g.position.y); } __skip = 0; return [top, haho.g.position.y]; });
      check('a press makes him hop and land again', hop[0] > .7 && Math.abs(hop[1] - .45) < .01, JSON.stringify(hop));
      clean('Haho', b);
    }
    await b.close();
  }
  const still = await open({width: 760, height: 480, userAgent: TABLET, reducedMotion: 'reduce'});
  await still.page.waitForFunction(() => __haho.haho); await still.page.evaluate(() => __haho.birth()); await still.run(30);
  check('with less motion he stays put', await still.page.evaluate(() => { const {haho, tick} = __haho, y = haho.g.position.y; haho.hop(); __skip = 1; tick(.2); __skip = 0; return haho.g.position.y === y && haho.g.children[0].quaternion.w === 1; }));
  await still.close();
  const b = await open({width: 760, height: 480, userAgent: TABLET}), {page: p} = b;
  await p.route('**/*.bin', r => r.abort()); await p.reload(); await p.waitForFunction(() => window.__haho && window.__haho.haho === null, null, {timeout: 60000});
  await p.evaluate(() => __haho.birth()); await b.run(30);
  check('if he cannot load, the boat sails empty and the page works', await p.evaluate(() => __haho.state.born && !document.body.classList.contains('flat') && !document.querySelector('canvas').getAttribute('aria-label').includes('anak')));
  check('empty boat: no script errors', !b.errors.filter(e => !/Failed to load resource/.test(e)).length, b.errors.join('\n')); await b.close();
}
async function privacy() {
  const b = await open({width: 390, height: 780, userAgent: TABLET, hasTouch: true, query: 'privasi.html', still: false}), {page: p} = b;
  const info = await p.evaluate(() => ({
    h1: document.querySelectorAll('h1').length,
    landmarks: !!document.querySelector('header') && !!document.querySelector('nav') && !!document.querySelector('main') && !!document.querySelector('footer'),
    hasApk: /\bapk\b/i.test(document.body.innerText),
    hasEmail: !!document.querySelector('a[href="mailto:mail@hahostudio.id"]'),
    hasMaker: document.body.innerText.includes('Haho Studios'),
  }));
  check('privacy page structure and copy', info.h1 === 1 && info.landmarks && !info.hasApk && info.hasEmail && info.hasMaker, JSON.stringify(info));
  await p.keyboard.press('Tab');
  check('keyboard Tab reaches skip link first', await p.evaluate(() => document.activeElement?.classList.contains('skip')));
  for (const w of [320, 390, 1280]) {
    await p.setViewportSize({width: w, height: 800});
    const res = await p.evaluate(() => {
      const bad = [...document.querySelectorAll('a:not(.skip),button')].filter(e => { const r = e.getBoundingClientRect(); return r.width < 48 || r.height < 48 || r.left < 0 || r.right > innerWidth; }).map(e => e.textContent.trim());
      return {overflow: document.documentElement.scrollWidth > innerWidth, bad};
    });
    check(`privacy page fits with >=48px targets at ${w}`, !res.overflow && !res.bad.length, JSON.stringify(res));
  }
  clean('privacy', b); await b.close();
}
async function desktop() { const b = await open({width: 1100, height: 700, userAgent: 'Mozilla/5.0 (Macintosh) Chrome/140', query: '?test#video'}), {page: p} = b; await p.evaluate(() => { __skip = 1; __haho.seek(27); __skip = 0; }); check('the video plays to the end', (await b.page.evaluate(() => __haho.state.ft)) >= 27); await p.evaluate(() => __haho.setMode('sail')); await p.click('#get'); check('computers get a QR code', await p.isVisible('#qr svg') && !await p.isVisible('.cta')); clean('desktop', b); await b.close(); }
async function live() { const b = await open({width: 480, height: 320, userAgent: TABLET, still: false}), {page: p} = b; await p.waitForSelector('body.ready'); await p.click('#next'); await p.waitForTimeout(6000); check('runs on its own', await p.evaluate(() => __haho.state.born)); clean('live', b); await b.close(); }
async function no3d() { const b = await open({width: 390, height: 780, userAgent: TABLET, query: '', args: ['--disable-3d-apis']}), {page: p} = b; await p.waitForSelector('body.flat'); check('without 3D: picture and download still work', await p.isVisible('#flat') && !await p.isVisible('#act')); await p.click('#get'); check('without 3D: sheet opens', await p.isVisible('#how .cta')); clean('without 3D', b); await b.close(); }

await Promise.all([world(), phone(), lowWindow(), privacy(), desktop(), live(), no3d()]);
await haho();
console.log(failed ? `${failed} failed` : 'All good'); process.exit(failed ? 1 : 0);
