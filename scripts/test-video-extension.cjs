const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const path = require('node:path');
const base = path.join(__dirname, '../app/src/main/assets/play-on-phone-extension');
const firefox = process.argv.includes('--firefox');
const manifest = JSON.parse(fs.readFileSync(path.join(base, 'manifest.json'), 'utf8'));
assert.deepEqual(manifest.background.scripts, ['media.js', 'capture.js', 'worker.js']);
assert.equal(manifest.background.service_worker, 'worker.js');
assert.equal(manifest.browser_specific_settings.gecko.strict_min_version, '140.0');
const data = {};
const sent = [], calls = [];
let messageListener;
const event = () => ({ addListener(f, filter, extra) {
  if (firefox) assert(!extra?.includes('extraHeaders'), 'Chromium-only option registered in Firefox');
} });
const context = vm.createContext({ URL, Date, Map, Set, Uint8Array, AbortSignal, crypto: require('node:crypto').webcrypto,
  atob, console, chrome: {
    storage: { session: { async get(k) { return { [k]: data[k] && structuredClone(data[k]) }; },
      async set(v) { Object.assign(data, structuredClone(v)); }, async remove(k) { delete data[k]; } } },
    webRequest: { onBeforeSendHeaders: event(), onHeadersReceived: event(), onErrorOccurred: event() },
    runtime: { onMessage: { addListener(f) { messageListener = f; } } },
    tabs: { async sendMessage(id, m) { sent.push(m); return { ok: true }; }, onRemoved: event(), onUpdated: event() },
    scripting: { async executeScript(s) { if (s.world === 'MAIN') return [{ result: 'video/webm;codecs=h264,opus' }]; return []; } }
  }, async fetch(url, options) {
    calls.push({ url, options });
    if (url.includes('/cast/status')) return { async json() { return { ok: true, state: context.testState }; } };
    if (url.includes('/video/open')) return { async json() { return { ok: true, id: 'capture-session' }; } };
    if (url.includes('/cast/open')) return { async json() { return { ok: false }; } };
    return { async json() { return { ok: true }; } };
  }
});
if (firefox) {
  context.browser = context.chrome; delete context.chrome;
  context.browser.runtime.getBrowserInfo = async () => ({ name: 'Firefox' });
  for (const name of manifest.background.scripts.slice(0, -1)) vm.runInContext(fs.readFileSync(path.join(base, name), 'utf8'), context);
} else {
  context.importScripts = (...names) => names.forEach(n => vm.runInContext(fs.readFileSync(path.join(base, n), 'utf8'), context));
}
vm.runInContext(fs.readFileSync(path.join(base, 'worker.js'), 'utf8'), context);
const media = context.CastMedia, now = Date.now();
const info = { frameId: 2, url: 'blob:site/id', pageUrl: 'https://site.example/watch', positionMs: 45000 };
const observed = [
  { frameId: 2, url: 'https://cdn.example/fragment.mp4', mime: 'video/mp4', at: now },
  { frameId: 1, url: 'https://ads.example/ad.m3u8', mime: 'application/x-mpegURL', at: now },
  { frameId: 2, url: 'https://cdn.example/old.m3u8', mime: 'application/x-mpegURL', at: now - 300001 },
  { frameId: 2, url: 'https://cdn.example/master.m3u8', mime: 'application/x-mpegURL', at: now, headers: { Cookie: 'private' } }
];
assert.deepEqual(Array.from(media.candidates(info, observed, now), s => s.url), ['https://cdn.example/master.m3u8']);
assert.equal(media.candidates({ ...info, url: 'https://cdn.example/movie.mp4' }, observed)[0].url, 'https://cdn.example/movie.mp4');
assert.equal(media.mime('file:///video.mp4'), '');
assert.equal(media.contexts(info, observed).find(x => x.origin === 'https://cdn.example').headers.Cookie, 'private');
const sender = { tab: { id: 7 }, frameId: 2 };
const message = (m, from = sender) => new Promise(resolve => messageListener(m, from, resolve));
const seed = () => data.cast = { tabId: 7, frameId: 2, id: 'original-session', helper: { base: 'http://127.0.0.1:8787', token: 'secret' },
  direct: true, ready: true, positionMs: 45000, sources: [], channel: 'random-channel', contexts: [], startedAt: now };
(async () => {
  seed();
  assert.equal((await message({ op: 'control', id: 'original-session', action: 'pause' }, { tab: { id: 8 }, frameId: 2 })).ok, false);
  assert.equal((await message({ op: 'control', id: 'stale-session', action: 'pause' })).ok, false);
  assert.equal((await message({ op: 'stop', id: 'stale-session' })).ok, false);
  assert.equal(data.cast.id, 'original-session');
  assert.equal(calls.length, 0, 'Rejected controls reached helper');
  context.testState = { id: 'original-session', ready: true, positionMs: 47000, error: true };
  const fallback = await message({ op: 'tick' });
  assert.equal(fallback.ok, true);
  assert.equal(data.cast.direct, false);
  assert.equal(data.cast.captureBaseMs, 47000);
  assert(sent.some(m => m.op === 'fallback' && m.positionMs === 47000));
  assert(sent.some(m => m.op === 'capturePrepare' && m.id === 'capture-session'));
  context.testState = { id: 'capture-session', ready: true, positionMs: 3000 };
  assert.equal((await message({ op: 'tick' })).state.positionMs, 50000);
  await message({ op: 'stop' });
  assert.equal(data.cast, undefined);
  assert(sent.some(m => m.op === 'restore' && m.positionMs === 50000));
  seed();
  context.testState = { ready: true, positionMs: 45000, error: true };
  data.cast.direct = false;
  data.cast.captureBaseMs = 0;
  assert.equal((await message({ op: 'tick' })).ok, false);
  assert.equal(data.cast, undefined, 'Failed capture kept a stale session');
  console.log(`PASS (${firefox ? 'Firefox event page' : 'Chromium service worker'}): manifest selection, frame isolation, credential context, stale control rejection, automatic fallback, position handback, capture failure cleanup`);
})().catch(e => { console.error(e); process.exitCode = 1; });
