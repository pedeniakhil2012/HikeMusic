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

function escapeHtml(str) {
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function findApkAsset(release) {
  const assets = Array.isArray(release?.assets) ? release.assets : [];
  return assets.find((a) => a.name.toLowerCase().endsWith('.apk')) || null;
}

function findWinAsset(release) {
  const assets = Array.isArray(release?.assets) ? release.assets : [];
  return (
    assets.find(
      (a) => a.name.toLowerCase().includes('windows') && a.name.toLowerCase().endsWith('.zip')
    ) ||
    assets.find((a) => a.name.toLowerCase().endsWith('.zip')) ||
    null
  );
}

async function loadGitHubData() {
  const navVersion = document.getElementById('nav-version');
  const cardTag = document.getElementById('card-tag-name');
  const releaseTitle = document.getElementById('release-title');
  const releaseDate = document.getElementById('release-date');
  const releaseNotes = document.getElementById('release-notes');
  const releaseHistory = document.getElementById('release-history');
  const releaseStatus = document.getElementById('release-status');
  const starsChip = document.getElementById('stars-chip');

  const btnApk = document.getElementById('btn-download-apk');
  const btnWin = document.getElementById('btn-download-win');
  const cardApk = document.getElementById('card-apk-link');
  const cardWin = document.getElementById('card-win-link');
  const apkMeta = document.getElementById('apk-meta');
  const winMeta = document.getElementById('win-meta');
  const cardApkDesc = document.getElementById('card-apk-desc');
  const cardWinDesc = document.getElementById('card-win-desc');

  try {
    const [repoRes, relRes] = await Promise.all([
      fetch(API_BASE, { cache: 'no-store' }),
      fetch(`${API_BASE}/releases?per_page=10`, { cache: 'no-store' }),
    ]);

    if (repoRes.ok) {
      const repo = await repoRes.json();
      if (starsChip) {
        const updated = repo.pushed_at ? ` · Updated ${new Date(repo.pushed_at).toLocaleDateString()}` : '';
        starsChip.textContent = `${repo.stargazers_count || 0} Stars · ${repo.forks_count || 0} Forks${updated}`;
      }
    }

    if (relRes.ok) {
      const rawList = await relRes.json();
      const releases = (Array.isArray(rawList) ? rawList : [])
        .filter((r) => !r.draft)
        .sort(
          (a, b) =>
            new Date(b.published_at || b.created_at || 0) -
            new Date(a.published_at || a.created_at || 0)
        );

      const latest = releases[0] || null;
      const latestApkRelease = releases.find((r) => findApkAsset(r)) || latest;
      const latestWinRelease = releases.find((r) => findWinAsset(r)) || latest;

      if (latest) {
        const tag = latest.tag_name || 'Latest';
        const totalDownloads = releases.reduce(
          (sum, rel) =>
            sum +
            (Array.isArray(rel.assets)
              ? rel.assets.reduce((aSum, a) => aSum + (a.download_count || 0), 0)
              : 0),
          0
        );

        if (navVersion) navVersion.textContent = tag;
        if (cardTag) cardTag.textContent = tag;
        if (releaseTitle) releaseTitle.textContent = latest.name || `HikeMusic ${tag}`;
        if (releaseDate && latest.published_at) {
          releaseDate.textContent = `Published ${new Date(latest.published_at).toLocaleString()} · ${totalDownloads} total downloads`;
        }
        if (releaseStatus) {
          releaseStatus.textContent = `Latest Build ${tag} Live · ${totalDownloads} downloads`;
        }
        if (releaseNotes) {
          releaseNotes.textContent = latest.body || `HikeMusic ${tag} release assets ready for direct download.`;
        }
      }

      const apkAsset = findApkAsset(latestApkRelease);
      if (apkAsset) {
        const apkTag = latestApkRelease.tag_name || 'Latest';
        const sizeStr = formatBytes(apkAsset.size);
        const dlText = `${apkAsset.download_count || 0} downloads`;
        if (btnApk) btnApk.href = apkAsset.browser_download_url;
        if (cardApk) cardApk.href = apkAsset.browser_download_url;
        if (apkMeta) apkMeta.textContent = `${apkTag}${sizeStr ? ` · ${sizeStr}` : ''} · ${dlText}`;
        if (cardApkDesc) cardApkDesc.textContent = `${apkAsset.name} · ${sizeStr} · ${dlText}`;
      }

      const winAsset = findWinAsset(latestWinRelease);
      if (winAsset) {
        const winTag = latestWinRelease.tag_name || 'Latest';
        const sizeStr = formatBytes(winAsset.size);
        const dlText = `${winAsset.download_count || 0} downloads`;
        if (btnWin) btnWin.href = winAsset.browser_download_url;
        if (cardWin) cardWin.href = winAsset.browser_download_url;
        if (winMeta) winMeta.textContent = `${winTag}${sizeStr ? ` · ${sizeStr}` : ''} · ${dlText}`;
        if (cardWinDesc) cardWinDesc.textContent = `${winAsset.name} · ${sizeStr} · ${dlText}`;
      }

      if (releaseHistory) {
        if (releases.length > 0) {
          releaseHistory.innerHTML = releases
            .slice(0, 5)
            .map((rel) => {
              const rTag = escapeHtml(rel.tag_name || '');
              const rDate = rel.published_at ? new Date(rel.published_at).toLocaleDateString() : '';
              const rApk = findApkAsset(rel);
              const rWin = findWinAsset(rel);
              return `
                <div class="release-history-item">
                  <div>
                    <strong>${escapeHtml(rel.name || rTag)}</strong>
                    <span class="muted"> · ${escapeHtml(rDate)}</span>
                  </div>
                  <div class="release-history-actions">
                    ${rApk ? `<a class="mini-dl" href="${escapeHtml(rApk.browser_download_url)}" download>APK (${rApk.download_count || 0})</a>` : ''}
                    ${rWin ? `<a class="mini-dl" href="${escapeHtml(rWin.browser_download_url)}" download>Windows ZIP (${rWin.download_count || 0})</a>` : ''}
                  </div>
                </div>
              `;
            })
            .join('');
        } else {
          releaseHistory.innerHTML = '';
        }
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
