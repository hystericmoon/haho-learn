// The one clay world that the site and the video share.
import * as T from 'three';
import {COL, bump, calm, glass, mesh, bake, ball, box, rod, letter, logoLetters, glyphW, star, beachBall, pencil, extrude, lump, uvBox, play} from './kit.js';

export const toys = [];                       // anything a finger can press
export function toy(g, tap, o = {}) { const t = {g, tap, s: 0, v: 0, hold: 0, base: g.scale.x, snd: 'squish', ...o}; g.userData.toy = t; toys.push(t); return t; }
const R = (a, b) => a + Math.random() * (b - a);

// ---------- sea
// real water: long swells in the vertex shader, small ripples from one baked texture, sky reflection, sun glitter, shore foam and wake
const SW = [[.26, .62, .13, 1.15], [-.55, .95, .07, 1.5], [1.5, 1.25, .035, 2.1], [-1.9, 2.3, .02, 2.8]]; // kx, kz, height, speed
function rippleTex() {
  const n = 256, d = new Uint8Array(n * n * 4), ws = []; let seed = 7; const rnd = () => (seed = seed * 16807 % 2147483647) / 2147483647;
  for (let i = 0; i < 34; i++) { const a = rnd() * 6.283, k = 2 + rnd() ** 1.6 * 17, x = Math.round(Math.cos(a) * k), y = Math.round(Math.sin(a) * k * 1.3), l = Math.hypot(x, y) || 1; ws.push([x, y, rnd() * n, l ** -1.15]); }
  const S = Float32Array.from({length: n}, (_, i) => Math.sin(i / n * 6.283185)), H = new Float32Array(n * n); let m = 0;
  for (let y = 0; y < n; y++) for (let x = 0; x < n; x++) { let h = 0; for (const w of ws) h += w[3] * S[((w[0] * x + w[1] * y + w[2]) & 255)]; H[y * n + x] = h; m = Math.max(m, Math.abs(h)); }
  const b = v => Math.max(0, Math.min(255, 127.5 + v)); for (let y = 0; y < n; y++) for (let x = 0; x < n; x++) { const i = y * n + x, sx = H[y * n + (x + 1 & 255)] - H[y * n + (x - 1 & 255)], sy = H[(y + 1 & 255) * n + x] - H[(y - 1 & 255) * n + x]; d.set([b(sx / m * 430), b(sy / m * 430), b(H[i] / m * 127), 255], i * 4); }
  const t = new T.DataTexture(d, n, n); t.wrapS = t.wrapT = T.RepeatWrapping; t.magFilter = T.LinearFilter; t.minFilter = T.LinearMipmapLinearFilter; t.generateMipmaps = true; t.anisotropy = 4; t.needsUpdate = true; return t;
}
export function makeSea(sky) {
  const NZ = 92, NX = 64, pos = [], idx = [];
  for (let j = 0; j <= NZ; j++) for (let i = 0; i <= NX; i++) pos.push(i / NX * 2 - 1, 0, 3 * 38 ** (j / NZ));
  for (let j = 0; j < NZ; j++) for (let i = 0; i < NX; i++) { const a = j * (NX + 1) + i, b = a + NX + 1; idx.push(a, a + 1, b, b, a + 1, b + 1); }
  const g = new T.BufferGeometry(); g.setIndex(idx); g.setAttribute('position', new T.Float32BufferAttribute(pos, 3));
  const U = T.UniformsUtils.merge([T.UniformsLib.lights, T.UniformsLib.fog, {uT: {value: 0}, uC: {value: new T.Vector3()}, uB: {value: new T.Vector4()}, uS: {value: 0}, uD: {value: 0}, uI: {value: [0, 1, 2, 3].map(() => new T.Vector2())}, uN: {value: null}}]);
  U.uN.value = rippleTex(); U.uA = sky.a; U.uH = sky.b;
  const f = v => v.toFixed(3), shore = 'float sd=9.;for(int i=0;i<4;i++)sd=min(sd,length((q-uI[i])/vec2(5.9,3.4)));float calm=mix(.3,1.,smoothstep(1.,2.1,sd));';
  const mat = new T.ShaderMaterial({lights: true, fog: true, uniforms: U, vertexShader: `
#include <common>
#include <fog_pars_vertex>
#include <shadowmap_pars_vertex>
uniform float uT;uniform vec3 uC;uniform vec2 uI[4];varying vec3 vP;varying vec4 vW;
void main(){
vec2 q=vec2(uC.x+position.x*(position.z*uC.z+5.),uC.y-position.z);${shore}
float h=0.,e;vec2 G=vec2(0.);${SW.map(s => `e=q.x*${f(s[0])}+q.y*${f(s[1])}-uT*${f(s[3])};h+=${f(s[2])}*sin(e);G+=${f(s[2])}*cos(e)*vec2(${f(s[0])},${f(s[1])});`).join('')}
vW=vec4(G,h,sd);vW.xyz*=calm;vP=vec3(q.x,vW.z+.16,q.y);vec4 worldPosition=vec4(vP,1.);vec4 mvPosition=viewMatrix*worldPosition;gl_Position=projectionMatrix*mvPosition;
vec3 transformedNormal=normalMatrix*vec3(0.,1.,0.);
#include <shadowmap_vertex>
#include <fog_vertex>
}`, fragmentShader: `
#include <common>
#include <packing>
#include <lights_pars_begin>
#include <fog_pars_fragment>
#include <shadowmap_pars_fragment>
#include <shadowmask_pars_fragment>
uniform float uT,uS,uD;uniform vec4 uB;uniform sampler2D uN;uniform vec3 uA,uH;varying vec3 vP;varying vec4 vW;
void main(){
float vH=vW.z,sd=vW.w;vec2 G=vW.xy,q=vP.xz,b=q-uB.xy;b=vec2(b.x*uB.z-b.y*uB.w,b.x*uB.w+b.y*uB.z);
vec3 V=cameraPosition-vP;float D=length(V);V/=D;
vec3 t1=texture2D(uN,q*.085+uT*vec2(.011,.017)).xyz-.5,t2=texture2D(uN,q.yx*.21+uT*vec2(-.026,.014)).xyz-.5;
G+=(t1.xy*.42+t2.xy*.34)*mix(1.,.45,smoothstep(12.,60.,D));
vec3 N=normalize(vec3(-G.x,1.,-G.y)),R=reflect(-V,N);R.y=abs(R.y);
float F=.02+.98*pow(1.-max(dot(N,V),0.),5.);F=min(F,.72);
float sh=getShadowMask(),shal=smoothstep(2.9,1.05,sd);
vec3 body=mix(vec3(.004,.24,.40),vec3(.02,.47,.55),clamp(.42+vH*1.6+t1.z*.5,0.,1.));
body=mix(body,vec3(.13,.76,.70),shal*.92);body=mix(body,vec3(.62,.80,.60),smoothstep(1.4,1.,sd)*.7);
body+=vec3(.0,.10,.09)*max(0.,dot(N.xz,V.xz))*1.6;
body*=mix(.55,1.,sh)*mix(vec3(1.),vec3(.62,.52,.72),uD);
vec3 sky=mix(uH,uA,smoothstep(-.02,.5,R.y));vec3 c=mix(body,sky,F);
vec3 L=normalize(vec3(.2,.3,-.93));float s=max(dot(R,L),0.);
c+=mix(vec3(1.,.95,.8),vec3(1.,.62,.32),uD)*(pow(s,420.)*1.5+pow(s,50.)*.09)*mix(.4,1.,sh);
float n=t2.z+t1.z*.7,fo=smoothstep(.09,.0,abs(sd-1.03-.03*sin(uT*.9)-n*.12))*.9+smoothstep(.05,.0,abs(sd-1.3-.07*sin(uT*.7+1.)-n*.16))*.5*step(-.05,n);
if(uS>=0.){float hull=length(b/vec2(1.95,.86));fo+=smoothstep(1.16,.98,hull+n*.25)*(.45+.5*uS);float back=-b.x-1.2,wd=.45+back*.26;if(back>0.)fo+=uS*smoothstep(7.5,0.,back)*(smoothstep(.34,.0,abs(abs(b.y)-wd)+n*.3)+smoothstep(wd,0.,abs(b.y))*.45*smoothstep(-.12,.3,n));}
fo+=smoothstep(.17,.3,vH+n*.12)*.35;
c=mix(c,mix(vec3(.95,.99,1.),vec3(1.,.8,.72),uD)*mix(.72,1.,sh),clamp(fo,0.,.95));
gl_FragColor=vec4(c,1.);
#include <tonemapping_fragment>
#include <colorspace_fragment>
#include <fog_fragment>
}`});
  const m = new T.Mesh(g, mat); m.receiveShadow = true; m.frustumCulled = false; m.renderOrder = 2; // after the clay, so covered water is never shaded
  const h = m.userData.h = (x, z, t) => { let y = .16; for (const s of SW) y += s[2] * Math.sin(x * s[0] + z * s[1] - t * s[3]); return y; };
  m.userData.step = (t, cam, isles, x, z, a, speed, dusk) => { U.uT.value = t; U.uD.value = dusk; U.uC.value.set(cam.position.x, cam.position.z, Math.tan(cam.fov * Math.PI / 360) * cam.aspect + .4); U.uB.value.set(x, z, Math.cos(a), Math.sin(a)); U.uS.value = speed; for (let i = 0; i < 4; i++) U.uI.value[i].set(isles[i + 1].position.x, isles[i + 1].position.z); };
  return m;
}

