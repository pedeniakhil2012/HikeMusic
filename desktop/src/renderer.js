// HikeMusic Desktop — LastWave Mobile Architecture Renderer
const { ipcRenderer } = require('electron');

// App State
let currentTrack = null;
let playbackQueue = [];
let queueIndex = -1;
let isPlaying = false;
let isShuffle = false;
let repeatMode = 1; // 0: off, 1: all, 2: one
let currentQuality = localStorage.getItem('hike_desktop_quality') || 'MAX_QUALITY';
let likedTracks = JSON.parse(localStorage.getItem('hike_liked_tracks') || '[]');
let stats = JSON.parse(localStorage.getItem('hike_user_stats') || '{"songsPlayed":0,"minutesListened":0}');
let currentTheme = localStorage.getItem('hike_theme') || 'light';

// DOM Elements
const audio = document.getElementById('native-audio');
const greetingEmoji = document.getElementById('greeting-emoji');
const greetingText = document.getElementById('greeting-text');

// Screens
const screenHome = document.getElementById('screen-home');
const screenSearch = document.getElementById('screen-search');
const screenStats = document.getElementById('screen-stats');
const screenVault = document.getElementById('screen-vault');
const screenSettings = document.getElementById('screen-settings');

// Feeds
const horizontalFeatured = document.getElementById('horizontal-featured-tracks');
const verticalCurated = document.getElementById('vertical-curated-list');
const searchTracksList = document.getElementById('search-tracks-list');
const vaultTracksList = document.getElementById('vault-tracks-list');
const vaultLikedCount = document.getElementById('vault-liked-count');
const btnVaultPlayAll = document.getElementById('btn-vault-play-all');
const phoneSearchInput = document.getElementById('phone-search-input');

// Mini Player Elements
const miniPlayerBar = document.getElementById('mini-player-bar');
const mpArt = document.getElementById('mp-art');
const mpTitle = document.getElementById('mp-title');
const mpArtist = document.getElementById('mp-artist');
const mpCodec = document.getElementById('mp-codec');
const mpLikeBtn = document.getElementById('mp-like-btn');
const mpPlayBtn = document.getElementById('mp-play-btn');
const mpPlayIcon = document.getElementById('mp-play-icon');
const mpNextBtn = document.getElementById('mp-next-btn');
const mpProgressFill = document.getElementById('mp-progress-fill');

// Now Playing Overlay Elements
const npOverlay = document.getElementById('nowplaying-overlay');
const npBtnCollapse = document.getElementById('np-btn-collapse');
const npArtwork = document.getElementById('np-artwork');
const npTitle = document.getElementById('np-title');
const npArtist = document.getElementById('np-artist');
const npAlbumText = document.getElementById('np-album-text');
const npTierBadge = document.getElementById('np-tier-badge');
const npLikeBtn = document.getElementById('np-like-btn');
const npScrubber = document.getElementById('np-scrubber');
const npTimeElapsed = document.getElementById('np-time-elapsed');
const npTimeTotal = document.getElementById('np-time-total');
const npBtnShuffle = document.getElementById('np-btn-shuffle');
const npBtnPrev = document.getElementById('np-btn-prev');
const npBtnPlay = document.getElementById('np-btn-play');
const npPlayIconGiant = document.getElementById('np-play-icon-giant');
const npBtnNext = document.getElementById('np-btn-next');
const npBtnRepeat = document.getElementById('np-btn-repeat');
const npActionQuality = document.getElementById('np-action-quality');
const npActionLyrics = document.getElementById('np-action-lyrics');
const npActionArtist = document.getElementById('np-action-artist');

// Sheets
const sheetQuality = document.getElementById('sheet-quality-backdrop');
const closeQualitySheet = document.getElementById('close-quality-sheet');
const sheetArtist = document.getElementById('sheet-artist-backdrop');
const closeArtistSheet = document.getElementById('close-artist-sheet');
const artistSheetTitle = document.getElementById('artist-sheet-title');
const artistSheetSubtitle = document.getElementById('artist-sheet-subtitle');
const artistSheetTracksList = document.getElementById('artist-sheet-tracks-list');
const btnArtistPlayAll = document.getElementById('btn-artist-play-all');
const sheetLyrics = document.getElementById('sheet-lyrics-backdrop');
const closeLyricsSheet = document.getElementById('close-lyrics-sheet');
const lyricsSheetTrack = document.getElementById('lyrics-sheet-track');
const lyricsContentArea = document.getElementById('lyrics-content-area');

// Settings Elements
const themeSwitchCheckbox = document.getElementById('theme-switch-checkbox');
const settingsOpenQualityBtn = document.getElementById('settings-open-quality-btn');
const settingsTierBadge = document.getElementById('settings-tier-badge');

