// Tiny static server. /f/ = film folder, /p/ = player folder, /o/ = first of the plate folders that has the file.
import http from 'node:http';
import {createReadStream, statSync} from 'node:fs';
import {join, normalize, extname} from 'node:path';

const types = {'.html': 'text/html', '.js': 'text/javascript', '.json': 'application/json', '.png': 'image/png', '.ttf': 'font/ttf'};
export async function serve({film, player, plates, onFrame}) {
  const server = http.createServer((req, res) => {
    if (req.method === 'POST') { const chunks = []; req.on('data', c => chunks.push(c)); req.on('end', async () => { await onFrame(Buffer.concat(chunks)); res.end('ok'); }); return; }
    const path = normalize(decodeURIComponent(req.url.split('?')[0])), rest = path.slice(3);
    const dirs = path.startsWith('/f/') ? [film] : path.startsWith('/p/') ? [player] : path.startsWith('/o/') ? plates : [];
    for (const d of dirs) {
      const file = join(d, rest); let s; try { s = statSync(file); } catch { continue; }
      res.writeHead(200, {'content-type': types[extname(file)] || 'application/octet-stream', 'content-length': s.size, 'cache-control': 'no-store'});
      return createReadStream(file).pipe(res);
    }
    res.writeHead(404); res.end();
  });
  await new Promise(ok => server.listen(0, '127.0.0.1', ok));
  return {url: `http://127.0.0.1:${server.address().port}`, close: () => server.close()};
}
