import React from 'react';
import { Section } from '@astryxdesign/core/Section';
import { HStack } from '@astryxdesign/core/HStack';
import { VStack } from '@astryxdesign/core/VStack';
import { Avatar } from '@astryxdesign/core/Avatar';
import { Text } from '@astryxdesign/core/Text';
import { Badge } from '@astryxdesign/core/Badge';
import { Button } from '@astryxdesign/core/Button';
import { Slider } from '@astryxdesign/core/Slider';
import {
  PlayIcon,
  PauseIcon,
  BackwardIcon,
  ForwardIcon,
  ArrowsRightLeftIcon,
  ArrowPathRoundedSquareIcon,
  HeartIcon as HeartOutline,
  SpeakerWaveIcon,
  AdjustmentsVerticalIcon,
  SparklesIcon,
  MusicalNoteIcon,
  QueueListIcon,
  ArrowsPointingOutIcon,
} from '@heroicons/react/24/outline';
import { HeartIcon as HeartSolid } from '@heroicons/react/24/solid';
import { formatTime } from '../audioEngine';

export function PlayerBar({
  currentTrack,
  isPlaying,
  isShuffle,
  repeatMode,
  isLiked,
  currentTime,
  duration,
  volume,
  playbackSpeed,
  codecLabel,
  isSpatialOn,
  onTogglePlay,
  onPrev,
  onNext,
  onToggleShuffle,
  onCycleRepeat,
  onToggleLike,
  onSeek,
  onVolumeChange,
  onOpenSpeed,
  onOpenEq,
  onOpenSpatial,
  onOpenLyrics,
  onOpenQueue,
  onOpenNowPlaying,
}) {
  const safeDuration = duration > 0 ? duration : 100;
  const safeTime = Math.min(currentTime, safeDuration);

  return (
    <Section variant="section" dividers={['top']} padding={3}>
      <HStack gap={4} align="center" justify="space-between" wrap="wrap">
        <HStack gap={3} align="center" className="hm-track-cluster">
          <Avatar
            src={currentTrack?.artworkUrl}
            name={currentTrack?.title || 'HikeMusic'}
            shape="rounded"
            size={48}
            tooltip={false}
            onClick={currentTrack ? onOpenNowPlaying : undefined}
          />
          <VStack gap={0.5} className="hm-track-cluster">
            <HStack gap={1.5} align="center">
              <Text type="label" weight="semibold" maxLines={1}>
                {currentTrack ? currentTrack.title : 'Ready to play'}
              </Text>
              {codecLabel && <Badge label={codecLabel} variant="neutral" />}
            </HStack>
            <Text type="supporting" color="secondary" maxLines={1}>
              {currentTrack ? currentTrack.artist : 'Select a track from Home or Search'}
            </Text>
          </VStack>
          {currentTrack && (
            <Button
              label={isLiked ? 'Unlike' : 'Like'}
              variant="ghost"
              size="sm"
              isIconOnly
              icon={isLiked ? <HeartSolid width={16} /> : <HeartOutline width={16} />}
              onClick={() => onToggleLike(currentTrack)}
            />
          )}
        </HStack>

        <VStack gap={1} align="center" className="hm-transport-cluster">
          <HStack gap={1.5} align="center">
            <Button
              label="Shuffle"
              variant={isShuffle ? 'primary' : 'ghost'}
              size="sm"
              isIconOnly
              icon={<ArrowsRightLeftIcon width={16} />}
              onClick={onToggleShuffle}
            />
            <Button
              label="Previous"
              variant="ghost"
              size="sm"
              isIconOnly
              icon={<BackwardIcon width={18} />}
              isDisabled={!currentTrack}
              onClick={onPrev}
            />
            <Button
              label={isPlaying ? 'Pause' : 'Play'}
              variant="primary"
              size="md"
              isIconOnly
              icon={isPlaying ? <PauseIcon width={18} /> : <PlayIcon width={18} />}
              isDisabled={!currentTrack}
              onClick={onTogglePlay}
            />
            <Button
              label="Next"
              variant="ghost"
              size="sm"
              isIconOnly
              icon={<ForwardIcon width={18} />}
              isDisabled={!currentTrack}
              onClick={onNext}
            />
            <Button
              label={repeatMode === 'one' ? 'Repeat one' : repeatMode === 'all' ? 'Repeat all' : 'Repeat off'}
              variant={repeatMode !== 'off' ? 'primary' : 'ghost'}
              size="sm"
              isIconOnly
              icon={<ArrowPathRoundedSquareIcon width={16} />}
              onClick={onCycleRepeat}
            />
          </HStack>

          <HStack gap={2} align="center" className="hm-seek-row">
            <Text type="supporting" color="secondary">
              {formatTime(currentTime)}
            </Text>
            <Slider
              label="Seek position"
              isLabelHidden
              min={0}
              max={safeDuration}
              step={1}
              value={safeTime}
              isDisabled={!currentTrack}
              valueDisplay="none"
              width="100%"
              onChange={(val) => onSeek(val)}
            />
            <Text type="supporting" color="secondary">
              {formatTime(duration)}
            </Text>
          </HStack>
        </VStack>

        <HStack gap={1} align="center" wrap="wrap" className="hm-actions-cluster">
          <Button
            label={`${playbackSpeed.toFixed(2)}x`}
            variant={playbackSpeed !== 1.0 ? 'primary' : 'secondary'}
            size="sm"
            onClick={onOpenSpeed}
          />
          <Button
            label="Equalizer"
            variant="ghost"
            size="sm"
            isIconOnly
            icon={<AdjustmentsVerticalIcon width={16} />}
            tooltip="5-Band Equalizer"
            onClick={onOpenEq}
          />
          <Button
            label="Spatial Audio"
            variant={isSpatialOn ? 'primary' : 'ghost'}
            size="sm"
            isIconOnly
            icon={<SparklesIcon width={16} />}
            tooltip="Dolby Atmos Spatial Audio"
            onClick={onOpenSpatial}
          />
          <Button
            label="Lyrics"
            variant="ghost"
            size="sm"
            isIconOnly
            icon={<MusicalNoteIcon width={16} />}
            tooltip="Synced Lyrics"
            onClick={onOpenLyrics}
          />
          <Button
            label="Queue"
            variant="ghost"
            size="sm"
            isIconOnly
            icon={<QueueListIcon width={16} />}
            tooltip="Playback Queue"
            onClick={onOpenQueue}
          />
          <HStack gap={1} align="center" className="hm-volume-box">
            <SpeakerWaveIcon width={16} />
            <Slider
              label="Volume"
              isLabelHidden
              min={0}
              max={1}
              step={0.05}
              value={volume}
              valueDisplay="none"
              width="100%"
              onChange={(val) => onVolumeChange(val)}
            />
          </HStack>
          <Button
            label="Now Playing"
            variant="ghost"
            size="sm"
            isIconOnly
            icon={<ArrowsPointingOutIcon width={16} />}
            isDisabled={!currentTrack}
            tooltip="Expand Now Playing"
            onClick={onOpenNowPlaying}
          />
        </HStack>
      </HStack>
    </Section>
  );
}
