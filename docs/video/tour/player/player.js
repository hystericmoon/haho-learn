// Film player: window.__frame(t) draws the whole state at global time t as a pure function of t.
// World: 1 unit = 1 cm, z up, camera looks along +y (Blender coordinates, matrices row-major).
import * as THREE from 'three';

const SW = 7.1, SH = 7.1 * 2340 / 1080, PH = SH / 2 + .25, UW = 1080, UH = 2340, FW = 1080, FH = 1920, TRAVEL = .35, DISSOLVE = .2;
const clamp = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x)), smooth = x => { x = clamp(x); return x * x * (3 - 2 * x); };
const out3 = x => 1 - (1 - clamp(x)) ** 3, spring = u => u <= 0 ? 0 : 1 - Math.exp(-6 * u) * Math.cos(11 * u), eob = x => { x = clamp(x); const c = 1.4; return 1 + (c + 1) * (x - 1) ** 3 + c * (x - 1) ** 2; };
const hash = s => { let h = 2166136261; for (const c of s) h = Math.imul(h ^ c.charCodeAt(0), 16777619); return (h >>> 0) / 4294967296; };
const M4 = rows => new THREE.Matrix4().set(...rows.flat());

let film, meta, S, R, W, H, gl, targets, warned = new Set(), sceneNow = 0;
const warn = m => { if (!warned.has(m)) { warned.add(m); console.warn(m); } };

/* ---------- assets: lazy, cached by url, freed when the scenes using them are far away ---------- */
const cache = new Map();
function res(key, load, sea) {
  let e = cache.get(key);
  if (!e) cache.set(key, e = {p: load().catch(err => { warn(`load ${key}: ${err.message}`); return null; }), sea});
  e.scene = sceneNow; e.used = R.tick;
  return e.p.then(v => (e.v = v));
}
async function get(url, kind) { const r = await fetch(url); if (!r.ok) return null; return kind === 'json' ? r.json() : kind === 'bin' ? new Float32Array(await r.arrayBuffer()) : r.blob(); }
function evict() {
  const seas = [...cache].filter(([, e]) => e.sea).sort((a, b) => b[1].used - a[1].used).slice(12);
  const old = [...cache].filter(([, e]) => !e.sea && Math.abs(e.scene - sceneNow) > 1);
  for (const [k, e] of [...seas, ...old]) { if (e.v?.dispose) e.v.dispose(); cache.delete(k); }
}
const bitmap = async (url, premul = true) => { const b = await get(url); return b && createImageBitmap(b, {premultiplyAlpha: premul ? 'premultiply' : 'none', colorSpaceConversion: 'none'}); };
const picture = im => { const t = new THREE.Texture(im); t.flipY = false; t.premultiplyAlpha = false; t.colorSpace = THREE.NoColorSpace; t.minFilter = THREE.LinearMipmapLinearFilter; t.anisotropy = 2; t.needsUpdate = true; return t; };
async function texture(url, sea) {
  return res(url, async () => {
    const im = await bitmap(url); if (!im) return null;
    const t = picture(im), d = t.dispose.bind(t); t.dispose = () => { d(); im.close(); }; return t;
  }, sea);
}
const image = name => res('ui:' + name, async () => {
  const im = await bitmap(`/f/ui411/${name}.png`) || await bitmap(`/f/ui/${name}.png`);
  if (!im) { warn(`missing screen ${name}`); return null; }
  im.dispose = () => im.close(); return im;
});

/* ---------- pictures with depth (plates and background) ---------- */
const VERT = `in vec3 uvw; out vec3 vuvw; void main(){ vuvw=uvw; gl_Position=projectionMatrix*viewMatrix*vec4(position,1.); }`;
// projective lookup: uv is linear in the SOURCE camera's screen, so seen from that camera the picture is exact
// where a plate has to stretch its paint over something it never saw (beside an edge), it gives way to the other plate
const PLATE = `uniform sampler2D map; uniform float px; in vec3 vuvw; layout(location=0) out vec4 col; layout(location=1) out vec4 cov;
void main(){ vec2 uv=vuvw.xy/vuvw.z; col=texture(map,uv); float d=min(min(uv.x,1.-uv.x),min(uv.y,1.-uv.y)); vec2 jx=dFdx(uv*vec2(1080.,1920.))*px, jy=dFdy(uv*vec2(1080.,1920.))*px; float t=dot(jx,jx)+dot(jy,jy), j=jx.x*jy.y-jx.y*jy.x, smin=sqrt(max(0.,(t-sqrt(max(0.,t*t-4.*j*j)))*.5));
  cov=vec4(d<0.?0.:max(1./255.,clamp(d/.03,0.,1.)*mix(.03,1.,smoothstep(.3,.75,smin))),0.,0.,1.); }`;
// living sea: the picture is far out of focus, so its movement is drawn here as soft swell bands, blurred sun glints and a lapping waterline
const BACK = `uniform sampler2D map; uniform vec4 band; uniform float T,glint; in vec3 vuvw; out vec4 col;
float h1(vec2 p){ return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453); }
float glints(vec2 p, float r, float keep, float sp){ float s=0.; vec2 c=floor(p); for(int y=-1;y<=1;y++) for(int x=-1;x<=1;x++){ vec2 q=c+vec2(x,y); float k=h1(q); if(k>keep) continue; vec2 o=vec2(h1(q+3.7),h1(q+9.1)); float tw=pow(.5+.5*sin(T*sp*(.6+k/keep)+o.x*40.),5.); s+=tw*(1.-smoothstep(r*.35,r,length((q+o-p)*vec2(1.,1.)))); } return s; }
void main(){ vec2 uv=vuvw.xy/vuvw.z; float y=(uv.y-band.x)/(band.y-band.x), sea=smoothstep(.0,.05,y)*(1.-smoothstep(.86,.98,y));
  float lap=smoothstep(.62,.95,y)*(1.-smoothstep(1.1,1.35,y)); vec2 w=uv; w.y+=lap*(.0028*sin(T*.9+uv.x*5.)+.0014*sin(T*1.43+uv.x*13.));
  col=texture(map,w);
  if(sea>0.){ float d=11.4/max(.004,(uv.y-band.x+.006)*.6), x=(uv.x-.5)*.45*d; // about metres out and across
    float amp=smoothstep(.05,.5,y), sw=sin(d*.32+T*1.15+.5*sin(x*.05+T*.21))*.6+sin(d*.55+x*.09+T*1.6)*.4;
    col.rgb*=1.+sea*amp*band.z*sw;
    vec2 g=vec2(uv.x*46.,(uv.y-band.x)*61.33); float s=glints(g,.26,.30,1.7)*smoothstep(.02,.2,y)+.7*glints(g*2.1+7.,.3,.34,2.1)*(1.-smoothstep(.3,.8,y));
    col.rgb+=sea*band.w*s*mix(vec3(1.,.97,.9),vec3(1.,.86,.62),glint); } }`;
const shader = (vertexShader, fragmentShader, uniforms, o = {}) => new THREE.ShaderMaterial({glslVersion: THREE.GLSL3, vertexShader, fragmentShader, uniforms, side: THREE.DoubleSide, ...o});

