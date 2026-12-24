// Works on its own first (download, parents' sheet), then adds the 3D world if the device can run it.
import {sheets} from './sheets.js';

sheets();
const flat = () => { document.body.className = 'flat'; document.getElementById('act').hidden = document.getElementById('snd').hidden = true; };
if (window.WebGL2RenderingContext && document.createElement('canvas').getContext('webgl2')) import('./play.js').then(() => document.body.classList.add('ready')).catch(e => { console.error(e); flat(); });
else flat();
addEventListener('webglcontextlost', flat, true);
