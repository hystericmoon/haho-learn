import qr from 'qrcode-generator';

const $ = id => document.getElementById(id), ua = navigator.userAgent;
// big Android tablets ask for the desktop site and hide the word Android, so touch on Linux counts too
const android = /Android/i.test(ua) || navigator.userAgentData?.platform === 'Android' || (/Linux/i.test(ua) && navigator.maxTouchPoints > 1);

export const show = id => { if (!$(id).open) $(id).showModal(); };
export const anyOpen = () => !!document.querySelector('dialog[open]');

export function sheets() {
  $('how').classList.toggle('other', !android);
  if (!android) {
    const c = qr(0, 'M'); c.addData(location.origin + location.pathname); c.make();
    const n = c.getModuleCount(); let d = ''; for (let y = 0; y < n; y++) for (let x = 0; x < n; x++) if (c.isDark(y, x)) d += `M${x} ${y}h1v1h-1z`;
    $('qr').innerHTML = `<svg viewBox="-3 -3 ${n + 6} ${n + 6}" role="img" aria-label="Kode QR menuju halaman ini" shape-rendering="crispEdges"><path fill="#fff" d="M-3-3h${n + 6}v${n + 6}h-${n + 6}z"/><path fill="#13365a" d="${d}"/></svg>`;
  }
  $('get').addEventListener('click', e => { e.preventDefault(); show('how'); });
  $('info').onclick = () => show('parents');
  $('get2').onclick = () => { $('parents').close(); show('how'); };
  for (const d of document.querySelectorAll('dialog')) { d.addEventListener('click', e => { if (e.target === d) d.close(); }); d.querySelector('.x').onclick = () => d.close(); }
}