const lens = fov => Math.tan(fov * Math.PI / 360);
// grid mesh, one vertex per depth sample, each put at its true 3D place seen from its own camera; an extra clamped skirt closes gaps
function mesh(depth, nx, ny, cam, fov, aspect) {
  const th = lens(fov), m = M4(cam), us = [-.2, ...Array.from({length: nx}, (_, i) => i / (nx - 1)), 1.2], vs = [-.2, ...Array.from({length: ny}, (_, j) => j / (ny - 1)), 1.2];
  const pos = new Float32Array(us.length * vs.length * 3), uvw = new Float32Array(pos.length), p = new THREE.Vector3(); let k = 0;
  for (let j = 0; j < vs.length; j++) for (let i = 0; i < us.length; i++, k += 3) {
    const z = depth[clamp(j - 1, 0, ny - 1) * nx + clamp(i - 1, 0, nx - 1)], u = us[i], v = vs[j];
    p.set((u * 2 - 1) * th * aspect * z, (1 - v * 2) * th * z, -z).applyMatrix4(m);
    pos.set([p.x, p.y, p.z], k); uvw.set([u * z, v * z, z], k);
  }
  const idx = [], n = us.length;
  for (let j = 0; j < vs.length - 1; j++) for (let i = 0; i < n - 1; i++) { const a = j * n + i; idx.push(a, a + n, a + 1, a + 1, a + n, a + n + 1); }
  const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.BufferAttribute(pos, 3)); g.setAttribute('uvw', new THREE.BufferAttribute(uvw, 3)); g.setIndex(idx);
  return g;
}
// Depth that warps cleanly, from the raw rays plus the picture's alpha: the sand is the ground plane wherever a ray did
// not clearly hit it (sky, fade, horizon), things standing on it keep their own depth, grown over their blurred rim,
// and the phone gets its exact front plane so its edges and the app screen move as one.
function refine(raw, nx, ny, cam, fov, phone, alpha) {
  const m = M4(cam), e = m.elements, th = lens(fov), out = new Float32Array(raw.length), obj = new Float32Array(raw.length).fill(Infinity);
  const dirs = (i, j) => [(i / (nx - 1) * 2 - 1) * th * FW / FH, (1 - j / (ny - 1) * 2) * th, -1];
  for (let j = 0; j < ny; j++) for (let i = 0; i < nx; i++) {
    const k = j * nx + i, [x, y] = dirs(i, j), dz = e[2] * x + e[6] * y - e[10], z = raw[k], height = e[14] + dz * z; // world height of the raw hit
    const plane = dz < -1e-4 ? Math.min(90, -e[14] / dz) : 90, solid = alpha[k] > 200;
    out[k] = solid && z > 0 && plane < 60 ? z : plane; // near: the true hit (sand bumps and toys); far, faded or empty: smooth ground
    if (alpha[k] > 240 && z > 0 && z < 70 && height > .6 && z < plane - 1.5) obj[k] = out[k] = z;
  }
  // the phone: its exact front plane, on and just around the body; its own samples must not be grown like a toy's
  const plate = new Float32Array(raw.length).fill(NaN);
  if (phone) {
    const inv = M4(phone).invert().multiply(m), o = new THREE.Vector3().setFromMatrixPosition(inv), d = new THREE.Vector3();
    const hw = (SW + .46) / 2, hh = (SH + .46) / 2, r = 1.12, pad = .075; // cm beyond the body: one depth cell, so the outline moves with the phone
    for (let j = 0; j < ny; j++) for (let i = 0; i < nx; i++) {
      const [x, y] = dirs(i, j); d.set(x, y, -1).transformDirection(inv); // normalised
      const s = (-.458 - o.y) / d.y, px = o.x + d.x * s, pz = o.z + d.z * s;
      const qx = Math.abs(px) - hw + r, qz = Math.abs(pz) - hh + r, sd = Math.hypot(Math.max(qx, 0), Math.max(qz, 0)) + Math.min(Math.max(qx, qz), 0) - r;
      const zp = s / Math.hypot(x, y, 1), k = j * nx + i;
      const keys = pz > -1 && sd < .34 && !(obj[k] < Infinity && obj[k] > zp + 1.2); // above the toys: side buttons and the body's flank move with the phone too
      if (s <= 0 || (sd >= .25 && !keys) || obj[k] < zp - .4) continue; // a toy standing in front of the phone stays in front
      if (sd < pad || keys) plate[k] = zp;
      if (obj[k] < zp + 1.2) obj[k] = Infinity;
    }
  }
  const near = Float32Array.from(out);
  for (let j = 0; j < ny; j++) for (let i = 0; i < nx; i++) {
    let v = Infinity; for (let b = -2; b <= 2; b++) for (let a = -2; a <= 2; a++) v = Math.min(v, obj[clamp(j + b, 0, ny - 1) * nx + clamp(i + a, 0, nx - 1)]);
    const k = j * nx + i; if (!Number.isNaN(plate[k])) near[k] = plate[k]; else if (obj[k] === Infinity && v < out[k] - .6) near[k] = v;
  }
  return near;
}
// alpha of the picture at each depth sample
function alphaAt(im, nx, ny) {
  const [, g] = canvas2d(im.width, im.height); g.drawImage(im, 0, 0); const d = g.getImageData(0, 0, im.width, im.height).data, out = new Uint8Array(nx * ny);
  for (let j = 0; j < ny; j++) for (let i = 0; i < nx; i++) out[j * nx + i] = d[(Math.round(j / (ny - 1) * (im.height - 1)) * im.width + Math.round(i / (nx - 1) * (im.width - 1))) * 4 + 3];
  return out;
}

async function plate(id, end) {
  const key = `plate:${id}.${end}`;
  return res(key, async () => {
    const base = `/o/${id}.${end}`, j = await get(base + '.json', 'json'), d = j && await get(base + '.bin', 'bin'), im = d && await bitmap(base + '.png');
    if (!im) { warn(`missing plate ${id}.${end}`); return null; }
    const tex = picture(im);
    const half = new Uint16Array(d.length); for (let i = 0; i < d.length; i++) half[i] = THREE.DataUtils.toHalfFloat(d[i]);
    const raw = new THREE.DataTexture(half, 162, 288, THREE.RedFormat, THREE.HalfFloatType); raw.minFilter = raw.magFilter = THREE.LinearFilter; raw.needsUpdate = true;
    const geo = mesh(refine(d, 162, 288, j.cam, j.fov, j.phone, alphaAt(im, 162, 288)), 162, 288, j.cam, j.fov, FW / FH);
    const obj = new THREE.Mesh(geo, shader(VERT, PLATE, {map: {value: tex}, px: {value: W / FW}})); obj.frustumCulled = false;
    return {cam: camFrom(j.cam, j.fov), phone: j.phone && M4(j.phone), obj, tex, raw, dispose() { geo.dispose(); obj.material.dispose(); tex.dispose(); raw.dispose(); im.close(); }};
  });
}
async function background(light) {
  return res('back:' + light, async () => {
    const base = `/o/back_${light}`, j = await get(base + '.json', 'json'), d = j && await get(base + '.bin', 'bin'), im = d && await bitmap(base + '.png');
    if (!im) { warn(`missing background ${light}`); return null; }
    const tex = picture(im), geo = mesh(d, 162, 216, j.cam, j.fov, 1296 / 1728), one = {value: tex};
    const obj = new THREE.Mesh(geo, shader(VERT, BACK, {map: one, band: {value: new THREE.Vector4()}, T: {value: 0}, glint: {value: 0}}));
    obj.frustumCulled = false; return {obj, dispose() { geo.dispose(); obj.material.dispose(); tex.dispose(); im.close(); }};
  });
}
const SEA = {day: [.497, .632, .04, .23], day2: [.499, .632, .04, .23], dusk: [.432, .645, .03, .22]}; // horizon, waterline (picture rows), swell, glints
function sea(light, t, u) { u.band.value.set(...SEA[light]); u.T.value = t; u.glint.value = light === 'dusk' ? 1 : 0; }

