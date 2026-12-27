package app.podium.stickers

import java.text.Normalizer

internal data class ArtistDesign(val slug: String, val width: Int, val height: Int)

internal class ArtistPack(val name: String, val slug: String, designs: List<ArtistDesign>) {
    val searchKey = name.searchKey()

    // Slugs are stable storage keys. Changing a display name must never orphan a placement.
    val stickers = designs.map { design ->
        Sticker("artist-$slug-${design.slug}", StickerBorder.NONE, 0f, design.width, design.height, 0L)
    }
    val paths = stickers.zip(designs).associate { (sticker, design) ->
        sticker.id to "artist_stickers/$slug/${design.slug}.png"
    }
}

private fun String.searchKey(): String =
    Normalizer.normalize(lowercase(), Normalizer.Form.NFD).filter { it.isLetterOrDigit() }

internal object ArtistStickers {
    private val packs = listOf(
        ArtistPack("Álvaro Díaz", "alvaro-diaz", listOf(
            ArtistDesign("omakase-vinilo", 340, 345),
            ArtistDesign("llori-pari", 307, 341),
            ArtistDesign("san-juan-grand-prix", 349, 351),
        )),
        ArtistPack("Bad Bunny", "bad-bunny", listOf(
            ArtistDesign("silla-bajo-el-platano", 356, 359),
            ArtistDesign("sapo-y-camara", 328, 360),
            ArtistDesign("el-apagon", 319, 355),
        )),
        ArtistPack("Beyoncé", "beyonce", listOf(
            ArtistDesign("beyhive", 355, 305),
            ArtistDesign("hold-up", 341, 343),
            ArtistDesign("botas-y-banjo", 302, 346),
        )),
        ArtistPack("Billie Eilish", "billie-eilish", listOf(
            ArtistDesign("corona-y-arana", 328, 321),
            ArtistDesign("ocean-eyes", 344, 266),
            ArtistDesign("puerta-sumergida", 307, 335),
        )),
        ArtistPack("Coldplay", "coldplay", listOf(
            ArtistDesign("globo-parachutes", 299, 354),
            ArtistDesign("clocks", 282, 353),
            ArtistDesign("paradise", 270, 362),
        )),
        ArtistPack("Daddy Yankee", "daddy-yankee", listOf(
            ArtistDesign("gasolina", 223, 357),
            ArtistDesign("king-daddy", 331, 318),
            ArtistDesign("beisbol-boricua", 350, 224),
        )),
        ArtistPack("Daft Punk", "daft-punk", listOf(
            ArtistDesign("piramide-alive", 343, 298),
            ArtistDesign("around-the-world", 365, 260),
            ArtistDesign("get-lucky", 339, 335),
        )),
        ArtistPack("David Bowie", "david-bowie", listOf(
            ArtistDesign("major-tom", 285, 341),
            ArtistDesign("arana-de-marte", 338, 347),
            ArtistDesign("blackstar", 329, 317),
        )),
        ArtistPack("Frank Ocean", "frank-ocean", listOf(
            ArtistDesign("coupe-naranja", 343, 279),
            ArtistDesign("taxi-bad-religion", 328, 248),
            ArtistDesign("ivy-pink-white", 338, 331),
        )),
        ArtistPack("Karol G", "karol-g", listOf(
            ArtistDesign("pineapple-ocean", 351, 353),
            ArtistDesign("vuelo-kg0516", 363, 319),
            ArtistDesign("cairo", 385, 333),
        )),
        ArtistPack("Kendrick Lamar", "kendrick-lamar", listOf(
            ArtistDesign("swimming-pools", 250, 324),
            ArtistDesign("mariposa-de-celuloide", 321, 307),
            ArtistDesign("dna", 262, 319),
        )),
        ArtistPack("Lana Del Rey", "lana-del-rey", listOf(
            ArtistDesign("video-games", 331, 328),
            ArtistDesign("blue-jeans", 271, 361),
            ArtistDesign("velero-en-llamas", 345, 324),
        )),
        ArtistPack("Nirvana", "nirvana", listOf(
            ArtistDesign("heart-shaped-box", 309, 355),
            ArtistDesign("anzuelo-nevermind", 305, 343),
            ArtistDesign("pennyroyal-tea", 323, 345),
        )),
        ArtistPack("Pink Floyd", "pink-floyd", listOf(
            ArtistDesign("cerdo-de-battersea", 320, 353),
            ArtistDesign("another-brick", 333, 325),
            ArtistDesign("money", 373, 366),
        )),
        ArtistPack("Prince", "prince", listOf(
            ArtistDesign("purple-rain", 340, 359),
            ArtistDesign("when-doves-cry", 311, 344),
            ArtistDesign("raspberry-beret", 351, 269),
        )),
        ArtistPack("Queen", "queen", listOf(
            ArtistDesign("bicycle-race", 358, 342),
            ArtistDesign("radio-ga-ga", 347, 344),
            ArtistDesign("piano-de-opera", 359, 349),
        )),
        ArtistPack("Rosalía", "rosalia", listOf(
            ArtistDesign("casco-motomami", 344, 358),
            ArtistDesign("chicken-teriyaki", 327, 362),
            ArtistDesign("sakura", 392, 365),
        )),
        ArtistPack("Shakira", "shakira", listOf(
            ArtistDesign("loba", 343, 339),
            ArtistDesign("ojos-asi", 353, 345),
            ArtistDesign("laundry-service", 355, 287),
        )),
        ArtistPack("Taylor Swift", "taylor-swift", listOf(
            ArtistDesign("bufanda-roja", 347, 358),
            ArtistDesign("cardigan", 344, 343),
            ArtistDesign("pulseras-de-amistad", 342, 294),
        )),
        ArtistPack("The Beatles", "the-beatles", listOf(
            ArtistDesign("yellow-submarine", 357, 285),
            ArtistDesign("strawberry-fields", 332, 334),
            ArtistDesign("paso-de-abbey-road", 366, 252),
        )),
    )
    val stickers = packs.flatMap { it.stickers }
    val paths = packs.flatMap { it.paths.entries }.associate { it.toPair() }

    fun search(query: String): List<ArtistPack> {
        if (query.isBlank()) return packs
        val key = query.searchKey()
        if (key.isEmpty()) return emptyList()
        return packs.filter { key in it.searchKey }
    }
}
