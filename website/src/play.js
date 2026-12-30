// Haho Learn clay world: one sea to explore, guided or free. Open the page with #video for the filmed run through the same scene.
// Built for 60 frames a second: waves run on the graphics chip, no second glass render, resolution adapts.
import * as T from 'three';
import {RoomEnvironment} from 'three/addons/environments/RoomEnvironment.js';
import {glass, mesh, ball, star, bake, dent, finish, calm, play, wake, mute, sea as seaVol, audio} from './kit.js';
import {anyOpen, show} from './sheets.js';
import {toys, toy, makeSea, makeBoat, makeWorld, addHaho} from './world.js';
import hahoUrl from './haho.bin';

const $ = id => document.getElementById(id), stage = $('stage'), clamp = (v, a, b) => Math.min(b, Math.max(a, v)), lerp = (a, b, k) => a + (b - a) * k, V = (x, y, z) => new T.Vector3(x, y, z);
const say = s => { $('live').textContent = s; };

// ---------- renderer, light, sky
{ // soft shadows from 4 samples instead of three's 17
  const c = T.ShaderChunk.shadowmap_pars_fragment, i = c.indexOf('#if defined( SHADOWMAP_TYPE_PCF )'), j = c.indexOf('#elif defined( SHADOWMAP_TYPE_PCF_SOFT )', i);
  T.ShaderChunk.shadowmap_pars_fragment = c.slice(0, i) + `#if defined( SHADOWMAP_TYPE_PCF )
vec2 px = .75 / shadowMapSize;
shadow = (texture2DCompare(shadowMap, shadowCoord.xy + px * vec2(-1., -.4), shadowCoord.z) + texture2DCompare(shadowMap, shadowCoord.xy + px * vec2(.4, -1.), shadowCoord.z) + texture2DCompare(shadowMap, shadowCoord.xy + px * vec2(1., .4), shadowCoord.z) + texture2DCompare(shadowMap, shadowCoord.xy + px * vec2(-.4, 1.), shadowCoord.z)) * .25;
` + c.slice(j);
}
const ren = new T.WebGLRenderer({antialias: true, powerPreference: 'high-performance'});
ren.shadowMap.enabled = true; ren.shadowMap.type = T.PCFShadowMap; ren.shadowMap.autoUpdate = false; ren.toneMapping = T.LinearToneMapping; ren.toneMappingExposure = 1;
stage.prepend(ren.domElement); const cv = ren.domElement; cv.tabIndex = 0; cv.setAttribute('role', 'application'); label(false);
function label(boy) { cv.setAttribute('aria-label', `Dunia tanah liat Haho Learn.${boy ? ' Haho, anak berpeci putih dan bersyal merah, berdiri di perahunya sambil mengangkat pensil merah.' : ''} Tombol panah untuk berlayar.`); }
const scene = new T.Scene(), cam = new T.PerspectiveCamera(32, 1, .5, 140);
scene.environment = new T.PMREMGenerator(ren).fromScene(new RoomEnvironment(), .04).texture; scene.environmentIntensity = .42;
const hemi = new T.HemisphereLight('#ffffff', '#ffcf9a', .75), key = new T.DirectionalLight('#fff0d6', 2.5); scene.add(hemi, key, key.target);
key.castShadow = true; key.shadow.mapSize.set(1024, 1024); Object.assign(key.shadow.camera, {left: -13, right: 13, top: 12, bottom: -11, near: 1, far: 50}); key.shadow.bias = -.0006; key.shadow.normalBias = .06; key.shadow.radius = 3;
const lampLight = new T.PointLight('#ffa640', 0, 16, 1.4); scene.add(lampLight);
const skyU = {a: {value: new T.Color()}, b: {value: new T.Color()}};
const sky = new T.Mesh(new T.SphereGeometry(110, 24, 16), new T.ShaderMaterial({side: T.BackSide, depthWrite: false, uniforms: skyU, vertexShader: 'varying vec3 p;void main(){p=normalize(position);gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);}', fragmentShader: 'uniform vec3 a,b;varying vec3 p;void main(){gl_FragColor=vec4(mix(b,a,smoothstep(-.02,.42,p.y)),1.);\n#include <colorspace_fragment>\n}'}));
sky.renderOrder = 3; sky.frustumCulled = false; scene.add(sky); scene.fog = new T.Fog('#ffffff', 30, 74);
const DAY = [new T.Color('#45b8ee'), new T.Color('#e4f7fb')], DUSK = [new T.Color('#7d6bd6'), new T.Color('#ffb98f')];

// ---------- things
const tex = await new T.TextureLoader().loadAsync('img/screen.webp'); tex.colorSpace = T.SRGBColorSpace; tex.anisotropy = 8;
const w = makeWorld(tex, say), sea = makeSea(skyU), boat = makeBoat(), blob = ball(1.25, 'coral'), blobG = new T.Group();
blobG.add(blob); scene.add(w.W, sea, boat, blobG); const blobToy = toy(blobG, null), boatToy = toy(boat.scale.setScalar(.84) && boat, () => { play('splash'); haho?.hop(); });
let haho = null; // comes after the scene: without him the boat sails empty
w.btn.tap = () => { burst(); how(); };

