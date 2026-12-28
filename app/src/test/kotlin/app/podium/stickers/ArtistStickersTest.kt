package app.podium.stickers

import java.io.File
import javax.imageio.ImageIO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtistStickersTest {
    @Test
    fun searchMatchesAccentsSpellingAndPartialNames() {
        assertEquals("Álvaro Díaz", ArtistStickers.search("ALVARO di").single().name)
        assertEquals("Beyoncé", ArtistStickers.search("beyonce").single().name)
        assertEquals("Bad Bunny", ArtistStickers.search("badbun").single().name)
        assertTrue(ArtistStickers.search("no-such-artist").isEmpty())
        assertTrue(ArtistStickers.search("---").isEmpty())
    }

    @Test
    fun eachSearchResultPointsToItsOwnTransparentAssets() {
        val assets = File("src/main/assets")
        val packs = ArtistStickers.search("")
        val ids = mutableSetOf<String>()
        assertEquals(19, packs.size)
        for (pack in packs) {
            assertTrue(pack in ArtistStickers.search(pack.name))
            assertTrue(pack.stickers.size >= 3)
            for (sticker in pack.stickers) {
                assertTrue(ids.add(sticker.id))
                val path = ArtistStickers.paths.getValue(sticker.id)
                assertTrue(path.startsWith("artist_stickers/${pack.slug}/"))
                val image = ImageIO.read(assets.resolve(path))
                assertEquals(sticker.width, image.width)
                assertEquals(sticker.height, image.height)
                assertTrue(image.colorModel.hasAlpha())
                assertEquals(0, image.getRGB(0, 0) ushr 24)
            }
        }
        val files = assets.resolve("artist_stickers").walkTopDown().filter { it.extension == "png" }
        assertEquals(files.map { it.relativeTo(assets).invariantSeparatorsPath }.toSet(), ArtistStickers.paths.values.toSet())
        assertEquals(ids.size, ArtistStickers.paths.values.distinct().size)
    }
}
