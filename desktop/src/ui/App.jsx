import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Theme } from '@astryxdesign/core/theme';
import { AppShell } from '@astryxdesign/core/AppShell';
import { TopNav } from '@astryxdesign/core/TopNav';
import { SideNav, SideNavHeading, SideNavSection, SideNavItem } from '@astryxdesign/core/SideNav';
import { VStack } from '@astryxdesign/core/VStack';
import { HStack } from '@astryxdesign/core/HStack';
import { Grid } from '@astryxdesign/core/Grid';
import { Section } from '@astryxdesign/core/Section';
import { Card } from '@astryxdesign/core/Card';
import { Heading } from '@astryxdesign/core/Heading';
import { Text } from '@astryxdesign/core/Text';
import { Button } from '@astryxdesign/core/Button';
import { Badge } from '@astryxdesign/core/Badge';
import { Avatar } from '@astryxdesign/core/Avatar';
import { List, ListItem } from '@astryxdesign/core/List';
import { TextInput } from '@astryxdesign/core/TextInput';
import { TabList, Tab } from '@astryxdesign/core/TabList';
import { SegmentedControl, SegmentedControlItem } from '@astryxdesign/core/SegmentedControl';
import { Divider } from '@astryxdesign/core/Divider';
import {
  HomeIcon,
  MagnifyingGlassIcon,
  RectangleStackIcon,
  UserCircleIcon,
  Cog6ToothIcon,
  AdjustmentsVerticalIcon,
  SparklesIcon,
  BoltIcon,
  MinusIcon,
  Square2StackIcon,
  XMarkIcon,
  PhotoIcon,
  PlusIcon,
} from '@heroicons/react/24/outline';

import { themes, defaultThemeSlug } from '../astryx-themes';
import {
  minimizeWindow,
  maximizeWindow,
  closeWindow,
  onWindowMaximizedChange,
  getCuratedTracks,
  searchYouTube,
  resolveStreamUrl,
  fetchLyrics,
} from './ipc';
import {
  QUALITY_TIERS,
  WebAudioProcessor,
  getBadgeForTier,
  parseLrc,
} from './audioEngine';
import { TrackRow } from './components/TrackRow';
import { TrackGridCard } from './components/TrackGridCard';
import { PlayerBar } from './components/PlayerBar';
import {
  SpeedDialog,
  EqualizerDialog,
  SpatialDialog,
  LyricsDialog,
  QueueDialog,
  NowPlayingDialog,
  PlaylistPickerDialog,
} from './components/AudioDialogs';

const MOOD_TABS = [
  { id: 'all', label: 'All', query: '' },
  { id: 'chill', label: 'Chill', query: 'chill lofi beats music' },
  { id: 'workout', label: 'Workout', query: 'high energy workout phonk electronic' },
  { id: 'focus', label: 'Focus', query: 'ambient focus instrumental study' },
  { id: 'party', label: 'Party', query: 'top dance pop hits remix' },
  { id: 'spatial', label: 'Dolby Atmos', query: '8d spatial dolby atmos audio music' },
];

function readStorage(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) : fallback;
  } catch {
    return fallback;
  }
}

