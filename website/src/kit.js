// Clay and glass kit: materials, shapes, and hand-made sounds (synthesised, no music).
import * as T from 'three';
import {RoundedBoxGeometry} from 'three/addons/geometries/RoundedBoxGeometry.js';
import {SVGLoader} from 'three/addons/loaders/SVGLoader.js';
import {toCreasedNormals, mergeGeometries, mergeVertices} from 'three/addons/utils/BufferGeometryUtils.js';
import glyphs from './glyphs.js';
import wordmark from './wordmark.js';

export const calm = matchMedia('(prefers-reduced-motion: reduce)').matches;
export const COL = {cream:'#fff3dc',sun:'#ffd23c',coral:'#f0644f',aqua:'#5cc7c9',mint:'#79d9b0',blue:'#5f7be0',tang:'#ff8a42',pink:'#ff9fa6',lime:'#d5dd4e',sand:'#f7dca6',wood:'#d79a5e',navy:'#13365a',leaf:'#53b36b',white:'#ffffff'};

// ---------- clay surface: lumps plus a few fingerprints, as a height map
function clayMap() {
  const n = 512, c = document.createElement('canvas'); c.width = c.height = n;
  const x = c.getContext('2d'), im = x.createImageData(n, n), TAU = Math.PI * 2;
  let seed = 7; const rnd = () => (seed = (seed * 16807) % 2147483647) / 2147483647;
  const waves = Array.from({length: 26}, () => [Math.round(rnd() * 9 - 4.5), Math.round(rnd() * 9 - 4.5), rnd() * TAU]);
  const prints = Array.from({length: 3}, () => ({x: rnd() * n, y: rnd() * n, r: 62 + rnd() * 26, a: rnd() * 3}));
  for (let j = 0; j < n; j++) for (let i = 0; i < n; i++) {
    let h = 0;
    for (const [a, b, p] of waves) h += Math.sin((a * i + b * j) / n * TAU + p);
    h = h * 6 + (rnd() - .5) * 9;
    for (const p of prints) {
      let dx = i - p.x, dy = j - p.y;
      dx -= Math.round(dx / n) * n; dy -= Math.round(dy / n) * n;
      const u = dx * Math.cos(p.a) + dy * Math.sin(p.a), v = (dy * Math.cos(p.a) - dx * Math.sin(p.a)) * .72;
      const d = Math.hypot(u, v), m = Math.exp(-((d / p.r) ** 4));
      if (m > .01) h += m * (Math.sin(d * .62 + Math.sin(u * .05) * 1.6) * 13 - 14);
    }
    const k = (j * n + i) * 4; im.data[k] = im.data[k + 1] = im.data[k + 2] = 128 + h; im.data[k + 3] = 255;
  }
  x.putImageData(im, 0, 0);
  const t = new T.CanvasTexture(c); t.wrapS = t.wrapT = T.RepeatWrapping; t.anisotropy = 4; return t;
}
export const bump = clayMap();

// ---------- one clay material for the whole world; colour lives in the vertices so parts can be merged
export const dent = new T.Vector4(0, -99, 0, 0);  // the thumb: position and depth
const uDent = {value: dent}, uLump = {value: .02};
const VERT = `
#include <beginnormal_vertex>
vec3 wn=normalize(mat3(modelMatrix)*objectNormal), dd=(modelMatrix*vec4(position,1.)).xyz-uDent.xyz;
float de=uDent.w*exp(-dot(dd,dd)/.2);
vec3 a3=vec3(2.3*position.x+1.1*position.z,2.6*position.y+.9*position.x+1.,2.1*position.z+1.3*position.y+2.), c3=cos(a3), s3=sin(a3);
vec3 lg=vec3(2.3*c3.x+.9*c3.y,2.6*c3.y+1.3*c3.z,1.1*c3.x+2.1*c3.z);
vec3 dOff=objectNormal*(uLump*(s3.x+s3.y+s3.z)-de/length(modelMatrix[0].xyz));
objectNormal=normalize(transpose(mat3(modelMatrix))*normalize(wn-de*8.*(dd-wn*dot(dd,wn)))-uLump*(lg-objectNormal*dot(lg,objectNormal)));`;
function clayMat(side) {
  const m = new T.MeshStandardMaterial({vertexColors: true, roughness: .5, bumpMap: bump, bumpScale: 1, side});
  m.onBeforeCompile = s => {
    s.uniforms.uDent = uDent; s.uniforms.uLump = uLump;
    s.vertexShader = s.vertexShader.replace('#include <common>', '#include <common>\nuniform vec4 uDent;uniform float uLump;')
      .replace('#include <beginnormal_vertex>', VERT).replace('#include <begin_vertex>', '#include <begin_vertex>\ntransformed+=dOff;');
  };
  return m;
}
export const CLAY = clayMat(T.FrontSide), CLAY2 = clayMat(T.DoubleSide);
export const FINISH = {soft: [.9, .5, .55, .004], shiny: [.2, .22, 1.15, .012], lumpy: [.6, 3.6, .7, .05]}; // roughness, bump, reflections, lumps
export function finish(n) { const [r, b, e, l] = FINISH[n]; for (const m of [CLAY, CLAY2]) { m.roughness = r; m.bumpScale = b; m.envMapIntensity = e; } uLump.value = l; }

