package com.music.innertube.pages

import com.music.innertube.models.ReleaseKind
import com.music.innertube.models.releaseKindFor
import org.junit.Assert.assertEquals
import org.junit.Test

class ReleaseKindTest {
    @Test
    fun classifiesExactVerifiedEditionAndLeavesUnlabelledReleasesUnknown() {
        val title = "EL GREEN PRINT: La Saga (Disc 3) - BABYXXITA MOR"
        assertEquals(ReleaseKind.EP, releaseKindFor("MPREb_TEbD3MOkm5G", title, "Album"))
        assertEquals(ReleaseKind.UNKNOWN, releaseKindFor("another-edition", title))
        assertEquals(ReleaseKind.ALBUM, releaseKindFor("short-album", "A short album", "Álbum"))
        assertEquals(ReleaseKind.EP, releaseKindFor("explicit-ep", "Artist - EP"))
        assertEquals(ReleaseKind.SINGLE, releaseKindFor("single", "Song", "Single"))
        assertEquals(ReleaseKind.UNKNOWN, releaseKindFor("playlist", "EP finds", "Playlist"))
    }
}
