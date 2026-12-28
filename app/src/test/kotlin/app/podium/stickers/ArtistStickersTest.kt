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
        assertEquals("Eladio Carrión", ArtistStickers.search("eladio carrion").single().name)
        assertEquals("Bad Bunny", ArtistStickers.search("badbun").single().name)
        assertEquals("The Weeknd", ArtistStickers.search("weeknd").single().name)
        assertTrue(ArtistStickers.search("Kendrick Lamar").isEmpty())
        assertTrue(ArtistStickers.search("no-such-artist").isEmpty())
        assertTrue(ArtistStickers.search("---").isEmpty())
    }

    @Test
    fun eachSearchResultPointsToItsOwnTransparentAssets() {
        val assets = File("src/main/assets")
        val packs = ArtistStickers.search("")
        val ids = mutableSetOf<String>()
        assertEquals(
            mapOf(
                "alvaro-diaz" to 5, "bad-bunny" to 5, "canserbero" to 4,
                "eladio-carrion" to 5, "feid" to 5, "jhayco" to 5,
                "milo-j" to 4, "rauw-alejandro" to 5, "tainy" to 5,
                "the-weeknd" to 4, "trueno" to 5,
            ),
            packs.associate { it.slug to it.stickers.size },
        )
        for (pack in packs) {
            assertTrue(pack in ArtistStickers.search(pack.name))
            for (sticker in pack.stickers) {
                assertTrue(ids.add(sticker.id))
                val path = ArtistStickers.paths.getValue(sticker.id)
                assertTrue(path.startsWith("artist_stickers/approved/${pack.slug}/"))
                val image = ImageIO.read(assets.resolve(path))
                assertEquals(sticker.width, image.width)
                assertEquals(sticker.height, image.height)
                assertTrue(image.colorModel.hasAlpha())
                assertEquals(0, image.getRGB(0, 0) ushr 24)
            }
        }
        val files = assets.resolve("artist_stickers/approved").walkTopDown().filter { it.extension == "png" }
        assertEquals(files.map { it.relativeTo(assets).invariantSeparatorsPath }.toSet(), ArtistStickers.paths.values.toSet())
        assertEquals(ids.size, ArtistStickers.paths.values.distinct().size)
    }

    @Test
    fun previousPlacementPathsKeepTheirExistingIdsAndFiles() {
        val assets = File("src/main/assets")
        val legacy = ArtistStickers.legacyPaths
        assertEquals(57, legacy.size)
        assertTrue(legacy.keys.intersect(ArtistStickers.paths.keys).isEmpty())
        assertEquals(
            "artist_stickers/alvaro-diaz/omakase-vinilo.png",
            legacy.getValue("artist-alvaro-diaz-omakase-vinilo"),
        )
        assertTrue(legacy.values.all { assets.resolve(it).isFile })
    }
}
