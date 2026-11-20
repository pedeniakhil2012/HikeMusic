// HikeMusic Desktop — Renderer Process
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
const themeToggle = document.getElementById('theme-toggle-btn');
const greetingTitle = document.getElementById('greeting-title');
const globalSearch = document.getElementById('global-search-input');
const quickTagsBar = document.getElementById('quick-tags-bar');
const homeTrendingGrid = document.getElementById('home-trending-grid');
const searchResultsGrid = document.getElementById('search-results-grid');
const likedSongsGrid = document.getElementById('liked-songs-grid');
const likedCountBadge = document.getElementById('liked-count-badge');
const btnPlayAllLiked = document.getElementById('btn-play-all-liked');

// Player Controls
const playerArt = document.getElementById('player-art');
const playerTitle = document.getElementById('player-title');
const playerArtist = document.getElementById('player-artist');
const playerQualityBadge = document.getElementById('player-quality-badge');
const btnPlayPause = document.getElementById('btn-play-pause');
const btnPrev = document.getElementById('btn-prev');
const btnNext = document.getElementById('btn-next');
const btnShuffle = document.getElementById('btn-shuffle');
const btnRepeat = document.getElementById('btn-repeat');
const btnLike = document.getElementById('btn-like');
const scrubber = document.getElementById('player-scrubber');
const volumeSlider = document.getElementById('player-volume');
const timeCurrent = document.getElementById('time-current');
const timeDuration = document.getElementById('time-duration');

// Modals
const qualityModal = document.getElementById('quality-modal');
const closeQualityModal = document.getElementById('close-quality-modal');
const artistModal = document.getElementById('artist-modal');
const closeArtistModal = document.getElementById('close-artist-modal');
const artistModalTitle = document.getElementById('artist-modal-title');
const artistModalSubtitle = document.getElementById('artist-modal-subtitle');
const artistTracksGrid = document.getElementById('artist-tracks-grid');
const btnPlayArtistAll = document.getElementById('btn-play-artist-all');

// Initialize Window Controls
document.getElementById('btn-minimize').addEventListener('click', () => ipcRenderer.send('window-minimize'));
document.getElementById('btn-maximize').addEventListener('click', () => ipcRenderer.send('window-maximize'));
document.getElementById('btn-close').addEventListener('click', () => ipcRenderer.send('window-close'));

ipcRenderer.on('window-maximized-state', (_event, isMax) => {
    document.getElementById('btn-maximize').innerHTML = isMax ? '&#x2750;' : '&#x25A2;';
});

// Setup Dynamic Greeting
function updateGreeting() {
    const hour = new Date().getHours();
    let greeting = 'Good Evening';
    if (hour >= 5 && hour < 12) greeting = 'Good Morning';
    else if (hour >= 12 && hour < 17) greeting = 'Good Afternoon';
    greetingTitle.textContent = greeting;
}

// Navigation Tabs
document.querySelectorAll('.nav-item').forEach(item => {
    item.addEventListener('click', () => {
        document.querySelectorAll('.nav-item').forEach(i => i.classList.remove('active'));
        item.classList.add('active');

        const view = item.getAttribute('data-view');
        ['home', 'search', 'liked', 'stats', 'settings'].forEach(v => {
            const el = document.getElementById(`view-${v}`);
            if (el) el.style.display = (v === view) ? 'block' : 'none';
        });

        if (view === 'liked') renderLikedSongs();
        if (view === 'stats') renderStats();
    });
});

// Theme Management
function applyTheme(theme) {
    currentTheme = theme;
    document.documentElement.setAttribute('data-theme', theme);
    localStorage.setItem('hike_theme', theme);
    themeToggle.checked = (theme === 'dark');
}

themeToggle.addEventListener('change', () => {
    applyTheme(themeToggle.checked ? 'dark' : 'light');
});

// Load Initial Curated Catalog
async function loadCuratedCatalog() {
    try {
        const tracks = await ipcRenderer.invoke('get-curated');
        renderTracksGrid(tracks, homeTrendingGrid);
        if (playbackQueue.length === 0) {
            playbackQueue = [...tracks];
        }
    } catch (e) {
        console.error('Failed to load curated tracks:', e);
    }
}

// Render Tracks in Grid
function renderTracksGrid(tracks, container) {
    container.innerHTML = '';
    tracks.forEach((track, idx) => {
        const card = document.createElement('div');
        card.className = 'track-card';
        card.innerHTML = `
            <div class="track-art-wrapper">
                <img src="${track.artworkUrl || '../assets/icon.png'}" class="track-art" alt="${track.title}" onerror="this.src='../assets/icon.png'">
                <div class="play-overlay-btn">&#x25B6;</div>
            </div>
            <div class="track-title" title="${track.title}">${track.title}</div>
            <div class="track-artist" title="${track.artist}">${track.artist}</div>
        `;

        card.addEventListener('click', () => {
            playTrack(track, tracks, idx);
        });

        const artistEl = card.querySelector('.track-artist');
        artistEl.addEventListener('click', (e) => {
            e.stopPropagation();
            openArtistDetail(track.artist);
        });

        container.appendChild(card);
    });
}

