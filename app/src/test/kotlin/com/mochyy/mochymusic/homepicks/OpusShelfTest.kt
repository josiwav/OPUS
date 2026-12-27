package com.mochyy.mochymusic.homepicks

import com.mochyy.mochymusic.models.MediaMetadata
import com.mochyy.mochymusic.ui.player.menu.profileIdFor
import org.junit.Assert.*
import org.junit.Test

class OpusShelfTest {
    @Test fun mixedCreditsKeepNamesButOnlyExposeKnownProfileTargets() {
        val id = "UC" + "a".repeat(22)
        val names = listOf(MediaMetadata.Artist(null, "A"), MediaMetadata.Artist(id, "B"),
            MediaMetadata.Artist("LAtemporary", "C"), MediaMetadata.Artist("", "D"))
        val song = MediaMetadata("abcdefghijk", "Test", names, 90)
        assertEquals(listOf(id), song.artists.mapNotNull { song.profileIdFor(it) })
        assertEquals(listOf("A", "B", "C", "D"), song.artists.map { it.name })
        assertEquals("LAtemporary", song.copy(localUri = "content://local/1").profileIdFor(names[2]))
    }
}
