// Runs before the page is drawn, so a dark page never flashes white. A file of its own, because the
// Content Security Policy blocks inline scripts.
;(() => {
  let saved = null
  try {
    saved = localStorage.getItem('theme')
  } catch {
    // Storage is blocked. The device setting still works.
  }
  const dark = saved ? saved === 'dark' : window.matchMedia('(prefers-color-scheme: dark)').matches
  document.documentElement.dataset.theme = dark ? 'dark' : 'light'
})()