// Play a selected track
async function playTrack(track, queue = null, index = -1) {
    if (!track) return;
    currentTrack = track;
    if (queue) {
        playbackQueue = [...queue];
        queueIndex = (index >= 0) ? index : queue.findIndex(t => t.id === track.id);
    }

    // Update Player UI
    playerArt.src = track.artworkUrl || '../assets/icon.png';
    playerTitle.textContent = track.title;
    playerArtist.textContent = track.artist;
    playerQualityBadge.textContent = 'Resolving...';
    btnPlayPause.innerHTML = '&#x25B6;';
    updateLikeButtonState();

    try {
        // Resolve real stream through InnerTube
        const streamData = await ipcRenderer.invoke('resolve-stream', {
            videoId: track.id,
            qualityTier: currentQuality
        });

        if (streamData && streamData.url) {
            audio.src = streamData.url;
            audio.play();
            isPlaying = true;
            btnPlayPause.innerHTML = '&#x23F8;';
            playerQualityBadge.textContent = streamData.audioFormat || 'OPUS 160k HQ';

            // Record Stats
            stats.songsPlayed = (stats.songsPlayed || 0) + 1;
            localStorage.setItem('hike_user_stats', JSON.stringify(stats));
        } else {
            playerQualityBadge.textContent = 'Stream Offline';
            console.error('No stream URL resolved for', track.id);
        }
    } catch (e) {
        console.error('Stream play error:', e);
        playerQualityBadge.textContent = 'Error';
    }
}