// ---------- places
const LINE = [V(0, 0, -4), V(17, 0, -4), V(34, 0, -4), V(51, 0, -4), V(68, 0, -4)], MAP = [V(0, 0, -4), V(19, 0, -10), V(40, 0, -4), V(31, 0, -38), V(6, 0, -40)];
const ACT = ['Tekan tanah liat', 'Geser manik', 'Susun kata', 'Nyalakan lentera', 'Pasang'];
let mode = 'sail', born = false, stop = 0, docked = 0, presses = 0, blend = 1;
const bp = V(0, 0, 2), bv = V(0, 0, 0), acc = V(0, 0, 0), berth = V(0, 0, 0); let heading = 0, goal = null, auto = false, got = 0, narrow = 1;
const dock = (i, v) => { v.copy(MAP[i]); return i ? v.add(narrow > 1.3 ? tmp.set(-1.6, 0, 10.5) : tmp.set(-5.2, 0, 4.9)) : v.add(tmp.set(0, 0, narrow > 1.3 ? 9.5 : 6)); }, tmp = V(0, 0, 0);

function birth() {
  if (born) return; born = true; play('squish'); setTimeout(() => play('pop'), 160); boat.scale.setScalar(.01); popIn = 0; boatToy.v = 6; w.name.forEach((l, i) => setTimeout(() => { l.spin = 1; }, 120 + i * 60)); burst(bp.clone().setY(1.6), 10); say(haho ? 'Perahu! Haho naik perahu.' : 'Perahu!'); ui();
}
let popIn = 1;
blobToy.tap = () => { presses++; if (presses >= 3) birth(); };

// roam stars in glass bubbles
const BUB = new T.SphereGeometry(.95, 22, 16), BUBM = glass('#eafcff', {base: .1, pool: .1});
const starsG = new T.Group(); scene.add(starsG);
const pick = [[9, -1], [11, -7], [27.5, 1], [31, 3], [34, -14], [21.5, -24], [17, -31], [15.5, -37], [-7, -16], [16, -19]].map(([x, z]) => { const g = new T.Group(), s = star(.52, 'sun'); s.castShadow = false; g.add(s, mesh(BUB, BUBM)); g.position.set(x, 1.5, z); starsG.add(g); return {g, s, x, z, got: 0, k: 1}; });

// confetti of little clay bits
const bits = Array.from({length: 26}, (_, i) => { const m = i % 3 ? ball(.13, ['coral', 'sun', 'aqua', 'pink', 'lime'][i % 5]) : star(.24, 'sun'); m.visible = false; scene.add(m); return {m, v: V(0, 0, 0), l: 0}; });
function burst(p, n = 26) { p ||= w.isles[4].position.clone().add(V(0, 2, 2)); bits.slice(0, n).forEach(b => { b.m.visible = true; b.m.position.copy(p); b.v.set(Math.random() * 9 - 4.5, 6 + Math.random() * 7, Math.random() * 5); b.l = 1.5; }); }

// ---------- fingers
const ray = new T.Raycaster(), ptr = new T.Vector2(), plane = new T.Plane(), hitP = V(0, 0, 0); let held = null, pin = 0;
const live = () => [w.W, ...(born ? [boat] : [blobG])];
function aim(e) { const r = cv.getBoundingClientRect(); ptr.set((e.clientX - r.left) / r.width * 2 - 1, 1 - (e.clientY - r.top) / r.height * 2); ray.setFromCamera(ptr, cam); }
function press(p, k = .27) { dent.set(p.x, p.y, p.z, .02); pin = k; } // one shallow dent only: two, or the double glint of a deep one, would read as eyes
cv.addEventListener('pointerdown', e => {
  wake(); if (mode === 'film') return; cv.setPointerCapture(e.pointerId); aim(e); held = {x: e.clientX, y: e.clientY, moved: 0};
  const h = ray.intersectObjects(live(), true)[0]; let o = h?.object;
  if (o?.userData.bead) { held.bead = o.userData.bead; const n = V(0, 0, 0), q = o.getWorldPosition(V(0, 0, 0)); cam.getWorldDirection(n); n.y = 0; plane.setFromNormalAndCoplanarPoint(n.normalize(), q); ray.ray.intersectPlane(plane, hitP); held.off = held.bead.x - w.ab.worldToLocal(hitP.clone()).x; play('wood'); return; }
  while (o && !o.userData.toy) o = o.parent;
  if (o) { const t = o.userData.toy; held.toy = t; t.hold = t.soft ? .06 : .2; play(t.snd); if (!t.soft) press(h.point); }
  else if (h) { press(h.point); play('squish'); }
  else if (born) { held.steer = true; play('splash'); steer(); } else play('splash');
});
const SEA = new T.Plane(V(0, 1, 0), -.4);
function steer() { ray.setFromCamera(ptr, cam); if (ray.ray.intersectPlane(SEA, hitP) && hitP.distanceTo(bp) < 60) { (goal ||= V(0, 0, 0)).set(hitP.x, 0, hitP.z); goal.stuck = 0; auto = false; } }
cv.addEventListener('pointermove', e => {
  if (!held) return; const dx = e.clientX - held.x; held.moved = Math.max(held.moved, Math.hypot(dx, e.clientY - held.y)); aim(e);
  if (held.toy === boatToy && held.moved > 14) { boatToy.hold = 0; held.toy = null; held.steer = true; } // drag the boat to steer it
  if (held.bead) { if (held.moved > 5 && ray.ray.intersectPlane(plane, hitP)) w.dragBead(held.bead, w.ab.worldToLocal(hitP.clone()).x + held.off); }
});
const drop = () => {
  if (!held) return; const h = held; held = null; if (pin > 0) pin = -1;
  if (h.bead) { h.moved > 5 ? w.dropBead(h.bead) : w.slide(h.bead, !h.bead.right); return; }
  if (h.toy) { h.toy.hold = 0; h.toy.v += 5; if (h.moved < 14) h.toy.tap?.(h.toy); }
};
cv.addEventListener('pointerup', drop); cv.addEventListener('pointercancel', drop);
let wheelT = 0; cv.addEventListener('wheel', e => { e.preventDefault(); if (mode !== 'sail') return; const n = performance.now(), d = Math.abs(e.deltaY) > Math.abs(e.deltaX) ? e.deltaY : e.deltaX; if (n - wheelT < 650 || Math.abs(d) < 8) return; wheelT = n; go(stop + Math.sign(d)); }, {passive: false});
const keys = {}; addEventListener('keydown', e => { if (anyOpen()) return; if (!e.target.closest?.('[data-slide]')) keys[e.key] = 1; if (document.activeElement === cv && (e.key === 'Enter' || e.key === ' ')) { e.preventDefault(); $('go').click(); } });
addEventListener('keyup', e => { delete keys[e.key]; }); addEventListener('blur', () => { for (const k in keys) delete keys[k]; });

