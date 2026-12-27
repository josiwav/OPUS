package com.mochyy.mochymusic.ui.screens

import com.mochyy.mochymusic.db.entities.Playlist
import com.mochyy.mochymusic.db.entities.PlaylistEntity
import com.mochyy.mochymusic.db.entities.Song
import com.mochyy.mochymusic.db.entities.SongEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeRowsTest {
    private fun song(id: String) = Song(SongEntity(id, id), emptyList())

    @Test fun lateHistoryFillsEmptyAndPartialFeedsWithoutDuplicatingTheBanner() {
        val history = listOf("a", "b", "c", "d", "e").map(::song)
        val liked = Playlist(PlaylistEntity("liked", "Liked"), 5, emptyList())
        val empty = Playlist(PlaylistEntity("empty", "Empty"), 0, emptyList())
        assertEquals(0, homeShortcuts(null, listOf(liked, empty)).size)
        assertEquals(history.take(4), homeShortcuts(null, null, null, null, history))
        assertEquals(listOf("c", "a", "b", "d"),
            homeShortcuts(listOf(liked, song("c")), listOf(song("c")), listOf(empty), null, history).map { it.id })
    }
}
