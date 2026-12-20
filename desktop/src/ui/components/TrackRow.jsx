import React from 'react';
import { ListItem } from '@astryxdesign/core/List';
import { Avatar } from '@astryxdesign/core/Avatar';
import { HStack } from '@astryxdesign/core/HStack';
import { Button } from '@astryxdesign/core/Button';
import { Text } from '@astryxdesign/core/Text';
import {
  PlayIcon,
  HeartIcon as HeartOutline,
  PlusIcon,
  QueueListIcon,
} from '@heroicons/react/24/outline';
import { HeartIcon as HeartSolid } from '@heroicons/react/24/solid';

export function TrackRow({
  track,
  isCurrentTrack,
  isLiked,
  onPlay,
  onToggleLike,
  onAddToQueue,
  onAddToPlaylist,
}) {
  return (
    <ListItem
      itemKey={track.id}
      isSelected={isCurrentTrack}
      label={track.title}
      description={`${track.artist}${track.durationFormatted ? ` · ${track.durationFormatted}` : ''}`}
      onClick={() => onPlay(track)}
      startContent={
        <Avatar
          src={track.artworkUrl}
          name={track.title}
          shape="rounded"
          size={40}
          tooltip={false}
        />
      }
      endContent={
        <HStack gap={1} align="center">
          <Button
            label={isLiked ? 'Unlike track' : 'Like track'}
            variant="ghost"
            size="sm"
            isIconOnly
            icon={isLiked ? <HeartSolid width={16} /> : <HeartOutline width={16} />}
            onClick={(e) => {
              e.stopPropagation();
              onToggleLike(track);
            }}
          />
          {onAddToQueue && (
            <Button
              label="Add to queue"
              variant="ghost"
              size="sm"
              isIconOnly
              icon={<QueueListIcon width={16} />}
              onClick={(e) => {
                e.stopPropagation();
                onAddToQueue(track);
              }}
            />
          )}
          {onAddToPlaylist && (
            <Button
              label="Add to playlist"
              variant="ghost"
              size="sm"
              isIconOnly
              icon={<PlusIcon width={16} />}
              onClick={(e) => {
                e.stopPropagation();
                onAddToPlaylist(track);
              }}
            />
          )}
          <Button
            label={isCurrentTrack ? 'Playing' : 'Play'}
            variant={isCurrentTrack ? 'primary' : 'secondary'}
            size="sm"
            icon={<PlayIcon width={14} />}
            onClick={(e) => {
              e.stopPropagation();
              onPlay(track);
            }}
          />
        </HStack>
      }
    />
  );
}