// Window Controls
document.getElementById('btn-minimize').addEventListener('click', () => ipcRenderer.send('window-minimize'));
document.getElementById('btn-maximize').addEventListener('click', () => ipcRenderer.send('window-maximize'));
document.getElementById('btn-close').addEventListener('click', () => ipcRenderer.send('window-close'));

ipcRenderer.on('window-maximized-state', (_event, isMax) => {
    document.getElementById('btn-maximize').innerHTML = isMax ? '&#x2750;' : '&#x25A2;';
});

// Setup Dynamic Greeting (Matching HomeScreen.kt lines 279-290)
function updateGreeting() {
    const hour = new Date().getHours();
    let greeting = "Good Evening, Akhil";
    let emoji = "🌇";
    if (hour >= 5 && hour < 12) {
        greeting = "Good Morning, Akhil";
        emoji = "☀️";
    } else if (hour >= 12 && hour < 17) {
        greeting = "Good Afternoon, Akhil";
        emoji = "⛅";
    } else if (hour >= 22 || hour < 5) {
        greeting = "Late Night Chill, Akhil";
        emoji = "🌙";
    }
    greetingEmoji.textContent = emoji;
    greetingText.textContent = greeting;
}

// Bottom Dock Navigation
document.querySelectorAll('.dock-item').forEach(item => {
    item.addEventListener('click', () => {
        document.querySelectorAll('.dock-item').forEach(i => i.classList.remove('active'));
        item.classList.add('active');

        const screen = item.getAttribute('data-screen');
        ['home', 'search', 'stats', 'vault', 'settings'].forEach(s => {
            const el = document.getElementById(`screen-${s}`);
            if (el) el.style.display = (s === screen) ? 'block' : 'none';
        });

        if (screen === 'vault') renderVault();
        if (screen === 'stats') renderStats();
    });
});

document.getElementById('btn-header-search').addEventListener('click', () => {
    document.querySelectorAll('.dock-item').forEach(i => i.classList.remove('active'));
    document.querySelector('.dock-item[data-screen="search"]').classList.add('active');
    ['home', 'search', 'stats', 'vault', 'settings'].forEach(s => {
        const el = document.getElementById(`screen-${s}`);
        if (el) el.style.display = (s === 'search') ? 'block' : 'none';
    });
    phoneSearchInput.focus();
});

// Theme Management
function applyTheme(theme) {
    currentTheme = theme;
    document.documentElement.setAttribute('data-theme', theme);
    localStorage.setItem('hike_theme', theme);
    if (themeSwitchCheckbox) themeSwitchCheckbox.checked = (theme === 'dark');
}

if (themeSwitchCheckbox) {
    themeSwitchCheckbox.addEventListener('change', () => {
        applyTheme(themeSwitchCheckbox.checked ? 'dark' : 'light');
    });
}

// Load Initial Feeds
async function loadHomeFeeds() {
    try {
        const tracks = await ipcRenderer.invoke('get-curated');
        renderHorizontalFeatured(tracks.slice(0, 6));
        renderVerticalList(tracks, verticalCurated);
        if (playbackQueue.length === 0) {
            playbackQueue = [...tracks];
        }
    } catch (e) {
        console.error('Failed to load initial feeds:', e);
    }
}

// Render Horizontal Featured Cards
function renderHorizontalFeatured(tracks) {
    horizontalFeatured.innerHTML = '';
    tracks.forEach((track, idx) => {
        const card = document.createElement('div');
        card.className = 'featured-card';
        card.innerHTML = `
            <div class="featured-art-wrap">
                <img src="${track.artworkUrl || '../assets/icon.png'}" class="featured-art" alt="${track.title}" onerror="this.src='../assets/icon.png'">
                <div class="featured-play-badge">
                    <svg viewBox="0 0 24 24"><path d="M8 5v14l11-7z"/></svg>
                </div>
            </div>
            <div class="featured-title" title="${track.title}">${track.title}</div>
            <div class="featured-artist" title="${track.artist}">${track.artist}</div>
        `;
        card.addEventListener('click', () => playTrack(track, tracks, idx));
        horizontalFeatured.appendChild(card);
    });
}

