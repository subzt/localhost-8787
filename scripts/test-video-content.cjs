const assert = require('node:assert/strict'), fs = require('node:fs'), vm = require('node:vm'), path = require('node:path');
const messages = [], posted = [], readers = [], listeners = {};
let onMessage, interval, pendingTick;
const video = { readyState: 4, videoWidth: 320, videoHeight: 180, currentTime: 12, paused: false,
  muted: false, volume: 1, currentSrc: 'https://cdn.example/video.mp4', mediaKeys: null,
  querySelector() { return null; }, getBoundingClientRect() { return { width: 320, height: 180 }; },
  setAttribute(k, v) { this[k] = v; }, removeAttribute(k) { delete this[k]; },
  play() { this.paused = false; return Promise.resolve(); }, pause() { this.paused = true; } };
class ProtectedBlob {
  constructor(bytes) { this.bytes = Uint8Array.from(bytes); this.size = bytes.length; }
  arrayBuffer() { throw new Error('Permission denied to access property constructor'); }
}
class SafeFileReader {
  readAsDataURL(blob) { readers.push(blob); queueMicrotask(() => {
    this.result = 'data:video/webm;codecs=vp9,opus;base64,' + btoa(String.fromCharCode(...blob.bytes)); this.onload();
  }); }
}
const api = { runtime: { onMessage: { addListener(f) { onMessage = f; } },
  async sendMessage(m) {
    messages.push(m);
    if (m.op === 'tick') return new Promise(resolve => pendingTick = resolve);
    return { ok: true, toggle: m.op === 'chunk' && m.seq === 0 };
  }
} };
const element = () => ({ style: {}, append() {}, remove() {} });
const window = { addEventListener(name, f) { listeners[name] = f; }, postMessage(m) { posted.push(m); } };
const context = vm.createContext({ window, document: { title: 'Video', documentElement: { append() {} },
  querySelectorAll() { return [video]; }, createElement: element }, location: { href: 'https://site.example/watch' },
  Blob: ProtectedBlob, FileReader: SafeFileReader, Uint8Array, btoa, console,
  setInterval(f) { interval = f; return 1; }, clearInterval() {},
  ...(process.argv.includes('--firefox') ? { browser: api } : { chrome: api }) });
vm.runInContext(fs.readFileSync(path.join(__dirname, '../app/src/main/assets/play-on-phone-extension/content.js'), 'utf8'), context);
const send = m => onMessage(m, {}, () => {});
const settle = () => new Promise(resolve => setImmediate(resolve));
(async () => {
  send({ op: 'begin', channel: 'channel', direct: false });
  send({ op: 'capturePrepare', id: 'old' });
  const staleTick = interval();
  send({ op: 'capturePrepare', id: 'new' });
  pendingTick({ ok: false }); await staleTick;
  assert.equal(video['data-phone-cast'], 'channel', 'Stale status restored a newer session');
  for (const bytes of [[1, 2, 3], [4, 5]]) {
    listeners.message({ source: window, data: { phoneCast: 'channel', type: 'chunk', blob: new ProtectedBlob(bytes) } });
  }
  await settle(); await settle();
  const chunks = messages.filter(m => m.op === 'chunk');
  assert.equal(readers.length, 2);
  assert.equal(chunks.length, 2);
  assert.deepEqual(chunks.map(m => [m.id, m.seq]), [['new', 0], ['new', 1]]);
  assert.equal(atob(chunks[0].data), '\x01\x02\x03');
  assert(!messages.some(m => m.op === 'stop'), 'Cross-realm chunk caused a stop');
  assert(posted.some(m => typeof m === 'string' && JSON.parse(m).action === 'toggle'), 'Control did not use the portable string bridge');
  console.log('PASS: protected-realm blobs, ordered bytes, JSON controls, and stale-status isolation');
})().catch(e => { console.error(e); process.exitCode = 1; });
