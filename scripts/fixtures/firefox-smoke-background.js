// Appended only to a generated test package, never shipped with the extension.
(async () => {
  const delay = ms => new Promise(resolve => setTimeout(resolve, ms));
  const assert = (ok, message) => { if (!ok) throw new Error(message); };
  let tab, phase = 'handshake';
  const transport = [];
  extensionApi.runtime.onMessage.addListener((m, sender) => {
    const item = { op: m.op, id: m.id, reason: m.reason, tabId: sender.tab?.id, frameId: sender.frameId };
    transport.push(item);
    store.get('cast').then(x => { if (x.cast) item.session = { id: x.cast.id, tabId: x.cast.tabId, frameId: x.cast.frameId, direct: x.cast.direct }; });
    if (transport.length > 20) transport.shift();
  });
  try {
    const response = await fetch(fixtureBase + '/blazeit/cast/config', {
      method: 'POST', headers: { 'Content-Type': 'application/json' }, body: '{}'
    });
    const config = await response.json();
    assert(config.ok, 'Firefox extension Origin handshake was rejected');
    // Exercise the production functions against a mock paired phone/helper, on a free port.
    helper = async () => ({ base: fixtureBase, token: config.token });
    tab = await extensionApi.tabs.create({ url: fixtureBase + '/video.html' });
    let info;
    for (let i = 0; i < 60; i++) {
      await delay(250);
      await extensionApi.scripting.executeScript({ target: { tabId: tab.id }, files: ['content.js'] });
      const result = await extensionApi.scripting.executeScript({ target: { tabId: tab.id }, func: () => globalThis.__phoneCast.describe() });
      info = result[0]?.result;
      if (info) break;
    }
    assert(info?.url.endsWith('/clip.webm'), 'Content script did not discover the real video');
    phase = 'original handoff';
    const original = await serial(() => start(tab.id, false));
    assert(original.ok && original.mode.startsWith('Original stream'), 'Native-stream handoff failed');
    await delay(1200);
    await serial(stop);
    const restored = await extensionApi.scripting.executeScript({ target: { tabId: tab.id }, func: () => ({ paused: document.querySelector('video').paused, time: document.querySelector('video').currentTime }) });
    assert(!restored[0].result.paused, 'Return-to-laptop did not resume the video');
    phase = 'capture startup';
    // The restored seek is asynchronous, especially in Firefox.
    for (let i = 0; i < 20; i++) {
      const result = await extensionApi.scripting.executeScript({ target: { tabId: tab.id }, func: () => globalThis.__phoneCast.describe() });
      if (result[0]?.result) break;
      await delay(100);
    }
    const capture = await serial(() => start(tab.id, true));
    assert(capture.ok && capture.mode.includes('capture'), 'MAIN-world capture startup failed');
    let counters;
    for (let i = 0; i < 32; i++) {
      await delay(250); counters = await (await fetch(fixtureBase + '/counters')).json();
      if (counters.chunks >= 3) break;
    }
    if (counters.chunks < 3) {
      const diagnostics = await extensionApi.scripting.executeScript({ target: { tabId: tab.id }, world: 'MAIN',
        func: () => ({ messages: window.captureDiagnostics, paused: document.querySelector('video').paused,
          readyState: document.querySelector('video').readyState, text: document.body.innerText }) });
      throw new Error('Recorder bridge failure: ' + JSON.stringify({ page: diagnostics[0]?.result, transport,
        session: (await store.get('cast')).cast }));
    }
    assert(counters.bytes > 0, 'Recorder sent empty chunks');
    await fetch(fixtureBase + '/phone-toggle', { method: 'POST' });
    let paused = false;
    for (let i = 0; i < 16; i++) {
      await delay(250);
      const result = await extensionApi.scripting.executeScript({ target: { tabId: tab.id }, func: () => document.querySelector('video').paused });
      if (result[0].result) { paused = true; break; }
    }
    assert(paused, 'Phone pause did not cross the JSON command bridge');
    await serial(stop);
    await fetch(fixtureBase + '/result', { method: 'POST', body: JSON.stringify({ ok: true, chunks: counters.chunks, bytes: counters.bytes }) });
  } catch (e) {
    await fetch(fixtureBase + '/result', { method: 'POST', body: JSON.stringify({ ok: false, phase, message: e.message, stack: e.stack }) });
  } finally { if (tab) await extensionApi.tabs.remove(tab.id); }
})();