function go(n) { n = clamp(n, 0, 4); if (!born && n > 0) birth(); play('splash'); stop = n; goal = dock(n, V(0, 0, 0)); goal.stuck = 0; auto = true; ui(); }
function doStop(n) { // the button does what a finger would do
  if (n === 0) { if (!born) { const p = blobG.position; press(V(p.x + .3, p.y + .4, p.z + 1.2)); setTimeout(() => { pin = -1; }, 200); play('squish'); blobToy.v = 8; blobToy.tap(); } else w.name.forEach((l, i) => setTimeout(() => { l.spin = 1; l.v = 8; play('pop'); }, i * 80)); }
  if (n === 1) { const left = w.beads.filter(b => !b.right); if (left.length) { const r = left[0].r, row = left.filter(b => b.r === r); w.slide(row[Math.max(0, row.length - 1 - Math.floor(Math.random() * 3))], true); } else [0, 5, 10].forEach((k, i) => w.slide(w.beads[k + 4], false, i * .15)); }
  if (n === 2) { const b = w.blocks.find(b => !b.home && b.t === 1); if (b) w.hop(b); else if (w.blocks.every(b => b.home)) w.blocks.forEach((b, i) => setTimeout(() => w.hop(b, 0), i * 120)); }
  if (n === 3) { const l = w.lamps.find(l => !l.on); if (l) { l.set(1); play('ting'); } else w.lamps.forEach((l, i) => setTimeout(() => { l.set(0); play('ting'); }, i * 90)); }
  if (n === 4) { w.btn.v = 8; play('squish'); w.btn.tap(); }
}
$('go').onclick = () => { wake(); if (docked >= 0) return doStop(docked); const n = pick.filter(s => !s.got).sort((a, b) => Math.hypot(a.x - bp.x, a.z - bp.z) - Math.hypot(b.x - bp.x, b.z - bp.z))[0]; if (n) { goal = V(n.x, 0, n.z); goal.stuck = 0; auto = true; } else { got = 0; pick.forEach(s => { s.got = 0; }); ui(); } };
$('prev').onclick = () => { wake(); go(stop - 1); }; $('next').onclick = () => { wake(); go(stop + 1); };
const how = () => show('how'); for (const id of ['get', 'info']) $(id).addEventListener('click', () => { wake(); play('pop'); });
const spk = on => `<svg width="26" height="26" viewBox="0 0 26 26" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><path d="M4 10v6h4l6 5V5l-6 5z" fill="currentColor"/><path d="${on ? 'M18 9.5q3 3.5 0 7M21.5 6.5q5.500 6.500 0 13' : 'M18.500 10l5 6M23.500 10l-5 6'}"/></svg>`;
$('snd').innerHTML = spk(true); $('snd').onclick = () => { wake(); mute(audio.on); $('snd').innerHTML = spk(audio.on); $('snd').setAttribute('aria-pressed', audio.on); };

