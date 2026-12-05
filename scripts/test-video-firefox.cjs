// Real Firefox, isolated temporary profile, generated WebM, mock helper/phone. No dependencies.
const fs = require('node:fs'), path = require('node:path');
const net = require('node:net'), http = require('node:http'), { spawn } = require('node:child_process');
const assert = require('node:assert/strict');
const firefox = process.env.FIREFOX_BINARY || 'C:/Program Files/Mozilla Firefox/firefox.exe';
const root = path.resolve(__dirname, '..');
const artifacts = fs.mkdtempSync(path.join(root, 'build/firefox-smoke-'));
const profile = path.join(artifacts, 'profile'), extension = path.join(artifacts, 'extension');
fs.mkdirSync(profile); fs.mkdirSync(extension);
let clip = Buffer.alloc(0), cast, chunks = 0, bytes = 0, toggle = false, paused = false, nextSequence = 0;
let done;
const completed = new Promise(resolve => done = resolve);
const server = http.createServer(async (req, res) => {
  const body = []; for await (const part of req) body.push(part);
  const data = Buffer.concat(body), url = new URL(req.url, 'http://fixture');
  const json = value => { res.setHeader('Content-Type', 'application/json'); res.end(JSON.stringify(value)); };
  if (url.pathname === '/video.html') { res.setHeader('Content-Type', 'text/html'); return res.end(fs.readFileSync(path.join(__dirname, 'fixtures/firefox-video.html'))); }
  if (url.pathname === '/clip.webm') {
    if (req.method === 'POST') { clip = data; return res.end(); }
    res.setHeader('Content-Type', 'video/webm'); return res.end(clip);
  }
  if (url.pathname === '/blazeit/cast/config') {
    return json({ ok: /^moz-extension:\/\/[0-9a-f-]{36}$/i.test(req.headers.origin || ''), version: 1, token: 'smoke-token' });
  }
  if (url.pathname === '/counters') return json({ chunks, bytes });
  if (url.pathname === '/phone-toggle') { toggle = !toggle; paused = !paused; return json({ ok: true }); }
  if (url.pathname === '/result') { done(JSON.parse(data)); return json({ ok: true }); }
  if (url.searchParams.get('t') !== 'smoke-token') { res.statusCode = 403; return json({ ok: false }); }
  if (url.pathname === '/blazeit/cast/open' || url.pathname === '/blazeit/video/open') {
    cast = { id: url.pathname.includes('/cast/') ? 'original' : 'capture', direct: url.pathname.includes('/cast/') };
    nextSequence = 0; paused = false; return json({ ok: true, id: cast.id });
  }
  if (url.pathname === '/blazeit/cast/status') {
    const result = { ok: true, sound: true, toggle, closed: false, state: { id: cast.id, ready: true, positionMs: 1000, paused, bufferedMs: 4000 } };
    toggle = false; return json(result);
  }
  if (url.pathname === '/blazeit/video/chunk') {
    assert.equal(url.searchParams.get('id'), 'capture');
    assert.equal(Number(url.searchParams.get('s')), nextSequence++);
    chunks++; bytes += data.length;
    const result = { ok: true, sound: true, toggle }; toggle = false; return json(result);
  }
  if (url.pathname === '/blazeit/video/stop') return json({ ok: true });
  return json({ ok: true });
});
function freePort() {
  return new Promise(resolve => { const listener = net.createServer(); listener.listen(0, '127.0.0.1', () => { const port = listener.address().port; listener.close(() => resolve(port)); }); });
}
function connect(port) {
  return new Promise((resolve, reject) => { const socket = net.connect(port, '127.0.0.1'); socket.once('connect', () => resolve(socket)); socket.once('error', reject); });
}
class Marionette {
  constructor(socket) {
    this.socket = socket; this.buffer = Buffer.alloc(0); this.id = 0; this.pending = new Map();
    this.greeting = new Promise(resolve => this.hello = resolve);
    socket.on('data', bytes => {
      this.buffer = Buffer.concat([this.buffer, bytes]);
      for (;;) {
        const colon = this.buffer.indexOf(58); if (colon < 0) break;
        const length = Number(this.buffer.subarray(0, colon).toString());
        if (this.buffer.length < colon + 1 + length) break;
        const result = JSON.parse(this.buffer.subarray(colon + 1, colon + 1 + length).toString());
        this.buffer = this.buffer.subarray(colon + 1 + length);
        if (!Array.isArray(result)) { this.hello(result); continue; }
        const task = this.pending.get(result[1]); this.pending.delete(result[1]);
        if (task) result[2] ? task.reject(new Error(JSON.stringify(result[2]))) : task.resolve(result[3]);
      }
    });
  }
  command(name, params = {}) {
    return new Promise((resolve, reject) => {
      const id = ++this.id; this.pending.set(id, { resolve, reject });
      const payload = JSON.stringify([0, id, name, params]); this.socket.write(Buffer.byteLength(payload) + ':' + payload);
    });
  }
}
(async () => {
  let process, socket;
  const deadline = setTimeout(() => done({ ok: false, message: 'Firefox smoke test timed out after 60 seconds' }), 60000);
  try {
    await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
    const fixtureBase = `http://127.0.0.1:${server.address().port}`, port = await freePort();
    fs.cpSync(path.join(root, 'app/src/main/assets/play-on-phone-extension'), extension, { recursive: true });
    const manifest = JSON.parse(fs.readFileSync(path.join(extension, 'manifest.json')));
    manifest.background.scripts.push('smoke-test.js');
    fs.writeFileSync(path.join(extension, 'manifest.json'), JSON.stringify(manifest));
    fs.writeFileSync(path.join(extension, 'smoke-test.js'), `const fixtureBase = ${JSON.stringify(fixtureBase)};\n` + fs.readFileSync(path.join(__dirname, 'fixtures/firefox-smoke-background.js')));
    fs.writeFileSync(path.join(profile, 'user.js'), [
      ['marionette.port', port], ['browser.shell.checkDefaultBrowser', false], ['browser.startup.homepage', 'about:blank'],
      ['browser.aboutwelcome.enabled', false], ['media.autoplay.default', 0], ['media.autoplay.block-webaudio', false]
    ].map(([key, value]) => `user_pref(${JSON.stringify(key)}, ${JSON.stringify(value)});`).join('\n'));
    process = spawn(firefox, ['-headless', '-no-remote', '-profile', profile, '-marionette', '--remote-allow-system-access'], { windowsHide: true, stdio: ['ignore', 'pipe', 'pipe'] });
    const log = fs.createWriteStream(path.join(artifacts, 'firefox.log')); process.stdout.pipe(log); process.stderr.pipe(log);
    for (let i = 0; i < 60 && !socket; i++) {
      try { socket = await connect(port); } catch { await new Promise(resolve => setTimeout(resolve, 250)); }
    }
    assert(socket, 'Firefox did not start its test interface');
    const client = new Marionette(socket); await client.greeting;
    await client.command('WebDriver:NewSession', { capabilities: {} });
    await client.command('Marionette:SetContext', { value: 'chrome' });
    const installed = await client.command('WebDriver:ExecuteAsyncScript', {
      script: `const path = arguments[0], done = arguments[arguments.length - 1];
        (async () => {
          const { AddonManager } = ChromeUtils.importESModule('resource://gre/modules/AddonManager.sys.mjs');
          const file = Components.classes['@mozilla.org/file/local;1'].createInstance(Components.interfaces.nsIFile);
          file.initWithPath(path);
          const addon = await AddonManager.installTemporaryAddon(file);
          done({ ok: true, id: addon.id });
        })().catch(e => done({ ok: false, message: String(e) }));`,
      args: [extension], newSandbox: true, sandbox: 'default'
    });
    assert.equal(installed.value?.ok ?? installed.ok, true, JSON.stringify(installed));
    const result = await completed;
    if (!result.ok) {
      const messages = await client.command('WebDriver:ExecuteScript', {
        script: `return Services.console.getMessageArray().map(x => x.message).filter(x => /capture transport|Permission denied|play-on-phone|content.js|worker.js/.test(x)).slice(-12);`,
        args: [], newSandbox: true, sandbox: 'default'
      });
      console.error('Firefox diagnostic console:', JSON.stringify(messages));
    }
    assert.equal(result.ok, true, JSON.stringify(result));
    console.log(`PASS: real Firefox extension handshake, event-page startup, source detection, native handoff/return, MAIN-world capture, ${result.chunks} ordered chunks (${result.bytes} bytes), and phone pause`);
    await client.command('Marionette:Quit', { flags: ['eForceQuit'] }).catch(() => {});
  } finally {
    clearTimeout(deadline); socket?.destroy(); if (process && process.exitCode === null) process.kill();
    server.closeAllConnections(); await new Promise(resolve => server.close(resolve));
    console.log('Test profile/logs: ' + artifacts);
  }
})().catch(e => { console.error(e); globalThis.process.exitCode = 1; });
