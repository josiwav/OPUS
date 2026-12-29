package app.podium.core.model

import com.mochyy.mochymusic.playlistcover.PlaylistCoverStore
import java.io.File
import javax.imageio.ImageIO
import org.junit.Assert.*
import org.junit.Test

class PlaylistCoversTest {
    @Test
    fun gridHas30DistinctDiscsAndDefaultFirst() {
        assertEquals(6, PlaylistCovers.series.size)
        assertTrue(PlaylistCovers.series.all { it.size == PlaylistCovers.COLUMNS })
        assertEquals(PlaylistCovers.DEFAULT, PlaylistCovers.keys.first())
        assertEquals(30, PlaylistCovers.keys.size)
        assertEquals(30, PlaylistCovers.keys.toSet().size)
        val images = PlaylistCovers.keys.map { key ->
            val image = ImageIO.read(File("src/main/assets/playlist_covers/$key.jpg"))
            assertTrue(key, minOf(image.width, image.height) >= 680)
            image.getRGB(0, 0, image.width, image.height, null, 0, image.width).contentHashCode()
        }
        assertEquals(30, images.toSet().size)
    }

    @Test
    fun bothInterfacesResolveNewAndPreviouslySavedArtworkWithoutRegeneration() {
        val files = File("src/main/assets/playlist_covers").listFiles()!!.filter { it.extension == "jpg" }
        assertEquals(32 + 13, files.size)
        files.forEach { file ->
            val key = file.nameWithoutExtension
            val url = "file:///android_asset/playlist_covers/${file.name}"
            assertEquals(url, PlaylistCovers.assetUri(key))
            assertEquals(key, PlaylistCovers.keyFromAsset(url))
            assertEquals("playlist_covers/${file.name}", PlaylistCovers.assetPath(PlaylistCovers.uri(key)!!))
            assertNull(PlaylistCoverStore.parse(url))
        }
    }

    @Test
    fun customImagesAndUnrecognizedPathsAreNotBundledCovers() {
        assertNull(PlaylistCovers.keyFromAsset("file:///data/playlist_covers/disc_default.jpg"))
        assertNull(PlaylistCovers.keyFromAsset("file:///android_asset/playlist_covers/disc_default"))
        assertNull(PlaylistCovers.keyFromAsset("https://example.net/disc_default.jpg"))
        assertNull(PlaylistCovers.assetUri("../other"))
        assertNull(PlaylistCovers.uri(null))
        assertNull(PlaylistCovers.assetPath("podium-playlist-cover://unknown"))
    }
}
