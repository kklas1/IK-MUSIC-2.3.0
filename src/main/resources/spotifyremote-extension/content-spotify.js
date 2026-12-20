// Spotify Web: after the mod opens a search page, press play on the first song found.
(() => {
  if (!location.pathname.startsWith('/search/') || !location.hash.includes('srauto')) return;
  let tries = 0;
  const t = setInterval(() => {
    tries++;
    const row = document.querySelector('[data-testid="tracklist-row"]');
    if (row) {
      clearInterval(t);
      const btn = row.querySelector('button[aria-label^="Play"], button[data-testid="play-button"]');
      if (btn) btn.click();
      else row.dispatchEvent(new MouseEvent('dblclick', { bubbles: true, cancelable: true, view: window }));
    } else if (tries > 40) {
      clearInterval(t);
    }
  }, 500);
})();
