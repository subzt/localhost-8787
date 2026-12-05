// Development-only browser preview. All data comes from the emulator's test library.
const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');
const root = path.resolve(__dirname, '..');
const assets = path.join(root, 'app/src/main/assets');
const cookieFile = path.join(root, 'tmp/namida-integration/native-preview/handoff-cookie.json');
const server = http.createServer((req, res) => {
  const url = new URL(req.url, 'http://127.0.0.1');
  if (url.pathname.startsWith('/api/') || url.pathname === '/events') {
    let headers = {...req.headers, host: '127.0.0.1:38787'};
    delete headers.connection;
    try {
      const session = JSON.parse(fs.readFileSync(cookieFile, 'utf8').replace(/^\uFEFF/, ''));
      headers.cookie = session.Name + '=' + session.Value;
    } catch {}
    const proxy = http.request({hostname:'127.0.0.1', port:38787, path:req.url,
      method:req.method, headers}, response => {
      res.writeHead(response.statusCode, response.headers);
      response.pipe(res);
    });
    proxy.on('error', () => {
      if (!res.headersSent) res.writeHead(502, {'Content-Type':'application/json'});
      res.end(JSON.stringify({error:'Emulator preview connection unavailable'}));
    });
    res.on('close', () => proxy.destroy());
    req.pipe(proxy);
    return;
  }
  let file, contentType;
  if (url.pathname === '/' || url.pathname === '/classic') {
    file = 'bridge.html'; contentType = 'text/html; charset=utf-8';
  } else if (url.pathname === '/map.html') {
    file = 'map.html'; contentType = 'text/html; charset=utf-8';
  } else if (/^\/fonts\/[a-zA-Z0-9._-]+\.(woff2|ttf)$/.test(url.pathname)) {
    file = url.pathname.slice(1); contentType = file.endsWith('.ttf') ? 'font/ttf' : 'font/woff2';
  } else { res.writeHead(404); res.end(); return; }
  try {
    res.writeHead(200, {'Content-Type':contentType, 'Cache-Control':'no-store'});
    res.end(fs.readFileSync(path.join(assets, file)));
  } catch { res.writeHead(404); res.end(); }
});
server.listen(8797, '127.0.0.1', () => process.stdout.write('Namida browser preview: http://127.0.0.1:8797/#music\n'));
