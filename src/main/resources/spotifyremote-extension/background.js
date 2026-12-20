// Spotify Remote Bridge - talks to the Minecraft mod on 127.0.0.1:9334
const BASE = 'http://127.0.0.1:9334';
const YTM = ['https://music.youtube.com/*'];
const YT = ['https://www.youtube.com/*'];
const SP = ['https://open.spotify.com/*'];

let running = false;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

async function presence() {
  const has = async (p) => ((await chrome.tabs.query({ url: p })).length > 0 ? 1 : 0);
  return 'ytm=' + (await has(YTM)) + '&yt=' + (await has(YT)) + '&sp=' + (await has(SP));
}

function post(path, obj) {
  return fetch(BASE + path, {
    method: 'POST',
    headers: { 'Content-Type': 'text/plain' },
    body: JSON.stringify(obj),
  }).catch(() => {});
}

function pick(tabs) {
  return tabs.find((t) => t.audible) || tabs[0];
}

async function handle(c) {
  if (c.type === 'play-ytm') {
    const tabs = await chrome.tabs.query({ url: YTM });
    if (tabs.length) await chrome.tabs.update(pick(tabs).id, { url: c.url }); // no focus change
    else await post('/fail', c);
  } else if (c.type === 'spotify-search') {
    const tabs = await chrome.tabs.query({ url: SP });
    if (tabs.length) await chrome.tabs.update(pick(tabs).id, { url: c.url });
    else await post('/fail', c);
  } else if (c.type === 'skip-ad') {
    const tabs = await chrome.tabs.query({ url: YTM.concat(YT) });
    for (const t of tabs) chrome.tabs.sendMessage(t.id, { type: 'skip-ad' }).catch(() => {});
  }
}

async function loop() {
  if (running) return;
  running = true;
  while (true) {
    try {
      const r = await fetch(BASE + '/cmd?wait=20000&' + (await presence()));
      if (r.status === 200) handle(await r.json()).catch(() => {});
    } catch (e) {
      await sleep(5000); // the game is not running
    }
  }
}

chrome.runtime.onMessage.addListener((m, sender) => {
  if (m && m.type === 'state' && sender.tab) {
    post('/state', { site: m.site, tab: sender.tab.id, ad: !!m.ad, skip: !!m.skip });
  }
});

chrome.runtime.onInstalled.addListener(loop);
chrome.runtime.onStartup.addListener(loop);
chrome.alarms.create('spotifyremote-keepalive', { periodInMinutes: 0.5 });
chrome.alarms.onAlarm.addListener(loop);
loop();