function ui() {
  label(born && !!haho);
  const f = mode === 'film'; $('act').hidden = f; $('film').hidden = $('line').hidden = !f; $('get').hidden = $('info').hidden = f;
  $('prev').disabled = stop === 0; $('next').disabled = stop === 4;
  $('go').textContent = docked < 0 ? (got === pick.length ? 'Main lagi' : `Cari bintang ${got}/${pick.length}`) : docked === 0 && born ? 'Putar huruf' : ACT[docked];
}
function setMode(m) {
  mode = m; const f = m === 'film'; document.body.classList.toggle('film', f); starsG.visible = !f; if (!f) w.name.forEach(l => { l.g.visible = true; l.rest = 0; }); goal = null; $('cap').classList.add('off'); drop();
  (f ? LINE : MAP).forEach((p, i) => w.isles[i].position.copy(p)); if (f) restart(); else { dock(stop, bp); bv.set(0, 0, 0); heading = 0; }
  cut = true; ui(); size();
}
finish('shiny');

// ---------- keyboard and screen-reader twins of the toys: invisible until focused, drawn over the real thing
const hot = $('hot'), HOT = []; let hotKey = '';
function twin(label, obj, w2, h2, dy, o) { const b = document.createElement('button'); b.setAttribute('aria-label', label); if (o.row !== undefined) { b.setAttribute('role', 'slider'); b.setAttribute('aria-valuemin', 0); b.setAttribute('aria-valuemax', 5); b.dataset.slide = 1; } b.onclick = () => { wake(); o.act?.(); hotSync(); }; b.onkeydown = e => { const d = /Right|Up/.test(e.key) ? 1 : /Left|Down/.test(e.key) ? -1 : 0; if (o.row === undefined || !d) return; e.preventDefault(); wake(); const n = rowN(o.row); if (d > 0 && n < 5) w.slide(w.beads.find(q => q.r === o.row && q.i === 4 - n), true); if (d < 0 && n > 0) w.slide(w.beads.find(q => q.r === o.row && q.i === 5 - n), false); hotSync(); }; hot.append(b); HOT.push({b, obj, w2, h2, dy, ...o}); }
const rowN = r => w.beads.filter(b => b.r === r && b.right).length;
function hotBuild() { const k = mode === 'sail' && !goal && born ? docked : -1; if (k + '' === hotKey) return; hotKey = k + ''; const had = hot.contains(document.activeElement); HOT.length = 0; hot.textContent = ''; if (had) $('go').focus();
  if (k === 1) ['Manik merah', 'Manik kuning', 'Manik hijau'].forEach((l, r) => twin(l, w.beads.find(b => b.r === r && b.i === 2).s, 3.1, .5, 0, {row: r}));
  if (k === 2) { w.blocks.forEach((b, i) => twin('Huruf ' + 'BOLA'[i], b.p, .85, .85, .75, {act: () => w.hop(b), on: () => b.home})); twin('Pantulkan bola', w.big.g, 1.25, 1.25, 0, {act: () => { w.big.v = 8.5; w.big.vx = (Math.random() - .5) * 4.5; w.big.vz = (Math.random() - .5) * 3.0; play('boing'); }, show: () => w.big.up}); }
  if (k === 3) w.lamps.forEach((l, i) => twin('Lentera ' + (i + 1), l.g, .9, 1.4, 1.3, {act: () => l.g.userData.toy.tap(l.g.userData.toy), on: () => l.on}));
  hotSync(); }
function hotSync() { for (const h of HOT) { if (h.row !== undefined) h.b.setAttribute('aria-valuenow', rowN(h.row)); if (h.on) h.b.setAttribute('aria-pressed', !!h.on()); if (h.show) h.b.hidden = !h.show(); } }
function hotPlace() { const h = HOT.find(q => q.b === document.activeElement); if (!h) return; const v = h.row === undefined ? h.obj.getWorldPosition(tmp) : w.ab.localToWorld(tmp.set(0, h.obj.position.y, 0)); v.y += h.dy; const d = cam.position.distanceTo(v); v.project(cam); const u = H / 2 / Math.tan(cam.fov * Math.PI / 360) / d; h.b.style.cssText = `left:${(v.x + 1) / 2 * W}px;top:${(1 - v.y) / 2 * H}px;width:${h.w2 * 2 * u}px;height:${h.h2 * 2 * u}px`; }

// ---------- the video: a filmed run through the same world
const DUR = 27; let ft = 0, playing = true, cue = 0;
const FK = [ // time, camera, look, boat position along the line
  [0, 0, 2.2, 8.2, 0, 1.1, 2, 0], [3.1, .5, 2.4, 7.4, 0, 1.2, 2, 0], [4.4, -1, 3.1, 15.5, 0, 2.35, -2, 0], [7, 1.2, 3.5, 14.5, 0, 2.35, -2, 0],
  [9.2, 14.5, 3.6, 9.4, 17, 3.2, -4, 1], [12, 18.6, 4.4, 8.6, 17.1, 3.3, -4, 1], [14, 31.5, 3.6, 9.6, 34, 2.6, -4, 2], [17.4, 35.6, 4, 10.4, 34, 2.9, -4, 2],
  [19.2, 49, 3, 9.6, 51, 2.8, -4, 3], [22, 52.4, 3.6, 8.8, 51, 3, -4, 3], [23.6, 66.5, 3.6, 12, 68, 1.9, -4, 4], [27, 68.6, 3.8, 11.4, 68, 1.9, -4, 4]];