// ---------- boat
export function makeBoat() {
  const g = new T.Group(), L = 4.6, nu = 28, nv = 14;
  const W = u => .98 * Math.sin(Math.PI * Math.min(.985, Math.max(.015, u))) ** .62, top = u => .85 + .95 * Math.abs(2 * u - 1) ** 2.3, bot = u => .72 * Math.abs(2 * u - 1) ** 3;
  const X = u => (u - .5) * L * (1 + .06 * Math.abs(2 * u - 1));
  const hull = k => { const p = [], id = []; for (let i = 0; i <= nu; i++) for (let j = 0; j <= nv; j++) { const u = i / nu, v = j / nv * 2 - 1; p.push(X(u) * k, bot(u) + (1 - k) * .8 + (top(u) - bot(u) - (1 - k) * .8) * Math.abs(v) ** 2.2, W(u) * v * k); }
    for (let i = 0; i < nu; i++) for (let j = 0; j < nv; j++) { const a = i * (nv + 1) + j, b = a + nv + 1; id.push(a, a + 1, b, b, a + 1, b + 1); }
    const e = new T.BufferGeometry(); e.setAttribute('position', new T.Float32BufferAttribute(p, 3)); e.setIndex(id); e.computeVertexNormals(); return uvBox(lump(e, .025)); };
  g.add(mesh(hull(1), 'coral', 0, 0, 0, 1), mesh(hull(.93), '#ffb199', 0, 0, 0, 1));
  const rim = []; for (let i = 0; i <= 24; i++) rim.push(new T.Vector3(X(i / 24), top(i / 24), W(i / 24))); for (let i = 23; i > 0; i--) rim.push(new T.Vector3(X(i / 24), top(i / 24), -W(i / 24)));
  g.add(mesh(uvBox(new T.TubeGeometry(new T.CatmullRomCurve3(rim, true), 64, .115, 8, true)), 'cream'));
  // the stems close the hull at both ends
  for (const e of [0, 1]) { const q = []; for (let i = 0; i <= 8; i++) q.push(new T.Vector3(X(e) + (e ? .02 : -.02), bot(e) - .06 + (top(e) - bot(e) + .06) * i / 8, 0)); g.add(mesh(uvBox(new T.TubeGeometry(new T.CatmullRomCurve3(q), 12, .15, 10)), 'coral', 0, 0, 0, 1)); }
  const RIG = -.45; // mast and sails sit toward the stern, so Haho has room in front of them
  g.add(rod(.1, 3.7, 'mint', RIG, 2.6, 0));
  const sail = (pts, col) => { const s = new T.Shape(); s.moveTo(...pts[0]); s.quadraticCurveTo(...pts[1], ...pts[2]); s.lineTo(...pts[3]); s.closePath(); return extrude(s, .06, .07, col, 14); };
  const main = sail([[-.2, 4.1], [-1.75, 2.5], [-1.95, 1.35], [-.2, 1.25]], 'cream'), jib = sail([[.2, 3.8], [1.25, 2.6], [1.6, 1.5], [.2, 1.35]], 'sun'); main.position.x = jib.position.x = RIG; g.add(main, jib);
  const fl = new T.Shape(); fl.moveTo(0, 0); fl.lineTo(-.95, .28); fl.lineTo(0, .6); fl.closePath(); const f = extrude(fl, .05, .06, 'coral'); f.position.set(RIG, 4.15, 0); f.userData.live = 1; g.add(f); g.userData.flag = f;
  const lamp = makeLantern(.32); lamp.g.position.set(2.1, 1.58, 0); lamp.set(1); lamp.step(9); lamp.g.userData.live = 1; g.add(lamp.g);
  // writes depth only: keeps the sea out of the hull
  const plug = new T.Mesh(new T.CircleGeometry(1, 24), new T.MeshBasicMaterial({colorWrite: false})); plug.rotation.x = -Math.PI / 2; plug.scale.set(1.8, .64, 1); plug.position.y = .8; plug.renderOrder = 1; plug.userData.live = 1; plug.raycast = () => {}; g.add(plug);
  return bake(g);
}