// Render Vertical Track Rows (Matching TrackListItem.kt)
function renderVerticalList(tracks, container) {
    container.innerHTML = '';
    tracks.forEach((track, idx) => {
        const row = document.createElement('div');
        row.className = 'track-row';
        const isLiked = isTrackLiked(track.id);

        row.innerHTML = `
            <img src="${track.artworkUrl || '../assets/icon.png'}" class="track-row-art" alt="${track.title}" onerror="this.src='../assets/icon.png'">
            <div class="track-row-info">
                <div class="track-row-title-line">
                    <span class="track-row-title" title="${track.title}">${track.title}</span>
                    <span class="codec-pill">${track.audioFormat?.includes('AAC') ? 'AAC' : 'OPUS'}</span>
                </div>
                <div class="track-row-artist" title="${track.artist}">${track.artist}</div>
            </div>
            <div class="track-row-actions">
                <button class="icon-btn-subtle row-like-btn ${isLiked ? 'liked' : ''}" title="Like">
                    <svg viewBox="0 0 24 24" style="${isLiked ? 'fill: #FF3B30;' : ''}"><path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z"/></svg>
                </button>
            </div>
        `;

        row.addEventListener('click', () => playTrack(track, tracks, idx));

        const likeBtn = row.querySelector('.row-like-btn');
        likeBtn.addEventListener('click', (e) => {
            e.stopPropagation();
            toggleLikeTrack(track);
            renderVerticalList(tracks, container);
        });

        container.appendChild(row);
    });
}

// Play Audio Track
async function playTrack(track, queue = null, index = -1) {
    if (!track) return;
    currentTrack = track;
    if (queue) {
        playbackQueue = [...queue];
        queueIndex = (index >= 0) ? index : queue.findIndex(t => t.id === track.id);
    }

    // Sync Mini Player UI
    mpArt.src = track.artworkUrl || '../assets/icon.png';
    mpTitle.textContent = track.title;
    mpArtist.textContent = track.artist;
    mpCodec.textContent = '...';
    mpPlayIcon.innerHTML = '<path d="M8 5v14l11-7z"/>';

    // Sync NowPlaying Overlay UI
    npArtwork.src = track.artworkUrl || '../assets/icon.png';
    npTitle.textContent = track.title;
    npArtist.textContent = track.artist;
    npAlbumText.textContent = (track.album || 'HIKE MUSIC').toUpperCase();
    npTierBadge.textContent = getBadgeForTier(currentQuality);
    updateLikeButtons();

    try {
        const streamData = await ipcRenderer.invoke('resolve-stream', {
            videoId: track.id,
            qualityTier: currentQuality
        });

        if (streamData && streamData.url) {
            audio.src = streamData.url;
            audio.play();
            isPlaying = true;
            mpPlayIcon.innerHTML = '<path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/>';
            npPlayIconGiant.innerHTML = '<path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/>';
            mpCodec.textContent = streamData.audioFormat?.includes('AAC') ? 'AAC' : 'OPUS';
            npTierBadge.textContent = streamData.audioFormat || getBadgeForTier(currentQuality);

            // Record User Stats
            stats.songsPlayed = (stats.songsPlayed || 0) + 1;
            localStorage.setItem('hike_user_stats', JSON.stringify(stats));
        } else {
            mpCodec.textContent = 'ERR';
        }
    } catch (e) {
        console.error('Playback error:', e);
    }
}

function getBadgeForTier(tier) {
    switch (tier) {
        case 'DATA_SAVER': return '48k ECO';
        case 'STANDARD_QUALITY': return '70k OPUS';
        case 'HIGH_QUALITY': return '128k AAC';
        default: return '160k OPUS HQ';
    }
}

// Next & Previous Track
function playNext() {
    if (playbackQueue.length === 0) return;
    if (repeatMode === 2) {
        audio.currentTime = 0;
        audio.play();
        return;
    }
    if (isShuffle) {
        queueIndex = Math.floor(Math.random() * playbackQueue.length);
    } else {
        queueIndex = (queueIndex + 1) % playbackQueue.length;
    }
    playTrack(playbackQueue[queueIndex]);
}

function playPrevious() {
    if (playbackQueue.length === 0) return;
    if (audio.currentTime > 4) {
        audio.currentTime = 0;
        return;
    }
    queueIndex = (queueIndex - 1 + playbackQueue.length) % playbackQueue.length;
    playTrack(playbackQueue[queueIndex]);
}

// Audio Engine Listeners
audio.addEventListener('play', () => {
    isPlaying = true;
    mpPlayIcon.innerHTML = '<path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/>';
    npPlayIconGiant.innerHTML = '<path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/>';
});

audio.addEventListener('pause', () => {
    isPlaying = false;
    mpPlayIcon.innerHTML = '<path d="M8 5v14l11-7z"/>';
    npPlayIconGiant.innerHTML = '<path d="M8 5v14l11-7z"/>';
});

