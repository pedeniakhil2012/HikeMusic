// HikeMusic Desktop — LastWave Liquid Glass Desktop Architecture Renderer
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

// User Profile State (Matching UserProfileBottomSheet.kt)
const DEFAULT_AVATAR = "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=256&h=256&fit=crop";
let userProfile = JSON.parse(localStorage.getItem('hike_user_profile') || JSON.stringify({
    displayName: "Guest User",
    avatarUrl: DEFAULT_AVATAR
}));

// =========================================================================
// Web Audio DSP Engine: Hardware Equalizer & Dolby 3D Spatial Virtualizer
// =========================================================================
let audioCtx = null;
let sourceNode = null;
let eqFilterNodes = []; // 5-band BiquadFilterNodes: [60Hz, 230Hz, 910Hz, 3600Hz, 14000Hz]
let bassBoostNode = null;
let spatialSplitter = null;
let spatialMerger = null;
let spatialMidGain = null;
let spatialSideGain = null;
let isAudioPipelineInitialized = false;

// EQ State (Matching EqualizerSheet.kt)
let eqState = JSON.parse(localStorage.getItem('hike_eq_state') || JSON.stringify({
    isEnabled: true,
    preset: 'Flat',
    bands: [0, 0, 0, 0, 0], // dB gains for 60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz
    bassBoost: 0 // 0 to 100%
}));

// Spatial State (Dolby Atmos & 3D Spatial Audio, Matching SpatialSettingsSheet.kt)
let spatialState = JSON.parse(localStorage.getItem('hike_spatial_state') || JSON.stringify({
    isEnabled: false,
    preset: 'DOLBY_EXPANSIVE',
    soundstageWidth: 0.85, // 0 to 1.0 (85%)
    bassBoostStrength: 45 // 0 to 100 (45%)
}));

// DOM Elements
const audio = document.getElementById('native-audio');
const greetingEmoji = document.getElementById('greeting-emoji');
const greetingText = document.getElementById('greeting-text');

// Screens
const screens = ['home', 'search', 'stats', 'vault', 'profile', 'settings'];

// Feeds
const horizontalFeatured = document.getElementById('horizontal-featured-tracks');
const verticalCurated = document.getElementById('vertical-curated-list');
const searchTracksList = document.getElementById('search-tracks-list');
const vaultTracksList = document.getElementById('vault-tracks-list');
const vaultLikedCount = document.getElementById('vault-liked-count');
const btnVaultPlayAll = document.getElementById('btn-vault-play-all');
const desktopSearchInput = document.getElementById('desktop-search-input');
const searchClearBtn = document.getElementById('search-clear-btn');
const searchQueryLabel = document.getElementById('search-query-label');

// Mini Player Elements (Bottom Bar)
const mpArt = document.getElementById('mp-art');
const mpTitle = document.getElementById('mp-title');
const mpArtist = document.getElementById('mp-artist');
const mpCodec = document.getElementById('mp-codec');
const mpLikeBtn = document.getElementById('mp-like-btn');
const mpPlayBtn = document.getElementById('mp-play-btn');
const mpPlayIcon = document.getElementById('mp-play-icon');
const mpNextBtn = document.getElementById('mp-next-btn');
const mpProgressFill = document.getElementById('mp-progress-fill');

// Volume Controls
const volumeSlider = document.getElementById('volume-slider');
const btnVolumeMute = document.getElementById('btn-volume-mute');
const volumeIcon = document.getElementById('volume-icon');
let lastVolume = 1;

// Now Playing Overlay Elements
const npOverlay = document.getElementById('nowplaying-overlay');
const npBtnCollapse = document.getElementById('np-btn-collapse');
const npArtwork = document.getElementById('np-artwork');
const npTitle = document.getElementById('np-title');
const npArtist = document.getElementById('np-artist');
const npAlbumText = document.getElementById('np-album-text');
const npTierBadge = document.getElementById('np-tier-badge');
const npTierBadgeOverlay = document.getElementById('np-tier-badge-overlay');
const npLikeBtn = document.getElementById('np-like-btn');
const npScrubber = document.getElementById('np-scrubber');
const npTimeElapsed = document.getElementById('np-time-elapsed');
const npTimeTotal = document.getElementById('np-time-total');
const npBtnShuffle = document.getElementById('np-btn-shuffle');
const npBtnPrev = document.getElementById('np-btn-prev');
const npBtnRepeat = document.getElementById('np-btn-repeat');
const npActionQuality = document.getElementById('np-action-quality');
const npActionLyrics = document.getElementById('np-action-lyrics');
const npActionArtist = document.getElementById('np-action-artist');
const npActionEqualizer = document.getElementById('np-action-equalizer');
const npActionSpatial = document.getElementById('np-action-spatial');
const npSpatialActionLabel = document.getElementById('np-spatial-action-label');
const btnExpandArtwork = document.getElementById('btn-expand-artwork');
const btnExpandNowplaying = document.getElementById('btn-expand-nowplaying');