// ---------- Haho, the app's boy: the real model, made light by docs/hari-ini/web_haho.py. His face stays blank.
// The crown of his peci is drawn here: two staggered rows of diamond holes, as on the app's one.
function hahoMat(rough, side) {
  const m = new T.MeshStandardMaterial({vertexColors: true, roughness: rough, envMapIntensity: .7, bumpMap: bump, bumpScale: .5, side}), hole = new T.Color('#d2c3a6');
  m.onBeforeCompile = s => {
    s.vertexShader = s.vertexShader.replace('#include <common>', '#include <common>\nattribute vec3 pk;varying vec3 vPk;').replace('#include <begin_vertex>', '#include <begin_vertex>\nvPk=pk;');
    s.fragmentShader = s.fragmentShader.replace('#include <common>', '#include <common>\nvarying vec3 vPk;').replace('#include <color_fragment>', `#include <color_fragment>
if(vPk.z>.5){vec2 q=fract(vPk.xy),a=min(q,1.-q),b=abs(q-.5),s=vec2(.29,.21);float d=min(a.x/s.x+a.y/s.y,b.x/s.x+b.y/s.y),e=fwidth(d)+.02;
diffuseColor.rgb=mix(diffuseColor.rgb*(1.+.08*smoothstep(.3,0.,abs(d-1.22))),vec3(${hole.toArray().map(v => v.toFixed(3))}),(1.-smoothstep(1.-e,1.+e,d))*smoothstep(.0,.35,1.55-vPk.y*.38/.62));}`);
  };
  m.customProgramCacheKey = () => 'haho'; return m;
}
function hahoMesh(buf) {
  const n = new DataView(buf).getUint32(0, true), h = JSON.parse(new TextDecoder().decode(new Uint8Array(buf, 4, n)));
  let at = 4 + n; const P = new Int16Array(buf, at, h.verts * 3); at += P.byteLength; const N = new Int8Array(buf, at, h.verts * 3); at += N.length + N.length % 2;
  const I = new Uint16Array(buf, at, h.indices); at += I.byteLength; const K = new Int16Array(buf, at);
  const g = new T.Group(), c = new T.Color(); let k = 0;
  for (const cloth of [true, false]) { // two meshes: rough cloth and smooth clay
    const pos = [], nor = [], col = [], pk = [], idx = [];
    for (const p of h.parts) { if (p.cloth !== cloth) continue; const base = pos.length / 3; c.set(p.color).multiplyScalar(.9); // the sea light is bright
      for (let i = p.v[0]; i < p.v[0] + p.v[1]; i++) { for (let j = 0; j < 3; j++) { pos.push(P[i * 3 + j] / h.scale); nor.push(N[i * 3 + j] / 127); } col.push(c.r, c.g, c.b); if (p.peci) { pk.push(K[k] / 512, K[k + 1] / 512, 1); k += 2; } else pk.push(0, 0, 0); }
      for (let i = p.i[0]; i < p.i[0] + p.i[1]; i++) idx.push(I[i] + base); }
    const e = new T.BufferGeometry(); e.setIndex(idx); for (const [name, a] of [['position', pos], ['normal', nor], ['color', col], ['pk', pk]]) e.setAttribute(name, new T.Float32BufferAttribute(a, 3));
    const o = new T.Mesh(uvBox(e, .15), cloth ? hahoMat(.85, T.DoubleSide) : hahoMat(.6, T.FrontSide)); o.castShadow = o.receiveShadow = true; g.add(o);
  }
  g.userData.parts = h.parts.map(p => p.name); return g;
}
const SIZE = .75, FLOOR = .45; // peci top at a bit over half the mast, feet down inside the hull
export async function addHaho(boat, url) {
  const r = await fetch(url); if (!r.ok) throw new Error(`Haho did not load: ${r.status}`);
  const body = hahoMesh(await r.arrayBuffer()), place = new T.Group(), lean = new T.Group(), turn = new T.Group();
  place.userData.live = 1; body.scale.setScalar(SIZE); turn.add(body); lean.add(turn); place.add(lean); place.position.set(.75, FLOOR, .34); turn.rotation.y = .32; boat.add(place);
  const up = new T.Vector3(), Y = new T.Vector3(0, 1, 0), eye = new T.Vector3(), q = new T.Quaternion(); let hop = 1, side = 1;
  const wrap = a => Math.atan2(Math.sin(a), Math.cos(a)), clamp = (v, a) => Math.max(-a, Math.min(a, v));
  return {g: place, turn, body,
    hop() { if (!calm) hop = 0; },
    // he stays on the camera's side of the sail and turns to it, three quarters towards the bow
    step(dt, cam, snap) {
      boat.updateWorldMatrix(true, false); boat.worldToLocal(eye.copy(cam.position));
      const a = Math.atan2(eye.x - place.position.x, eye.z - place.position.z), k = snap ? 1 : 1 - Math.exp(-dt * 3);
      if (Math.abs(Math.cos(a)) > .08) side = Math.sign(Math.cos(a));
      place.position.x += (.75 + .35 * Math.max(0, Math.sin(a)) - place.position.x) * k; place.position.z += ((.34 * (1 - Math.max(0, Math.sin(a)) ** 6) + .22 * Math.max(0, -Math.sin(a))) * side - place.position.z) * k; // wider astern, to clear the sail seen edge-on; in the middle when the bow points at you
      turn.rotation.y += wrap(a + clamp(wrap(Math.PI / 2 - a), .32) - turn.rotation.y) * k;
      if (calm) return;
      up.copy(Y).applyQuaternion(q.copy(boat.quaternion).invert()); lean.quaternion.setFromUnitVectors(Y, up.lerp(Y, .3).normalize()); // leans against the roll
      hop = Math.min(1, hop + dt * 1.6); const w = hop < 1 ? Math.sin(hop * Math.PI * 2) : 0;
      place.position.y = FLOOR + Math.abs(w) * .4; turn.rotation.z = Math.sin(hop * Math.PI * 4) * .16 * (1 - hop);
    }};
}

