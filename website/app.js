const GITHUB_OWNER = 'pedeniakhil2012';
const GITHUB_REPO = 'HikeMusic';
const API_BASE = `https://api.github.com/repos/${GITHUB_OWNER}/${GITHUB_REPO}`;

const themeToggle = document.getElementById('theme-toggle');
const savedTheme = localStorage.getItem('hikemusic_web_theme') || 'dark';
applyTheme(savedTheme);

function applyTheme(theme) {
  document.documentElement.setAttribute('data-theme', theme);
  localStorage.setItem('hikemusic_web_theme', theme);
  if (themeToggle) {
    themeToggle.textContent = theme === 'dark' ? 'Light' : 'Dark';
  }
}

if (themeToggle) {
  themeToggle.addEventListener('click', () => {
    const current = document.documentElement.getAttribute('data-theme') || 'dark';
    applyTheme(current === 'dark' ? 'light' : 'dark');
  });
}

function formatBytes(bytes) {
  if (!bytes || bytes <= 0) return '';
  const mb = bytes / (1024 * 1024);
  return `${mb.toFixed(1)} MB`;
}

async function loadGitHubData() {
  const navVersion = document.getElementById('nav-version');
  const cardTag = document.getElementById('card-tag-name');
  const releaseTitle = document.getElementById('release-title');
  const releaseDate = document.getElementById('release-date');
  const releaseNotes = document.getElementById('release-notes');
  const releaseStatus = document.getElementById('release-status');
  const starsChip = document.getElementById('stars-chip');

  const btnApk = document.getElementById('btn-download-apk');
  const btnWin = document.getElementById('btn-download-win');
  const cardApk = document.getElementById('card-apk-link');
  const cardWin = document.getElementById('card-win-link');
  const apkMeta = document.getElementById('apk-meta');
  const winMeta = document.getElementById('win-meta');

  try {
    const [repoRes, relRes] = await Promise.all([
      fetch(API_BASE),
      fetch(`${API_BASE}/releases/latest`),
    ]);

    if (repoRes.ok) {
      const repo = await repoRes.json();
      if (starsChip) {
        starsChip.textContent = `${repo.stargazers_count || 0} Stars · MIT License`;
      }
    }

    if (relRes.ok) {
      const release = await relRes.json();
      const tag = release.tag_name || 'Latest';
      if (navVersion) navVersion.textContent = tag;
      if (cardTag) cardTag.textContent = tag;
      if (releaseTitle) releaseTitle.textContent = release.name || `HikeMusic ${tag}`;
      if (releaseDate && release.published_at) {
        releaseDate.textContent = `Published ${new Date(release.published_at).toLocaleDateString()} · Direct GitHub Download`;
      }
      if (releaseStatus) {
        releaseStatus.textContent = `Latest Build ${tag} Ready`;
      }
      if (releaseNotes && release.body) {
        releaseNotes.textContent = release.body;
      }

      const assets = Array.isArray(release.assets) ? release.assets : [];
      const apkAsset = assets.find((a) => a.name.toLowerCase().endsWith('.apk'));
      const winAsset = assets.find(
        (a) => a.name.toLowerCase().includes('windows') && a.name.toLowerCase().endsWith('.zip')
      );

      if (apkAsset) {
        const sizeStr = formatBytes(apkAsset.size);
        if (btnApk) btnApk.href = apkAsset.browser_download_url;
        if (cardApk) cardApk.href = apkAsset.browser_download_url;
        if (apkMeta) apkMeta.textContent = `${tag}${sizeStr ? ` · ${sizeStr}` : ''}`;
      }

      if (winAsset) {
        const sizeStr = formatBytes(winAsset.size);
        if (btnWin) btnWin.href = winAsset.browser_download_url;
        if (cardWin) cardWin.href = winAsset.browser_download_url;
        if (winMeta) winMeta.textContent = `${tag}${sizeStr ? ` · ${sizeStr}` : ''}`;
      }
    } else {
      if (cardTag) cardTag.textContent = 'No Release Yet';
      if (releaseDate) {
        releaseDate.textContent = 'Run the GitHub Actions release workflow to publish APK & Windows ZIP.';
      }
    }
  } catch {
    if (cardTag) cardTag.textContent = 'GitHub';
  }
}

loadGitHubData();