/* ---------- cameras ---------- */
function camFrom(rows, fov) { const m = M4(rows), p = new THREE.Vector3(), q = new THREE.Quaternion(), s = new THREE.Vector3(); m.decompose(p, q, s); return {p, q, fov}; }
function phoneMatrix(set) { const yaw = meta.yaw[set]; return yaw === null ? null : new THREE.Matrix4().makeRotationFromEuler(new THREE.Euler(-5 * Math.PI / 180, 0, yaw * Math.PI / 180, 'ZYX')).setPosition(0, 0, PH); }
function computed(sc, end) { // same maths as film.py, for when a plate is not there yet
  const [px, py, d, az, el] = meta.scenes[sc.id]?.[end] || [540, 1100, 44, 0, 3], yaw = meta.yaw[sc.set] ?? 0, rad = Math.PI / 180;
  const m = new THREE.Matrix4().makeRotationFromEuler(new THREE.Euler(-5 * rad, 0, yaw * rad, 'ZYX')).setPosition(0, 0, PH);
  const t = new THREE.Vector3((px / UW - .5) * SW, -.46, (.5 - py / UH) * SH).applyMatrix4(m), a = az * rad, e = el * rad;
  const p = new THREE.Vector3(Math.sin(a) * Math.cos(e), -Math.cos(a) * Math.cos(e), Math.sin(e)).multiplyScalar(d).add(t);
  return {p, q: new THREE.Quaternion().setFromRotationMatrix(new THREE.Matrix4().lookAt(p, t, new THREE.Vector3(0, 0, 1))), fov: 2 * Math.atan(18 / 85) / rad};
}
const mix = (a, b, u) => ({p: a.p.clone().lerp(b.p, u), q: a.q.clone().slerp(b.q, u), fov: a.fov + (b.fov - a.fov) * u});
function place(c) {
  const cam = S.camera; cam.fov = c.fov; cam.aspect = FW / FH; cam.updateProjectionMatrix();
  cam.matrix.compose(c.p, c.q, new THREE.Vector3(1, 1, 1)); cam.matrixWorld.copy(cam.matrix); cam.matrixWorldInverse.copy(cam.matrix).invert();
}
const travels = i => i >= 0 && i + 1 < film.scenes.length && film.scenes[i].set === film.scenes[i + 1].set;
// which two pictures-with-depth and which camera at time T (global), for scene i
// a move between two pictures can look a little past both of their frames: find how much to tighten the lens mid-way
const fits = new Map();
function fit(A, B) {
  const key = [...A.p.toArray(), ...B.p.toArray(), ...A.q.toArray(), ...B.q.toArray()].join();
  if (fits.has(key)) return fits.get(key);
  const inverse = c => ({m: new THREE.Matrix4().compose(c.p, c.q, new THREE.Vector3(1, 1, 1)).invert(), th: lens(c.fov)}), src = [inverse(A), inverse(B)], v = new THREE.Vector3(), w = new THREE.Vector3();
  let k = 0;
  for (let n = 1; n < 12; n++) {
    const e = n / 12, lim = 1.0005 - .02 * Math.sin(Math.PI * e), c = mix(A, B, e), m = new THREE.Matrix4().compose(c.p, c.q, new THREE.Vector3(1, 1, 1)), th = lens(c.fov);
    const covered = z => [-1, 1, 0].every(x => [-.5, -.2, .1, .4, .7, 1].every(y => {
      const py = x ? -y : -1, px = x || y; // the two sides from the middle down, and the bottom edge
      v.set(px * th * FW / FH * z, py * th * z, -1).applyMatrix4(m).sub(c.p); if (v.z >= 0) return true;
      const ground = clamp(-c.p.z / v.z, 20, 80), dir = v.clone();
      return [44, 48, 53, 58, 66, ground].every(d => { v.copy(dir).multiplyScalar(Math.min(d, ground)).add(c.p); // the sand, and toys standing nearer
        return src.some(s => { w.copy(v).applyMatrix4(s.m); return Math.abs(w.x / (-w.z * s.th * FW / FH)) <= lim && Math.abs(w.y / (-w.z * s.th)) <= lim; }); });
    }));
    let lo = .9, hi = 1; if (!covered(1)) { for (let it = 0; it < 12; it++) { const z = (lo + hi) / 2; if (covered(z)) lo = z; else hi = z; } k = Math.max(k, (1 - lo) / Math.sin(Math.PI * e)); }
  }
  fits.set(key, k = Math.min(k, .07)); return k;
}
function between(A, B, e) {
  const c = mix(A, B, e), k = fit(A, B);
  c.fov = 2 * Math.atan(lens(c.fov) * (1 - k * Math.sin(Math.PI * e))) * 180 / Math.PI;
  return c;
}
async function view(i, T) {
  const sc = film.scenes[i], end = async (k, e) => { const s = film.scenes[k], p = await plate(s.id, e); return {p, cam: p ? p.cam : computed(s, e)}; };
  for (const k of [i - 1, i]) if (travels(k)) {
    const cut = film.scenes[k + 1].start, u = (T - (cut - TRAVEL)) / (2 * TRAVEL);
    if (u > 0 && u < 1) { const A = await end(k, 'b'), B = await end(k + 1, 'a'), e = smooth(u); return {A, B, w: smooth((e - .15) / .7), cam: between(A.cam, B.cam, e)}; }
  }
  const t0 = sc.start + (travels(i - 1) ? TRAVEL : 0), t1 = sc.start + sc.len - (travels(i) ? TRAVEL : 0), x = clamp((T - t0) / (t1 - t0)), e = smooth(x);
  const A = await end(i, 'a'), B = await end(i, 'b'); return {A, B, w: smooth((e - .15) / .7), cam: between(A.cam, B.cam, e)};
}