// Sheets & Modals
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
const npLyricsDesktopText = document.getElementById('np-lyrics-desktop-text');

// Equalizer & Spatial Sheets
const sheetEqualizer = document.getElementById('sheet-equalizer-backdrop');
const closeEqualizerSheet = document.getElementById('close-equalizer-sheet');
const eqMasterSwitch = document.getElementById('eq-master-switch');
const eqBassBoostSlider = document.getElementById('eq-bass-boost-slider');
const eqBassBoostLabel = document.getElementById('eq-bass-boost-label');
const btnResetEq = document.getElementById('btn-reset-eq');

const sheetSpatial = document.getElementById('sheet-spatial-backdrop');
const closeSpatialSheet = document.getElementById('close-spatial-sheet');
const spatialMasterSwitch = document.getElementById('spatial-master-switch');
const spatialWidthSlider = document.getElementById('spatial-width-slider');
const spatialWidthHeader = document.getElementById('spatial-width-header');
const spatialBassSlider = document.getElementById('spatial-bass-slider');
const spatialBassHeader = document.getElementById('spatial-bass-header');
const spatialStatusDesc = document.getElementById('spatial-status-desc');

// Quick Triggers for EQ & Spatial
const btnPlayerEqualizer = document.getElementById('btn-player-equalizer');
const btnPlayerSpatial = document.getElementById('btn-player-spatial');
const playerSpatialLabel = document.getElementById('player-spatial-label');
const sidebarEqualizerBtn = document.getElementById('sidebar-equalizer-btn');
const sidebarSpatialBtn = document.getElementById('sidebar-spatial-btn');
const sidebarSpatialBadge = document.getElementById('sidebar-spatial-badge');
const settingsOpenEqualizerBtn = document.getElementById('settings-open-equalizer-btn');
const settingsOpenSpatialBtn = document.getElementById('settings-open-spatial-btn');
const settingsSpatialStatus = document.getElementById('settings-spatial-status');

// Settings Elements
const themeSwitchCheckbox = document.getElementById('theme-switch-checkbox');
const settingsOpenQualityBtn = document.getElementById('settings-open-quality-btn');
const settingsTierBadge = document.getElementById('settings-tier-badge');
const sidebarQualityBtn = document.getElementById('sidebar-quality-btn');
const sidebarQualityLabel = document.getElementById('sidebar-quality-label');
const settingsOpenProfileBtn = document.getElementById('settings-open-profile-btn');

// Profile Elements
const sidebarUserAvatar = document.getElementById('sidebar-user-avatar');
const sidebarUserName = document.getElementById('sidebar-user-name');
const headerAvatarImg = document.getElementById('header-avatar-img');
const headerProfileName = document.getElementById('header-profile-name');
const profilePageAvatarPreview = document.getElementById('profile-page-avatar-preview');
const profilePreviewName = document.getElementById('profile-preview-name');
const profileNameInput = document.getElementById('profile-name-input');
const profileCustomAvatarUrl = document.getElementById('profile-custom-avatar-url');
const btnSaveProfile = document.getElementById('btn-save-profile');
const btnResetProfile = document.getElementById('btn-reset-profile');
const profileSavedToast = document.getElementById('profile-saved-toast');

// Window Controls
document.getElementById('btn-minimize').addEventListener('click', () => ipcRenderer.send('window-minimize'));
document.getElementById('btn-maximize').addEventListener('click', () => ipcRenderer.send('window-maximize'));
document.getElementById('btn-close').addEventListener('click', () => ipcRenderer.send('window-close'));

ipcRenderer.on('window-maximized-state', (_event, isMax) => {
    document.getElementById('btn-maximize').innerHTML = isMax ? '&#x2750;' : '&#x25A2;';
});

// Setup Dynamic Greeting (HomeScreen.kt)
function updateGreeting() {
    const hour = new Date().getHours();
    const name = (userProfile.displayName && userProfile.displayName.trim() !== '') ? userProfile.displayName : 'Guest User';
    let greeting = `Good Evening, ${name}`;
    let emoji = "🌇";
    if (hour >= 5 && hour < 12) {
        greeting = `Good Morning, ${name}`;
        emoji = "☀️";
    } else if (hour >= 12 && hour < 17) {
        greeting = `Good Afternoon, ${name}`;
        emoji = "⛅";
    } else if (hour >= 22 || hour < 5) {
        greeting = `Late Night Chill, ${name}`;
        emoji = "🌙";
    }
    greetingEmoji.textContent = emoji;
    greetingText.textContent = greeting;
}

