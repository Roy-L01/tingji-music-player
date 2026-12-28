package com.listenlocal.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ListenDao {
    @Query("SELECT * FROM songs ORDER BY title COLLATE NOCASE ASC")
    fun observeSongs(): Flow<List<SongRecord>>

    @Query("SELECT * FROM listen_events ORDER BY startedAt DESC")
    fun observeEvents(): Flow<List<ListenEvent>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSongs(songs: List<SongRecord>)

    @Query("DELETE FROM songs")
    suspend fun clearSongs()

    @Transaction
    suspend fun replaceSongs(songs: List<SongRecord>) {
        clearSongs()
        upsertSongs(songs)
    }

    @Insert
    suspend fun insertEvent(event: ListenEvent): Long

    @Query("UPDATE listen_events SET listenedMs = :listenedMs, completed = :completed WHERE id = :id")
    suspend fun updateEvent(id: Long, listenedMs: Long, completed: Boolean)

    @Query("SELECT * FROM listen_events WHERE id = :id")
    suspend fun findEvent(id: Long): ListenEvent?

    @Query("DELETE FROM listen_events")
    suspend fun clearEvents()

    @Query("SELECT * FROM listen_events ORDER BY startedAt ASC")
    suspend fun getAllEvents(): List<ListenEvent>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<ListenEvent>)

    @Transaction
    suspend fun replaceEvents(events: List<ListenEvent>) {
        clearEvents()
        insertEvents(events)
    }
}
