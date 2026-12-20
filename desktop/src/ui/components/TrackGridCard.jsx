import React from 'react';
import { Card } from '@astryxdesign/core/Card';
import { VStack } from '@astryxdesign/core/VStack';
import { HStack } from '@astryxdesign/core/HStack';
import { Text } from '@astryxdesign/core/Text';
import { Button } from '@astryxdesign/core/Button';
import { Avatar } from '@astryxdesign/core/Avatar';
import { PlayIcon, HeartIcon as HeartOutline } from '@heroicons/react/24/outline';
import { HeartIcon as HeartSolid } from '@heroicons/react/24/solid';

export function TrackGridCard({ track, isCurrentTrack, isLiked, onPlay, onToggleLike }) {
  return (
    <Card padding={3} elevation={isCurrentTrack ? 'low' : 'none'}>
      <VStack gap={2}>
        <HStack gap={3} align="center" justify="space-between">
          <Avatar
            src={track.artworkUrl}
            name={track.title}
            shape="rounded"
            size={64}
            tooltip={false}
          />
          <HStack gap={1} align="center">
            <Button
              label={isLiked ? 'Unlike' : 'Like'}
              variant="ghost"
              size="sm"
              isIconOnly
              icon={isLiked ? <HeartSolid width={16} /> : <HeartOutline width={16} />}
              onClick={() => onToggleLike(track)}
            />
            <Button
              label={isCurrentTrack ? 'Playing' : 'Play'}
              variant={isCurrentTrack ? 'primary' : 'secondary'}
              size="sm"
              icon={<PlayIcon width={14} />}
              onClick={() => onPlay(track)}
            />
          </HStack>
        </HStack>
        <VStack gap={0.5}>
          <Text type="label" weight="semibold" maxLines={1}>
            {track.title}
          </Text>
          <Text type="supporting" color="secondary" maxLines={1}>
            {track.artist}
            {track.durationFormatted ? ` · ${track.durationFormatted}` : ''}
          </Text>
        </VStack>
      </VStack>
    </Card>
  );
}