/* ---------- the app screen ---------- */
const canvas2d = (w, h) => { const c = document.createElement('canvas'); c.width = w; c.height = h; return [c, c.getContext('2d', {willReadFrequently: true})]; };
const rr = (g, x, y, w, h, r) => { g.beginPath(); g.roundRect(x, y, w, h, Math.min(r, w / 2, h / 2)); };
const bgAt = (g, [x, y, , h]) => { const d = g.getImageData(clamp(x - 8, 0, UW - 1), clamp(Math.round(y + h / 2), 0, UH - 1), 1, 1).data; return `rgb(${d[0]},${d[1]},${d[2]})`; };
const shadow = (g, a, blur, dy) => { g.shadowColor = `rgba(20,18,50,${a})`; g.shadowBlur = blur; g.shadowOffsetY = dy; };
function duration(o) { if (o.trace) return Math.max(...o.trace.strokes.map(k => k.t0 + k.d)); return o.wipe?.d ?? o.flip?.d ?? o.move?.d ?? o.scroll?.d ?? o.slide ?? o.fade ?? 0; }
const tail = o => (o.flip || o.move) ? .15 : o.trace ? .1 : 0;
const paint = (g, im) => { if (im) g.drawImage(im, 0, 0, UW, UH); else { g.fillStyle = '#201c3a'; g.fillRect(0, 0, UW, UH); } };
// picture after ops[0..k] at time T, drawn on g
function compose(g, ops, k, T) {
  const o = ops[k], u = duration(o) ? (T - o.T) / duration(o) : 1, done = T - o.T >= duration(o) + tail(o), prev = () => k > 0 && compose(g, ops, k - 1, T);
  if (done) {
    if (o.wipe && !o.wipe.full && !o.full && k > 0) { prev(); g.save(); rr(g, ...o.wipe.box, 0); g.clip(); paint(g, o.im); g.restore(); }
    else paint(g, o.im);
    return;
  }
  if (k === 0) return paint(g, o.im);
  prev();
  if (o.slide) { const e = out3(u), [c, h] = S.tmp(); h.drawImage(g.canvas, 0, 0); g.drawImage(c, -UW * .25 * e, 0); g.fillStyle = `rgba(20,18,50,${.25 * e})`; g.fillRect(0, 0, UW, UH); g.save(); shadow(g, .35, 50, 0); g.fillStyle = '#000'; const x = UW * (1 - e); g.fillRect(x, 0, UW, UH); g.restore(); if (o.im) g.drawImage(o.im, x, 0, UW, UH); }
  else if (o.trace) {
    if (u < 1) {
      const [c, q] = S.tmp(), t = T - o.T; q.save(); q.lineWidth = o.trace.width; q.lineCap = q.lineJoin = 'round'; q.strokeStyle = q.fillStyle = '#000';
      for (const k of o.trace.strokes) { if (t <= k.t0) continue; const x = clamp((t - k.t0) / k.d); stroke(q, k, .65 * x + .35 * smooth(x), o.trace.width); }
      q.globalCompositeOperation = 'source-in'; paint(q, o.im); q.restore(); g.drawImage(c, 0, 0);
    } else { g.save(); g.globalAlpha = clamp((T - o.T - duration(o)) / .1); paint(g, o.im); g.restore(); }
  }
  else if (o.wipe) { const e = smooth(u), [x, y, w, h] = o.wipe.box; g.save(); g.beginPath(); g.rect(x, y, o.wipe.dir === 'x' ? w * e : w, o.wipe.dir === 'y' ? h * e : h); g.clip(); paint(g, o.im); g.restore(); }
  else if (o.flip) {
    const [x, y, w, h] = o.flip.box;
    if (u < 1) {
      const e = smooth(u), [c, q] = S.tmp(); if (e < .5) q.drawImage(g.canvas, 0, 0); else paint(q, o.im);
      const sx = Math.abs(Math.cos(Math.PI * e)), z = 1 + .04 * Math.sin(Math.PI * e), dw = w * sx * z, dh = h * z, cx = x + w / 2, cy = y + h / 2 - 14 * Math.sin(Math.PI * e);
      g.fillStyle = bgAt(g, o.flip.box); rr(g, x - 2, y - 2, w + 4, h + 4, 36); g.fill();
      if (dw > 1) { g.save(); shadow(g, .35, 40, 22); g.fillStyle = '#fff'; rr(g, cx - dw / 2, cy - dh / 2, dw, dh, 36); g.fill(); g.restore(); g.save(); rr(g, cx - dw / 2, cy - dh / 2, dw, dh, 36); g.clip(); g.drawImage(c, x, y, w, h, cx - dw / 2, cy - dh / 2, dw, dh); g.restore(); }
    } else { g.save(); g.globalAlpha = clamp((T - o.T - o.flip.d) / .15); paint(g, o.im); g.restore(); }
  } else if (o.move) {
    const [x, y, w, h] = o.move.box, [X, Y, Ww, Hh] = o.move.to;
    if (u < 1) {
      const e = smooth(u), a = Math.sin(Math.PI * e), [c, q] = S.tmp(); q.drawImage(g.canvas, 0, 0);
      const z = 1 + .12 * a, dw = (w + (Ww - w) * e) * z, dh = (h + (Hh - h) * e) * z, cx = x + w / 2 + (X + Ww / 2 - x - w / 2) * e, cy = y + h / 2 + (Y + Hh / 2 - y - h / 2) * e - 110 * a;
      g.fillStyle = bgAt(g, o.move.box); rr(g, x - 2, y - 2, w + 4, h + 4, 36); g.fill();
      g.save(); shadow(g, .15 + .25 * a, 20 + 35 * a, 8 + 30 * a); g.fillStyle = '#fff'; rr(g, cx - dw / 2, cy - dh / 2, dw, dh, 36); g.fill(); g.restore();
      g.save(); rr(g, cx - dw / 2, cy - dh / 2, dw, dh, 36); g.clip(); g.drawImage(c, x, y, w, h, cx - dw / 2, cy - dh / 2, dw, dh); g.restore();
    } else { g.save(); g.globalAlpha = clamp((T - o.T - o.move.d) / .15); paint(g, o.im); g.restore(); }
  } else if (o.scroll) {
    const {dy, top, bottom} = o.scroll, e = smooth(u), [c, q] = S.tmp(); q.drawImage(g.canvas, 0, 0);
    g.save(); g.beginPath(); g.rect(0, top, UW, bottom - top); g.clip();
    g.drawImage(c, 0, top, UW, bottom - top, 0, top - dy * e, UW, bottom - top);
    const off = dy * (1 - e); if (o.im) g.drawImage(o.im, 0, off, UW, UH);
    g.restore();
  } else if (o.fade) { g.save(); g.globalAlpha = clamp(u); paint(g, o.im); g.restore(); }
}
// the first part (fraction e of its length) of a smooth curve through the stroke's points
function stroke(g, k, e, width) {
  if (!k.line) {
    const P = k.pts, line = [P[0]]; let len = [0];
    for (let i = 0; i < P.length - 1; i++) {
      const a = P[Math.max(0, i - 1)], b = P[i], c = P[i + 1], d = P[Math.min(P.length - 1, i + 2)];
      for (let n = 1; n <= 16; n++) { const u = n / 16, p = [0, 1].map(j => .5 * (2 * b[j] + (c[j] - a[j]) * u + (2 * a[j] - 5 * b[j] + 4 * c[j] - d[j]) * u * u + (3 * b[j] - a[j] - 3 * c[j] + d[j]) * u * u * u)); const q = line[line.length - 1]; len.push(len[len.length - 1] + Math.hypot(p[0] - q[0], p[1] - q[1])); line.push(p); }
    }
    k.line = line; k.len = len;
  }
  const {line, len} = k, L = e * len[len.length - 1];
  g.beginPath(); g.arc(...line[0], width / 2, 0, 7); g.fill(); g.beginPath(); g.moveTo(...line[0]);
  for (let i = 1; i < line.length; i++) {
    if (len[i] <= L) { g.lineTo(...line[i]); continue; }
    const f = (L - len[i - 1]) / Math.max(1e-6, len[i] - len[i - 1]); g.lineTo(line[i - 1][0] + (line[i][0] - line[i - 1][0]) * f, line[i - 1][1] + (line[i][1] - line[i - 1][1]) * f); break;
  }
  g.stroke();
}
// all image ops of the whole film on one time line; a change of set starts a new chain
function timeline() {
  const chains = []; let chain;
  film.scenes.forEach((s, i) => {
    if (!i || s.set !== film.scenes[i - 1].set) chain = {ops: [], press: [], taps: []};
    chains[i] = chain;
    for (const o of s.ui || []) (o.press ? chain.press : chain.ops).push({...o, T: s.start + o.t});
    for (const o of s.taps || []) chain.taps.push({...o, T: s.start + o.t});
  });
  return chains;
}
async function screen(i, T) {
  const c = S.chains[i], ops = c.ops;
  let k = -1; while (k + 1 < ops.length && ops[k + 1].T <= T + 1e-9) k++;
  if (k < 0 && ops.length && ops[0].T <= film.scenes[i].start + 1e-9) k = 0;
  if (k < 0) return false;
  // walk back to the last op that fully replaces the picture
  let first = k; while (first > 0) { const o = ops[first]; if (T - o.T >= duration(o) + tail(o) && !(o.wipe && !o.wipe.full && !o.full)) break; first--; }
  for (let n = first; n <= k; n++) ops[n].im = await image(ops[n].img);
  const chain = ops.slice(first, k + 1), active = chain.some(o => T - o.T < duration(o) + tail(o));
  const press = c.press.filter(o => T > o.T && T < o.T + .3), taps = c.taps.filter(o => T > o.T - .25 && T < o.T + .45);
  const key = [i, first, k, active || press.length || taps.length ? T.toFixed(5) : ''].join();
  if (key === S.screenKey) return true;
  S.screenKey = key;
  const g = S.ui; g.save(); g.clearRect(0, 0, UW, UH); compose(g, chain, chain.length - 1, T); g.restore();
  for (const o of press) {
    const u = (T - o.T) / .3, z = 1 - .04 * Math.sin(Math.PI * Math.min(1, u * 1.35)) * (u < .74 ? 1 : 0) + (u >= .74 ? .008 * Math.sin(Math.PI * (u - .74) / .26) : 0), [x, y, w, h] = o.press, [cv, q] = S.tmp();
    q.drawImage(g.canvas, 0, 0); g.fillStyle = bgAt(g, o.press); rr(g, x, y, w, h, 40); g.fill();
    g.save(); rr(g, x + w * (1 - z) / 2, y + h * (1 - z) / 2, w * z, h * z, 40); g.clip(); g.drawImage(cv, x, y, w, h, x + w * (1 - z) / 2, y + h * (1 - z) / 2, w * z, h * z); g.restore();
  }
  for (const o of taps) {
    const d = T - o.T, land = out3((d + .25) / .2), dip = Math.exp(-((d / .07) ** 2)), a = land * (1 - smooth((d - .08) / .22)), r = 72 * (1.35 - .35 * land - .16 * dip);
    if (d > 0) { const v = d / .45; g.strokeStyle = `rgba(255,255,255,${.85 * (1 - v)})`; g.lineWidth = 10 * (1 - v) + 2; g.beginPath(); g.arc(o.x, o.y, 72 + 110 * out3(v), 0, 7); g.stroke(); g.strokeStyle = `rgba(42,40,80,${.3 * (1 - v)})`; g.lineWidth = 3; g.beginPath(); g.arc(o.x, o.y, 80 + 110 * out3(v), 0, 7); g.stroke(); }
    if (a > 0) { g.save(); g.globalAlpha = a; shadow(g, .45, 34, 14 - 9 * dip); g.fillStyle = 'rgba(255,255,255,.62)'; g.beginPath(); g.arc(o.x, o.y, r, 0, 7); g.fill(); g.shadowColor = 'transparent'; g.strokeStyle = 'rgba(255,255,255,.95)'; g.lineWidth = 5; g.stroke(); g.restore(); }
  }
  S.screenTex.needsUpdate = true;
  return true;
}
const SCREEN_V = `uniform mat4 phone; out vec2 local; out vec3 world; void main(){ local=position.xz; vec4 w=phone*vec4(position,1.); world=w.xyz; gl_Position=projectionMatrix*viewMatrix*w; }`;
const SCREEN_F = `uniform sampler2D map,dA,dB,mA,mB,cA,cB; uniform mat4 vA,vB; uniform vec2 thA,thB; uniform float wB,hasA,hasB,bias; uniform vec4 sh[8]; uniform float sha[8];
in vec2 local; in vec3 world; out vec4 col;
// what stands in front of the glass: depth says roughly where; near an outline the drawn plate decides by colour, because the unlit glass is nearly black
float vis(sampler2D d, sampler2D m, mat4 v, vec2 th){ vec3 p=(v*vec4(world,1.)).xyz; float z=-p.z; vec2 n=p.xy/(z*th); vec2 uv=vec2(n.x*.5+.5,.5-n.y*.5);
  if(any(lessThan(uv,vec2(0.)))||any(greaterThan(uv,vec2(1.)))) return 1.; vec2 s=vec2(162.,288.), c=(uv*(s-1.)+.5)/s; float lo=1e9, hi=0.;
  for(int y=-2;y<=2;y++) for(int x=-2;x<=2;x++){ float q=texture(d,c+vec2(x,y)*2.2/s).r; lo=min(lo,q); hi=max(hi,q); }
  if(lo>z-.5) return 1.; if(hi<z-.9) return 0.; vec3 k=texelFetch(m,ivec2(gl_FragCoord.xy),0).rgb; return 1.-smoothstep(.13,.30,max(k.r,max(k.g,k.b))); }
void main(){
  vec2 half_=vec2(${SW / 2},${SH / 2}); vec2 q=abs(local)-half_+.84; float sd=length(max(q,0.))+min(max(q.x,q.y),0.)-.84;
  float a=clamp(.5-sd/max(fwidth(sd),1e-5),0.,1.); if(a<=0.) discard;
  vec2 uv=vec2(local.x/${SW}+.5,.5-local.y/${SH}); vec3 c=texture(map,uv,bias).rgb;
  vec2 px=uv*vec2(1080.,2340.);
  for(int i=0;i<8;i++){ if(sha[i]<=0.) continue; vec2 e=(px-sh[i].xy)/sh[i].zw; c*=1.-sha[i]*(1.-smoothstep(0.,1.5,length(e))); }
  float va=hasA>0.?vis(dA,mA,vA,thA):1., vb=hasB>0.?vis(dB,mB,vB,thB):va; if(hasA<=0.) va=vb;
  float w=wB; if(hasA>0.&&hasB>0.){ ivec2 p=ivec2(gl_FragCoord.xy); float x=max(1.-wB,.02)*texelFetch(cA,p,0).r, y=max(wB,.02)*texelFetch(cB,p,0).r; if(x+y>0.) w=y/(x+y); } // same shares as the plates
  col=vec4(c*a*mix(va,vb,w),a); }`;