const PANE = glass('#fff3d0', {base: .1, pool: 0});
export function makeLantern(k = 1, col = 'coral') {
  const g = new T.Group(), flame = new T.MeshStandardMaterial({color: '#fff1c9', emissive: '#ffae2b', emissiveIntensity: 0, roughness: .6});
  const fl = mesh(new T.SphereGeometry(.24, 20, 16), flame, 0, .85, 0); fl.scale.y = 1.5; fl.castShadow = false;
  g.add(mesh(lump(new T.CylinderGeometry(.62, .7, .3, 18, 2), .02), col, 0, .15, 0), mesh(new T.CylinderGeometry(.5, .54, 1.15, 18, 1, true), PANE, 0, .88, 0), fl,
    mesh(lump(new T.CylinderGeometry(.3, .7, .38, 18, 2), .02), col, 0, 1.62, 0), ball(.2, col, 0, 1.88, 0), mesh(new T.TorusGeometry(.3, .06, 7, 18), 'sun', 0, 2.2, 0));
  for (let i = 0; i < 4; i++) { const a = i * Math.PI / 2 + .78; g.add(rod(.05, 1.1, col, Math.cos(a) * .58, .88, Math.sin(a) * .58)); }
  const halo = new T.Sprite(new T.SpriteMaterial({map: glow, color: '#ffb84a', blending: T.AdditiveBlending, depthWrite: false, transparent: true, opacity: 0})); halo.scale.setScalar(4.2); halo.position.y = .9; halo.raycast = () => {}; g.add(halo);
  bake(g); g.scale.setScalar(k); let on = 0, cur = 0;
  return {g, get on() { return on; }, set(v) { on = v; }, step(dt) { if (Math.abs(on - cur) < .001) return; cur += (on - cur) * Math.min(1, dt * 7); flame.emissiveIntensity = cur * 1.7; halo.material.opacity = cur * .55; }};
}
const glow = (() => { const c = document.createElement('canvas'); c.width = c.height = 128; const x = c.getContext('2d'), r = x.createRadialGradient(64, 64, 0, 64, 64, 64); r.addColorStop(0, 'rgba(255,255,255,1)'); r.addColorStop(.3, 'rgba(255,255,255,.35)'); r.addColorStop(1, 'rgba(255,255,255,0)'); x.fillStyle = r; x.fillRect(0, 0, 128, 128); return new T.CanvasTexture(c); })();

