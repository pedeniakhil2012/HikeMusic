package com.hikemusic.app.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playback_state")
data class PlaybackStateEntity(
    @PrimaryKey val id: Int = 1,
    val lastTrackId: String?,
    val positionMs: Long,
    val queueJson: String,
    val spatialEnabled: Boolean,
    val spatialWidth: Float,
    val spatialPreset: String,
    val bassBoost: Int,
    val updatedAt: Long = System.currentTimeMillis()
)