// User Profile Management (UserProfileBottomSheet.kt)
function updateProfileUI() {
    const name = userProfile.displayName || "Guest User";
    const avatar = userProfile.avatarUrl || DEFAULT_AVATAR;

    sidebarUserName.textContent = name;
    sidebarUserAvatar.src = avatar;
    headerProfileName.textContent = name.split(' ')[0];
    headerAvatarImg.src = avatar;

    if (profilePreviewName) profilePreviewName.textContent = name;
    if (profilePageAvatarPreview) profilePageAvatarPreview.src = avatar;
    if (profileNameInput) profileNameInput.value = (name === "Guest User") ? "" : name;
    if (profileCustomAvatarUrl) profileCustomAvatarUrl.value = (avatar === DEFAULT_AVATAR) ? "" : avatar;

    // Highlight selected preset chip
    document.querySelectorAll('.preset-avatar-chip').forEach(chip => {
        chip.classList.toggle('selected', chip.getAttribute('data-url') === avatar);
    });

    updateGreeting();
}

// Preset Avatars selection
document.querySelectorAll('.preset-avatar-chip').forEach(chip => {
    chip.addEventListener('click', () => {
        document.querySelectorAll('.preset-avatar-chip').forEach(c => c.classList.remove('selected'));
        chip.classList.add('selected');
        const url = chip.getAttribute('data-url');
        if (profilePageAvatarPreview) profilePageAvatarPreview.src = url;
        if (profileCustomAvatarUrl) profileCustomAvatarUrl.value = '';
    });
});

// Custom Avatar URL live preview
if (profileCustomAvatarUrl) {
    profileCustomAvatarUrl.addEventListener('input', () => {
        const url = profileCustomAvatarUrl.value.trim();
        if (url) {
            profilePageAvatarPreview.src = url;
            document.querySelectorAll('.preset-avatar-chip').forEach(c => c.classList.remove('selected'));
        }
    });
}

// Save Profile
if (btnSaveProfile) {
    btnSaveProfile.addEventListener('click', () => {
        const inputName = profileNameInput.value.trim();
        const customUrl = profileCustomAvatarUrl.value.trim();
        const selectedChip = document.querySelector('.preset-avatar-chip.selected');
        const chosenUrl = customUrl || (selectedChip ? selectedChip.getAttribute('data-url') : DEFAULT_AVATAR);

        userProfile.displayName = inputName || "Guest User";
        userProfile.avatarUrl = chosenUrl;

        localStorage.setItem('hike_user_profile', JSON.stringify(userProfile));
        updateProfileUI();

        if (profileSavedToast) {
            profileSavedToast.style.display = 'block';
            setTimeout(() => {
                profileSavedToast.style.display = 'none';
            }, 2500);
        }
    });
}

// Reset Profile
if (btnResetProfile) {
    btnResetProfile.addEventListener('click', () => {
        userProfile = {
            displayName: "Guest User",
            avatarUrl: DEFAULT_AVATAR
        };
        localStorage.setItem('hike_user_profile', JSON.stringify(userProfile));
        updateProfileUI();
        if (profileSavedToast) {
            profileSavedToast.textContent = 'Profile reset to default!';
            profileSavedToast.style.display = 'block';
            setTimeout(() => {
                profileSavedToast.style.display = 'none';
                profileSavedToast.textContent = 'Profile updated successfully!';
            }, 2500);
        }
    });
}

// Navigation Handler
function navigateToScreen(screen) {
    document.querySelectorAll('.dock-item').forEach(i => {
        i.classList.toggle('active', i.getAttribute('data-screen') === screen);
    });

    screens.forEach(s => {
        const el = document.getElementById(`screen-${s}`);
        if (el) el.style.display = (s === screen) ? 'block' : 'none';
    });

    if (screen === 'vault') renderVault();
    if (screen === 'stats') renderStats();
    if (screen === 'profile') updateProfileUI();
}

document.querySelectorAll('.dock-item').forEach(item => {
    item.addEventListener('click', () => {
        navigateToScreen(item.getAttribute('data-screen'));
    });
});

// Profile opening triggers
document.getElementById('greeting-pill').addEventListener('click', () => navigateToScreen('profile'));
document.getElementById('btn-user-avatar').addEventListener('click', () => navigateToScreen('profile'));
document.getElementById('btn-sidebar-profile').addEventListener('click', () => navigateToScreen('profile'));
if (settingsOpenProfileBtn) settingsOpenProfileBtn.addEventListener('click', () => navigateToScreen('profile'));