const cap = (s, calm) => () => { if (s) $('cap').textContent = s; $('cap').classList.toggle('off', !s); if (s && !calm) play('pop'); };
const poke = (x, y) => () => { const p = blobG.position; press(V(p.x + x, p.y + y, p.z + 1.15), .25); setTimeout(() => { pin = -1; }, 260); play('squish'); blobToy.v = 7; };
const CUES = [[.7, poke(.3, .3)], [1.4, poke(.32, .28)], [2.1, poke(.3, .32)], [2.8, birth], [4.6, cap('Belajar itu main')], [7, cap()], [9.4, cap('Berhitung')], [9.8, () => w.slide(w.beads[2], true)], [10.6, () => w.slide(w.beads[6], true)], [11.3, () => w.slide(w.beads[13], true)], [12.4, cap()],
  ...[0, 1, 2, 3].map(i => [14 + i * .42, () => w.hop(w.blocks[[3, 1, 2, 0][i]], 1)]), [14.1, cap('Membaca')], [17.6, cap()], [19.2, cap('Mengaji', true)], ...[0, 1, 2, 3, 4].map(i => [19.3 + i * .4, () => { w.lamps[i].set(1); play('ting'); }]), [22.4, cap()], [24, cap('Haho Learn')], [24.2, () => { burst(); play('ting'); w.btn.v = 9; }]];
CUES.sort((a, b) => a[0] - b[0]);
function restart() { ft = 0; cue = 0; playing = true; $('play').textContent = 'Jeda'; born = false; presses = 0; w.reset(); cap()(); cut = true; }
$('play').onclick = () => { wake(); if (ft >= DUR) return restart(); playing = !playing; $('play').textContent = playing ? 'Jeda' : 'Putar'; }; $('again').onclick = () => { wake(); restart(); };
$('shape').onclick = () => { const t = document.body.classList.toggle('tall'); $('shape').textContent = t ? '16:9' : '9:16'; size(); };

// ---------- frame
const MAXR = Math.min(devicePixelRatio || 1, 1.75);
let W = 0, H = 0, res = Math.min(MAXR, 1.25), cut = true; const cp = V(0, 4, 18), cl = V(0, 3, 0), tp = V(0, 0, 0), tl = V(0, 0, 0), dp = V(0, 0, 0), dl = V(0, 0, 0), warm = new T.Color('#ff9f70'), noon = new T.Color('#fff0d6');
function size() { W = stage.clientWidth; H = stage.clientHeight; ren.setPixelRatio(res); ren.setSize(W, H, false); cam.aspect = W / H; cam.updateProjectionMatrix(); narrow = clamp(1.45 / cam.aspect, 1, 2.6); cut = true;
  if (mode === 'film') cam.clearViewOffset(); else cam.setViewOffset(W, H, 0, clamp(165 - H * .18, 0, 95), W, H); // lift the scene clear of the buttons
  w.layout(cam.aspect > 1.15, nameFit()); }
