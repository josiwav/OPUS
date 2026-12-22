package com.mochyy.mochymusic.db.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A catalogue-proven recording group. Song IDs continue to own their files and relations. */
@Entity(tableName = "song_recording_alias", indices = [Index("recordingId")])
data class RecordingAlias(
    @PrimaryKey val songId: String,
    val recordingId: String,
)