// Search Button
document.getElementById('btn-header-search').addEventListener('click', () => {
    navigateToScreen('search');
    desktopSearchInput.focus();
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

// =========================================================================
// Real Web Audio DSP Pipeline: Equalizer & Dolby 3D Spatial Virtualizer
// =========================================================================
function initAudioPipeline() {
    if (isAudioPipelineInitialized) return;
    try {
        const AudioContext = window.AudioContext || window.webkitAudioContext;
        audioCtx = new AudioContext();
        sourceNode = audioCtx.createMediaElementSource(audio);

        // 1. Five-Band Parametric Equalizer
        const frequencies = [60, 230, 910, 3600, 14000];
        const filterTypes = ['lowshelf', 'peaking', 'peaking', 'peaking', 'highshelf'];

        eqFilterNodes = frequencies.map((freq, i) => {
            const filter = audioCtx.createBiquadFilter();
            filter.type = filterTypes[i];
            filter.frequency.value = freq;
            filter.Q.value = 1.2;
            filter.gain.value = eqState.isEnabled ? eqState.bands[i] : 0;
            return filter;
        });

        // 2. Sub-Bass Punch Filter (Acoustic Enhancement)
        bassBoostNode = audioCtx.createBiquadFilter();
        bassBoostNode.type = 'lowshelf';
        bassBoostNode.frequency.value = 80;
        bassBoostNode.gain.value = eqState.isEnabled ? (eqState.bassBoost / 100) * 12 : 0;

        // Chain the EQ filters: source -> eqFilter[0] -> ... -> eqFilter[4] -> bassBoost
        let lastNode = sourceNode;
        for (const node of eqFilterNodes) {
            lastNode.connect(node);
            lastNode = node;
        }
        lastNode.connect(bassBoostNode);

        // 3. Dolby 3D Spatial Audio M/S (Mid-Side) Expansion Engine
        spatialSplitter = audioCtx.createChannelSplitter(2);
        spatialMerger = audioCtx.createChannelMerger(2);

        spatialMidGain = audioCtx.createGain();
        spatialMidGain.gain.value = 1.0;

        spatialSideGain = audioCtx.createGain();
        const sideMult = spatialState.isEnabled ? (1.0 + spatialState.soundstageWidth * 0.95) : 1.0;
        spatialSideGain.gain.value = sideMult;

        bassBoostNode.connect(spatialSplitter);

        const invertR = audioCtx.createGain();
        invertR.gain.value = -1.0;

        spatialSplitter.connect(spatialMidGain, 0);
        spatialSplitter.connect(spatialMidGain, 1);

        spatialSplitter.connect(spatialSideGain, 0);
        spatialSplitter.connect(invertR, 1);
        invertR.connect(spatialSideGain);

        const midHalver = audioCtx.createGain(); midHalver.gain.value = 0.5;
        const sideHalver = audioCtx.createGain(); sideHalver.gain.value = 0.5;
        const sideInvert = audioCtx.createGain(); sideInvert.gain.value = -0.5;

        spatialMidGain.connect(midHalver);
        spatialSideGain.connect(sideHalver);
        spatialSideGain.connect(sideInvert);

        midHalver.connect(spatialMerger, 0, 0);
        sideHalver.connect(spatialMerger, 0, 0);

        midHalver.connect(spatialMerger, 0, 1);
        sideInvert.connect(spatialMerger, 0, 1);

        spatialMerger.connect(audioCtx.destination);
        isAudioPipelineInitialized = true;
    } catch (e) {
        console.warn('AudioContext initialization error:', e);
    }
}

// Update Equalizer Filters
function applyEqSettings() {
    localStorage.setItem('hike_eq_state', JSON.stringify(eqState));
    if (!isAudioPipelineInitialized) return;
    eqFilterNodes.forEach((node, i) => {
        node.gain.setTargetAtTime(eqState.isEnabled ? eqState.bands[i] : 0, audioCtx.currentTime, 0.05);
    });
    const bassGain = eqState.isEnabled ? (eqState.bassBoost / 100) * 12 : 0;
    bassBoostNode.gain.setTargetAtTime(bassGain, audioCtx.currentTime, 0.05);
}

// Update Spatial Audio Virtualizer
function applySpatialSettings() {
    localStorage.setItem('hike_spatial_state', JSON.stringify(spatialState));
    updateSpatialUI();
    if (!isAudioPipelineInitialized) return;
    const sideMultiplier = spatialState.isEnabled ? (1.0 + spatialState.soundstageWidth * 0.95) : 1.0;
    spatialSideGain.gain.setTargetAtTime(sideMultiplier, audioCtx.currentTime, 0.05);
}

function updateSpatialUI() {
    const isEn = spatialState.isEnabled;
    if (sidebarSpatialBadge) {
        sidebarSpatialBadge.textContent = isEn ? '3D ON' : 'OFF';
        sidebarSpatialBadge.classList.toggle('active', isEn);
    }
    if (settingsSpatialStatus) {
        settingsSpatialStatus.textContent = isEn ? '3D ON' : 'OFF';
        settingsSpatialStatus.classList.toggle('active', isEn);
    }
    if (btnPlayerSpatial) {
        btnPlayerSpatial.classList.toggle('active', isEn);
    }
    if (playerSpatialLabel) {
        playerSpatialLabel.textContent = isEn ? '3D Spatial ON' : 'Dolby 3D';
    }
    if (npActionSpatial) {
        npActionSpatial.classList.toggle('active', isEn);
    }
    if (npSpatialActionLabel) {
        npSpatialActionLabel.textContent = isEn ? '3D Spatial ON' : 'Dolby 3D';
    }
    if (spatialMasterSwitch) {
        spatialMasterSwitch.checked = isEn;
    }
    if (spatialStatusDesc) {
        spatialStatusDesc.textContent = isEn ? 'Simulating multi-channel Dolby audio' : 'Standard stereo bypass';
    }
    if (spatialWidthSlider) {
        spatialWidthSlider.value = Math.round(spatialState.soundstageWidth * 100);
        spatialWidthHeader.textContent = `SOUNDSTAGE EXPANSION (${Math.round(spatialState.soundstageWidth * 100)}%)`;
    }
    if (spatialBassSlider) {
        spatialBassSlider.value = spatialState.bassBoostStrength;
        spatialBassHeader.textContent = `SUB-BASS BOOST (${spatialState.bassBoostStrength}%)`;
    }

    // Active spatial preset
    document.querySelectorAll('.spatial-preset-card').forEach(c => {
        c.classList.toggle('active', c.getAttribute('data-spreset') === spatialState.preset);
    });
}

function updateEqUI() {
    if (eqMasterSwitch) eqMasterSwitch.checked = eqState.isEnabled;
    for (let i = 0; i < 5; i++) {
        const slider = document.getElementById(`eq-slider-${i}`);
        const gainLbl = document.getElementById(`eq-gain-${i}`);
        if (slider) slider.value = eqState.bands[i];
        if (gainLbl) {
            const val = eqState.bands[i];
            gainLbl.textContent = (val > 0 ? `+${val.toFixed(1)} dB` : `${val.toFixed(1)} dB`);
        }
    }
    if (eqBassBoostSlider) eqBassBoostSlider.value = eqState.bassBoost;
    if (eqBassBoostLabel) eqBassBoostLabel.textContent = `${eqState.bassBoost}%`;

    document.querySelectorAll('.eq-preset-chip').forEach(chip => {
        chip.classList.toggle('active', chip.getAttribute('data-preset') === eqState.preset);
    });
}

// Preset configurations for EQ
const EQ_PRESETS = {
    'Flat': [0, 0, 0, 0, 0],
    'Bass Boost': [6, 4.5, 0, -1, -1.5],
    'Vocal Enhance': [-2, 1, 4.5, 5, 2],
    'Rock': [5, 3, -1, 3.5, 5],
    'Electronic': [6, 4, 1, 2.5, 5.5],
    'Acoustic': [3.5, 2, 1, 3, 4]
};

// Preset chips interaction
document.querySelectorAll('.eq-preset-chip').forEach(chip => {
    chip.addEventListener('click', () => {
        const presetName = chip.getAttribute('data-preset');
        if (EQ_PRESETS[presetName]) {
            eqState.preset = presetName;
            eqState.bands = [...EQ_PRESETS[presetName]];
            applyEqSettings();
            updateEqUI();
        }
    });
});

// EQ Band Sliders
for (let i = 0; i < 5; i++) {
    const slider = document.getElementById(`eq-slider-${i}`);
    if (slider) {
        slider.addEventListener('input', () => {
            const val = parseFloat(slider.value);
            eqState.bands[i] = val;
            eqState.preset = 'Custom';
            const gainLbl = document.getElementById(`eq-gain-${i}`);
            if (gainLbl) gainLbl.textContent = (val > 0 ? `+${val.toFixed(1)} dB` : `${val.toFixed(1)} dB`);
            document.querySelectorAll('.eq-preset-chip').forEach(c => c.classList.remove('active'));
            applyEqSettings();
        });
    }
}

// EQ Master switch
if (eqMasterSwitch) {
    eqMasterSwitch.addEventListener('change', () => {
        eqState.isEnabled = eqMasterSwitch.checked;
        applyEqSettings();
    });
}

// Sub-Bass Boost Slider
if (eqBassBoostSlider) {
    eqBassBoostSlider.addEventListener('input', () => {
        eqState.bassBoost = parseInt(eqBassBoostSlider.value);
        if (eqBassBoostLabel) eqBassBoostLabel.textContent = `${eqState.bassBoost}%`;
        applyEqSettings();
    });
}

// Reset EQ
if (btnResetEq) {
    btnResetEq.addEventListener('click', () => {
        eqState.preset = 'Flat';
        eqState.bands = [0, 0, 0, 0, 0];
        eqState.bassBoost = 0;
        applyEqSettings();
        updateEqUI();
    });
}

// Spatial Master switch
if (spatialMasterSwitch) {
    spatialMasterSwitch.addEventListener('change', () => {
        spatialState.isEnabled = spatialMasterSwitch.checked;
        applySpatialSettings();
    });
}

// Spatial Width Slider
if (spatialWidthSlider) {
    spatialWidthSlider.addEventListener('input', () => {
        spatialState.soundstageWidth = parseInt(spatialWidthSlider.value) / 100;
        spatialState.preset = 'Custom';
        applySpatialSettings();
    });
}

// Spatial Bass Slider
if (spatialBassSlider) {
    spatialBassSlider.addEventListener('input', () => {
        spatialState.bassBoostStrength = parseInt(spatialBassSlider.value);
        spatialState.preset = 'Custom';
        applySpatialSettings();
    });
}

// Spatial Presets (Matching SpatialSettingsSheet.kt)
document.querySelectorAll('.spatial-preset-card').forEach(card => {
    card.addEventListener('click', () => {
        const p = card.getAttribute('data-spreset');
        spatialState.preset = p;
        if (p === 'INTIMATE_STUDIO') {
            spatialState.soundstageWidth = 0.40;
            spatialState.bassBoostStrength = 15;
        } else if (p === 'WIDE_SOUNDSTAGE') {
            spatialState.soundstageWidth = 0.70;
            spatialState.bassBoostStrength = 25;
        } else if (p === 'DOLBY_EXPANSIVE') {
            spatialState.soundstageWidth = 0.85;
            spatialState.bassBoostStrength = 45;
        } else if (p === 'CONCERT_HALL') {
            spatialState.soundstageWidth = 1.0;
            spatialState.bassBoostStrength = 30;
        }
        applySpatialSettings();
    });
});

// Open & Close Equalizer Sheet
function openEqualizer() {
    updateEqUI();
    sheetEqualizer.classList.add('active');
}
if (btnPlayerEqualizer) btnPlayerEqualizer.addEventListener('click', openEqualizer);
if (sidebarEqualizerBtn) sidebarEqualizerBtn.addEventListener('click', openEqualizer);
if (npActionEqualizer) npActionEqualizer.addEventListener('click', openEqualizer);
if (settingsOpenEqualizerBtn) settingsOpenEqualizerBtn.addEventListener('click', openEqualizer);
if (closeEqualizerSheet) closeEqualizerSheet.addEventListener('click', () => sheetEqualizer.classList.remove('active'));

// Open & Close Dolby Spatial Sheet
function openSpatial() {
    updateSpatialUI();
    sheetSpatial.classList.add('active');
}
if (btnPlayerSpatial) btnPlayerSpatial.addEventListener('click', openSpatial);
if (sidebarSpatialBtn) sidebarSpatialBtn.addEventListener('click', openSpatial);
if (npActionSpatial) npActionSpatial.addEventListener('click', openSpatial);
if (settingsOpenSpatialBtn) settingsOpenSpatialBtn.addEventListener('click', openSpatial);
if (closeSpatialSheet) closeSpatialSheet.addEventListener('click', () => sheetSpatial.classList.remove('active'));

// Volume Controls
if (volumeSlider) {
    volumeSlider.addEventListener('input', () => {
        const vol = parseFloat(volumeSlider.value);
        audio.volume = vol;
        updateVolumeIcon(vol);
        if (vol > 0) lastVolume = vol;
    });
}

if (btnVolumeMute) {
    btnVolumeMute.addEventListener('click', () => {
        if (audio.volume > 0) {
            lastVolume = audio.volume;
            audio.volume = 0;
            volumeSlider.value = 0;
            updateVolumeIcon(0);
        } else {
            const restored = lastVolume > 0 ? lastVolume : 1;
            audio.volume = restored;
            volumeSlider.value = restored;
            updateVolumeIcon(restored);
        }
    });
}

function updateVolumeIcon(vol) {
    if (!volumeIcon) return;
    if (vol === 0) {
        volumeIcon.innerHTML = '<path d="M16.5 12c0-1.77-1.02-3.29-2.5-4.03v2.21l2.45 2.45c.03-.2.05-.41.05-.63zm2.5 0c0 .94-.2 1.82-.54 2.64l1.51 1.51C20.63 14.91 21 13.5 21 12c0-4.28-2.99-7.86-7-8.77v2.06c2.89.86 5 3.54 5 6.71zM4.27 3L3 4.27 7.73 9H3v6h4l5 5v-6.73l4.25 4.25c-.67.52-1.42.93-2.25 1.18v2.06c1.38-.31 2.63-.95 3.69-1.81L19.73 21 21 19.73l-9-9L4.27 3zM12 4L9.91 6.09 12 8.18V4z"/>';
    } else if (vol < 0.5) {
        volumeIcon.innerHTML = '<path d="M3 9v6h4l5 5V4L7 9H3zm13.5 3c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02z"/>';
    } else {
        volumeIcon.innerHTML = '<path d="M3 9v6h4l5 5V4L7 9H3zm13.5 3c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02zM14 3.23v2.06c2.89.86 5 3.54 5 6.71s-2.11 5.85-5 6.71v2.06c4.01-.91 7-4.49 7-8.77s-2.99-7.86-7-8.77z"/>';
    }
}

// Load Initial Feeds
async function loadHomeFeeds() {
    try {
        const tracks = await ipcRenderer.invoke('get-curated');
        renderHorizontalFeatured(tracks.slice(0, 8));
        renderTracksGrid(tracks, verticalCurated);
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

// Render Tracks Grid / Rows with View Artist Click Listener
function renderTracksGrid(tracks, container) {
    container.innerHTML = '';
    if (!tracks || tracks.length === 0) {
        container.innerHTML = '<div style="color: var(--text-secondary); padding: 20px; font-size: 13.5px;">No songs found. Try a different query.</div>';
        return;
    }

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
                <div class="track-row-artist" title="Click to view artist releases">${track.artist}</div>
            </div>
            <div class="track-row-actions">
                <button class="row-like-btn ${isLiked ? 'liked' : ''}" title="Like">
                    <svg viewBox="0 0 24 24" style="${isLiked ? 'fill: #FF2D55;' : ''}"><path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z"/></svg>
                </button>
            </div>
        `;

        row.addEventListener('click', () => playTrack(track, tracks, idx));

        const artistEl = row.querySelector('.track-row-artist');
        artistEl.addEventListener('click', (e) => {
            e.stopPropagation();
            openArtistSheet(track.artist);
        });

        const likeBtn = row.querySelector('.row-like-btn');
        likeBtn.addEventListener('click', (e) => {
            e.stopPropagation();
            toggleLikeTrack(track);
            renderTracksGrid(tracks, container);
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

    // Initialize Web Audio pipeline on first playback user gesture
    initAudioPipeline();
    if (audioCtx && audioCtx.state === 'suspended') {
        audioCtx.resume();
    }

    // Sync Player UI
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
    const tierBadge = getBadgeForTier(currentQuality);
    npTierBadge.textContent = tierBadge;
    if (npTierBadgeOverlay) npTierBadgeOverlay.textContent = tierBadge;
    updateLikeButtons();

    if (npLyricsDesktopText) {
        npLyricsDesktopText.innerHTML = `♪ ${track.title}<br>By ${track.artist}<br><br>Pristine streaming via HikeMusic Audio Engine.`;
    }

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
            mpCodec.textContent = streamData.audioFormat?.includes('AAC') ? 'AAC' : 'OPUS';
            const fmt = streamData.audioFormat || tierBadge;
            npTierBadge.textContent = fmt;
            if (npTierBadgeOverlay) npTierBadgeOverlay.textContent = fmt;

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
    if (audioCtx && audioCtx.state === 'suspended') {
        audioCtx.resume();
    }
});

audio.addEventListener('pause', () => {
    isPlaying = false;
    mpPlayIcon.innerHTML = '<path d="M8 5v14l11-7z"/>';
});

audio.addEventListener('ended', () => {
    playNext();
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
    if (audio.paused) {
        initAudioPipeline();
        if (audioCtx && audioCtx.state === 'suspended') audioCtx.resume();
        audio.play();
    } else {
        audio.pause();
    }
}

mpPlayBtn.addEventListener('click', togglePlayPause);
mpNextBtn.addEventListener('click', playNext);
npBtnPrev.addEventListener('click', playPrevious);

// Scrubber seek
npScrubber.addEventListener('input', () => {
    if (!isNaN(audio.duration)) {
        audio.currentTime = (npScrubber.value / 100) * audio.duration;
    }
});

// Expand & Collapse NowPlaying Overlay
btnExpandArtwork.addEventListener('click', () => npOverlay.classList.add('expanded'));
btnExpandNowplaying.addEventListener('click', () => npOverlay.classList.add('expanded'));
npBtnCollapse.addEventListener('click', () => npOverlay.classList.remove('expanded'));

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
    renderTracksGrid(likedTracks, vaultTracksList);
}

btnVaultPlayAll.addEventListener('click', () => {
    if (likedTracks.length > 0) {
        playTrack(likedTracks[0], likedTracks, 0);
    }
});

// Quick Search Tags (HomeScreen.kt)
document.querySelectorAll('.quick-tag-pill').forEach(pill => {
    pill.addEventListener('click', async () => {
        document.querySelectorAll('.quick-tag-pill').forEach(p => p.classList.remove('active'));
        pill.classList.add('active');

        const tag = pill.getAttribute('data-tag');
        const cleanQuery = tag.replace(/^[^\w\s]+/, '').trim();
        const results = await ipcRenderer.invoke('search-music', cleanQuery);
        renderTracksGrid(results, verticalCurated);
    });
});

// Taste Filter Chips (HomeScreen.kt)
document.querySelectorAll('.taste-chip').forEach(chip => {
    chip.addEventListener('click', async () => {
        document.querySelectorAll('.taste-chip').forEach(c => c.classList.remove('active'));
        chip.classList.add('active');

        const taste = chip.getAttribute('data-taste');
        if (taste === 'For You') {
            loadHomeFeeds();
        } else {
            const results = await ipcRenderer.invoke('search-music', `${taste} Music Hits`);
            renderTracksGrid(results, verticalCurated);
        }
    });
});

// Desktop Search Input
let searchTimeout = null;
desktopSearchInput.addEventListener('input', () => {
    clearTimeout(searchTimeout);
    const q = desktopSearchInput.value.trim();
    if (searchClearBtn) searchClearBtn.style.display = q ? 'block' : 'none';
    if (!q) return;

    searchTimeout = setTimeout(async () => {
        navigateToScreen('search');
        searchQueryLabel.textContent = `Results for "${q}" on YouTube`;
        const results = await ipcRenderer.invoke('search-music', q);
        renderTracksGrid(results, searchTracksList);
    }, 350);
});

if (searchClearBtn) {
    searchClearBtn.addEventListener('click', () => {
        desktopSearchInput.value = '';
        searchClearBtn.style.display = 'none';
        desktopSearchInput.focus();
    });
}

// Quality Sheet & Dynamic Hot-Switching (AudioQualityBottomSheet.kt)
function openQualitySheet() {
    document.querySelectorAll('.tier-option-card').forEach(c => {
        c.classList.toggle('selected', c.getAttribute('data-tier') === currentQuality);
    });
    sheetQuality.classList.add('active');
}

npTierBadge.addEventListener('click', openQualitySheet);
if (npTierBadgeOverlay) npTierBadgeOverlay.addEventListener('click', openQualitySheet);
npActionQuality.addEventListener('click', openQualitySheet);
if (settingsOpenQualityBtn) settingsOpenQualityBtn.addEventListener('click', openQualitySheet);
if (sidebarQualityBtn) sidebarQualityBtn.addEventListener('click', openQualitySheet);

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
        if (npTierBadgeOverlay) npTierBadgeOverlay.textContent = badge;
        if (settingsTierBadge) settingsTierBadge.textContent = badge;
        if (sidebarQualityLabel) sidebarQualityLabel.textContent = badge;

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
                const newFmt = streamData.audioFormat || badge;
                npTierBadge.textContent = newFmt;
                if (npTierBadgeOverlay) npTierBadgeOverlay.textContent = newFmt;
            }
        }
    });
});

// View Artist Handler (ArtistDetailBottomSheet.kt)
async function openArtistSheet(artistName) {
    if (!artistName || artistName === 'HikeMusic' || artistName === 'Select a track') return;
    artistSheetTitle.textContent = artistName;
    artistSheetSubtitle.textContent = `Top releases and songs by ${artistName} on YouTube`;
    sheetArtist.classList.add('active');

    artistSheetTracksList.innerHTML = '<div style="color: var(--text-secondary); padding: 18px;">Resolving artist discography...</div>';
    const tracks = await ipcRenderer.invoke('search-music', `${artistName} songs`);
    renderTracksGrid(tracks, artistSheetTracksList);

    btnArtistPlayAll.onclick = () => {
        if (tracks.length > 0) {
            sheetArtist.classList.remove('active');
            npOverlay.classList.remove('expanded');
            playTrack(tracks[0], tracks, 0);
        }
    };
}

mpArtist.addEventListener('click', () => openArtistSheet(mpArtist.textContent));
npArtist.addEventListener('click', () => openArtistSheet(npArtist.textContent));
npActionArtist.addEventListener('click', () => openArtistSheet(npArtist.textContent));

closeArtistSheet.addEventListener('click', () => {
    sheetArtist.classList.remove('active');
});

// Lyrics Modal
npActionLyrics.addEventListener('click', () => {
    if (!currentTrack) return;
    lyricsSheetTrack.textContent = `${currentTrack.title} • ${currentTrack.artist}`;
    lyricsContentArea.innerHTML = `♪ <strong>${currentTrack.title}</strong><br>By ${currentTrack.artist}<br><br>Streaming high fidelity audio on HikeMusic Desktop.<br>Live synchronized lyrics powered by LastWave engine.`;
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
    document.getElementById('stats-liked-summary').textContent = likedTracks.length;
    document.getElementById('stats-tier-display').textContent = getBadgeForTier(currentQuality);
}

// Initial Launch
updateProfileUI();
applyTheme(currentTheme);
updateEqUI();
updateSpatialUI();

const initialBadge = getBadgeForTier(currentQuality);
if (settingsTierBadge) settingsTierBadge.textContent = initialBadge;
if (sidebarQualityLabel) sidebarQualityLabel.textContent = initialBadge;
if (npTierBadge) npTierBadge.textContent = initialBadge;
loadHomeFeeds();