// ---------- scenery
function sand(rx, rz) {
  const pr = [[0, .72], [.55, .72], [.8, .66], [.91, .52], [.98, .28], [1.03, 0], [1.08, -.4]].map(p => new T.Vector2(...p));
  const top = new T.LatheGeometry(new T.SplineCurve(pr).getPoints(18), 48); top.scale(rx, 1, rz); top.computeVertexNormals(); uvBox(lump(top, .07, .8), .22);
  const g = new T.Group(), s = mesh(top, 'sand', 0, 0, 0, 1); g.add(s);
  return g;
}
function palm(h) {
  const g = new T.Group(), cv = new T.QuadraticBezierCurve3(new T.Vector3(0, 0, 0), new T.Vector3(.1, h * .6, 0), new T.Vector3(.7, h, 0));
  g.add(mesh(uvBox(new T.TubeGeometry(cv, 16, .17, 10)), 'wood'));
  for (let i = 0; i < 7; i++) { const s = new T.SphereGeometry(1, 12, 6); s.scale(.95, .1, .32); s.translate(.85, 0, 0); const p = s.attributes.position; for (let q = 0; q < p.count; q++) p.setY(q, p.getY(q) - .26 * p.getX(q) ** 2 + .22 * p.getX(q)); s.computeVertexNormals(); const l = mesh(s, 'leaf', .7, h, 0); l.rotation.y = i / 7 * 6.28; g.add(l); }
  g.add(ball(.2, 'tang', .5, h - .2, .22), ball(.2, 'tang', .9, h - .22, .16)); return g;
}
function hill(r, h, col) { const p = new T.SplineCurve([[0, h], [r * .16, h * .97], [r * .42, h * .6], [r * .75, h * .2], [r, -.4]].map(q => new T.Vector2(...q))).getPoints(14).reverse(), g = new T.LatheGeometry(p, 28), m = new T.Mesh(g, new T.MeshLambertMaterial({color: col, fog: false})); return m; }
function cloud() { const g = new T.Group(); [[0, 0, 1], [1.05, -.12, .75], [-1.1, -.15, .8], [.45, .5, .72], [-.45, .42, .62]].forEach(([x, y, r]) => { const b = ball(r, 'white', x, y, 0); b.castShadow = false; g.add(b); }); g.scale.z = .7; return bake(g); }
export function put(g, o, x, y, z, ry = 0, s) { o.position.set(x, y, z); o.rotation.y = ry; if (s) o.scale.setScalar(s); g.add(o); return o; }

