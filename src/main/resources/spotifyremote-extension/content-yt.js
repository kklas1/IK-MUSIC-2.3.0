// YouTube / YouTube Music: report skippable ads, click "Skip" on request, start playback after the mod loads a song.
(() => {
  const SKIP = [
    '.ytp-skip-ad-button',
    '.ytp-ad-skip-button-modern',
    '.ytp-ad-skip-button',
    '.ytp-ad-skip-button-container button',
  ];
  const site = location.hostname === 'music.youtube.com' ? 'ytmusic' : 'youtube';
  const visible = (el) => !!el && el.offsetParent !== null && el.getBoundingClientRect().width > 0;
  const skipButton = () => {
    for (const s of SKIP) {
      const el = document.querySelector(s);
      if (visible(el)) return el;
    }
    return null;
  };
  const adPlaying = () => !!document.querySelector('.html5-video-player.ad-showing, #movie_player.ad-showing');

  function report() {
    try {
      chrome.runtime.sendMessage({ type: 'state', site, ad: adPlaying(), skip: !!skipButton() });
    } catch (e) {}
  }
  setInterval(report, 1000);
  report();

  chrome.runtime.onMessage.addListener((m) => {
    if (m && m.type === 'skip-ad') {
      const b = skipButton(); // only ever clicks a real, visible Skip button
      if (b) b.click();
    }
  });

  // the mod loaded a song in this tab: make sure it actually starts
  if (location.search.includes('srauto=1')) {
    let tries = 0;
    const t = setInterval(() => {
      tries++;
      const v = document.querySelector('video');
      if (v && v.readyState >= 2) {
        if (v.paused) v.play().catch(() => {});
        else clearInterval(t);
      }
      if (tries > 24) clearInterval(t);
    }, 500);
  }
})();