audio.addEventListener('ended', () => {
    playNext(); // Continuous Autoplay on track completion!
});

audio.addEventListener('timeupdate', () => {
    if (!isNaN(audio.duration) && audio.duration > 0) {
        const progress = (audio.currentTime / audio.duration) * 100;
        mpProgressFill.style.width = `${progress}%`;
        npScrubber.value = progress;
        npTimeElapsed.textContent = formatTime(audio.currentTime);
        npTimeTotal.textContent = formatTime(audio.duration);

        if (Math.floor(audio.currentTime) % 60 === 0 && Math.floor(audio.currentTime) > 0) {
            stats.minutesListened = (stats.minutesListened || 0) + (1 / 60);
            localStorage.setItem('hike_user_stats', JSON.stringify(stats));
        }
    }
});

function formatTime(secs) {
    const s = Math.floor(secs || 0);
    const m = Math.floor(s / 60);
    const rem = s % 60;
    return `${m}:${rem < 10 ? '0' : ''}${rem}`;
}

// Play / Pause Toggle
function togglePlayPause() {
    if (!currentTrack && playbackQueue.length > 0) {
        playTrack(playbackQueue[0]);
        return;
    }
    if (audio.paused) audio.play();
    else audio.pause();
}

mpPlayBtn.addEventListener('click', (e) => {
    e.stopPropagation();
    togglePlayPause();
});

npBtnPlay.addEventListener('click', togglePlayPause);
mpNextBtn.addEventListener('click', (e) => {
    e.stopPropagation();
    playNext();
});
npBtnNext.addEventListener('click', playNext);
npBtnPrev.addEventListener('click', playPrevious);

// Scrubber seek
npScrubber.addEventListener('input', () => {
    if (!isNaN(audio.duration)) {
        audio.currentTime = (npScrubber.value / 100) * audio.duration;
    }
});

// Expand & Collapse NowPlaying Overlay
miniPlayerBar.addEventListener('click', () => {
    npOverlay.classList.add('expanded');
});

npBtnCollapse.addEventListener('click', () => {
    npOverlay.classList.remove('expanded');
});

// Shuffle & Repeat Controls
npBtnShuffle.addEventListener('click', () => {
    isShuffle = !isShuffle;
    npBtnShuffle.classList.toggle('active', isShuffle);
});

npBtnRepeat.addEventListener('click', () => {
    repeatMode = (repeatMode + 1) % 3;
    npBtnRepeat.classList.toggle('active', repeatMode > 0);
});

// Liked Songs
function isTrackLiked(id) {
    return likedTracks.some(t => t.id === id);
}

function toggleLikeTrack(track) {
    if (!track) return;
    const idx = likedTracks.findIndex(t => t.id === track.id);
    if (idx >= 0) {
        likedTracks.splice(idx, 1);
    } else {
        likedTracks.push(track);
    }
    localStorage.setItem('hike_liked_tracks', JSON.stringify(likedTracks));
    updateLikeButtons();
}

function updateLikeButtons() {
    if (!currentTrack) return;
    const liked = isTrackLiked(currentTrack.id);
    mpLikeBtn.classList.toggle('liked', liked);
    npLikeBtn.classList.toggle('liked', liked);
}

mpLikeBtn.addEventListener('click', (e) => {
    e.stopPropagation();
    toggleLikeTrack(currentTrack);
});

npLikeBtn.addEventListener('click', () => {
    toggleLikeTrack(currentTrack);
});

function renderVault() {
    vaultLikedCount.textContent = `(${likedTracks.length})`;
    renderVerticalList(likedTracks, vaultTracksList);
}

btnVaultPlayAll.addEventListener('click', () => {
    if (likedTracks.length > 0) {
        playTrack(likedTracks[0], likedTracks, 0);
    }
});

// Quick Search Tags (Matching HomeScreen.kt)
document.querySelectorAll('.quick-tag-pill').forEach(pill => {
    pill.addEventListener('click', async () => {
        document.querySelectorAll('.quick-tag-pill').forEach(p => p.classList.remove('active'));
        pill.classList.add('active');

        const tag = pill.getAttribute('data-tag');
        const cleanQuery = tag.replace(/^[^\w\s]+/, '').trim();
        const results = await ipcRenderer.invoke('search-music', cleanQuery);
        renderVerticalList(results, verticalCurated);
    });
});

// Taste Filter Chips
document.querySelectorAll('.taste-chip').forEach(chip => {
    chip.addEventListener('click', async () => {
        document.querySelectorAll('.taste-chip').forEach(c => c.classList.remove('active'));
        chip.classList.add('active');

        const taste = chip.getAttribute('data-taste');
        if (taste === 'For You') {
            loadHomeFeeds();
        } else {
            const results = await ipcRenderer.invoke('search-music', `${taste} Hits`);
            renderVerticalList(results, verticalCurated);
        }
    });
});

