import React, { useState } from 'react';
import { Dialog, DialogHeader } from '@astryxdesign/core/Dialog';
import { VStack } from '@astryxdesign/core/VStack';
import { HStack } from '@astryxdesign/core/HStack';
import { Text } from '@astryxdesign/core/Text';
import { Heading } from '@astryxdesign/core/Heading';
import { Button } from '@astryxdesign/core/Button';
import { Badge } from '@astryxdesign/core/Badge';
import { Slider } from '@astryxdesign/core/Slider';
import { Switch } from '@astryxdesign/core/Switch';
import { Divider } from '@astryxdesign/core/Divider';
import { List, ListItem } from '@astryxdesign/core/List';
import { Avatar } from '@astryxdesign/core/Avatar';
import { Section } from '@astryxdesign/core/Section';
import { TextInput } from '@astryxdesign/core/TextInput';
import {
  PlayIcon,
  PauseIcon,
  BackwardIcon,
  ForwardIcon,
  ArrowsRightLeftIcon,
  ArrowPathRoundedSquareIcon,
  HeartIcon as HeartOutline,
} from '@heroicons/react/24/outline';
import { HeartIcon as HeartSolid } from '@heroicons/react/24/solid';
import { EQ_BANDS, EQ_PRESETS, SPEED_PRESETS, formatTime } from '../audioEngine';

export function SpeedDialog({ isOpen, onOpenChange, speed, onChangeSpeed }) {
  return (
    <Dialog isOpen={isOpen} onOpenChange={onOpenChange} width={460} padding={4}>
      <DialogHeader
        title="Playback Speed"
        subtitle="Pitch-preserved tempo adjustment (0.25x – 2.50x)"
        onOpenChange={onOpenChange}
      />
      <VStack gap={4} paddingBlockStart={3}>
        <Section variant="muted" padding={3}>
          <HStack justify="space-between" align="center">
            <Heading level={2}>{speed.toFixed(2)}x</Heading>
            <Badge
              label={speed === 1 ? 'Normal' : speed < 1 ? 'Slower' : 'Faster'}
              variant={speed === 1 ? 'neutral' : 'info'}
            />
          </HStack>
        </Section>

        <Slider
          label="Custom Speed"
          min={0.25}
          max={2.5}
          step={0.05}
          value={speed}
          formatValue={(v) => `${v.toFixed(2)}x`}
          valueDisplay="text"
          width="100%"
          onChange={(v) => onChangeSpeed(v)}
        />

        <HStack gap={1.5} wrap="wrap">
          {SPEED_PRESETS.map((preset) => (
            <Button
              key={preset}
              label={`${preset}x`}
              size="sm"
              variant={Math.abs(speed - preset) < 0.01 ? 'primary' : 'secondary'}
              onClick={() => onChangeSpeed(preset)}
            />
          ))}
        </HStack>

        <Divider />

        <HStack justify="space-between" align="center">
          <Button
            label="Reset to 1.0x Normal"
            variant="ghost"
            isDisabled={Math.abs(speed - 1.0) < 0.01}
            onClick={() => onChangeSpeed(1.0)}
          />
          <Button label="Done" variant="primary" onClick={() => onOpenChange(false)} />
        </HStack>
      </VStack>
    </Dialog>
  );
}

