package com.mochyy.mochymusic.homepicks

import com.music.innertube.models.SongItem
import com.mochyy.mochymusic.models.MediaMetadata
import com.mochyy.mochymusic.ui.player.menu.profileIdFor
import org.junit.Assert.*
import org.junit.Test

class OpusShelfTest {
    private fun item(id: String) = SongItem(id, id, emptyList(), thumbnail = "")

    @Test fun keepOpusOrderAndExactTargetAfterRefresh() {
        val a = item("a")
        val b = item("b")
        val rows = opusShelf(listOf(b, a, item("b")), { error("similar") }, { error("home") })
        assertEquals(listOf("b", "a"), rows.keys.toList())
        assertSame(b, rows["b"])
        assertEquals(listOf("a"), opusShelf(listOf(a), { emptyList() }, { emptyList() }).keys.toList())
    }

    @Test fun sparseDataUsesNextOpusFeed() {
        val a = item("a")
        assertSame(a, opusShelf(emptyList(), { listOf(a) }, { error("home") })["a"])
        assertSame(a, opusShelf(emptyList(), { emptyList() }, { listOf(a) })["a"])
        assertTrue(opusShelf(emptyList(), { emptyList() }, { emptyList() }).isEmpty())
    }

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
