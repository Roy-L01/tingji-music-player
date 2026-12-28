package com.listenlocal.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "songs")
data class SongRecord(
    @PrimaryKey val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uri: String,
)

@Entity(
    tableName = "listen_events",
    indices = [
        Index(value = ["startedAt"]),
        Index(value = ["songId"]),
    ],
)
data class ListenEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val songId: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val startedAt: Long,
    val listenedMs: Long,
    val completed: Boolean,
)