export function EqualizerDialog({
  isOpen,
  onOpenChange,
  eqEnabled,
  eqGains,
  onToggleEq,
  onChangeBand,
  onApplyPreset,
}) {
  return (
    <Dialog isOpen={isOpen} onOpenChange={onOpenChange} width={520} padding={4}>
      <DialogHeader
        title="5-Band Equalizer"
        subtitle="Real-time Web Audio biquad filter bank"
        onOpenChange={onOpenChange}
      />
      <VStack gap={4} paddingBlockStart={3}>
        <Switch
          label="Enable Equalizer"
          value={eqEnabled}
          onChange={(checked) => onToggleEq(checked)}
        />

        <HStack gap={1.5} wrap="wrap">
          {Object.entries(EQ_PRESETS).map(([name, gains]) => {
            const isMatch = gains.every((g, i) => g === eqGains[i]);
            return (
              <Button
                key={name}
                label={name}
                size="sm"
                variant={isMatch ? 'primary' : 'secondary'}
                onClick={() => onApplyPreset(gains)}
              />
            );
          })}
        </HStack>

        <VStack gap={3}>
          {EQ_BANDS.map((band, index) => (
            <Slider
              key={band.freq}
              label={`${band.label} (${eqGains[index] > 0 ? '+' : ''}${eqGains[index]} dB)`}
              min={-12}
              max={12}
              step={1}
              value={eqGains[index]}
              isDisabled={!eqEnabled}
              valueDisplay="none"
              width="100%"
              onChange={(val) => onChangeBand(index, val)}
            />
          ))}
        </VStack>

        <HStack justify="flex-end">
          <Button label="Done" variant="primary" onClick={() => onOpenChange(false)} />
        </HStack>
      </VStack>
    </Dialog>
  );
}

export function SpatialDialog({
  isOpen,
  onOpenChange,
  spatialOn,
  spatialWidth,
  onToggleSpatial,
  onChangeWidth,
}) {
  return (
    <Dialog isOpen={isOpen} onOpenChange={onOpenChange} width={440} padding={4}>
      <DialogHeader
        title="Dolby Atmos Spatial Audio"
        subtitle="Dynamic 3D stereo expansion and acoustic leveling"
        onOpenChange={onOpenChange}
      />
      <VStack gap={4} paddingBlockStart={3}>
        <Switch
          label="Enable Spatial Audio Virtualizer"
          description="Expands stereo separation and applies smooth dynamic compression"
          value={spatialOn}
          onChange={(checked) => onToggleSpatial(checked)}
        />

        <Slider
          label={`Soundstage Width (${Math.round(spatialWidth * 100)}%)`}
          min={0.5}
          max={1.5}
          step={0.05}
          value={spatialWidth}
          isDisabled={!spatialOn}
          valueDisplay="none"
          width="100%"
          onChange={(val) => onChangeWidth(val)}
        />

        <HStack justify="flex-end">
          <Button label="Done" variant="primary" onClick={() => onOpenChange(false)} />
        </HStack>
      </VStack>
    </Dialog>
  );
}

export function LyricsDialog({
  isOpen,
  onOpenChange,
  track,
  lyricsState,
  currentTime,
  onSeek,
}) {
  const { isLoading, synced, plain } = lyricsState;
  const activeIndex = synced.reduce(
    (acc, item, idx) => (currentTime >= item.time ? idx : acc),
    -1
  );

  return (
    <Dialog isOpen={isOpen} onOpenChange={onOpenChange} width={560} padding={4}>
      <DialogHeader
        title={track ? track.title : 'Lyrics'}
        subtitle={track ? track.artist : 'No track selected'}
        onOpenChange={onOpenChange}
      />
      <VStack gap={3} paddingBlockStart={3} className="hm-lyrics-scroll">
        {isLoading ? (
          <Text color="secondary">Fetching synchronized lyrics from LRCLIB...</Text>
        ) : synced.length > 0 ? (
          <List>
            {synced.map((line, idx) => (
              <ListItem
                key={`${line.time}-${idx}`}
                itemKey={`${idx}`}
                isSelected={idx === activeIndex}
                label={line.text}
                description={formatTime(line.time)}
                onClick={() => onSeek(line.time)}
              />
            ))}
          </List>
        ) : plain ? (
          <VStack gap={2}>
            {plain.split('\n').map((line, i) => (
              <Text key={i}>{line || ' '}</Text>
            ))}
          </VStack>
        ) : (
          <Text color="secondary">No lyrics found for this track.</Text>
        )}
      </VStack>
    </Dialog>
  );
}