/* ---------- pop-outs ---------- */
const QUAD_V = `out vec2 v; void main(){ v=uv; gl_Position=projectionMatrix*viewMatrix*modelMatrix*vec4(position,1.); }`;
const QUAD_F = `uniform sampler2D map; uniform float alpha; in vec2 v; out vec4 col; void main(){ col=texture(map,v)*alpha; }`;
const catmull = (keys, t) => {
  if (t <= keys[0][0]) return keys[0].slice(1);
  let i = 0; while (i < keys.length - 1 && keys[i + 1][0] <= t) i++;
  if (i === keys.length - 1) return keys[i].slice(1);
  const a = keys[Math.max(0, i - 1)], b = keys[i], c = keys[i + 1], d = keys[Math.min(keys.length - 1, i + 2)], u = (t - b[0]) / (c[0] - b[0]);
  return b.slice(1).map((_, n) => { const k = n + 1, m1 = (c[k] - a[k]) / Math.max(1e-6, c[0] - a[0]) * (c[0] - b[0]), m2 = (d[k] - b[k]) / Math.max(1e-6, d[0] - b[0]) * (c[0] - b[0]), u2 = u * u, u3 = u2 * u;
    return (2 * u3 - 3 * u2 + 1) * b[k] + (u3 - 2 * u2 + u) * m1 + (-2 * u3 + 3 * u2) * c[k] + (u3 - u2) * m2; });
};
async function pops(i, t, camPos, phone) {
  const sc = film.scenes[i], list = [], shadows = [];
  for (const p of sc.pops || []) {
    const src = String(p.src ?? p.id).replace(/\.png$/, '').replace(/^pop_/, ''), path = p.path?.length ? p.path : null;
    const born = p.t ?? path?.[0][0] ?? 0, start = path ? Math.max(born, path[0][0]) : born, u = t - start;
    // a pop that would stay must still leave before the camera travels on to the next scene of the same set
    const out = travels(i) ? Math.min(p.out ?? sc.len - .45, sc.len - .3) : p.out ?? sc.len - .45;
    if (u < 0 || (u === 0 && !path) || t >= out + .3) continue;
    const j = await res('popj:' + src, () => get(`/o/pop_${src}.json`, 'json')); if (!j) { warn(`missing pop ${src}`); continue; }
    const name = j.frames > 1 ? `pop_${src}_${String(p.swing ? (Math.round(Math.sin(u * (p.fps ?? 2)) * p.swing / 180 * j.frames) + j.frames) % j.frames : Math.floor(u * (p.fps ?? p.spin ?? 8) + 1e-6) % j.frames).padStart(2, '0')}` : `pop_${src}`;
    const tex = await texture(`/o/${name}.png`); if (!tex) { warn(`missing pop picture ${name}`); continue; }
    const right = new THREE.Vector3(...j.right).normalize(), up = new THREE.Vector3(...j.up).normalize(), front = right.clone().cross(up).normalize(), centre = new THREE.Vector3(...(p.at ?? j.center));
    const from = phone && p.from && !path ? new THREE.Vector3((p.from[0] / UW - .5) * SW, -.5, (.5 - p.from[1] / UH) * SH).applyMatrix4(phone) : centre.clone();
    const sprung = !path, go = sprung ? u / .75 : 1, e = sprung ? eob(go) : 1, arc = Math.sin(Math.PI * clamp(go));
    const pos = from.clone().lerp(centre, e).addScaledVector(up, .7 * arc).addScaledVector(front, .9 * arc);
    let scale = (sprung ? spring(u) : 1) * (p.k ?? 1), roll = 0;
    if (path) { const [dx, dy, dz, s = 1, r = 0] = catmull(path, t); pos.addScaledVector(right, dx).addScaledVector(up, dy).addScaledVector(front, dz); scale *= s; roll = r * Math.PI / 180; }
    const ph = hash(p.id) * 6.283, amp = (p.float ?? (path ? 0 : 1)) * smooth(u / .8); // a path is exact (a pencil tip must stay on its line)
    pos.addScaledVector(up, .12 * amp * Math.sin(u * 2.1 + ph)).addScaledVector(right, .05 * amp * Math.sin(u * 1.4 + ph * 2)); roll += 1.5 * Math.PI / 180 * amp * Math.sin(u * 1.7 + ph * 3);
    const gone = smooth((t - out) / .3); scale *= 1 - gone; pos.addScaledVector(up, 1.2 * gone);
    if (scale <= .001) continue;
    list.push({behind: p.behind, tex, pos, right, up, front, w: j.w * scale, h: j.h * scale, roll, alpha: (sprung ? clamp(u / .08) : 1) * (1 - gone * gone)});
    if (phone) { const l = pos.clone().applyMatrix4(phone.clone().invert()), k = UW / SW; shadows.push({v: new THREE.Vector4((l.x / SW + .5) * UW + 14, (.5 - l.z / SH) * UH + j.h * scale * k * .12 + 20, j.w * scale * k * .42, j.h * scale * k * .42), a: .2 * (1 - smooth((-l.y - 2) / 5)) * (sprung ? clamp(u / .2) : 1) * (1 - gone)}); }
  }
  return {list, shadows};
}
function drawPops(list, target) {
  for (const q of list) {
    const m = S.pop, c = Math.cos(q.roll), s = Math.sin(q.roll), x = q.right.clone().multiplyScalar(c).addScaledVector(q.up, s), y = q.up.clone().multiplyScalar(c).addScaledVector(q.right, -s);
    m.matrix.makeBasis(x.multiplyScalar(q.w), y.multiplyScalar(q.h), q.front).setPosition(q.pos); m.matrixWorld.copy(m.matrix);
    m.material.uniforms.map.value = q.tex; m.material.uniforms.alpha.value = q.alpha;
    R.r.setRenderTarget(target); R.r.render(m, S.camera);
  }
}