// Phone Search Input
let phoneSearchTimeout = null;
phoneSearchInput.addEventListener('input', () => {
    clearTimeout(phoneSearchTimeout);
    const q = phoneSearchInput.value.trim();
    if (!q) return;

    phoneSearchTimeout = setTimeout(async () => {
        const results = await ipcRenderer.invoke('search-music', q);
        renderVerticalList(results, searchTracksList);
    }, 350);
});

// Quality Sheet & Dynamic Hot-Switching (Matching AudioQualityBottomSheet.kt)
function openQualitySheet() {
    document.querySelectorAll('.tier-option-card').forEach(c => {
        c.classList.toggle('selected', c.getAttribute('data-tier') === currentQuality);
    });
    sheetQuality.classList.add('active');
}

npTierBadge.addEventListener('click', openQualitySheet);
npActionQuality.addEventListener('click', openQualitySheet);
if (settingsOpenQualityBtn) settingsOpenQualityBtn.addEventListener('click', openQualitySheet);

closeQualitySheet.addEventListener('click', () => {
    sheetQuality.classList.remove('active');
});

document.querySelectorAll('.tier-option-card').forEach(card => {
    card.addEventListener('click', async () => {
        const tier = card.getAttribute('data-tier');
        if (tier === currentQuality) {
            sheetQuality.classList.remove('active');
            return;
        }

        currentQuality = tier;
        localStorage.setItem('hike_desktop_quality', tier);
        sheetQuality.classList.remove('active');

        const badge = getBadgeForTier(tier);
        npTierBadge.textContent = badge;
        if (settingsTierBadge) settingsTierBadge.textContent = badge;

        // Dynamic Hot-Switch of live stream at current playback second
        if (currentTrack) {
            const currentPos = audio.currentTime;
            const wasPlaying = !audio.paused;

            mpCodec.textContent = '...';
            npTierBadge.textContent = 'Switching...';

            const streamData = await ipcRenderer.invoke('resolve-stream', {
                videoId: currentTrack.id,
                qualityTier: currentQuality
            });

            if (streamData && streamData.url) {
                audio.src = streamData.url;
                audio.currentTime = currentPos;
                if (wasPlaying) audio.play();
                mpCodec.textContent = streamData.audioFormat?.includes('AAC') ? 'AAC' : 'OPUS';
                npTierBadge.textContent = streamData.audioFormat || badge;
            }
        }
    });
});

// Artist Detail Bottom Sheet (Matching ArtistDetailBottomSheet)
npArtist.addEventListener('click', () => openArtistSheet(npArtist.textContent));
npActionArtist.addEventListener('click', () => openArtistSheet(npArtist.textContent));

async function openArtistSheet(artistName) {
    artistSheetTitle.textContent = artistName;
    artistSheetSubtitle.textContent = `Top releases and songs by ${artistName}`;
    sheetArtist.classList.add('active');

    const tracks = await ipcRenderer.invoke('search-music', artistName);
    renderVerticalList(tracks, artistSheetTracksList);

    btnArtistPlayAll.onclick = () => {
        if (tracks.length > 0) {
            sheetArtist.classList.remove('active');
            npOverlay.classList.remove('expanded');
            playTrack(tracks[0], tracks, 0);
        }
    };
}

closeArtistSheet.addEventListener('click', () => {
    sheetArtist.classList.remove('active');
});

// Lyrics Bottom Sheet
npActionLyrics.addEventListener('click', () => {
    if (!currentTrack) return;
    lyricsSheetTrack.textContent = `${currentTrack.title} • ${currentTrack.artist}`;
    lyricsContentArea.textContent = `♪ ${currentTrack.title}\nBy ${currentTrack.artist}\n\nStreaming high fidelity audio on HikeMusic Desktop.\nLive synchronized lyrics powered by LastWave engine.`;
    sheetLyrics.classList.add('active');
});

closeLyricsSheet.addEventListener('click', () => {
    sheetLyrics.classList.remove('active');
});

// Statistics
function renderStats() {
    document.getElementById('stats-songs-count').textContent = stats.songsPlayed || 0;
    const mins = Math.floor(stats.minutesListened || 0);
    document.getElementById('stats-mins-count').textContent = mins;
}

// Initial Launch
updateGreeting();
applyTheme(currentTheme);
if (settingsTierBadge) settingsTierBadge.textContent = getBadgeForTier(currentQuality);
loadHomeFeeds();