export function QueueDialog({ isOpen, onOpenChange, queue, currentTrack, onPlayTrack }) {
  return (
    <Dialog isOpen={isOpen} onOpenChange={onOpenChange} width={520} padding={4}>
      <DialogHeader
        title="Playback Queue"
        subtitle={`${queue.length} track${queue.length === 1 ? '' : 's'} queued`}
        onOpenChange={onOpenChange}
      />
      <VStack gap={2} paddingBlockStart={3} className="hm-lyrics-scroll">
        {queue.length === 0 ? (
          <Text color="secondary">Queue is empty. Play a track or add tracks to queue.</Text>
        ) : (
          <List>
            {queue.map((track, idx) => (
              <ListItem
                key={`${track.id}-${idx}`}
                itemKey={`${track.id}-${idx}`}
                isSelected={currentTrack?.id === track.id}
                label={track.title}
                description={track.artist}
                startContent={
                  <Avatar
                    src={track.artworkUrl}
                    name={track.title}
                    shape="rounded"
                    size={36}
                    tooltip={false}
                  />
                }
                onClick={() => {
                  onPlayTrack(track);
                  onOpenChange(false);
                }}
              />
            ))}
          </List>
        )}
      </VStack>
    </Dialog>
  );
}

export function NowPlayingDialog({
  isOpen,
  onOpenChange,
  track,
  isPlaying,
  isShuffle,
  repeatMode,
  isLiked,
  currentTime,
  duration,
  playbackSpeed,
  codecLabel,
  lyricsState,
  onTogglePlay,
  onPrev,
  onNext,
  onToggleShuffle,
  onCycleRepeat,
  onToggleLike,
  onSeek,
  onOpenSpeed,
  onOpenEq,
  onOpenSpatial,
}) {
  if (!track) return null;
  const safeDuration = duration > 0 ? duration : 100;
  const activeIndex = lyricsState.synced.reduce(
    (acc, item, idx) => (currentTime >= item.time ? idx : acc),
    -1
  );

  return (
    <Dialog isOpen={isOpen} onOpenChange={onOpenChange} variant="fullscreen" padding={6}>
      <DialogHeader
        title="Now Playing"
        subtitle={track.album || 'HikeMusic Desktop'}
        onOpenChange={onOpenChange}
      />
      <HStack gap={6} align="start" wrap="wrap" paddingBlockStart={4}>
        <VStack gap={4} className="hm-full-art">
          <Avatar
            src={track.artworkUrl}
            name={track.title}
            shape="rounded"
            size={180}
            tooltip={false}
          />
          <VStack gap={1}>
            <HStack gap={2} align="center">
              <Heading level={2}>{track.title}</Heading>
              {codecLabel && <Badge label={codecLabel} variant="info" />}
            </HStack>
            <Text type="large" color="secondary">
              {track.artist}
            </Text>
          </VStack>

          <VStack gap={1}>
            <Slider
              label="Seek"
              isLabelHidden
              min={0}
              max={safeDuration}
              step={1}
              value={Math.min(currentTime, safeDuration)}
              valueDisplay="none"
              width="100%"
              onChange={(v) => onSeek(v)}
            />
            <HStack justify="space-between">
              <Text type="supporting" color="secondary">
                {formatTime(currentTime)}
              </Text>
              <Text type="supporting" color="secondary">
                {formatTime(duration)}
              </Text>
            </HStack>
          </VStack>

          <HStack gap={2} align="center">
            <Button
              label="Shuffle"
              variant={isShuffle ? 'primary' : 'ghost'}
              isIconOnly
              icon={<ArrowsRightLeftIcon width={18} />}
              onClick={onToggleShuffle}
            />
            <Button
              label="Previous"
              variant="secondary"
              isIconOnly
              icon={<BackwardIcon width={20} />}
              onClick={onPrev}
            />
            <Button
              label={isPlaying ? 'Pause' : 'Play'}
              variant="primary"
              size="lg"
              isIconOnly
              icon={isPlaying ? <PauseIcon width={22} /> : <PlayIcon width={22} />}
              onClick={onTogglePlay}
            />
            <Button
              label="Next"
              variant="secondary"
              isIconOnly
              icon={<ForwardIcon width={20} />}
              onClick={onNext}
            />
            <Button
              label="Repeat"
              variant={repeatMode !== 'off' ? 'primary' : 'ghost'}
              isIconOnly
              icon={<ArrowPathRoundedSquareIcon width={18} />}
              onClick={onCycleRepeat}
            />
            <Button
              label={isLiked ? 'Unlike' : 'Like'}
              variant="ghost"
              isIconOnly
              icon={isLiked ? <HeartSolid width={18} /> : <HeartOutline width={18} />}
              onClick={() => onToggleLike(track)}
            />
          </HStack>

          <HStack gap={2} wrap="wrap">
            <Button
              label={`Speed ${playbackSpeed.toFixed(2)}x`}
              size="sm"
              variant="secondary"
              onClick={onOpenSpeed}
            />
            <Button label="Equalizer" size="sm" variant="secondary" onClick={onOpenEq} />
            <Button label="Dolby Atmos" size="sm" variant="secondary" onClick={onOpenSpatial} />
          </HStack>
        </VStack>

        <Section variant="muted" padding={4} className="hm-full-lyrics">
          <VStack gap={3}>
            <Heading level={4}>Synchronized Lyrics</Heading>
            <Divider />
            {lyricsState.isLoading ? (
              <Text color="secondary">Loading lyrics...</Text>
            ) : lyricsState.synced.length > 0 ? (
              <List>
                {lyricsState.synced.map((line, idx) => (
                  <ListItem
                    key={`${line.time}-${idx}`}
                    itemKey={`${idx}`}
                    isSelected={idx === activeIndex}
                    label={line.text}
                    description={formatTime(line.time)}
                    onClick={() => onSeek(line.time)}
                  />
                ))}
              </List>
            ) : lyricsState.plain ? (
              <VStack gap={2}>
                {lyricsState.plain.split('\n').map((l, idx) => (
                  <Text key={idx}>{l || ' '}</Text>
                ))}
              </VStack>
            ) : (
              <Text color="secondary">No lyrics available for this track.</Text>
            )}
          </VStack>
        </Section>
      </HStack>
    </Dialog>
  );
}