/* ---------- caption ---------- */
function captionPicture(text) {
  const k = W / FW, [c, g] = canvas2d(8, 8), font = `700 ${72}px SourGummy`, inner = 940 - 112; g.font = font;
  const wrap = max => { const lines = []; let l = ''; for (const w of text.split(' ')) { const n = l ? l + ' ' + w : w; if (l && g.measureText(n).width > max) { lines.push(l); l = w; } else l = n; } lines.push(l); return lines; };
  let lines = wrap(inner); const n = lines.length; for (let m = inner; m > 200; m -= 4) { const l = wrap(m); if (l.length > n || l.some(x => g.measureText(x).width > m)) break; lines = l; }
  const lh = 86.4, w = Math.max(...lines.map(l => g.measureText(l).width)) + 112, h = lines.length * lh + 40, m = 60;
  c.width = Math.ceil((w + 2 * m) * k); c.height = Math.ceil((h + 2 * m) * k); g.scale(k, k);
  g.save(); g.shadowColor = 'rgba(30,24,60,.3)'; g.shadowBlur = 30 * k; g.shadowOffsetY = 12 * k; g.fillStyle = '#fffaf0'; rr(g, m, m, w, h, lines.length > 1 ? 66 : h / 2); g.fill(); g.restore();
  g.font = font; g.fillStyle = '#2a2850'; g.textAlign = 'center'; g.textBaseline = 'middle';
  lines.forEach((l, i) => g.fillText(l, m + w / 2, m + 12 + lh * (i + .5)));
  const t = new THREE.CanvasTexture(c); t.flipY = false; t.premultiplyAlpha = true; t.minFilter = THREE.LinearFilter; t.generateMipmaps = false;
  return Object.assign(t, {w: c.width / k, h: c.height / k, pill: h, margin: m});
}
async function caption(i, t, target) {
  const sc = film.scenes[i]; if (!sc.cap) return;
  const dusk = sc.light === 'dusk'; let scale = 1, alpha = 1;
  if (dusk) alpha = smooth((t - .3) / .8) * (1 - smooth((t - (sc.len - .5)) / .5));
  else { scale = spring(t - .15) * (1 - smooth((t - (sc.len - .25)) / .25)); alpha = clamp((t - .15) / .08); }
  if (alpha <= 0 || scale <= .001) return;
  const tex = await res('cap:' + sc.cap, async () => captionPicture(sc.cap));
  const q = S.cap, cx = FW / 2, cy = 150 + tex.pill / 2;
  q.scale.set(tex.w * scale, tex.h * scale, 1); q.position.set(cx, cy, 0); q.updateMatrixWorld(true);
  q.material.uniforms.map.value = tex; q.material.uniforms.alpha.value = alpha;
  R.r.setRenderTarget(target); R.r.render(q, S.ortho);
}

