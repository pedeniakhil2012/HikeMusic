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
const mpShuffleBtn = document.getElementById('mp-shuffle-btn');
const mpPrevBtn = document.getElementById('mp-prev-btn');
const mpPlayBtn = document.getElementById('mp-play-btn');
const mpPlayIcon = document.getElementById('mp-play-icon');
const mpNextBtn = document.getElementById('mp-next-btn');
const mpRepeatBtn = document.getElementById('mp-repeat-btn');
const mpScrubber = document.getElementById('mp-scrubber');
const mpProgressFill = document.getElementById('mp-progress-fill');
const mpTimeElapsed = document.getElementById('mp-time-elapsed');
const mpTimeTotal = document.getElementById('mp-time-total');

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

// Overlay Timeline & Scrubber
const npOverlayScrubber = document.getElementById('np-overlay-scrubber');
const npOverlayProgressFill = document.getElementById('np-overlay-progress-fill');
const npTimeElapsedOverlay = document.getElementById('np-time-elapsed-overlay');
const npTimeRemainingOverlay = document.getElementById('np-time-remaining-overlay');

// Overlay Media Controls Cluster
const npOverlayShuffle = document.getElementById('np-overlay-shuffle');
const npOverlayPrev = document.getElementById('np-overlay-prev');
const npOverlayPlay = document.getElementById('np-overlay-play');
const npOverlayPlayIcon = document.getElementById('np-overlay-play-icon');
const npOverlayNext = document.getElementById('np-overlay-next');
const npOverlayRepeat = document.getElementById('np-overlay-repeat');

// Overlay & Bottom Bar Action Buttons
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
const lyricsModalScrollArea = document.getElementById('lyrics-modal-scroll-area');
const npLyricsScrollArea = document.getElementById('np-lyrics-scroll-area');
const lyricsLiveBadge = document.getElementById('lyrics-live-badge');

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
const profileFileInput = document.getElementById('profile-file-input');
const btnBrowsePhoto = document.getElementById('btn-browse-photo');
const btnAvatarPickerTrigger = document.getElementById('btn-avatar-picker-trigger');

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

// Local Custom Photo Upload via File Input & FileReader
if (btnBrowsePhoto && profileFileInput) {
    btnBrowsePhoto.addEventListener('click', (e) => {
        e.preventDefault();
        profileFileInput.click();
    });
}

if (btnAvatarPickerTrigger && profileFileInput) {
    btnAvatarPickerTrigger.addEventListener('click', (e) => {
        e.preventDefault();
        profileFileInput.click();
    });
}