// In a low window the name would sit under the top buttons: make it smaller below them, or put it on their left when there is no room.
const fitCam = new T.PerspectiveCamera();
function nameFit() {
  if (mode === 'film' || cam.aspect <= 1.15) return;
  const far = narrow > 1.05, c = MAP[0]; fitCam.copy(cam); fitCam.position.set(c.x + .4, 4.6, c.z + 1 + 20.5 * (far ? narrow * .86 : 1)); fitCam.lookAt(c.x, 2.35 - (far ? (narrow - 1) * .4 : 0), c.z + 1); fitCam.updateMatrixWorld();
  const px = (x, y) => { tmp.set(c.x + x, y, c.z).project(fitCam); return [(tmp.x + 1) / 2 * W, (1 - tmp.y) / 2 * H]; };
  const {width: nw, height: nh, y} = w.nameBox, bar = document.querySelector('header .right').getBoundingClientRect(), [r, top] = px(nw / 2, y + nh / 2), [l, low] = px(-nw / 2, y - nh / 2), u = (r - l) / nw;
  if (top > 10 && (top > bar.bottom + 8 || r < bar.left - 12)) return;
  const under = (low + 10 - bar.bottom - 8) / (nh * u);
  if (under > .7) { const k = Math.min(1, under); return {k, x: 0, y: y - nh / 2 * (1 - k) - 10 / u}; }
  const k = Math.min(.8, (bar.left - 32) / (nw * u)); return {k, x: (16 - l) / u - nw / 2 * (1 - k), y: y + (Math.max(top, 14) - top) / -u + nh / 2 * (1 - k)};
}
new ResizeObserver(size).observe(stage); size();
const boatX = p => { const a = [0, 17 - 4.7, 34 - 4.8, 51 - 4.9, 68 - 5], i = Math.min(3, Math.floor(p)); return lerp(a[i], a[i + 1], p - i); }, ease = k => { k = clamp(k, 0, 1); return k * k * (3 - 2 * k); };
let last = performance.now(), T0 = 0, dusk = 0, tickN = 0;
export function tick(dt) {
  T0 += dt; tickN++; const t = calm ? 0 : T0; let speed = 0;
  if (mode === 'film') {
    if (playing) { ft = Math.min(DUR, ft + dt); while (cue < CUES.length && CUES[cue][0] <= ft) CUES[cue++][1](); if (ft >= DUR) { playing = false; $('play').textContent = 'Putar'; } $('line').style.transform = `scaleX(${ft / DUR})`; }
    let i = 0; while (i < FK.length - 2 && FK[i + 1][0] <= ft) i++; const a = FK[i], b = FK[i + 1], e = ease((ft - a[0]) / (b[0] - a[0])), q = n => lerp(a[n], b[n], e), o = bp.x; bp.set(boatX(q(7)), 0, 2 - Math.min(1, q(7)) * .4); speed = clamp((bp.x - o) / dt / 12, 0, 1); heading = 0;
    tl.set(q(4), q(5), q(6)); tp.set(q(1), q(2), q(3)); const far = cam.aspect < 1 ? lerp(1.4, 2.1, ease((ft - 3.1) / 1.3)) - .25 * ease((ft - 7) / 2.2) : cam.aspect < 1.5 ? 1.2 : 1.12; tp.sub(tl).multiplyScalar(far).add(tl); if (cam.aspect < 1) tl.y += .3; cut = true;
  } else {
    if (held?.steer) steer();
    acc.set((keys.ArrowRight || keys.d ? 1 : 0) - (keys.ArrowLeft || keys.a ? 1 : 0), 0, (keys.ArrowDown || keys.s ? 1 : 0) - (keys.ArrowUp || keys.w ? 1 : 0));
    if (!born) { acc.set(0, 0, 0); if (goal) goal = null; }
    if (acc.lengthSq()) goal = null; else if (goal) { acc.copy(goal).sub(bp).setY(0); const d = acc.length(); if (d < .35) { acc.set(0, 0, 0); goal = null; } else acc.multiplyScalar(Math.min(1, d / 3.2) / d); }
    if (calm && auto && goal) { bp.copy(goal); goal = null; }
    bv.addScaledVector(acc, dt * (auto ? 30 : 21)).multiplyScalar(Math.exp(-dt * 2.3)); bp.addScaledVector(bv, dt); bp.x = clamp(bp.x, -13, 54); bp.z = clamp(bp.z, -50, 8);
    if (auto && !goal && docked >= 0 && !acc.lengthSq()) bp.lerp(dock(docked, berth), 1 - Math.exp(-dt * 2.2));
    if (born) for (let i = 0; i < 5; i++) { const g = MAP[i], rx = i ? 7.4 : 5.6, rz = i ? 4.7 : 1.7, dx = (bp.x - g.x) / rx, dz = (bp.z - g.z) / rz, d = Math.hypot(dx, dz) || .01; // slide round the shore
      if (d < 1) { bp.x = g.x + dx / d * rx; bp.z = g.z + dz / d * rz; if (goal) { if (++goal.stuck > 240) goal = null; else { const s = Math.sign(dx * (goal.z - bp.z) - dz * (goal.x - bp.x)) || 1; bv.x -= dz / d * s * 18 * dt; bv.z += dx / d * s * 18 * dt; } } } }
    const v = bv.length(); speed = v * .1; let near = 0, nd = 1e9; for (let i = 0; i < 5; i++) { const d = dock(i, berth).distanceTo(bp); if (d < nd) { nd = d; near = i; } }
    blend = ease((8.5 - nd) / 5.5); const now = blend > .55 ? near : -1; if (now !== docked) { docked = now; if (now >= 0 && !auto) stop = now; ui(); }
    if (docked >= 0 && !goal && v < 2.5) { const d = Math.atan2(Math.sin(-heading), Math.cos(heading)); heading += d * (1 - Math.exp(-dt * 3)); } else if (v > .5) { let d = Math.atan2(-bv.z, bv.x) - heading; d = Math.atan2(Math.sin(d), Math.cos(d)); heading += d * (1 - Math.exp(-dt * 6)); }
    const c = MAP[near]; const sh = near && narrow < 1.05 ? -.9 : 0; dl.set(c.x + sh, near ? 2.55 : 2.35, c.z + 1); if (narrow > 1.05) dl.y -= (narrow - 1) * .4; dp.set(c.x + .4 + sh, near && narrow > 1.3 ? 4.6 + (narrow - 1) * 5.6 : 4.6, c.z + 1 + (near ? 19 : 20.5) * (narrow > 1.05 ? narrow * .86 : 1));
    const q = Math.sqrt(narrow); tl.set(bp.x, 1.9, bp.z - 5.5).lerp(dl, blend); tp.set(bp.x, 8.2 * q, bp.z + 14 * q).lerp(dp, blend);
    for (const s of pick) { if (!s.got && Math.hypot(s.x - bp.x, s.z - bp.z) < 2.3) { s.got = 1; got++; play('ting'); burst(s.g.position, 9); ui(); say(`Bintang ${got}`); } s.k = lerp(s.k, s.got ? 0 : 1, 1 - Math.exp(-dt * 9)); s.g.visible = s.k > .02; s.g.scale.setScalar(Math.max(.001, s.k)); s.g.position.y = 1.5 + Math.sin(t * 2 + s.x) * .18; s.s.rotation.y = Math.sin(t * 1.6 + s.x) * .6; }
  }
  const ck = cut || calm ? 1 : 1 - Math.exp(-dt * 3.6); cp.lerp(tp, ck); cl.lerp(tl, ck); cut = false; cam.position.copy(cp); cam.lookAt(cl);

  for (const o of toys) { if (!o.hold && Math.abs(o.s) < .0005 && Math.abs(o.v) < .005) { if (o.rest !== o.base) { o.rest = o.base; o.g.scale.setScalar(o.base); } continue; } o.rest = 0; o.v += ((o.hold - o.s) * 260 - o.v * 13) * dt; o.s = clamp(o.s + o.v * dt, -.32, .45); o.g.scale.set(o.base * (1 + o.s * .55), o.base * (1 - o.s), o.base * (1 + o.s * .55)); }
  if (mode === 'film') w.name.forEach((l, i) => { const k = clamp((ft - 3.3 - i * .09) / .4, 0, 1), on = k > 0; if (on && !l.g.visible) { l.spin = 1; play('pop'); } l.g.visible = on; if (on && k < 1) { l.g.scale.setScalar(l.base * Math.max(.01, 1 + 2.7 * (k - 1) ** 3 + 1.7 * (k - 1) ** 2)); l.rest = 0; } }); // the name pops up letter by letter
  dent.w = pin > 0 ? lerp(dent.w, pin, 1 - Math.exp(-dt * 16)) : dent.w * Math.exp(-dt * 1.5);
  boat.visible = born; blobG.visible = !born; if (popIn < 1) { popIn = Math.min(1, popIn + dt * 2.2); boat.scale.multiplyScalar(Math.max(.01, 1 + 2.7 * (popIn - 1) ** 3 + 1.7 * (popIn - 1) ** 2)); boatToy.rest = 0; }
  boat.rotation.set(Math.sin(t * 1.5) * .05, heading, Math.sin(t * 1.9) * .045 + Math.min(.12, speed * .14)); boat.userData.flag.rotation.y = Math.sin(t * 5) * .35;
  boat.position.set(bp.x, sea.userData.h(bp.x, bp.z, t) - .42, bp.z); blobG.position.set(bp.x, sea.userData.h(bp.x, bp.z, t) + .82, bp.z);
  haho?.step(dt, cam, calm);
  for (const b of bits) if (b.l > 0) { b.l -= dt; b.v.y -= 20 * dt; b.m.position.addScaledVector(b.v, dt); b.m.rotation.x += dt * 6; b.m.rotation.y += dt * 5; b.m.visible = b.l > 0; b.m.scale.setScalar(Math.min(1, b.l * 2.5)); }

  w.step(dt, t); 
  w.isles.forEach(g => { g.visible = Math.abs(g.position.x - cl.x) < 48 && g.position.z < cp.z - 2 && g.position.z > cl.z - 44; });
  w.far.position.set(cl.x * .94, 0, cl.z); w.sun.position.set(cl.x + (cam.aspect < 1 ? 5.4 : 14), cam.aspect < 1 ? 15.5 + (mode === 'film' ? 5 * (1 - ease((ft - 6.6) / 2.4)) : 0) : 14, cl.z - 40);
  const lit = w.lamps.reduce((a, l) => a + l.on, 0) / 5, L3 = w.isles[3].position; dusk = lerp(dusk, lit * clamp(1.5 - Math.hypot(cl.x - L3.x, cl.z - L3.z) / 12, 0, 1), 1 - Math.exp(-dt * 3));
  skyU.a.value.copy(DAY[0]).lerp(DUSK[0], dusk); skyU.b.value.copy(DAY[1]).lerp(DUSK[1], dusk); scene.fog.color.copy(skyU.b.value); sky.position.copy(cam.position); const fd = cp.distanceTo(cl); scene.fog.near = fd + 9; scene.fog.far = fd + 42;
  sea.userData.step(t, cam, w.isles, bp.x, bp.z, heading, born && popIn > .5 ? Math.min(1, speed * 1.1) : -1, dusk);
  hemi.intensity = lerp(.75, .55, dusk); key.intensity = lerp(2.5, 1, dusk); key.color.copy(noon).lerp(warm, dusk); lampLight.intensity = dusk * 60; lampLight.position.set(L3.x, 4, L3.z + 2.5);
  if (tickN % shadowEvery === 0) { const s = 24 / 1024; key.target.position.set(Math.round(cl.x / s) * s, 0, Math.round((cl.z + 1) / s) * s); key.position.copy(key.target.position).add(tmp.set(-9, 17, 12)); ren.shadowMap.needsUpdate = true; }
  if (tickN % 6 === 0) seaVol(.035 + Math.min(.12, speed * .12));
  if (tickN % 10 === 0) { hotBuild(); hotSync(); }
  if (HOT.length) hotPlace();
  if (window.__skip) scene.updateMatrixWorld(); else { gpuBegin(); ren.render(scene, cam); gpuEnd(); }
}
let shadowEvery = 2;