export function App() {
  const [activeNav, setActiveNav] = useState('home');
  const [themeMode, setThemeMode] = useState(() => localStorage.getItem('hike_theme') || 'light');
  const [qualityTier, setQualityTier] = useState(() => localStorage.getItem('hike_quality') || 'MASTER');
  const [isMaximized, setIsMaximized] = useState(false);

  // User profile & stats
  const [profileName, setProfileName] = useState(() => localStorage.getItem('hike_profile_name') || 'Akhil');
  const [profileAvatar, setProfileAvatar] = useState(() => localStorage.getItem('hike_profile_avatar') || '');
  const [stats, setStats] = useState(() => readStorage('hike_stats', { songsPlayed: 0, minutesListened: 0 }));

  // Library state
  const [likedTracks, setLikedTracks] = useState(() => readStorage('hike_liked', []));
  const [recentTracks, setRecentTracks] = useState(() => readStorage('hike_recent', []));
  const [playlists, setPlaylists] = useState(() => readStorage('hike_playlists', []));
  const [libraryTab, setLibraryTab] = useState('liked');
  const [newPlaylistName, setNewPlaylistName] = useState('');

  // Home & Search state
  const [moodTab, setMoodTab] = useState('all');
  const [homeTracks, setHomeTracks] = useState([]);
  const [isLoadingHome, setIsLoadingHome] = useState(true);
  const [searchQuery, setSearchQuery] = useState('');
  const [searchResults, setSearchResults] = useState([]);
  const [recentSearches, setRecentSearches] = useState(() => readStorage('hike_searches', []));
  const [isSearching, setIsSearching] = useState(false);

  // Playback state
  const [queue, setQueue] = useState([]);
  const [currentTrack, setCurrentTrack] = useState(null);
  const [isPlaying, setIsPlaying] = useState(false);
  const [isShuffle, setIsShuffle] = useState(false);
  const [repeatMode, setRepeatMode] = useState('off');
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState(0);
  const [volume, setVolume] = useState(() => parseFloat(localStorage.getItem('hike_volume') || '0.85'));
  const [playbackSpeed, setPlaybackSpeed] = useState(() =>
    parseFloat(localStorage.getItem('hike_playback_speed') || '1.0')
  );
  const [codecLabel, setCodecLabel] = useState('');

  // Audio DSP state
  const [eqEnabled, setEqEnabled] = useState(() => localStorage.getItem('hike_eq_enabled') !== 'false');
  const [eqGains, setEqGains] = useState(() => readStorage('hike_eq_gains', [0, 0, 0, 0, 0]));
  const [spatialOn, setSpatialOn] = useState(() => localStorage.getItem('hike_spatial') === 'true');
  const [spatialWidth, setSpatialWidth] = useState(() =>
    parseFloat(localStorage.getItem('hike_spatial_width') || '1.0')
  );

  // Lyrics & Dialogs
  const [lyricsState, setLyricsState] = useState({ isLoading: false, synced: [], plain: '' });
  const [isSpeedOpen, setIsSpeedOpen] = useState(false);
  const [isEqOpen, setIsEqOpen] = useState(false);
  const [isSpatialOpen, setIsSpatialOpen] = useState(false);
  const [isLyricsOpen, setIsLyricsOpen] = useState(false);
  const [isQueueOpen, setIsQueueOpen] = useState(false);
  const [isNowPlayingOpen, setIsNowPlayingOpen] = useState(false);
  const [playlistPickerTrack, setPlaylistPickerTrack] = useState(null);

  const audioRef = useRef(null);
  const dspRef = useRef(null);
  const fileInputRef = useRef(null);

  // Initialize HTML5 Audio & Web Audio DSP once
  useEffect(() => {
    const audio = new Audio();
    audio.crossOrigin = 'anonymous';
    audio.volume = volume;
    audio.playbackRate = playbackSpeed;
    audio.preservesPitch = true;
    audioRef.current = audio;
    dspRef.current = new WebAudioProcessor(audio);

    const onTimeUpdate = () => setCurrentTime(audio.currentTime || 0);
    const onLoadedMetadata = () => setDuration(audio.duration || 0);
    const onPlay = () => setIsPlaying(true);
    const onPause = () => setIsPlaying(false);

    audio.addEventListener('timeupdate', onTimeUpdate);
    audio.addEventListener('loadedmetadata', onLoadedMetadata);
    audio.addEventListener('play', onPlay);
    audio.addEventListener('pause', onPause);

    const unsubMax = onWindowMaximizedChange(setIsMaximized);

    return () => {
      audio.pause();
      audio.removeEventListener('timeupdate', onTimeUpdate);
      audio.removeEventListener('loadedmetadata', onLoadedMetadata);
      audio.removeEventListener('play', onPlay);
      audio.removeEventListener('pause', onPause);
      unsubMax();
    };
  }, []);

  // Listening minutes tracker
  useEffect(() => {
    if (!isPlaying) return undefined;
    const timer = setInterval(() => {
      setStats((prev) => {
        const next = { ...prev, minutesListened: (prev.minutesListened || 0) + 0.25 };
        localStorage.setItem('hike_stats', JSON.stringify(next));
        return next;
      });
    }, 15000);
    return () => clearInterval(timer);
  }, [isPlaying]);

  // Persist user preferences
  useEffect(() => {
    localStorage.setItem('hike_theme', themeMode);
  }, [themeMode]);

  useEffect(() => {
    localStorage.setItem('hike_quality', qualityTier);
  }, [qualityTier]);

  useEffect(() => {
    localStorage.setItem('hike_profile_name', profileName);
  }, [profileName]);

  useEffect(() => {
    if (audioRef.current) {
      audioRef.current.volume = volume;
    }
    localStorage.setItem('hike_volume', String(volume));
  }, [volume]);

  useEffect(() => {
    if (audioRef.current) {
      audioRef.current.playbackRate = playbackSpeed;
      audioRef.current.preservesPitch = true;
    }
    localStorage.setItem('hike_playback_speed', String(playbackSpeed));
  }, [playbackSpeed]);

  useEffect(() => {
    dspRef.current?.applyEq(eqEnabled, eqGains);
    localStorage.setItem('hike_eq_enabled', String(eqEnabled));
    localStorage.setItem('hike_eq_gains', JSON.stringify(eqGains));
  }, [eqEnabled, eqGains]);

  useEffect(() => {
    dspRef.current?.applySpatial(spatialOn, spatialWidth);
    localStorage.setItem('hike_spatial', String(spatialOn));
    localStorage.setItem('hike_spatial_width', String(spatialWidth));
  }, [spatialOn, spatialWidth]);

  // Load home feeds by mood tab
  useEffect(() => {
    let active = true;
    async function loadHome() {
      setIsLoadingHome(true);
      try {
        const selectedMood = MOOD_TABS.find((t) => t.id === moodTab);
        const tracks =
          selectedMood && selectedMood.query
            ? await searchYouTube(selectedMood.query)
            : await getCuratedTracks();
        if (active) setHomeTracks(tracks);
      } finally {
        if (active) setIsLoadingHome(false);
      }
    }
    loadHome();
    return () => {
      active = false;
    };
  }, [moodTab]);

  const likedIds = useMemo(() => new Set(likedTracks.map((t) => t.id)), [likedTracks]);

  async function playTrack(track, trackList = null) {
    if (!track || !audioRef.current) return;
    dspRef.current?.initIfNeeded();
    dspRef.current?.applyEq(eqEnabled, eqGains);
    dspRef.current?.applySpatial(spatialOn, spatialWidth);

    if (trackList && trackList.length > 0) {
      setQueue(trackList);
    } else if (!queue.some((t) => t.id === track.id)) {
      setQueue((prev) => [track, ...prev]);
    }

    setCurrentTrack(track);
    setCodecLabel('Loading...');
    setLyricsState({ isLoading: true, synced: [], plain: '' });

    // Record history & stats
    setRecentTracks((prev) => {
      const next = [track, ...prev.filter((t) => t.id !== track.id)].slice(0, 40);
      localStorage.setItem('hike_recent', JSON.stringify(next));
      return next;
    });
    setStats((prev) => {
      const next = { ...prev, songsPlayed: (prev.songsPlayed || 0) + 1 };
      localStorage.setItem('hike_stats', JSON.stringify(next));
      return next;
    });

    // Fetch lyrics asynchronously
    fetchLyrics(track.title, track.artist, 0)
      .then((res) => {
        if (!res) {
          setLyricsState({ isLoading: false, synced: [], plain: '' });
          return;
        }
        const synced = res.syncedLyrics ? parseLrc(res.syncedLyrics) : [];
        setLyricsState({ isLoading: false, synced, plain: res.plainLyrics || '' });
      })
      .catch(() => setLyricsState({ isLoading: false, synced: [], plain: '' }));

    const streamData = await resolveStreamUrl(track.id, qualityTier);
    if (streamData?.url && audioRef.current) {
      audioRef.current.src = streamData.url;
      audioRef.current.playbackRate = playbackSpeed;
      audioRef.current.preservesPitch = true;
      await audioRef.current.play().catch(() => {});
      setCodecLabel(streamData.audioFormat || getBadgeForTier(qualityTier));
    } else {
      setCodecLabel('Unavailable');
    }
  }

  function handleNext() {
    if (!queue.length || !currentTrack) return;
    if (repeatMode === 'one') {
      if (audioRef.current) {
        audioRef.current.currentTime = 0;
        audioRef.current.play().catch(() => {});
      }
      return;
    }
    if (isShuffle) {
      const nextIdx = Math.floor(Math.random() * queue.length);
      playTrack(queue[nextIdx]);
      return;
    }
    const idx = queue.findIndex((t) => t.id === currentTrack.id);
    const nextIdx = idx + 1;
    if (nextIdx < queue.length) {
      playTrack(queue[nextIdx]);
    } else if (repeatMode === 'all') {
      playTrack(queue[0]);
    }
  }

  function handlePrev() {
    if (!queue.length || !currentTrack) return;
    if (audioRef.current && audioRef.current.currentTime > 3) {
      audioRef.current.currentTime = 0;
      return;
    }
    const idx = queue.findIndex((t) => t.id === currentTrack.id);
    const prevIdx = idx > 0 ? idx - 1 : queue.length - 1;
    playTrack(queue[prevIdx]);
  }

  // Handle track ended event with latest state
  useEffect(() => {
    const audio = audioRef.current;
    if (!audio) return undefined;
    const onEnded = () => handleNext();
    audio.addEventListener('ended', onEnded);
    return () => audio.removeEventListener('ended', onEnded);
  });

  function togglePlay() {
    if (!audioRef.current || !currentTrack) return;
    dspRef.current?.initIfNeeded();
    if (audioRef.current.paused) {
      audioRef.current.play().catch(() => {});
    } else {
      audioRef.current.pause();
    }
  }

  function toggleLike(track) {
    setLikedTracks((prev) => {
      const exists = prev.some((t) => t.id === track.id);
      const next = exists ? prev.filter((t) => t.id !== track.id) : [track, ...prev];
      localStorage.setItem('hike_liked', JSON.stringify(next));
      return next;
    });
  }

  function addToQueue(track) {
    setQueue((prev) => (prev.some((t) => t.id === track.id) ? prev : [...prev, track]));
  }

  function createPlaylist(name, initialTrack = null) {
    const nextPl = {
      id: `${Date.now()}`,
      name,
      tracks: initialTrack ? [initialTrack] : [],
    };
    setPlaylists((prev) => {
      const next = [nextPl, ...prev];
      localStorage.setItem('hike_playlists', JSON.stringify(next));
      return next;
    });
  }

  function addTrackToPlaylist(playlistId, track) {
    setPlaylists((prev) => {
      const next = prev.map((pl) => {
        if (pl.id !== playlistId) return pl;
        if (pl.tracks.some((t) => t.id === track.id)) return pl;
        return { ...pl, tracks: [...pl.tracks, track] };
      });
      localStorage.setItem('hike_playlists', JSON.stringify(next));
      return next;
    });
  }

  async function runSearch(queryText) {
    const q = queryText.trim();
    if (!q) return;
    setActiveNav('search');
    setSearchQuery(q);
    setIsSearching(true);
    setRecentSearches((prev) => {
      const next = [q, ...prev.filter((item) => item !== q)].slice(0, 8);
      localStorage.setItem('hike_searches', JSON.stringify(next));
      return next;
    });
    try {
      const results = await searchYouTube(q);
      setSearchResults(results);
    } finally {
      setIsSearching(false);
    }
  }

  function handleAvatarFileChange(e) {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        setProfileAvatar(reader.result);
        localStorage.setItem('hike_profile_avatar', reader.result);
      }
    };
    reader.readAsDataURL(file);
  }

  const topNav = (
    <TopNav
      label="HikeMusic Top Navigation"
      heading={
        <HStack gap={2} align="center" className="app-drag-region">
          <Heading level={5}>HikeMusic</Heading>
          <Badge label="Astryx Edition" variant="info" />
        </HStack>
      }
      centerContent={
        <HStack gap={2} align="center" className="hm-top-search app-no-drag">
          <TextInput
            label="Search tracks"
            isLabelHidden
            type="search"
            placeholder="Search songs, artists, albums..."
            startIcon="search"
            hasClear
            value={searchQuery}
            width="100%"
            onChange={(val) => setSearchQuery(val)}
            onEnter={() => runSearch(searchQuery)}
          />
        </HStack>
      }
      endContent={
        <HStack gap={1} align="center" className="app-no-drag">
          <Button
            label="Minimize"
            variant="ghost"
            size="sm"
            isIconOnly
            icon={<MinusIcon width={16} />}
            onClick={minimizeWindow}
          />
          <Button
            label={isMaximized ? 'Restore' : 'Maximize'}
            variant="ghost"
            size="sm"
            isIconOnly
            icon={<Square2StackIcon width={15} />}
            onClick={maximizeWindow}
          />
          <Button
            label="Close"
            variant="ghost"
            size="sm"
            isIconOnly
            icon={<XMarkIcon width={16} />}
            onClick={closeWindow}
          />
        </HStack>
      }
    />
  );

  const sideNav = (
    <SideNav
      collapsible
      header={
        <SideNavHeading
          heading="HikeMusic"
          subheading={getBadgeForTier(qualityTier)}
        />
      }
      footer={
        <SideNavItem
          label={profileName}
          icon={<Avatar src={profileAvatar} name={profileName} size={24} tooltip={false} />}
          isSelected={activeNav === 'profile'}
          onClick={() => setActiveNav('profile')}
        />
      }
    >
      <SideNavSection title="Browse">
        <SideNavItem
          label="Home"
          icon={<HomeIcon width={18} />}
          isSelected={activeNav === 'home'}
          onClick={() => setActiveNav('home')}
        />
        <SideNavItem
          label="Search"
          icon={<MagnifyingGlassIcon width={18} />}
          isSelected={activeNav === 'search'}
          onClick={() => setActiveNav('search')}
        />
        <SideNavItem
          label="Library"
          icon={<RectangleStackIcon width={18} />}
          isSelected={activeNav === 'library'}
          endContent={likedTracks.length > 0 ? <Badge label={likedTracks.length} /> : undefined}
          onClick={() => setActiveNav('library')}
        />
      </SideNavSection>

      <SideNavSection title="Audio Engine">
        <SideNavItem
          label="Playback Speed"
          icon={<BoltIcon width={18} />}
          endContent={<Badge label={`${playbackSpeed.toFixed(2)}x`} />}
          onClick={() => setIsSpeedOpen(true)}
        />
        <SideNavItem
          label="Equalizer"
          icon={<AdjustmentsVerticalIcon width={18} />}
          endContent={<Badge label={eqEnabled ? 'ON' : 'OFF'} />}
          onClick={() => setIsEqOpen(true)}
        />
        <SideNavItem
          label="Dolby Atmos"
          icon={<SparklesIcon width={18} />}
          endContent={<Badge label={spatialOn ? 'ON' : 'OFF'} />}
          onClick={() => setIsSpatialOpen(true)}
        />
      </SideNavSection>

      <SideNavSection title="Account">
        <SideNavItem
          label="Profile"
          icon={<UserCircleIcon width={18} />}
          isSelected={activeNav === 'profile'}
          onClick={() => setActiveNav('profile')}
        />
        <SideNavItem
          label="Settings"
          icon={<Cog6ToothIcon width={18} />}
          isSelected={activeNav === 'settings'}
          onClick={() => setActiveNav('settings')}
        />
      </SideNavSection>
    </SideNav>
  );

  return (
    <Theme theme={themes[defaultThemeSlug]} mode={themeMode}>
      <AppShell topNav={topNav} sideNav={sideNav} height="fill" contentPadding={0}>
        <VStack className="hm-shell-frame" gap={0}>
          <VStack className="hm-content-scroll" padding={5} gap={5}>
            {activeNav === 'home' && (
              <VStack gap={5}>
                <HStack justify="space-between" align="center" wrap="wrap" gap={3}>
                  <VStack gap={0.5}>
                    <Heading level={2}>Welcome back, {profileName}</Heading>
                    <Text color="secondary">
                      Stream lossless-grade audio with 5-band EQ, spatial audio, and custom speed.
                    </Text>
                  </VStack>
                  <Badge label={getBadgeForTier(qualityTier)} variant="info" />
                </HStack>

                <TabList value={moodTab} onChange={setMoodTab} hasDivider>
                  {MOOD_TABS.map((m) => (
                    <Tab key={m.id} value={m.id} label={m.label} />
                  ))}
                </TabList>

                {isLoadingHome ? (
                  <Text color="secondary">Loading tracks...</Text>
                ) : (
                  <>
                    <Section variant="transparent" padding={0}>
                      <VStack gap={3}>
                        <Heading level={4}>Quick Picks</Heading>
                        <Grid minColumnWidth={240} gap={3}>
                          {homeTracks.slice(0, 6).map((track) => (
                            <TrackGridCard
                              key={track.id}
                              track={track}
                              isCurrentTrack={currentTrack?.id === track.id}
                              isLiked={likedIds.has(track.id)}
                              onPlay={(t) => playTrack(t, homeTracks)}
                              onToggleLike={toggleLike}
                            />
                          ))}
                        </Grid>
                      </VStack>
                    </Section>

                    <Section variant="section" padding={4}>
                      <VStack gap={3}>
                        <Heading level={4}>Recommended Tracks</Heading>
                        <List dividers>
                          {homeTracks.map((track) => (
                            <TrackRow
                              key={track.id}
                              track={track}
                              isCurrentTrack={currentTrack?.id === track.id}
                              isLiked={likedIds.has(track.id)}
                              onPlay={(t) => playTrack(t, homeTracks)}
                              onToggleLike={toggleLike}
                              onAddToQueue={addToQueue}
                              onAddToPlaylist={(t) => setPlaylistPickerTrack(t)}
                            />
                          ))}
                        </List>
                      </VStack>
                    </Section>
                  </>
                )}
              </VStack>
            )}

            {activeNav === 'search' && (
              <VStack gap={4}>
                <Heading level={2}>Search Music</Heading>
                <HStack gap={2} align="end">
                  <TextInput
                    label="Search YouTube Music"
                    placeholder="Type a song, artist, or album..."
                    startIcon="search"
                    hasClear
                    value={searchQuery}
                    width="100%"
                    onChange={(val) => setSearchQuery(val)}
                    onEnter={() => runSearch(searchQuery)}
                  />
                  <Button
                    label="Search"
                    variant="primary"
                    isLoading={isSearching}
                    onClick={() => runSearch(searchQuery)}
                  />
                </HStack>

                {recentSearches.length > 0 && (
                  <HStack gap={1.5} wrap="wrap" align="center">
                    <Text type="supporting" color="secondary">
                      Recent:
                    </Text>
                    {recentSearches.map((q) => (
                      <Button
                        key={q}
                        label={q}
                        size="sm"
                        variant="secondary"
                        onClick={() => runSearch(q)}
                      />
                    ))}
                  </HStack>
                )}

                <Section variant="section" padding={4}>
                  {isSearching ? (
                    <Text color="secondary">Searching YouTube Music...</Text>
                  ) : searchResults.length === 0 ? (
                    <Text color="secondary">
                      Enter a query above to search tracks, albums, and spatial mixes.
                    </Text>
                  ) : (
                    <List dividers>
                      {searchResults.map((track) => (
                        <TrackRow
                          key={track.id}
                          track={track}
                          isCurrentTrack={currentTrack?.id === track.id}
                          isLiked={likedIds.has(track.id)}
                          onPlay={(t) => playTrack(t, searchResults)}
                          onToggleLike={toggleLike}
                          onAddToQueue={addToQueue}
                          onAddToPlaylist={(t) => setPlaylistPickerTrack(t)}
                        />
                      ))}
                    </List>
                  )}
                </Section>
              </VStack>
            )}

            {activeNav === 'library' && (
              <VStack gap={4}>
                <Heading level={2}>Your Library</Heading>

                <TabList value={libraryTab} onChange={setLibraryTab} hasDivider>
                  <Tab
                    value="liked"
                    label="Liked Songs"
                    endContent={<Badge label={likedTracks.length} />}
                  />
                  <Tab
                    value="recent"
                    label="Recently Played"
                    endContent={<Badge label={recentTracks.length} />}
                  />
                  <Tab
                    value="playlists"
                    label="Playlists"
                    endContent={<Badge label={playlists.length} />}
                  />
                </TabList>

                {libraryTab === 'liked' && (
                  <Section variant="section" padding={4}>
                    {likedTracks.length === 0 ? (
                      <Text color="secondary">No liked songs yet.</Text>
                    ) : (
                      <List dividers>
                        {likedTracks.map((track) => (
                          <TrackRow
                            key={track.id}
                            track={track}
                            isCurrentTrack={currentTrack?.id === track.id}
                            isLiked
                            onPlay={(t) => playTrack(t, likedTracks)}
                            onToggleLike={toggleLike}
                            onAddToQueue={addToQueue}
                            onAddToPlaylist={(t) => setPlaylistPickerTrack(t)}
                          />
                        ))}
                      </List>
                    )}
                  </Section>
                )}

                {libraryTab === 'recent' && (
                  <Section variant="section" padding={4}>
                    {recentTracks.length === 0 ? (
                      <Text color="secondary">No recently played tracks yet.</Text>
                    ) : (
                      <List dividers>
                        {recentTracks.map((track) => (
                          <TrackRow
                            key={track.id}
                            track={track}
                            isCurrentTrack={currentTrack?.id === track.id}
                            isLiked={likedIds.has(track.id)}
                            onPlay={(t) => playTrack(t, recentTracks)}
                            onToggleLike={toggleLike}
                            onAddToQueue={addToQueue}
                            onAddToPlaylist={(t) => setPlaylistPickerTrack(t)}
                          />
                        ))}
                      </List>
                    )}
                  </Section>
                )}

                {libraryTab === 'playlists' && (
                  <VStack gap={4}>
                    <HStack gap={2} align="end">
                      <TextInput
                        label="Create New Playlist"
                        placeholder="e.g. Late Night Coding"
                        value={newPlaylistName}
                        width={320}
                        onChange={(val) => setNewPlaylistName(val)}
                      />
                      <Button
                        label="Create Playlist"
                        variant="primary"
                        icon={<PlusIcon width={16} />}
                        isDisabled={!newPlaylistName.trim()}
                        onClick={() => {
                          createPlaylist(newPlaylistName.trim());
                          setNewPlaylistName('');
                        }}
                      />
                    </HStack>

                    {playlists.length === 0 ? (
                      <Text color="secondary">No playlists created yet.</Text>
                    ) : (
                      <VStack gap={3}>
                        {playlists.map((pl) => (
                          <Section key={pl.id} variant="section" padding={4}>
                            <VStack gap={2}>
                              <HStack justify="space-between" align="center">
                                <Heading level={4}>{pl.name}</Heading>
                                <HStack gap={2}>
                                  <Badge label={`${pl.tracks.length} tracks`} />
                                  <Button
                                    label="Play All"
                                    size="sm"
                                    variant="primary"
                                    isDisabled={pl.tracks.length === 0}
                                    onClick={() => playTrack(pl.tracks[0], pl.tracks)}
                                  />
                                </HStack>
                              </HStack>
                              {pl.tracks.length > 0 && (
                                <List dividers>
                                  {pl.tracks.map((track) => (
                                    <TrackRow
                                      key={track.id}
                                      track={track}
                                      isCurrentTrack={currentTrack?.id === track.id}
                                      isLiked={likedIds.has(track.id)}
                                      onPlay={(t) => playTrack(t, pl.tracks)}
                                      onToggleLike={toggleLike}
                                    />
                                  ))}
                                </List>
                              )}
                            </VStack>
                          </Section>
                        ))}
                      </VStack>
                    )}
                  </VStack>
                )}
              </VStack>
            )}

            {activeNav === 'profile' && (
              <VStack gap={5}>
                <Heading level={2}>Profile & Listening Stats</Heading>
                <Section variant="section" padding={5}>
                  <HStack gap={5} align="center" wrap="wrap">
                    <Avatar src={profileAvatar} name={profileName} size={96} tooltip={false} />
                    <VStack gap={3}>
                      <TextInput
                        label="Display Name"
                        value={profileName}
                        width={280}
                        onChange={(val) => setProfileName(val)}
                      />
                      <HStack gap={2}>
                        <input
                          ref={fileInputRef}
                          type="file"
                          accept="image/*"
                          className=""
                          style={{ display: 'none' }}
                          onChange={handleAvatarFileChange}
                        />
                        <Button
                          label="Upload Custom Photo"
                          variant="secondary"
                          icon={<PhotoIcon width={16} />}
                          onClick={() => fileInputRef.current?.click()}
                        />
                        {profileAvatar && (
                          <Button
                            label="Remove Photo"
                            variant="ghost"
                            onClick={() => {
                              setProfileAvatar('');
                              localStorage.removeItem('hike_profile_avatar');
                            }}
                          />
                        )}
                      </HStack>
                    </VStack>
                  </HStack>
                </Section>

                <Grid minColumnWidth={180} gap={3}>
                  <Card padding={4}>
                    <VStack gap={1}>
                      <Text type="supporting" color="secondary">
                        Songs Played
                      </Text>
                      <Heading level={2}>{stats.songsPlayed || 0}</Heading>
                    </VStack>
                  </Card>
                  <Card padding={4}>
                    <VStack gap={1}>
                      <Text type="supporting" color="secondary">
                        Minutes Listened
                      </Text>
                      <Heading level={2}>{Math.floor(stats.minutesListened || 0)}</Heading>
                    </VStack>
                  </Card>
                  <Card padding={4}>
                    <VStack gap={1}>
                      <Text type="supporting" color="secondary">
                        Liked Tracks
                      </Text>
                      <Heading level={2}>{likedTracks.length}</Heading>
                    </VStack>
                  </Card>
                  <Card padding={4}>
                    <VStack gap={1}>
                      <Text type="supporting" color="secondary">
                        Active Tier
                      </Text>
                      <Heading level={4}>{getBadgeForTier(qualityTier)}</Heading>
                    </VStack>
                  </Card>
                </Grid>
              </VStack>
            )}

            {activeNav === 'settings' && (
              <VStack gap={5}>
                <Heading level={2}>Settings</Heading>

                <Section variant="section" padding={4}>
                  <VStack gap={4}>
                    <VStack gap={1}>
                      <Heading level={4}>Appearance</Heading>
                      <Text color="secondary">
                        Powered by Astryx Neutral theme tokens in Light, Dark, or System mode.
                      </Text>
                    </VStack>
                    <SegmentedControl
                      label="Theme Mode"
                      value={themeMode}
                      onChange={(val) => setThemeMode(val)}
                    >
                      <SegmentedControlItem value="light" label="Light" />
                      <SegmentedControlItem value="dark" label="Dark" />
                      <SegmentedControlItem value="system" label="System" />
                    </SegmentedControl>

                    <Divider />

                    <VStack gap={1}>
                      <Heading level={4}>Streaming Quality</Heading>
                      <Text color="secondary">
                        Select preferred YouTube audio codec and bitrate tier.
                      </Text>
                    </VStack>
                    <SegmentedControl
                      label="Streaming Quality"
                      value={qualityTier}
                      onChange={(val) => setQualityTier(val)}
                    >
                      {QUALITY_TIERS.map((tier) => (
                        <SegmentedControlItem key={tier.id} value={tier.id} label={tier.label} />
                      ))}
                    </SegmentedControl>

                    <Divider />

                    <VStack gap={2}>
                      <Heading level={4}>Audio Processing</Heading>
                      <List dividers>
                        <ListItem
                          label="Playback Speed"
                          description={`Current speed: ${playbackSpeed.toFixed(2)}x (pitch preserved)`}
                          endContent={
                            <Button
                              label="Customize"
                              size="sm"
                              onClick={() => setIsSpeedOpen(true)}
                            />
                          }
                        />
                        <ListItem
                          label="5-Band Equalizer"
                          description={eqEnabled ? 'Enabled' : 'Disabled'}
                          endContent={
                            <Button
                              label="Open EQ"
                              size="sm"
                              onClick={() => setIsEqOpen(true)}
                            />
                          }
                        />
                        <ListItem
                          label="Dolby Atmos Spatial Audio"
                          description={spatialOn ? `Active (${Math.round(spatialWidth * 100)}%)` : 'Off'}
                          endContent={
                            <Button
                              label="Configure"
                              size="sm"
                              onClick={() => setIsSpatialOpen(true)}
                            />
                          }
                        />
                      </List>
                    </VStack>
                  </VStack>
                </Section>
              </VStack>
            )}
          </VStack>

          <PlayerBar
            currentTrack={currentTrack}
            isPlaying={isPlaying}
            isShuffle={isShuffle}
            repeatMode={repeatMode}
            isLiked={currentTrack ? likedIds.has(currentTrack.id) : false}
            currentTime={currentTime}
            duration={duration}
            volume={volume}
            playbackSpeed={playbackSpeed}
            codecLabel={codecLabel}
            isSpatialOn={spatialOn}
            onTogglePlay={togglePlay}
            onPrev={handlePrev}
            onNext={handleNext}
            onToggleShuffle={() => setIsShuffle((s) => !s)}
            onCycleRepeat={() =>
              setRepeatMode((m) => (m === 'off' ? 'all' : m === 'all' ? 'one' : 'off'))
            }
            onToggleLike={toggleLike}
            onSeek={(val) => {
              if (audioRef.current) audioRef.current.currentTime = val;
              setCurrentTime(val);
            }}
            onVolumeChange={setVolume}
            onOpenSpeed={() => setIsSpeedOpen(true)}
            onOpenEq={() => setIsEqOpen(true)}
            onOpenSpatial={() => setIsSpatialOpen(true)}
            onOpenLyrics={() => setIsLyricsOpen(true)}
            onOpenQueue={() => setIsQueueOpen(true)}
            onOpenNowPlaying={() => setIsNowPlayingOpen(true)}
          />
        </VStack>

        <SpeedDialog
          isOpen={isSpeedOpen}
          onOpenChange={setIsSpeedOpen}
          speed={playbackSpeed}
          onChangeSpeed={(val) => setPlaybackSpeed(Math.min(2.5, Math.max(0.25, val)))}
        />

        <EqualizerDialog
          isOpen={isEqOpen}
          onOpenChange={setIsEqOpen}
          eqEnabled={eqEnabled}
          eqGains={eqGains}
          onToggleEq={setEqEnabled}
          onChangeBand={(idx, val) =>
            setEqGains((prev) => prev.map((g, i) => (i === idx ? val : g)))
          }
          onApplyPreset={(gains) => {
            setEqEnabled(true);
            setEqGains([...gains]);
          }}
        />

        <SpatialDialog
          isOpen={isSpatialOpen}
          onOpenChange={setIsSpatialOpen}
          spatialOn={spatialOn}
          spatialWidth={spatialWidth}
          onToggleSpatial={setSpatialOn}
          onChangeWidth={setSpatialWidth}
        />

        <LyricsDialog
          isOpen={isLyricsOpen}
          onOpenChange={setIsLyricsOpen}
          track={currentTrack}
          lyricsState={lyricsState}
          currentTime={currentTime}
          onSeek={(sec) => {
            if (audioRef.current) audioRef.current.currentTime = sec;
            setCurrentTime(sec);
          }}
        />

        <QueueDialog
          isOpen={isQueueOpen}
          onOpenChange={setIsQueueOpen}
          queue={queue}
          currentTrack={currentTrack}
          onPlayTrack={(t) => playTrack(t)}
        />

        <NowPlayingDialog
          isOpen={isNowPlayingOpen}
          onOpenChange={setIsNowPlayingOpen}
          track={currentTrack}
          isPlaying={isPlaying}
          isShuffle={isShuffle}
          repeatMode={repeatMode}
          isLiked={currentTrack ? likedIds.has(currentTrack.id) : false}
          currentTime={currentTime}
          duration={duration}
          playbackSpeed={playbackSpeed}
          codecLabel={codecLabel}
          lyricsState={lyricsState}
          onTogglePlay={togglePlay}
          onPrev={handlePrev}
          onNext={handleNext}
          onToggleShuffle={() => setIsShuffle((s) => !s)}
          onCycleRepeat={() =>
            setRepeatMode((m) => (m === 'off' ? 'all' : m === 'all' ? 'one' : 'off'))
          }
          onToggleLike={toggleLike}
          onSeek={(sec) => {
            if (audioRef.current) audioRef.current.currentTime = sec;
            setCurrentTime(sec);
          }}
          onOpenSpeed={() => setIsSpeedOpen(true)}
          onOpenEq={() => setIsEqOpen(true)}
          onOpenSpatial={() => setIsSpatialOpen(true)}
        />

        <PlaylistPickerDialog
          isOpen={Boolean(playlistPickerTrack)}
          onOpenChange={(open) => {
            if (!open) setPlaylistPickerTrack(null);
          }}
          track={playlistPickerTrack}
          playlists={playlists}
          onAddTrackToPlaylist={addTrackToPlaylist}
          onCreatePlaylistWithTrack={(name, track) => createPlaylist(name, track)}
        />
      </AppShell>
    </Theme>
  );
}