export function makeWorld(screenTex, say) {
  const W = new T.Group(), isles = [], TOP = .72, W0 = {W, isles};
  for (let i = 0; i < 5; i++) { const g = new T.Group(); W.add(g); isles.push(g); }

  // 0: the name, bobbing on the water
  const HW = 6.47, LW = 7.25, UP = 2.07, name = W0.name = logoLetters('#FFC928').map(({m, x, w}, i) => { const p = new T.Group(); p.add(m); isles[0].add(p); return toy(p, null, {x, w, second: i > 3, spin: 0, tap: t => { t.spin = 1; play('pop'); }}); });

  // one row on wide screens, two rows of the same width on tall ones, as in the logo
  const gap = 1.04; W0.nameBox = {width: HW + gap + LW, height: UP, y: 5.1};
  W0.layout = (wide, fit = {k: 1, x: 0, y: 5.1}) => {
    const k = wide ? fit.k : 1.16;
    for (const l of name) {
      l.base = k * (l.second && !wide ? HW / LW : 1);
      const left = wide ? (l.second ? HW + gap : 0) - (HW + gap + LW) / 2 : -HW / 2;
      l.g.position.x = (wide ? fit.x : 0) + left * k + (l.x + l.w / 2) * l.base; l.py = wide ? fit.y : l.second ? 5.3 : 5.3 + (UP + .2) * k;
    }
  };

  // 1: abacus
  const I1 = isles[1]; I1.add(sand(5.6, 3)); const ab = new T.Group(); ab.position.set(.2, TOP, -.3); I1.add(ab);
  ab.add(box(5.7, .42, .8, .18, 'wood', 0, .2, 0), box(5.7, .42, .7, .18, 'wood', 0, 3.95, 0), box(.45, 4, .7, .18, 'wood', -2.68, 2.1, 0), box(.45, 4, .7, .18, 'wood', 2.68, 2.1, 0));
  const BG = new T.SphereGeometry(.4, 24, 16), beads = W0.beads = [], hues = ['#ff5f6b', '#ffc928', '#37c6b0'], BR = .4, slotL = i => -2.03 + i * BR * 1.72, slotR = i => 2.03 - (4 - i) * BR * 1.72;
  for (let r = 0; r < 3; r++) { const y = 3.2 - r * 1.08, b = rod(.06, 5, 'cream', 0, y, 0); b.rotation.z = Math.PI / 2; ab.add(b); const m = glass(hues[r], {base: .78, pool: .75});
    for (let i = 0; i < 5; i++) { const s = mesh(BG, m, slotL(i), y, 0); s.scale.x = .84; s.castShadow = true; ab.add(s); const e = {s, r, i, right: 0, x: slotL(i), to: null}; s.userData.bead = e; beads.push(e); } }
  const digit = new T.Group(); digit.position.set(0, 5.35, 0); ab.add(digit); const digitToy = toy(digit, () => play('pop')); let shown = -1;
  const count = () => { const n = beads.filter(b => b.right).length; if (n === shown) return; shown = n; digit.clear(); const s = String(n); [...s].forEach((c, i) => { const l = letter(c === '0' ? 'O' : c, 1.55, r3[n % 3], 1.4); if (c === '0') l.scale.x = .85; /* the font's own zero is slashed */ l.position.x = (i - (s.length - 1) / 2) * 1.05; digit.add(l); }); digitToy.v = 9; say(String(n)); };
  const r3 = ['coral', 'blue', 'tang'];
  W0.slide = (e, right, delay = 0) => { const row = beads.filter(b => b.r === e.r && (right ? b.i >= e.i && !b.right : b.i <= e.i && b.right)); (right ? row.reverse() : row).forEach((b, n) => { b.right = right ? 1 : 0; b.wait = delay + n * .07; b.to = right ? slotR(b.i) : slotL(b.i); }); };
  W0.dragBead = (e, x) => { // push neighbours along the rod
    const row = beads.filter(b => b.r === e.r), w = BR * 1.7; x = Math.max(slotL(e.i), Math.min(slotR(e.i), x)); let hit = 0; e.x = x; e.to = null;
    for (let i = e.i + 1; i < 5; i++) { const m = row[i - 1].x + w; if (row[i].x < m) { if (!row[i].touch) hit = 1; row[i].touch = 1; row[i].x = m; row[i].to = null; } else row[i].touch = 0; }
    for (let i = e.i - 1; i >= 0; i--) { const m = row[i + 1].x - w; if (row[i].x > m) { if (!row[i].touch) hit = 1; row[i].touch = 1; row[i].x = m; row[i].to = null; } else row[i].touch = 0; }
    if (hit) play('clack'); for (const b of row) b.right = b.x > (slotL(b.i) + slotR(b.i)) / 2 ? 1 : 0; };
  W0.dropBead = e => { for (const b of beads) if (b.r === e.r) { b.to = b.right ? slotR(b.i) : slotL(b.i); b.wait = 0; b.touch = 0; } };
  W0.ab = ab; put(I1, pencil(2.9, 'pink'), -4.3, TOP - .1, -.7, 0).rotation.z = .1; put(I1, pencil(2, 'mint'), -3.7, TOP - .1, .5).rotation.z = -.08; put(I1, palm(3.6), 4.1, TOP - .1, -1.1, .2);

  // 2: letter blocks
  const I2 = isles[2]; I2.add(sand(5.8, 3.3)); I2.add(box(6.9, .5, 1.5, .2, 'mint', 0, TOP + .22, -.9));
  const word = 'BOLA', blocks = W0.blocks = [], start = [[2.7, 1.45, .3], [-1.0, 1.6, -.25], [1.0, 1.5, .2], [-2.8, 1.45, -.3]];
  [...word].forEach((c, i) => { const p = new T.Group(), col = ['coral', 'sun', 'blue', 'tang'][i]; p.add(box(1.35, 1.35, 1.35, .24, col, 0, .68, 0)); const l = letter(c, .92, 'white', .8); l.position.set(0, .7, .7); p.add(l); p.position.set(start[i][0], TOP, start[i][1]); p.rotation.y = start[i][2]; I2.add(p);
    const b = {p, i, home: 0, t: 1, from: new T.Vector3(), to: new T.Vector3(), r0: 0, r1: 0}; b.toy = toy(p, () => W0.hop(b)); blocks.push(b); });
  const big = beachBall(1.15); big.position.set(0, -3, -2.6); I2.add(big);
  const shC = document.createElement('canvas'); shC.width = shC.height = 64; const shX = shC.getContext('2d'), shG = shX.createRadialGradient(32, 32, 2, 32, 32, 31); shG.addColorStop(0, 'rgba(38,24,48,.48)'); shG.addColorStop(0.6, 'rgba(38,24,48,.18)'); shG.addColorStop(1, 'rgba(38,24,48,0)'); shX.fillStyle = shG; shX.fillRect(0, 0, 64, 64);
  const bbSh = new T.Mesh(new T.CircleGeometry(1.28, 24), new T.MeshBasicMaterial({map: new T.CanvasTexture(shC), transparent: true, depthWrite: false})); bbSh.rotation.x = -Math.PI / 2; bbSh.position.set(0, TOP + 1.82, -2.6); bbSh.visible = false; I2.add(bbSh);
  const bb = W0.big = {g: big, sh: bbSh, y: -3, v: 0, up: 0, x: 0, z: -2.6, vx: 0, vz: 0, rx: 0, rz: 0, bounceCd: 0};
  const kickBall = (vy = 8.5) => { bb.v = vy; bb.vx = (Math.random() - .5) * 4.8 + (Math.abs(bb.x) > 1.8 ? -Math.sign(bb.x) * 2.2 : 0); bb.vz = (Math.random() - .5) * 3.4 + (bb.z < -1.8 ? 1.5 : -1.2); play('boing'); };
  toy(big, () => kickBall(8.5), {snd: 'boing'});
  W0.hop = (b, home = b.home ? 0 : 1) => { if (b.t < 1) return; b.home = home; b.t = 0; b.from.copy(b.p.position); b.r0 = b.p.rotation.y; b.to.set(home ? -2.4 + b.i * 1.6 : start[b.i][0], home ? TOP + .46 : TOP, home ? -.85 : start[b.i][1]); b.r1 = home ? 0 : start[b.i][2]; play('pop'); };
  put(I2, palm(4.1), -4.5, TOP - .1, -1.1, 2.6); put(I2, pencil(2.4, 'sun'), 4.6, TOP - .1, -.9).rotation.z = -.1;

  // 3: lanterns, with a book stand that stays still
  const I3 = isles[3]; I3.add(sand(5.8, 3.3)); const lamps = W0.lamps = [];
  [[-3.9, .2, 1, 'coral', .5], [-2.35, -1.3, 1.25, 'tang', 1.5], [0, -1.9, 1.35, 'coral', 2.4], [2.35, -1.3, 1.25, 'tang', 1.5], [3.9, .2, 1, 'coral', .5]].forEach(([x, z, k, c, h]) => { I3.add(box(1.7, h, 1.5, .22, 'aqua', x, TOP + h / 2 - .1, z)); const l = makeLantern(k, c); l.g.position.set(x, TOP + h - .12, z); I3.add(l.g); toy(l.g, () => { l.set(l.on ? 0 : 1); play('ting'); say(l.on ? 'Lentera menyala' : 'Lentera padam'); }, {snd: 'wood', soft: 1}); lamps.push(l); });
  const st = new T.Group(); [-1, 1].forEach(s => { const p = box(.18, 2.3, 1.2, .08, 'wood', 0, .85, 0); p.rotation.z = s * .72; st.add(p); });
  const book = new T.Group(); [-1, 1].forEach(s => { const c = box(1.12, .1, 1.45, .04, 'leaf', s * .54, 0, 0), p = box(1.03, .16, 1.32, .06, 'cream', s * .53, .1, 0); c.rotation.z = p.rotation.z = s * .2; book.add(c, p); }); book.position.set(0, 1.68, .1); book.rotation.x = .42; st.add(book); put(I3, st, 0, TOP, .9);

  // 4: the real app under glass
  const I4 = isles[4]; I4.add(sand(6, 3.3)); const tab = W0.tab = new T.Group(); tab.position.set(0, TOP + 2.55, -.6); tab.rotation.x = -.1; I4.add(tab);
  const TW = 6.2, asp = screenTex.image.width / screenTex.image.height, TH = (TW - .55) / asp + .55;
  const slab = box(TW, TH, .34, .16, 'navy'); slab.position.z = .22; tab.add(slab); const scr = new T.Mesh(new T.PlaneGeometry(TW - .55, TH - .55), new T.MeshBasicMaterial({map: screenTex, toneMapped: false})); scr.position.z = .41; tab.add(scr);
  const pane = mesh(uvBox(box(TW + .5, TH + .5, .5, .24, 'white').geometry), glass('#e9fbff', {base: .16, pool: .1}), 0, 0, .05); tab.add(pane); toy(tab, () => play('ting'), {snd: 'ting', soft: 1});
  I4.add(box(3.4, .7, 1.6, .28, 'coral', 0, TOP + .2, -.7));
  const btn = new T.Group(); btn.add(box(3.7, .85, 1.15, .4, 'sun', 0, .42, 0)); let bx = 0; const uw = [...'Unduh'].reduce((a, c) => a + glyphW(c) * .57, 0); for (const c of 'Unduh') { const l = letter(c, .55, 'navy', .5); l.position.set(-uw / 2 + bx + glyphW(c) * .285, c === 'n' || c === 'u' ? .35 : .43, .62); bx += glyphW(c) * .57; btn.add(l); } btn.position.set(0, TOP, 1.65); I4.add(btn); W0.btn = toy(btn, null);
  put(I4, palm(4), 4.6, TOP - .1, -1.1, .4); put(I4, palm(3), -4.7, TOP - .1, -1, 2.4);

  // sky things and far hills
  const far = W0.far = new T.Group(); W.add(far); const clouds = W0.clouds = [];
  for (let i = 0; i < 9; i++) { const c = cloud(); put(far, c, -36 + i * 9.2, 10.6 + (i * 37 % 10) * .35, -22 - (i * 53 % 7), 0, 1.15 + (i * 29 % 6) * .12); c.userData.x = c.position.x; clouds.push(c); }
  for (let i = 0; i < 9; i++) put(far, hill(11 + i * 31 % 6, 6 + i * 17 % 4, ['#7fc99b', '#93d3b4', '#a5d79a'][i % 3]), -78 + i * 19.5, -.8, -54 - (i * 7 % 5));
  const sun = W0.sun = new T.Group(), disc = ball(2.4, new T.MeshStandardMaterial({color: '#ffd23c', emissive: '#ffb800', emissiveIntensity: .35, roughness: .5, fog: false})); disc.castShadow = false; sun.add(disc); const rays = new T.Group(); for (let i = 0; i < 11; i++) { const r = rod(.24, .7, 'tang'), a = i / 11 * 6.283; r.castShadow = false; r.position.set(Math.cos(a) * 3.5, Math.sin(a) * 3.5, 0); r.rotation.z = a - Math.PI / 2; rays.add(r); } bake(rays); sun.add(rays); W0.rays = rays; W.add(sun); toy(sun, () => { for (const c of clouds) c.userData.k = 1; play('pop'); });
  for (const c of clouds) toy(c, () => play('squish'));

  // merge what never moves; toys keep their own mesh so they can squash
  [W0.ab.parent, I2, I3, I4].forEach(bake); [ ...blocks.map(b => b.p), big, tab, btn].forEach(bake); name.forEach(l => bake(l.g));

  W0.reset = () => { for (const b of beads) { b.right = 0; b.to = slotL(b.i); b.wait = 0; } blocks.forEach(b => { b.t = 1; b.home = 0; b.p.position.set(start[b.i][0], TOP, start[b.i][1]); b.p.rotation.y = start[b.i][2]; }); bb.up = 0; bb.x = 0; bb.z = -2.6; bb.vx = 0; bb.vz = 0; bb.y = -3; bbSh.visible = false; for (const l of lamps) l.set(0); };
  W0.step = (dt, t, seen) => {
    name.forEach((l, i) => { const p = l.g; p.position.y = l.py + Math.sin(t * 1.6 + i * .5) * .07; p.rotation.z = Math.sin(t * 1.3 + i * 1.7) * .015; if (l.spin > 0) { l.spin = Math.max(0, l.spin - dt * 1.5); p.rotation.y = (1 - (l.spin) ** 3) * 6.283; } });
    for (const b of beads) { if (b.to != null) { if (b.wait > 0) b.wait -= dt; else { const d = b.to - b.x; b.x += Math.sign(d) * Math.min(Math.abs(d), dt * 11); if (Math.abs(b.to - b.x) < .001) { if (Math.abs(d) > .001) play('clack'); b.to = null; } } } b.s.position.x = b.x; b.s.rotation.x = b.x * 2; } count();
    let done = true; for (const b of blocks) { if (b.t < 1) { b.t = Math.min(1, b.t + dt * 2.1); const k = b.t, e = k * k * (3 - 2 * k); b.p.position.lerpVectors(b.from, b.to, e); b.p.position.y += Math.sin(Math.PI * k) * 2.3; b.p.rotation.y = b.r0 + (b.r1 - b.r0) * e + e * 6.283 * (b.home ? 1 : 0); if (k === 1) { b.p.rotation.y = b.r1; b.toy.v = 11; play('thud'); } } if (!b.home || b.t < 1) done = false; }
    if (done && !bb.up) { bb.up = 1; bb.y = TOP + 5.8; bb.v = 4.2; bb.vx = 2.6; bb.vz = 1.6; play('boing'); say('Bola!'); }
    if (!done && bb.up) { bb.up = 0; bbSh.visible = false; }
    const floor = bb.up ? TOP + 2.95 : -3;
    bb.v -= dt * 22; bb.y += bb.v * dt;
    if (bb.up) {
      bb.x += bb.vx * dt; bb.z += bb.vz * dt;
      bb.vx *= Math.pow(.72, dt); bb.vz *= Math.pow(.72, dt);
      if (bb.x < -3.1) { bb.x = -3.1; bb.vx = Math.abs(bb.vx) * .85; play('boing'); }
      if (bb.x > 3.1) { bb.x = 3.1; bb.vx = -Math.abs(bb.vx) * .85; play('boing'); }
      if (bb.z < -2.6) { bb.z = -2.6; bb.vz = Math.abs(bb.vz) * .85; play('boing'); }
      if (bb.z > 1.2) { bb.z = 1.2; bb.vz = -Math.abs(bb.vz) * .85; play('boing'); }
      bb.rx += bb.vz * dt * .95; bb.rz -= bb.vx * dt * .95;
      bb.bounceCd = Math.max(0, bb.bounceCd - dt);
    }
    if (bb.y < floor) {
      bb.y = bb.up ? floor : Math.max(floor, bb.y);
      if (bb.up && bb.v < -2.2) {
        if (bb.bounceCd <= 0) { play('boing'); bb.bounceCd = .12; }
        big.userData.toy.v = Math.min(10, Math.abs(bb.v) * .7);
        bb.v *= -.68;
        // Keep the ball playfully moving with a gentle nudge after landing
        if (Math.hypot(bb.vx, bb.vz) < .6) { bb.vx += Math.sin(t * 2.1) * 1.4; bb.vz += Math.cos(t * 1.7) * 1.1; }
      } else {
        bb.v = 0;
        if (bb.up && Math.hypot(bb.vx, bb.vz) < .15 && Math.sin(t * .9) > .98) kickBall(6.2);
      }
      if (!bb.up) bb.y = floor;
    }
    big.position.set(bb.x, bb.y, bb.z);
    big.rotation.set(bb.rx + .3, t * .65, bb.rz + .2);
    if (bb.up) {
      const hAbove = Math.max(0, bb.y - floor);
      const sc = Math.max(.42, 1.0 - hAbove * .09);
      bbSh.visible = true;
      bbSh.position.set(bb.x, TOP + 1.82, bb.z);
      bbSh.scale.set(sc, sc, 1);
      bbSh.material.opacity = Math.max(.18, .92 - hAbove * .12);
    }
    for (const l of lamps) l.step(dt);
    clouds.forEach((c, i) => { c.position.x = c.userData.x + Math.sin(t * .22 + i) * .6; }); rays.rotation.z = t * .25;
  };
  return W0;
}
