import {createServer} from 'node:http';
import {readFile} from 'node:fs/promises';
import {extname, join, normalize} from 'node:path';

const root = join(import.meta.dirname, '../dist');
const types = {'.html': 'text/html', '.js': 'text/javascript', '.css': 'text/css', '.webp': 'image/webp', '.png': 'image/png', '.jpg': 'image/jpeg', '.woff2': 'font/woff2', '.bin': 'application/octet-stream'};
export const serve = (port = 0) => new Promise(ok => { const s = createServer(async (q, r) => {
  const path = normalize(decodeURIComponent(q.url.split('?')[0])), f = join(root, path === '/' ? 'index.html' : path === '/privasi' ? 'privasi.html' : path);
  try { const b = await readFile(f); r.writeHead(200, {'content-type': types[extname(f)] || 'text/plain'}); r.end(b); } catch { r.writeHead(404); r.end(); }
}).listen(port, () => ok({url: `http://localhost:${s.address().port}/`, close: () => s.close()})); });
if (process.argv[1] === import.meta.filename) console.log((await serve(8080)).url);