// ---------- keeps the frame rate up: trades sharpness for speed, and gives it back when there is room
const gl = ren.getContext(), TQ = gl.getExtension('EXT_disjoint_timer_query_webgl2'), dbg = gl.getExtension('WEBGL_debug_renderer_info'), chip = String(gl.getParameter(dbg ? dbg.UNMASKED_RENDERER_WEBGL : gl.RENDERER));
let q = null, qOpen = false, gpu = 0, cpu = 0;
function gpuBegin() { if (!TQ || q) return; q = gl.createQuery(); gl.beginQuery(TQ.TIME_ELAPSED_EXT, q); qOpen = true; }
function gpuEnd() { if (qOpen) { gl.endQuery(TQ.TIME_ELAPSED_EXT); qOpen = false; } else if (q && gl.getQueryParameter(q, gl.QUERY_RESULT_AVAILABLE)) { if (!gl.getParameter(TQ.GPU_DISJOINT_EXT)) { const ms = gl.getQueryParameter(q, gl.QUERY_RESULT) / 1e6; gpu = gpu ? lerp(gpu, ms, .2) : ms; } gl.deleteQuery(q); q = null; } }
let native = 16.7, ema = 16.7, since = 0, nF = 0, tF = 0, fps = 0, ceil = MAXR, stuck = 0, open = false;
const limited = () => native > 25;
function pill() { const b = $('fps'); b.textContent = open ? `${fps} FPS\nBrowser limit ${Math.round(1000 / native)}\nGraphics ${TQ ? gpu.toFixed(1) + ' ms' : 'unknown'}\nCode ${cpu.toFixed(1)} ms\nSharpness ${res.toFixed(2)}\n${chip.slice(0, 60)}` : `${fps}${limited() ? ' / ' + Math.round(1000 / native) : ''} FPS`; b.classList.toggle('open', open); b.setAttribute('aria-expanded', open); }
$('fps').hidden = !/[?&]fps/.test(location.search); $('fps').onclick = () => { open = !open; pill(); };
function pace(raw) {
  if (raw > 250) return; ema = lerp(ema, raw, .1); since += raw; nF++; tF += raw;
  if (tF > 500) { fps = Math.round(nF * 1000 / tF); nF = tF = 0; pill(); }
  if (since < 700) return; const goal = Math.max(18.6, native * 1.12);
  if (ema > goal) {
    if (res > .6) { ceil = res; res = Math.max(.6, res * (ema > 28 ? .7 : .84)); since = 0; size(); }
    else if (shadowEvery < 6) { shadowEvery = 6; since = 0; }
    else if (!stuck && since > 3000) { stuck = 1; res = Math.min(MAXR, 1); size(); } // sharpness was not the limit: give it back
  } else if (!stuck && ema < goal * .93 && since > 4000 && res * 1.12 < ceil) { res *= 1.12; since = 0; size(); }
}
// how fast can this browser go with nothing to draw? tells a slow scene apart from a battery saver or a frame limit
const calibrate = () => new Promise(done => { const g = []; let p = 0; requestAnimationFrame(function f(n) { if (p) g.push(n - p); p = n; if (g.length < 16) return requestAnimationFrame(f); g.sort((a, b) => a - b); native = g[8]; done(); }); });
let touched = false; addEventListener('pointerdown', () => { if (touched) return; touched = true; if (limited()) setTimeout(() => { native = Math.min(native, ema); }, 1500); }); // some browsers hold an embedded page at 30 until the first touch
function loop(n) { requestAnimationFrame(loop); const raw = n - last; last = n; if (document.hidden || anyOpen()) return; const t = performance.now(); tick(Math.min(.05, raw / 1000)); cpu = lerp(cpu, performance.now() - t, .1); pace(raw); }
if (/[?&]test/.test(location.search)) window.__haho = {tick, blobG, setMode, go, doStop, birth, w, cam, bp, pick, get state() { return {mode, stop, docked, born, got, ft, res: +res.toFixed(2), fps, native: +native.toFixed(1), gpu: +gpu.toFixed(1), cpu: +cpu.toFixed(1), chip, calls: ren.info.render.calls, tris: ren.info.render.triangles}; }, sharp(r) { res = r; size(); }, seek(t) { while (ft < t) tick(1 / 30); }};
addHaho(boat, new URL(hahoUrl, import.meta.url)).then(h => { haho = h; haho.step(0, cam, true); ui(); }).catch(e => console.warn(e)).finally(() => { if (window.__haho) window.__haho.haho = haho; });
ui(); setMode(location.hash === '#video' ? 'film' : 'sail'); boat.visible = true; await ren.compileAsync(scene, cam); if (!window.__still) { ren.render(scene, cam); await calibrate(); } if (!window.__still) requestAnimationFrame(n => { last = n; loop(n); });