// ---------- glass without a second render: clear in the middle, bright at the rim, light pooling below
export function glass(color, o = {}) {
  const {base = .7, pool = .5, ...rest} = o, m = new T.MeshStandardMaterial({color, roughness: .05, envMapIntensity: 2.1, transparent: true, depthWrite: base > .5, ...rest});
  m.onBeforeCompile = s => {
    s.fragmentShader = s.fragmentShader.replace('#include <opaque_fragment>', `
float fr=pow(1.-clamp(abs(dot(normal,normalize(vViewPosition))),0.,1.),2.4);
outgoingLight+=diffuseColor.rgb*${pool.toFixed(2)}*smoothstep(.1,-.95,normal.y)+vec3(fr*.28);
diffuseColor.a=clamp(${base.toFixed(2)}+fr*.75+dot(reflectedLight.directSpecular,vec3(.6)),0.,1.);
#include <opaque_fragment>`);
  };
  m.customProgramCacheKey = () => 'glass' + base + pool; return m;
}

// ---------- shapes
export function uvBox(g, s = .2) {
  const p = g.attributes.position, n = g.attributes.normal, a = new Float32Array(p.count * 2);
  for (let i = 0; i < p.count; i++) {
    const X = Math.abs(n.getX(i)), Y = Math.abs(n.getY(i)), Z = Math.abs(n.getZ(i));
    const [u, v] = Y > X && Y > Z ? [p.getX(i), p.getZ(i)] : X > Z ? [p.getZ(i), p.getY(i)] : [p.getX(i), p.getY(i)];
    a[i * 2] = u * s; a[i * 2 + 1] = v * s;
  }
  g.setAttribute('uv', new T.BufferAttribute(a, 2)); return g;
}
export function lump(g, a = .04, f = 1.7) { // slightly uneven, as if rolled by hand
  const p = g.attributes.position;
  for (let i = 0; i < p.count; i++) {
    const x = p.getX(i), y = p.getY(i), z = p.getZ(i);
    p.setXYZ(i, x + a * Math.sin(y * f * 1.3 + z * f), y + a * Math.sin(x * f + z * f * 1.4 + 1), z + a * Math.sin(x * f * 1.2 + y * f + 2));
  }
  return g;
}
const cc = new T.Color();
export function mesh(g, m, x = 0, y = 0, z = 0, two) { // m: a colour name for clay, or a material
  if (typeof m === 'string') { cc.set(COL[m] || m); const n = g.attributes.position.count, a = new Float32Array(n * 3); for (let i = 0; i < n; i++) cc.toArray(a, i * 3); g.setAttribute('color', new T.BufferAttribute(a, 3)); m = two ? CLAY2 : CLAY; }
  const o = new T.Mesh(g, m); o.position.set(x, y, z);
  o.castShadow = !(o.material.transparent && !o.material.depthWrite); o.receiveShadow = true; return o;
}
// Fold every still clay part of a group into one mesh: one draw call per toy or island.
export function bake(root) {
  root.updateWorldMatrix(true, true); const inv = root.matrixWorld.clone().invert(), take = new Map();
  (function walk(o) { for (const c of [...o.children]) { if (c.userData.toy || c.userData.live) continue; if (c.isMesh && (c.material === CLAY || c.material === CLAY2)) { const k = c.material.side + (c.castShadow ? 'c' : ''); if (!take.has(k)) take.set(k, []); take.get(k).push(c); } walk(c); } })(root);
  for (const list of take.values()) { if (list.length < 2) continue; const gs = list.map(c => { let g = c.geometry.clone(); if (!g.index) g = mergeVertices(g, 1e-3); for (const k of Object.keys(g.attributes)) if (!['position', 'normal', 'uv', 'color'].includes(k)) g.deleteAttribute(k); return g.applyMatrix4(new T.Matrix4().multiplyMatrices(inv, c.matrixWorld)); });
    const o = new T.Mesh(mergeGeometries(gs), list[0].material); o.castShadow = list[0].castShadow; o.receiveShadow = true; list.forEach(c => c.removeFromParent()); root.add(o); }
  return root;
}
export const ball = (r, m, ...p) => mesh(lump(new T.SphereGeometry(r, r > .6 ? 34 : 14, r > .6 ? 24 : 10), r * .025, 2 / r), m, ...p);
export const box = (w, h, d, r, m, ...p) => mesh(lump(uvBox(new RoundedBoxGeometry(w, h, d, 3, r)), .02), m, ...p);
export const rod = (r, h, m, ...p) => mesh(new T.CapsuleGeometry(r, h, 4, 12), m, ...p);
export function extrude(shapes, depth, bevel, m, seg = 8) {
  let g = new T.ExtrudeGeometry(shapes, {depth, bevelThickness: bevel, bevelSize: bevel * .8, bevelOffset: -bevel * .35, bevelSegments: 3, curveSegments: seg});
  g.translate(0, 0, -depth / 2); g.deleteAttribute('uv'); g = toCreasedNormals(g, .8);
  return mesh(uvBox(g), m);
}
const loader = new SVGLoader(), glyphGeo = {};
export function letter(c, size, m, fat = 1) { // centred on x and y
  const key = c + size + fat + m;
  if (!glyphGeo[key]) {
    const shapes = loader.parse(`<svg xmlns="http://www.w3.org/2000/svg"><path d="${glyphs[c].d}"/></svg>`).paths.flatMap(p => SVGLoader.createShapes(p));
    let g = new T.ExtrudeGeometry(shapes, {depth: 13 * fat, bevelThickness: 6 * Math.min(1, fat), bevelSize: 5, bevelOffset: -1.5, bevelSegments: 4, curveSegments: 3});
    g.deleteAttribute('uv'); g = toCreasedNormals(g, .8); g.center(); g.scale(size / 65, size / 65, size / 65);
    glyphGeo[key] = mesh(mergeVertices(uvBox(g), 1e-3), m).geometry;
  }
  const o = new T.Mesh(glyphGeo[key], CLAY); o.castShadow = o.receiveShadow = true; return o;
}
// The nine letters of the logo. The bevel goes inwards, so each edge is the locked outline itself. Origin: middle of the letter, half way up a tall one.
const U = .0148;
export const logoLetters = colour => wordmark.map(([, x, w, d]) => {
  const shapes = loader.parse(`<svg xmlns="http://www.w3.org/2000/svg"><path d="${d}"/></svg>`).paths.flatMap(p => SVGLoader.createShapes(p));
  const g = new T.ExtrudeGeometry(shapes, {depth: 16, bevelThickness: 10, bevelSize: 9.5, bevelOffset: -9.5, bevelSegments: 7, curveSegments: 1});
  g.deleteAttribute('uv'); const n = toCreasedNormals(g, .8), P = n.attributes.position, N = n.attributes.normal;
  for (let i = 0; i < P.count; i++) { const z = P.getZ(i); if (z > 25.9 || z < -9.9) N.setXYZ(i, 0, 0, z > 0 ? 1 : -1); } // flat front and back, so the light rolls only over the edge
  n.translate(-w / 2, -70, -8); n.scale(U, U, U); // real size here, because the clay bumps are measured in scene units
  return {x: x * U, w: w * U, m: mesh(mergeVertices(uvBox(n), 1e-4), colour)};
});
export const glyphW = c => glyphs[c].w / 65;
export function star(r, m) {
  const s = new T.Shape(), n = 10;
  const pt = i => { const a = i / n * Math.PI * 2 + Math.PI / 2, k = i % 2 ? r * .56 : r; return [Math.cos(a) * k, Math.sin(a) * k]; };
  for (let i = 0; i < n; i++) {
    const [ax, ay] = pt(i), [bx, by] = pt(i + 1), [zx, zy] = pt(i - 1), q = .3;
    const inn = [ax + (zx - ax) * q, ay + (zy - ay) * q], out = [ax + (bx - ax) * q, ay + (by - ay) * q];
    i ? s.lineTo(...inn) : s.moveTo(...inn); s.quadraticCurveTo(ax, ay, ...out);
  }
  s.closePath(); return extrude(s, r * .2, r * .2, m);
}
export function beachBall(r) {
  const g = new T.Group(), cols = ['coral', 'sun', 'coral', 'sun', 'coral', 'sun'];
  cols.forEach((c, i) => g.add(mesh(new T.SphereGeometry(r, 6, 20, i * Math.PI / 3, Math.PI / 3), c)));
  g.add(mesh(new T.SphereGeometry(r * .24, 18, 12), 'cream', 0, r * .86, 0)); return g;
}
export function pencil(h, col) {
  const g = new T.Group(), r = .3;
  g.add(mesh(lump(new T.CylinderGeometry(r, r, h, 6, 6), .02), col, 0, h / 2, 0), mesh(new T.CylinderGeometry(.09, r, .55, 18), 'cream', 0, h + .27, 0), mesh(new T.SphereGeometry(.11, 14, 10), col, 0, h + .56, 0));
  return g;
}

