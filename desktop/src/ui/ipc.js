const electron =
  typeof window !== 'undefined' && typeof window.require === 'function'
    ? window.require('electron')
    : null;

const ipcRenderer = electron ? electron.ipcRenderer : null;

export function minimizeWindow() {
  ipcRenderer?.send('window-minimize');
}

export function maximizeWindow() {
  ipcRenderer?.send('window-maximize');
}

export function closeWindow() {
  ipcRenderer?.send('window-close');
}

export function onWindowMaximizedChange(cb) {
  if (!ipcRenderer) return () => {};
  const listener = (_event, isMax) => cb(Boolean(isMax));
  ipcRenderer.on('window-maximized-state', listener);
  return () => ipcRenderer.removeListener('window-maximized-state', listener);
}

export async function getCuratedTracks() {
  if (!ipcRenderer) return [];
  return (await ipcRenderer.invoke('get-curated')) || [];
}

export async function searchYouTube(query) {
  if (!ipcRenderer) return [];
  return (await ipcRenderer.invoke('search-youtube', query)) || [];
}

export async function resolveStreamUrl(videoId, qualityTier) {
  if (!ipcRenderer) return null;
  return await ipcRenderer.invoke('resolve-stream', { videoId, qualityTier });
}

export async function fetchLyrics(title, artist, durationSeconds) {
  if (!ipcRenderer) return null;
  return await ipcRenderer.invoke('fetch-lyrics', { title, artist, durationSeconds });
}