/* ---------- one scene's picture ---------- */
const MIX = `uniform sampler2D a,ca,b,cb; uniform float wB,two; in vec2 v; out vec4 col;
void main(){ ivec2 p=ivec2(gl_FragCoord.xy); if(two<.5){ col=texelFetch(a,p,0); return; }
  float x=max(1.-wB,.02)*texelFetch(ca,p,0).r, y=max(wB,.02)*texelFetch(cb,p,0).r; col=x+y>0.?(texelFetch(a,p,0)*x+texelFetch(b,p,0)*y)/(x+y):mix(texelFetch(a,p,0),texelFetch(b,p,0),wB); }`;
const FULL_V = `out vec2 v; void main(){ v=uv; gl_Position=vec4(position.xy,0.,1.); }`;
async function draw(i, T, target) {
  sceneNow = i;
  const sc = film.scenes[i], t = T - sc.start, {A, B, w, cam} = await view(i, T), r = R.r;
  const back = await background(sc.light);
  if (back) sea(sc.light, T, back.obj.material.uniforms);
  const phone = A.p?.phone || B.p?.phone || phoneMatrix(sc.set);
  const hasPhone = phone && sc.set !== 'end', shown = hasPhone && await screen(i, clamp(T, sc.start, sc.start + sc.len - 1e-6));
  const po = await pops(i, t, cam.p, hasPhone ? phone : null);
  place(cam);
  r.setRenderTarget(target); r.setClearColor(0x8fc4ea, 1); r.clear();
  if (back) r.render(back.obj, S.camera);
  drawPops(po.list.filter(q => q.behind), target); // on the sea, behind everything on the sand
  // does this plate's frame contain everything the camera sees? (checked at near and far depths, with room for the edge feather)
  const covers = p => {
    if (!p) return false;
    const src = new THREE.Matrix4().compose(p.cam.p, p.cam.q, new THREE.Vector3(1, 1, 1)).invert(), th = lens(cam.fov), ph = lens(p.cam.fov), v = new THREE.Vector3();
    for (const x of [-1, 0, 1]) for (const y of [-1, -.5, 0, .5, 1]) for (const z of [30, 90]) {
      v.set(x * th * FW / FH * z, y * th * z, -z).applyMatrix4(S.camera.matrixWorld).applyMatrix4(src);
      if (-v.z <= 0 || Math.abs(v.x / (-v.z * ph * FW / FH)) > .94 || Math.abs(v.y / (-v.z * ph)) > .94) return false;
    }
    return true;
  };
  // plates: each into its own buffer, then mixed, then laid over the background
  const at = p => p && p.cam.p.distanceTo(cam.p) < 1e-4 && p.cam.q.angleTo(cam.q) < 1e-5;
  let pa = A.p, pb = B.p, wb = w;
  if (!pa) { pa = pb; pb = null; wb = 0; } if (!pb) wb = 0;
  if (pb && (at(pa) || (wb === 0 && covers(pa)))) { pb = null; wb = 0; } else if (pb && (at(pb) || (wb === 1 && covers(pb)))) { pa = pb; pb = null; wb = 0; }
  if (pa) {
    const pass = (p, rt) => { r.setRenderTarget(rt); r.setClearColor(0, 0); r.clear(); r.render(p.obj, S.camera); };
    pass(pa, targets.a); if (pb) pass(pb, targets.b);
    const u = S.mix.material.uniforms; u.a.value = targets.a.textures[0]; u.ca.value = targets.a.textures[1]; u.b.value = pb ? targets.b.textures[0] : null; u.cb.value = pb ? targets.b.textures[1] : null; u.wB.value = wb; u.two.value = pb ? 1 : 0;
    r.setRenderTarget(target); r.render(S.mix, S.ortho);
  }
  if (shown) {
    const u = S.screen.material.uniforms; u.phone.value = phone; u.wB.value = wb; u.mA.value = targets.a.textures[0]; u.cA.value = targets.a.textures[1]; u.mB.value = targets.b.textures[0]; u.cB.value = targets.b.textures[1];
    const set = (p, d, v, th, has) => { u[has].value = p ? 1 : 0; u[d].value = p ? p.raw : null;  if (p) { u[v].value.compose(p.cam.p, p.cam.q, new THREE.Vector3(1, 1, 1)).invert(); u[th].value.set(lens(p.cam.fov) * FW / FH, lens(p.cam.fov)); } };
    set(pa, 'dA', 'vA', 'thA', 'hasA'); set(pb, 'dB', 'vB', 'thB', 'hasB');
    for (let n = 0; n < 8; n++) { const s = po.shadows[n]; u.sha.value[n] = s ? s.a : 0; if (s) u.sh.value[n].copy(s.v); }
    // additive over the plate's black glass; with no plate at all the screen has to cover what is behind it
    S.screen.material.blendDst = pa ? THREE.OneFactor : THREE.OneMinusSrcAlphaFactor;
    r.setRenderTarget(target); r.render(S.screen, S.camera);
  }
  drawPops(po.list.filter(q => !q.behind), target);
  await caption(i, t, target);
  return {cam, phone};
}