// Autoplay & Next/Prev
function playNext() {
    if (playbackQueue.length === 0) return;
    if (repeatMode === 2) { // Repeat one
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

// Audio Event Handlers
audio.addEventListener('play', () => {
    isPlaying = true;
    btnPlayPause.innerHTML = '&#x23F8;';
});

audio.addEventListener('pause', () => {
    isPlaying = false;
    btnPlayPause.innerHTML = '&#x25B6;';
});

audio.addEventListener('ended', () => {
    playNext(); // Continuous autoplay!
});

audio.addEventListener('timeupdate', () => {
    if (!isNaN(audio.duration) && audio.duration > 0) {
        const percent = (audio.currentTime / audio.duration) * 100;
        scrubber.value = percent;
        timeCurrent.textContent = formatTime(audio.currentTime);
        timeDuration.textContent = formatTime(audio.duration);

        // Track minutes listened
        if (Math.floor(audio.currentTime) % 60 === 0 && Math.floor(audio.currentTime) > 0) {
            stats.minutesListened = (stats.minutesListened || 0) + (1 / 60);
            localStorage.setItem('hike_user_stats', JSON.stringify(stats));
        }
    }
});

function formatTime(seconds) {
    const totalSecs = Math.floor(seconds || 0);
    const mins = Math.floor(totalSecs / 60);
    const secs = totalSecs % 60;
    return `${mins}:${secs < 10 ? '0' : ''}${secs}`;
}

// Scrubber seeking
scrubber.addEventListener('input', () => {
    if (!isNaN(audio.duration)) {
        audio.currentTime = (scrubber.value / 100) * audio.duration;
    }
});

// Volume control
volumeSlider.addEventListener('input', () => {
    audio.volume = volumeSlider.value / 100;
});

// Play/Pause button
btnPlayPause.addEventListener('click', () => {
    if (!currentTrack && playbackQueue.length > 0) {
        playTrack(playbackQueue[0]);
        return;
    }
    if (audio.paused) {
        audio.play();
    } else {
        audio.pause();
    }
});

btnNext.addEventListener('click', playNext);
btnPrev.addEventListener('click', playPrevious);

// Shuffle & Repeat
btnShuffle.addEventListener('click', () => {
    isShuffle = !isShuffle;
    btnShuffle.classList.toggle('active', isShuffle);
});

btnRepeat.addEventListener('click', () => {
    repeatMode = (repeatMode + 1) % 3;
    if (repeatMode === 0) {
        btnRepeat.innerHTML = '&#x1F501;';
        btnRepeat.classList.remove('active');
    } else if (repeatMode === 1) {
        btnRepeat.innerHTML = '&#x1F501;';
        btnRepeat.classList.add('active');
    } else {
        btnRepeat.innerHTML = '&#x1F502;'; // Repeat 1
        btnRepeat.classList.add('active');
    }
});

// Liked Songs Management
function isTrackLiked(id) {
    return likedTracks.some(t => t.id === id);
}

function updateLikeButtonState() {
    if (!currentTrack) {
        btnLike.classList.remove('liked');
        return;
    }
    const liked = isTrackLiked(currentTrack.id);
    btnLike.classList.toggle('liked', liked);
}

btnLike.addEventListener('click', () => {
    if (!currentTrack) return;
    const idx = likedTracks.findIndex(t => t.id === currentTrack.id);
    if (idx >= 0) {
        likedTracks.splice(idx, 1);
    } else {
        likedTracks.push(currentTrack);
    }
    localStorage.setItem('hike_liked_tracks', JSON.stringify(likedTracks));
    updateLikeButtonState();
});

function renderLikedSongs() {
    likedCountBadge.textContent = `(${likedTracks.length})`;
    renderTracksGrid(likedTracks, likedSongsGrid);
}

btnPlayAllLiked.addEventListener('click', () => {
    if (likedTracks.length > 0) {
        playTrack(likedTracks[0], likedTracks, 0);
    }
});

// Quick Search Tags
quickTagsBar.querySelectorAll('.tag-pill').forEach(pill => {
    pill.addEventListener('click', async () => {
        quickTagsBar.querySelectorAll('.tag-pill').forEach(p => p.classList.remove('active'));
        pill.classList.add('active');

        const tag = pill.getAttribute('data-tag');
        if (tag === 'All') {
            loadCuratedCatalog();
        } else {
            const results = await ipcRenderer.invoke('search-music', tag);
            renderTracksGrid(results, homeTrendingGrid);
        }
    });
});

// Global Search
let searchTimeout = null;
globalSearch.addEventListener('input', () => {
    clearTimeout(searchTimeout);
    const query = globalSearch.value.trim();
    if (!query) return;

    searchTimeout = setTimeout(async () => {
        // Switch to search view
        document.querySelectorAll('.nav-item').forEach(i => i.classList.remove('active'));
        document.querySelector('.nav-item[data-view="search"]').classList.add('active');
        ['home', 'search', 'liked', 'stats', 'settings'].forEach(v => {
            document.getElementById(`view-${v}`).style.display = (v === 'search') ? 'block' : 'none';
        });

        document.getElementById('search-results-title').textContent = `Search results for "${query}"`;
        const results = await ipcRenderer.invoke('search-music', query);
        renderTracksGrid(results, searchResultsGrid);
    }, 400);
});

// Artist Detail Modal
async function openArtistDetail(artistName) {
    artistModalTitle.textContent = artistName;
    artistModalSubtitle.textContent = `Top releases and songs by ${artistName}`;
    artistModal.classList.add('active');

    const artistTracks = await ipcRenderer.invoke('search-music', artistName);
    renderTracksGrid(artistTracks, artistTracksGrid);

    btnPlayArtistAll.onclick = () => {
        if (artistTracks.length > 0) {
            artistModal.classList.remove('active');
            playTrack(artistTracks[0], artistTracks, 0);
        }
    };
}

closeArtistModal.addEventListener('click', () => {
    artistModal.classList.remove('active');
});

// Audio Quality Modal & Hot-Switching
playerQualityBadge.addEventListener('click', () => {
    qualityModal.classList.add('active');
});

const settingsQualityBtn = document.getElementById('settings-quality-btn');
if (settingsQualityBtn) {
    settingsQualityBtn.addEventListener('click', () => {
        qualityModal.classList.add('active');
    });
}

closeQualityModal.addEventListener('click', () => {
    qualityModal.classList.remove('active');
});

document.querySelectorAll('.quality-card').forEach(card => {
    card.addEventListener('click', async () => {
        const quality = card.getAttribute('data-quality');
        if (quality === currentQuality) {
            qualityModal.classList.remove('active');
            return;
        }

        currentQuality = quality;
        localStorage.setItem('hike_desktop_quality', quality);

        document.querySelectorAll('.quality-card').forEach(c => c.classList.remove('selected'));
        card.classList.add('selected');
        qualityModal.classList.remove('active');

        // Dynamic hot-switching of live stream at current position
        if (currentTrack) {
            const currentPos = audio.currentTime;
            const wasPlaying = !audio.paused;

            playerQualityBadge.textContent = 'Switching...';
            const streamData = await ipcRenderer.invoke('resolve-stream', {
                videoId: currentTrack.id,
                qualityTier: currentQuality
            });

            if (streamData && streamData.url) {
                audio.src = streamData.url;
                audio.currentTime = currentPos;
                if (wasPlaying) audio.play();
                playerQualityBadge.textContent = streamData.audioFormat || 'OPUS 160k HQ';
            }
        }
    });
});

// Listening Stats Calculation
function renderStats() {
    document.getElementById('stat-songs-played').textContent = stats.songsPlayed || 0;
    const mins = Math.floor(stats.minutesListened || 0);
    document.getElementById('stat-minutes-listened').textContent = mins;

    // Eco data saving: 50MB saved per hour on Data Saver
    const savedMb = Math.floor((mins / 60) * 50);
    document.getElementById('stat-data-saved').textContent = `${savedMb} MB`;
}

// Initial Boot
updateGreeting();
applyTheme(currentTheme);
loadCuratedCatalog();