export function PlaylistPickerDialog({
  isOpen,
  onOpenChange,
  track,
  playlists,
  onAddTrackToPlaylist,
  onCreatePlaylistWithTrack,
}) {
  const [newName, setNewName] = useState('');

  if (!track) return null;

  return (
    <Dialog isOpen={isOpen} onOpenChange={onOpenChange} width={440} padding={4}>
      <DialogHeader
        title="Add to Playlist"
        subtitle={track.title}
        onOpenChange={onOpenChange}
      />
      <VStack gap={3} paddingBlockStart={3}>
        <HStack gap={2} align="end">
          <TextInput
            label="New Playlist"
            placeholder="Playlist name..."
            value={newName}
            width="100%"
            onChange={(val) => setNewName(val)}
          />
          <Button
            label="Create"
            variant="primary"
            isDisabled={!newName.trim()}
            onClick={() => {
              onCreatePlaylistWithTrack(newName.trim(), track);
              setNewName('');
              onOpenChange(false);
            }}
          />
        </HStack>

        <Divider />

        {playlists.length === 0 ? (
          <Text color="secondary">No playlists yet. Create one above.</Text>
        ) : (
          <List>
            {playlists.map((pl) => (
              <ListItem
                key={pl.id}
                itemKey={pl.id}
                label={pl.name}
                description={`${pl.tracks.length} tracks`}
                onClick={() => {
                  onAddTrackToPlaylist(pl.id, track);
                  onOpenChange(false);
                }}
              />
            ))}
          </List>
        )}
      </VStack>
    </Dialog>
  );
}