// ---------- sound
let ac, out, noise, seaGain; export const audio = {on: true};
export function wake() {
  if (ac) { ac.resume(); return; }
  ac = new (window.AudioContext || window.webkitAudioContext)();
  out = ac.createGain(); out.gain.value = audio.on ? .9 : 0; out.connect(ac.destination);
  noise = ac.createBuffer(1, ac.sampleRate * 2, ac.sampleRate);
  const d = noise.getChannelData(0); let b = 0; for (let i = 0; i < d.length; i++) { b = b * .6 + (Math.random() * 2 - 1) * .4; d[i] = b; }
  const s = ac.createBufferSource(), f = ac.createBiquadFilter(), l = ac.createOscillator(), lg = ac.createGain();
  seaGain = ac.createGain(); seaGain.gain.value = 0; s.buffer = noise; s.loop = true; f.type = 'lowpass'; f.frequency.value = 480;
  l.frequency.value = .16; lg.gain.value = 210; l.connect(lg).connect(f.frequency); s.connect(f).connect(seaGain).connect(out); s.start(); l.start();
}
export function mute(v) { audio.on = !v; if (out) out.gain.setTargetAtTime(v ? 0 : .9, ac.currentTime, .03); }
export function sea(v) { if (ac) seaGain.gain.setTargetAtTime(v, ac.currentTime, .3); }
const env = (peak, a, len, at = 0) => { const g = ac.createGain(), t = ac.currentTime + at; g.gain.setValueAtTime(.0001, t); g.gain.exponentialRampToValueAtTime(peak, t + a); g.gain.exponentialRampToValueAtTime(.0001, t + len); g.connect(out); return g; };
function tone(f0, f1, peak, a, len, at = 0, type = 'sine') { const o = ac.createOscillator(), t = ac.currentTime + at; o.type = type; o.frequency.setValueAtTime(f0, t); o.frequency.exponentialRampToValueAtTime(f1, t + len); o.connect(env(peak, a, len, at)); o.start(t); o.stop(t + len + .02); }
function hiss(type, f0, f1, q, peak, a, len, at = 0) { const s = ac.createBufferSource(), f = ac.createBiquadFilter(), t = ac.currentTime + at; s.buffer = noise; f.type = type; f.Q.value = q; f.frequency.setValueAtTime(f0, t); f.frequency.exponentialRampToValueAtTime(f1, t + len); s.connect(f).connect(env(peak, a, len, at)); s.start(t, Math.random()); s.stop(t + len + .02); }
const j = v => v * (.92 + Math.random() * .16);
const S = {
  squish() { hiss('bandpass', j(950), 190, 5, .9, .05, .26); hiss('bandpass', j(420), j(900), 9, .4, .03, .15, .12); tone(j(150), 62, .4, .01, .18); },
  pop() { tone(j(300), 880, .28, .008, .09); hiss('lowpass', 1300, 400, 1, .25, .004, .06); },
  clack() { tone(j(2350), 2200, .16, .001, .05); tone(j(3600), 3400, .08, .001, .035); hiss('bandpass', 1700, 900, 3, .5, .001, .035); },
  ting() { const f = j(1560); [[1, .12, .9], [2.76, .05, .5], [5.4, .025, .25]].forEach(([k, g, l]) => tone(f * k, f * k * .998, g, .002, l)); },
  thud() { tone(j(140), 60, .35, .003, .13); hiss('lowpass', 700, 200, 1, .3, .003, .09); },
  boing() { tone(j(155), j(285), .32, .008, .11); tone(j(285), j(118), .22, .01, .16, .08); hiss('lowpass', 950, 260, 1.4, .22, .004, .09); },
  wood() { tone(j(520), 470, .22, .001, .07); hiss('bandpass', 1100, 700, 4, .3, .001, .04); },
  splash() { hiss('bandpass', 500, 1500, 1.2, .35, .06, .5); hiss('highpass', 2500, 4000, 1, .08, .1, .5, .05); },
  paper() { hiss('bandpass', 1800, 3800, .8, .16, .05, .22); }
};
let last = 0;
export function play(n) { if (!ac || !audio.on || ac.state !== 'running') return; const t = performance.now(); if (t - last < 18) return; last = t; S[n](); }