if (profileFileInput) {
    profileFileInput.addEventListener('change', (e) => {
        const file = e.target.files && e.target.files[0];
        if (file) {
            const reader = new FileReader();
            reader.onload = (loadEvt) => {
                const dataUrl = loadEvt.target.result;
                userProfile.avatarUrl = dataUrl;
                if (profilePageAvatarPreview) profilePageAvatarPreview.src = dataUrl;
                if (profileCustomAvatarUrl) profileCustomAvatarUrl.value = '';
                document.querySelectorAll('.preset-avatar-chip').forEach(c => c.classList.remove('selected'));
                localStorage.setItem('hike_user_profile', JSON.stringify(userProfile));
                updateProfileUI();
                if (profileSavedToast) {
                    profileSavedToast.textContent = 'Custom photo uploaded & saved!';
                    profileSavedToast.style.display = 'block';
                    setTimeout(() => {
                        profileSavedToast.style.display = 'none';
                        profileSavedToast.textContent = 'Profile updated successfully!';
                    }, 2500);
                }
            };
            reader.readAsDataURL(file);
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

// State for Recently Played & MusicTasteRecommender (HomeScreen.kt & MusicTasteRecommender.kt)
let recentlyPlayedTracks = JSON.parse(localStorage.getItem('hike_recently_played') || '[]');
let currentRecommendedTracks = [];
let currentTasteFilter = localStorage.getItem('hike_preferred_taste') || 'For You';

const curatedSectionTitle = document.getElementById('curated-section-title');
const tasteDominantLangBadge = document.getElementById('taste-dominant-lang-badge');
const tasteSummarySubtitle = document.getElementById('taste-summary-subtitle');
const btnPlayAllRecommended = document.getElementById('btn-play-all-recommended');

// =========================================================================
// MusicTasteRecommender — Exact Matching Port of MusicTasteRecommender.kt
// =========================================================================
const MusicTasteRecommender = {
    // Artist mappings to languages for intelligent detection (lines 29-63)
    hindiArtists: new Set([
        "arijit singh", "pritam", "shreya ghoshal", "neha kakkar", "badshah",
        "jubin nautiyal", "atif aslam", "kk", "mohit chauhan", "anuv jain",
        "sachet-parampara", "vishal-shekhar", "amit trivedi", "armaan malik",
        "darshan raval", "jasleen royal", "kumar sanu", "alka yagnik", "sonu nigam",
        "lata mangeshkar", "kishore kumar", "rd burman", "ar rahman", "sunidhi chauhan"
    ]),

    teluguArtists: new Set([
        "sid sriram", "devi sri prasad", "dsp", "thaman s", "s. thaman",
        "anirudh ravichander", "s. p. balasubrahmanyam", "spb", "ram miriyala",
        "anurag kulkarni", "mangli", "kaala bhairava", "arman malik", "hema chandra",
        "geetha madhuri", "sunitha", "chithra", "mm keeravani", "keeravani", "koti",
        "mani sharma", "mickey j meyer", "anup rubens", "gopi sundar"
    ]),

    punjabiArtists: new Set([
        "diljit dosanjh", "sidhu moose wala", "karan aujla", "shubh", "ap dhillon",
        "amrinder gill", "guru randhawa", "b praak", "jaani", "harrdy sandhu",
        "jassie gill", "ammy virk", "gurdas maan", "maninder buttar", "kaka"
    ]),

    tamilArtists: new Set([
        "anirudh ravichander", "anirudh", "ar rahman", "yuvan shankar raja",
        "harris jayaraj", "d. imman", "gv prakash", "santhosh narayanan",
        "vidyasagar", "ilayaraja", "sid sriram", "dhanush", "pradeep kumar"
    ]),

    englishArtists: new Set([
        "the weeknd", "taylor swift", "drake", "ed sheeran", "bruno mars",
        "dua lipa", "billie eilish", "post malone", "justin bieber", "ariana grande",
        "eminem", "coldplay", "imagine dragons", "maroon 5", "rihanna",
        "adele", "shawn mendes", "charlie puth", "kendrick lamar", "travis scott"
    ]),

    analyzeTaste(favoriteTracks, recentTracks, statsTopArtist) {
        const trackMap = new Map();
        [...(favoriteTracks || []), ...(recentTracks || [])].forEach(t => {
            if (t && t.id) trackMap.set(t.id, t);
        });
        const combinedTracks = Array.from(trackMap.values());

        if (combinedTracks.length === 0 && (!statsTopArtist || statsTopArtist === "Various Artists")) {
            return {
                dominantLanguage: "All Hits",
                topArtists: [],
                tasteSummary: "Personalized from your favorites & listening habits"
            };
        }

        // 1. Calculate artist frequencies
        const artistCounts = {};
        combinedTracks.forEach(t => {
            const art = (t.artist || '').trim();
            if (art) {
                artistCounts[art] = (artistCounts[art] || 0) + 1;
            }
        });
        if (statsTopArtist && statsTopArtist !== "Various Artists") {
            artistCounts[statsTopArtist] = (artistCounts[statsTopArtist] || 0) + 3;
        }

        const sortedArtists = Object.keys(artistCounts).sort((a, b) => artistCounts[b] - artistCounts[a]);
        const topArtists = sortedArtists.slice(0, 3);

        // 2. Detect language based on artists and song titles
        let hindiScore = 0;
        let teluguScore = 0;
        let punjabiScore = 0;
        let tamilScore = 0;
        let englishScore = 0;

        combinedTracks.forEach(track => {
            const artLower = (track.artist || '').toLowerCase();
            const titleLower = (track.title || '').toLowerCase();

            for (const a of this.hindiArtists) { if (artLower.includes(a)) { hindiScore += 2; break; } }
            for (const a of this.teluguArtists) { if (artLower.includes(a)) { teluguScore += 2; break; } }
            for (const a of this.punjabiArtists) { if (artLower.includes(a)) { punjabiScore += 2; break; } }
            for (const a of this.tamilArtists) { if (artLower.includes(a)) { tamilScore += 2; break; } }
            for (const a of this.englishArtists) { if (artLower.includes(a)) { englishScore += 2; break; } }

            if (titleLower.includes("hindi") || titleLower.includes("bollywood")) hindiScore += 3;
            if (titleLower.includes("telugu") || titleLower.includes("tollywood")) teluguScore += 3;
            if (titleLower.includes("punjabi")) punjabiScore += 3;
            if (titleLower.includes("tamil") || titleLower.includes("kollywood")) tamilScore += 3;
        });

        const languageScores = [
            { lang: "Telugu", score: teluguScore },
            { lang: "Hindi", score: hindiScore },
            { lang: "Punjabi", score: punjabiScore },
            { lang: "Tamil", score: tamilScore },
            { lang: "English", score: englishScore }
        ];

        languageScores.sort((a, b) => b.score - a.score);
        const dominant = languageScores[0];
        const dominantLanguage = (dominant && dominant.score > 0) ? dominant.lang : "Global";

        const summary = (topArtists.length > 0)
            ? `${topArtists.join(", ")} • ${dominantLanguage} Mix`
            : `${dominantLanguage} Music Mix`;

        return {
            dominantLanguage,
            topArtists,
            tasteSummary: summary
        };
    },

    getRecommendationQuery(tasteProfile, selectedLanguage) {
        if (selectedLanguage === "Hindi") return "Top Hindi Bollywood Songs";
        if (selectedLanguage === "Telugu") return "Top Telugu Hit Songs";
        if (selectedLanguage === "Punjabi") return "Top Punjabi Songs";
        if (selectedLanguage === "Tamil") return "Top Tamil Hit Songs";
        if (selectedLanguage === "English") return "Billboard Top Hits Songs";
        if (selectedLanguage === "Kannada") return "Top Kannada Hit Songs";
        if (selectedLanguage === "Malayalam") return "Top Malayalam Hit Songs";
        if (selectedLanguage === "K-Pop") return "K-Pop Top Hits Songs";
        if (selectedLanguage === "Lo-Fi") return "Lofi Chill Hindi English Songs";
        if (selectedLanguage === "Spatial Audio") return "Dolby Atmos 3D Audio Experience Songs";

        // "For You" - Personalized to analyzed taste! (lines 157-170)
        if (tasteProfile && tasteProfile.topArtists && tasteProfile.topArtists.length > 0) {
            const primaryArtist = tasteProfile.topArtists[0];
            const lang = (tasteProfile.dominantLanguage !== "All Hits" && tasteProfile.dominantLanguage !== "Global")
                ? tasteProfile.dominantLanguage
                : "";
            return `${primaryArtist} ${lang} hit songs`;
        }

        if (tasteProfile) {
            if (tasteProfile.dominantLanguage === "Telugu") return "Top Telugu Songs";
            if (tasteProfile.dominantLanguage === "Hindi") return "Top Hindi Songs";
            if (tasteProfile.dominantLanguage === "Punjabi") return "Top Punjabi Songs";
            if (tasteProfile.dominantLanguage === "Tamil") return "Top Tamil Songs";
            if (tasteProfile.dominantLanguage === "English") return "Top English Pop Songs";
        }

        return "Trending Music Hits";
    }
};

// Load Initial Feeds & Dynamic Recommendations (HomeScreen.kt)
async function loadHomeFeeds(selectedFilter = currentTasteFilter) {
    currentTasteFilter = selectedFilter;
    localStorage.setItem('hike_preferred_taste', selectedFilter);

    // Compute top artist from listening history and liked tracks
    const artistFreq = {};
    [...likedTracks, ...recentlyPlayedTracks].forEach(t => {
        if (t && t.artist) {
            artistFreq[t.artist] = (artistFreq[t.artist] || 0) + 1;
        }
    });
    const sortedA = Object.keys(artistFreq).sort((a, b) => artistFreq[b] - artistFreq[a]);
    const topArtist = sortedA.length > 0 ? sortedA[0] : (stats.topArtist || null);

    const tasteProfile = MusicTasteRecommender.analyzeTaste(likedTracks, recentlyPlayedTracks, topArtist);

    // Update Section Header UI matching HomeScreen.kt lines 1090-1110
    if (curatedSectionTitle) {
        curatedSectionTitle.textContent = (selectedFilter === "For You") ? "Curated For You" : `Top ${selectedFilter} Hits`;
    }
    if (tasteDominantLangBadge) {
        tasteDominantLangBadge.textContent = (selectedFilter === "For You")
            ? tasteProfile.dominantLanguage.toUpperCase()
            : selectedFilter.toUpperCase();
    }
    if (tasteSummarySubtitle) {
        tasteSummarySubtitle.textContent = (selectedFilter === "For You")
            ? `Based on your favorites • ${tasteProfile.tasteSummary}`
            : `Top trending songs in ${selectedFilter} • Powered by MusicTasteRecommender`;
    }

    // 1. Load Featured & Trending Carousel (Spatial Master & Trending Hero from CuratedCatalog.kt)
    try {
        const curated = await ipcRenderer.invoke('get-curated');
        renderHorizontalFeatured(curated.slice(0, 8));
        if (playbackQueue.length === 0) {
            playbackQueue = [...curated];
        }
    } catch (e) {
        console.error('Featured load failed:', e);
    }

    // 2. Resolve Dynamic Recommendations via MusicTasteRecommender Algorithm
    if (verticalCurated) {
        verticalCurated.innerHTML = '<div style="color: var(--text-secondary); padding: 24px; font-size: 13.5px;">Generating personalized songs via MusicTasteRecommender algorithm...</div>';
    }

    const recQuery = MusicTasteRecommender.getRecommendationQuery(tasteProfile, selectedFilter);
    try {
        const results = await ipcRenderer.invoke('search-music', recQuery);
        if (results && results.length > 0) {
            currentRecommendedTracks = results;
            renderTracksGrid(results, verticalCurated);
        } else {
            const fallback = await ipcRenderer.invoke('get-curated');
            currentRecommendedTracks = fallback;
            renderTracksGrid(fallback, verticalCurated);
        }
    } catch (err) {
        console.error('Failed to load recommended tracks:', err);
    }
}

// Global Artwork Error Fallback (HD maxres -> sddefault -> hqdefault -> default icon)
window.handleArtworkError = function(img) {
    if (!img) return;
    const src = img.src || '';
    if (src.includes('maxresdefault.jpg')) {
        img.src = src.replace('maxresdefault.jpg', 'sddefault.jpg');
    } else if (src.includes('sddefault.jpg')) {
        img.src = src.replace('sddefault.jpg', 'hqdefault.jpg');
    } else if (!src.includes('icon.png')) {
        img.src = '../assets/icon.png';
    }
};

if (mpArt) mpArt.onerror = () => window.handleArtworkError(mpArt);
if (npArtwork) npArtwork.onerror = () => window.handleArtworkError(npArtwork);

// Synchronized Lyrics State & LRCLIB Integration
let currentLyricsLines = [];
let isLyricsSynced = false;
let activeLyricIndex = -1;

function escapeHtml(str) {
    return (str || '').replace(/[&<>"']/g, function(m) {
        return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#039;' }[m];
    });
}

function parseLRC(lrcText) {
    const lines = (lrcText || '').split('\n');
    const result = [];
    const timeReg = /\[(\d{2}):(\d{2})\.?(\d{2,3})?\]/;
    for (const raw of lines) {
        const match = timeReg.exec(raw);
        if (match) {
            const min = parseInt(match[1], 10);
            const sec = parseInt(match[2], 10);
            let ms = 0;
            if (match[3]) {
                ms = match[3].length === 2 ? parseInt(match[3], 10) * 10 : parseInt(match[3], 10);
            }
            const timeSec = min * 60 + sec + ms / 1000;
            const text = raw.replace(/\[\d{2}:\d{2}\.?\d{2,3}?\]/g, '').trim();
            if (text) {
                result.push({ timeSec, text });
            }
        }
    }
    return result.sort((a, b) => a.timeSec - b.timeSec);
}

function renderLyricsLines(lines, container) {
    if (!container) return;
    container.innerHTML = '';
    lines.forEach((line, idx) => {
        const div = document.createElement('div');
        div.className = 'lyric-line';
        div.id = `${container.id}-line-${idx}`;
        div.dataset.index = idx;
        div.dataset.time = line.timeSec;
        div.textContent = line.text;
        div.addEventListener('click', () => {
            audio.currentTime = line.timeSec;
            if (audio.paused) {
                audio.play();
            }
        });
        container.appendChild(div);
    });
}

async function loadLyricsForTrack(track) {
    currentLyricsLines = [];
    isLyricsSynced = false;
    activeLyricIndex = -1;

    const npLyricsContainer = document.getElementById('np-lyrics-scroll-area');
    const modalLyricsContainer = document.getElementById('lyrics-modal-scroll-area');
    const liveBadge = document.getElementById('lyrics-live-badge');

    const loadingHtml = `
        <div class="lyrics-loading-placeholder">
            <span class="lyrics-placeholder-note">♪</span>
            <p>Resolving synchronized lyrics from LRCLIB...</p>
        </div>
    `;
    if (npLyricsContainer) npLyricsContainer.innerHTML = loadingHtml;
    if (modalLyricsContainer) modalLyricsContainer.innerHTML = loadingHtml;
    if (liveBadge) liveBadge.style.display = 'none';

    try {
        const lyricsData = await ipcRenderer.invoke('get-lyrics', {
            title: track.title,
            artist: track.artist,
            durationSec: audio.duration || 0
        });

        if (!lyricsData || (!lyricsData.syncedLyrics && !lyricsData.plainLyrics)) {
            const noLyricsHtml = `
                <div class="lyrics-loading-placeholder">
                    <span class="lyrics-placeholder-note">♪</span>
                    <p>No timed lyrics found for this song.<br><span style="font-size:12px;opacity:0.7">Enjoy high-fidelity streaming!</span></p>
                </div>
            `;
            if (npLyricsContainer) npLyricsContainer.innerHTML = noLyricsHtml;
            if (modalLyricsContainer) modalLyricsContainer.innerHTML = noLyricsHtml;
            return;
        }

        if (lyricsData.isSynced && lyricsData.syncedLyrics) {
            isLyricsSynced = true;
            if (liveBadge) liveBadge.style.display = 'inline-flex';
            currentLyricsLines = parseLRC(lyricsData.syncedLyrics);
            renderLyricsLines(currentLyricsLines, npLyricsContainer);
            renderLyricsLines(currentLyricsLines, modalLyricsContainer);
        } else if (lyricsData.plainLyrics) {
            isLyricsSynced = false;
            const plainLines = lyricsData.plainLyrics.split('\n').filter(l => l.trim() !== '');
            const plainHtml = plainLines.map(l => `<div class="lyric-line" style="cursor:default;">${escapeHtml(l)}</div>`).join('');
            if (npLyricsContainer) npLyricsContainer.innerHTML = plainHtml;
            if (modalLyricsContainer) modalLyricsContainer.innerHTML = plainHtml;
        }
    } catch (e) {
        console.error('Failed to resolve lyrics:', e);
    }
}

function updateLyricsHighlight(currentTime) {
    if (!isLyricsSynced || currentLyricsLines.length === 0) return;
    let found = -1;
    for (let i = 0; i < currentLyricsLines.length; i++) {
        if (currentTime >= currentLyricsLines[i].timeSec) {
            found = i;
        } else {
            break;
        }
    }

    if (found !== activeLyricIndex && found >= 0) {
        activeLyricIndex = found;
        const containers = ['np-lyrics-scroll-area', 'lyrics-modal-scroll-area'];
        containers.forEach(cid => {
            const c = document.getElementById(cid);
            if (!c) return;
            c.querySelectorAll('.lyric-line.active').forEach(el => el.classList.remove('active'));
            const activeEl = document.getElementById(`${cid}-line-${found}`);
            if (activeEl) {
                activeEl.classList.add('active');
                activeEl.scrollIntoView({ behavior: 'smooth', block: 'center' });
            }
        });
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
                <img src="${track.artworkUrl || '../assets/icon.png'}" class="featured-art" alt="${track.title}" onerror="window.handleArtworkError(this)">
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
            <img src="${track.artworkUrl || '../assets/icon.png'}" class="track-row-art" alt="${track.title}" onerror="window.handleArtworkError(this)">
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

    // Record into Recently Played history (matching RecentlyPlayedDao.kt)
    const existingIdx = recentlyPlayedTracks.findIndex(t => t.id === track.id);
    if (existingIdx >= 0) {
        recentlyPlayedTracks.splice(existingIdx, 1);
    }
    recentlyPlayedTracks.unshift(track);
    if (recentlyPlayedTracks.length > 30) {
        recentlyPlayedTracks.pop();
    }
    localStorage.setItem('hike_recently_played', JSON.stringify(recentlyPlayedTracks));

    // Initialize Web Audio pipeline on first playback user gesture
    initAudioPipeline();
    if (audioCtx && audioCtx.state === 'suspended') {
        audioCtx.resume();
    }

    // Sync Player UI
    if (mpArt) mpArt.src = track.artworkUrl || '../assets/icon.png';
    if (mpTitle) mpTitle.textContent = track.title;
    if (mpArtist) mpArtist.textContent = track.artist;
    if (mpCodec) mpCodec.textContent = '...';
    updatePlayPauseUI(false);

    // Sync NowPlaying Overlay UI
    if (npArtwork) npArtwork.src = track.artworkUrl || '../assets/icon.png';
    if (npTitle) npTitle.textContent = track.title;
    if (npArtist) npArtist.textContent = track.artist;
    if (npAlbumText) npAlbumText.textContent = (track.album || 'HIKE MUSIC').toUpperCase();
    const tierBadge = getBadgeForTier(currentQuality);
    if (npTierBadge) npTierBadge.textContent = tierBadge;
    if (npTierBadgeOverlay) npTierBadgeOverlay.textContent = tierBadge;
    updateLikeButtons();
    updateShuffleRepeatUI();

    // Trigger Synchronized Lyrics resolution from LRCLIB
    loadLyricsForTrack(track);

    try {
        const streamData = await ipcRenderer.invoke('resolve-stream', {
            videoId: track.id,
            qualityTier: currentQuality
        });

        if (streamData && streamData.url) {
            audio.src = streamData.url;
            audio.play();
            isPlaying = true;
            updatePlayPauseUI(true);
            if (mpCodec) mpCodec.textContent = streamData.audioFormat?.includes('AAC') ? 'AAC' : 'OPUS';
            const fmt = streamData.audioFormat || tierBadge;
            if (npTierBadge) npTierBadge.textContent = fmt;
            if (npTierBadgeOverlay) npTierBadgeOverlay.textContent = fmt;

            stats.songsPlayed = (stats.songsPlayed || 0) + 1;
            localStorage.setItem('hike_user_stats', JSON.stringify(stats));
        } else {
            if (mpCodec) mpCodec.textContent = 'ERR';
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

function updatePlayPauseUI(playing) {
    const playSvg = '<path d="M8 5v14l11-7z"/>';
    const pauseSvg = '<path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/>';
    const svg = playing ? pauseSvg : playSvg;
    if (mpPlayIcon) mpPlayIcon.innerHTML = svg;
    if (npOverlayPlayIcon) npOverlayPlayIcon.innerHTML = svg;
}

function updateShuffleRepeatUI() {
    if (mpShuffleBtn) mpShuffleBtn.classList.toggle('active', isShuffle);
    if (npOverlayShuffle) npOverlayShuffle.classList.toggle('active', isShuffle);

    if (mpRepeatBtn) {
        mpRepeatBtn.classList.toggle('active', repeatMode > 0);
        mpRepeatBtn.title = repeatMode === 2 ? 'Repeat One' : (repeatMode === 1 ? 'Repeat All' : 'Repeat Off');
    }
    if (npOverlayRepeat) {
        npOverlayRepeat.classList.toggle('active', repeatMode > 0);
        npOverlayRepeat.title = repeatMode === 2 ? 'Repeat One' : (repeatMode === 1 ? 'Repeat All' : 'Repeat Off');
    }
}

// Audio Engine Listeners
audio.addEventListener('play', () => {
    isPlaying = true;
    updatePlayPauseUI(true);
    if (audioCtx && audioCtx.state === 'suspended') {
        audioCtx.resume();
    }
});

audio.addEventListener('pause', () => {
    isPlaying = false;
    updatePlayPauseUI(false);
});

audio.addEventListener('ended', () => {
    playNext();
});

audio.addEventListener('timeupdate', () => {
    if (!isNaN(audio.duration) && audio.duration > 0) {
        const progress = (audio.currentTime / audio.duration) * 100;
        
        // Bottom player bar
        if (mpProgressFill) mpProgressFill.style.width = `${progress}%`;
        if (mpScrubber) mpScrubber.value = progress;
        if (mpTimeElapsed) mpTimeElapsed.textContent = formatTime(audio.currentTime);
        if (mpTimeTotal) mpTimeTotal.textContent = formatTime(audio.duration);

        // Overlay scrubber & times
        if (npOverlayProgressFill) npOverlayProgressFill.style.width = `${progress}%`;
        if (npOverlayScrubber) npOverlayScrubber.value = progress;
        if (npTimeElapsedOverlay) npTimeElapsedOverlay.textContent = formatTime(audio.currentTime);
        if (npTimeRemainingOverlay) {
            const remSecs = Math.max(0, audio.duration - audio.currentTime);
            npTimeRemainingOverlay.textContent = `-${formatTime(remSecs)}`;
        }

        // Live synchronized lyrics highlighting
        updateLyricsHighlight(audio.currentTime);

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

// Bottom Bar Player Buttons
if (mpPlayBtn) mpPlayBtn.addEventListener('click', togglePlayPause);
if (mpNextBtn) mpNextBtn.addEventListener('click', playNext);
if (mpPrevBtn) mpPrevBtn.addEventListener('click', playPrevious);

// Overlay Media Buttons (Squircles + Giant Slab)
if (npOverlayPlay) npOverlayPlay.addEventListener('click', togglePlayPause);
if (npOverlayNext) npOverlayNext.addEventListener('click', playNext);
if (npOverlayPrev) npOverlayPrev.addEventListener('click', playPrevious);

// Scrubber seek (Bottom Bar & Overlay)
if (mpScrubber) {
    mpScrubber.addEventListener('input', () => {
        if (!isNaN(audio.duration)) {
            audio.currentTime = (mpScrubber.value / 100) * audio.duration;
        }
    });
}

if (npOverlayScrubber) {
    npOverlayScrubber.addEventListener('input', () => {
        if (!isNaN(audio.duration)) {
            audio.currentTime = (npOverlayScrubber.value / 100) * audio.duration;
        }
    });
}

// Expand & Collapse NowPlaying Overlay
btnExpandArtwork.addEventListener('click', () => npOverlay.classList.add('expanded'));
btnExpandNowplaying.addEventListener('click', () => npOverlay.classList.add('expanded'));
npBtnCollapse.addEventListener('click', () => npOverlay.classList.remove('expanded'));

// Shuffle & Repeat Controls
function toggleShuffle() {
    isShuffle = !isShuffle;
    updateShuffleRepeatUI();
}

function cycleRepeat() {
    repeatMode = (repeatMode + 1) % 3;
    updateShuffleRepeatUI();
}

if (mpShuffleBtn) mpShuffleBtn.addEventListener('click', toggleShuffle);
if (npOverlayShuffle) npOverlayShuffle.addEventListener('click', toggleShuffle);

if (mpRepeatBtn) mpRepeatBtn.addEventListener('click', cycleRepeat);
if (npOverlayRepeat) npOverlayRepeat.addEventListener('click', cycleRepeat);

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
        if (curatedSectionTitle) curatedSectionTitle.textContent = cleanQuery;
        if (tasteDominantLangBadge) tasteDominantLangBadge.textContent = 'EXPLORE';
        if (tasteSummarySubtitle) tasteSummarySubtitle.textContent = `Trending curated tracks for "${cleanQuery}"`;

        if (verticalCurated) {
            verticalCurated.innerHTML = '<div style="color: var(--text-secondary); padding: 20px;">Fetching tracks...</div>';
        }
        const results = await ipcRenderer.invoke('search-music', cleanQuery);
        currentRecommendedTracks = results;
        renderTracksGrid(results, verticalCurated);
    });
});

// Taste Filter Chips (HomeScreen.kt)
document.querySelectorAll('.taste-chip').forEach(chip => {
    chip.addEventListener('click', () => {
        document.querySelectorAll('.taste-chip').forEach(c => c.classList.remove('active'));
        chip.classList.add('active');

        const taste = chip.getAttribute('data-taste');
        loadHomeFeeds(taste);
    });
});

// Play All Recommended Tracks Button (HomeScreen.kt line 1113)
if (btnPlayAllRecommended) {
    btnPlayAllRecommended.addEventListener('click', () => {
        if (currentRecommendedTracks && currentRecommendedTracks.length > 0) {
            playTrack(currentRecommendedTracks[0], currentRecommendedTracks, 0);
        }
    });
}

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
    sheetLyrics.classList.add('active');
    if (lyricsModalScrollArea) {
        const activeLine = lyricsModalScrollArea.querySelector('.lyric-line.active');
        if (activeLine) activeLine.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }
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
