// Works on its own first (download, parents' sheet), then adds the 3D world if the device has hardware WebGL2.
import {sheets} from './sheets.js';

sheets();
const flat = () => { document.body.className = 'flat'; document.getElementById('act').hidden = document.getElementById('snd').hidden = true; };

function canRun3D() {
  if (!window.WebGL2RenderingContext) return false;
  const gl = document.createElement('canvas').getContext('webgl2');
  if (!gl) return false;
  if (/[?&]test/.test(location.search)) {
    gl.getExtension('WEBGL_lose_context')?.loseContext();
    return true;
  }
  const dbg = gl.getExtension('WEBGL_debug_renderer_info');
  const renderer = String(gl.getParameter(dbg ? dbg.UNMASKED_RENDERER_WEBGL : gl.RENDERER) || '');
  gl.getExtension('WEBGL_lose_context')?.loseContext();
  return !/swiftshader|llvmpipe|software|subzero/i.test(renderer);
}

if (canRun3D()) {
  const start = () => import('./play.js').then(() => document.body.classList.add('ready')).catch(e => { console.error(e); flat(); });
  requestAnimationFrame(() => setTimeout(start, 0));
} else {
  flat();
}
addEventListener('webglcontextlost', flat, true);