window.__frame = async T => {
  R.tick++;
  const sc = film.scenes; let i = 0; while (i + 1 < sc.length && sc[i + 1].start <= T + 1e-9) i++;
  // different set: cross-dissolve of .4 s centred on the cut
  let pair = null;
  for (const k of [i - 1, i]) if (k >= 0 && k + 1 < sc.length && !travels(k)) { const u = (T - (sc[k + 1].start - DISSOLVE)) / (2 * DISSOLVE); if (u > 0 && u < 1) pair = [k, u]; }
  if (pair) {
    const [k, u] = pair;
    await draw(k, T, targets.x); await draw(k + 1, T, targets.y);
    const m = S.fade.material.uniforms; m.a.value = targets.x.texture; m.b.value = targets.y.texture; m.u.value = smooth(u);
    R.r.setRenderTarget(null); R.r.render(S.fade, S.ortho); sceneNow = k + 1;
  } else await draw(i, T, null);
  sceneNow = i; evict();
};
// for checks: screen corners and outline of the phone glass in frame pixels at the current camera
window.__outline = () => {
  const phone = phoneMatrix(film.scenes[sceneNow].set), pts = [];
  for (let n = 0; n < 64; n++) { const a = n / 64 * Math.PI * 2, c = Math.cos(a), s = Math.sin(a), x = Math.sign(c) * (SW / 2 - .84) + .84 * c, z = Math.sign(s) * (SH / 2 - .84) + .84 * s; const p = new THREE.Vector3(x, -.46, z).applyMatrix4(phone).project(S.camera); pts.push([(p.x + 1) / 2 * W, (1 - p.y) / 2 * H]); }
  return pts;
};
window.__camera = async (i, T) => { sceneNow = i; const v = await view(i, T), flat = c => ({p: c.p.toArray(), q: c.q.toArray(), fov: c.fov}); return {cam: flat(v.cam), a: flat(computed(film.scenes[i], 'a')), plateA: v.A.p && flat(v.A.p.cam)}; };
window.__cached = () => [...cache.keys()];

window.__init = async (json, scenes, scale) => {
  film = json; let start = 0; for (const s of film.scenes) { s.start = start; start += s.len; }
  meta = {scenes, yaw: {beach: -9, learn: 9, studio: -8, ngaji: 7, stiker: -8, ortu: 8, end: null}};
  W = Math.round(FW * scale); H = Math.round(FH * scale);
  const r = new THREE.WebGLRenderer({antialias: false, alpha: false, powerPreference: 'high-performance'});
  r.setPixelRatio(1); r.setSize(W, H); r.autoClear = false; r.outputColorSpace = THREE.LinearSRGBColorSpace; document.body.append(r.domElement);
  R = {r, tick: 0}; gl = r.getContext();
  const font = new FontFace('SourGummy', 'url(/f/font/sour_gummy_bold.ttf)', {weight: '700'}); try { document.fonts.add(await font.load()); } catch { warn('missing caption font'); }
  const o = {depthTest: false, depthWrite: false};
  const mrt = () => { const t = new THREE.WebGLRenderTarget(W, H, {count: 2, minFilter: THREE.NearestFilter, magFilter: THREE.NearestFilter}); return t; };
  const flat = () => new THREE.WebGLRenderTarget(W, H, {minFilter: THREE.NearestFilter, magFilter: THREE.NearestFilter});
  targets = {a: mrt(), b: mrt(), x: flat(), y: flat()};
  const premul = {transparent: true, blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneMinusSrcAlphaFactor};
  const plane = new THREE.PlaneGeometry(2, 2), full = m => { const q = new THREE.Mesh(plane, m); q.frustumCulled = false; return q; };
  const [uiC, ui] = canvas2d(UW, UH), screenTex = new THREE.CanvasTexture(uiC); screenTex.flipY = false; screenTex.minFilter = THREE.LinearMipmapLinearFilter; screenTex.anisotropy = 16;
  const tmps = [canvas2d(UW, UH), canvas2d(UW, UH), canvas2d(UW, UH)]; let next = 0;
  const geo = new THREE.BufferGeometry(), hw = SW / 2 + .05, hh = SH / 2 + .05;
  geo.setAttribute('position', new THREE.Float32BufferAttribute([-hw, -.46, -hh, hw, -.46, -hh, hw, -.46, hh, -hw, -.46, hh], 3)); geo.setIndex([0, 1, 2, 0, 2, 3]);
  const screenMesh = new THREE.Mesh(geo, shader(SCREEN_V, SCREEN_F, {map: {value: screenTex}, phone: {value: null}, dA: {value: null}, dB: {value: null}, mA: {value: null}, mB: {value: null}, cA: {value: null}, cB: {value: null}, vA: {value: new THREE.Matrix4()}, vB: {value: new THREE.Matrix4()}, thA: {value: new THREE.Vector2()}, thB: {value: new THREE.Vector2()}, wB: {value: 0}, hasA: {value: 0}, hasB: {value: 0}, bias: {value: -.6},
    sh: {value: Array.from({length: 8}, () => new THREE.Vector4())}, sha: {value: new Array(8).fill(0)}}, {...o, transparent: true, blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneFactor}));
  screenMesh.frustumCulled = false;
  // unit quad with v = 0 at the top (pictures are not flipped on upload)
  const unit = down => { const g = new THREE.PlaneGeometry(1, 1), uv = g.attributes.uv; for (let i = 0; i < uv.count; i++) uv.setY(i, down ? 1 - uv.getY(i) : uv.getY(i)); return g; };
  const quad = geom => { const m = new THREE.Mesh(geom, shader(QUAD_V, QUAD_F, {map: {value: null}, alpha: {value: 1}}, {...o, ...premul})); m.frustumCulled = false; return m; };
  const pop = quad(unit(true)); pop.matrixAutoUpdate = false; pop.matrixWorldAutoUpdate = false;
  const cap = quad(unit(false)); // ortho camera has y down, so uv as is
  S = {camera: new THREE.PerspectiveCamera(30, FW / FH, .5, 8000), ortho: new THREE.OrthographicCamera(0, FW, 0, FH, -1, 1), ui, screenTex, screen: screenMesh, pop, cap,
    tmp: () => { const p = tmps[next++ % 3]; p[1].clearRect(0, 0, UW, UH); return p; },
    mix: full(shader(FULL_V, MIX, {a: {value: null}, ca: {value: null}, b: {value: null}, cb: {value: null}, wB: {value: 0}, two: {value: 0}}, {...o, ...premul})),
    fade: full(shader(FULL_V, `uniform sampler2D a,b; uniform float u; in vec2 v; out vec4 col; void main(){ ivec2 p=ivec2(gl_FragCoord.xy); col=mix(texelFetch(a,p,0),texelFetch(b,p,0),u); }`, {a: {value: null}, b: {value: null}, u: {value: 0}}, o)),
    chains: timeline()};
  S.camera.matrixAutoUpdate = false; S.camera.matrixWorldAutoUpdate = false;
  return {length: start, width: W, height: H};
};
// draw, take the pixels straight from the canvas (raw: bottom row first) and post them to the exporter
window.__export = async (t, jpeg = false) => {
  await window.__frame(t);
  let body;
  if (jpeg) body = await new Promise(ok => R.r.domElement.toBlob(ok, 'image/jpeg', .98)); // for video: 20x less to move than raw
  else { body = new Uint8Array(W * H * 4); R.r.setRenderTarget(null); gl.readPixels(0, 0, W, H, gl.RGBA, gl.UNSIGNED_BYTE, body); }
  await fetch('/frame', {method: 'POST', body});
};
