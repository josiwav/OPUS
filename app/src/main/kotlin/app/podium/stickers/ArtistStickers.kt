package app.podium.stickers

import java.text.Normalizer

internal data class ArtistDesign(val slug: String, val width: Int, val height: Int)

internal class ArtistPack(
    val name: String,
    val slug: String,
    designs: List<ArtistDesign>,
    assetFolder: String = "artist_stickers",
) {
    val searchKey = name.searchKey()

    // Slugs are stable storage keys. Changing a display name must never orphan a placement.
    val stickers = designs.map { design ->
        Sticker("artist-$slug-${design.slug}", StickerBorder.NONE, 0f, design.width, design.height, 0L)
    }
    val paths = stickers.zip(designs).associate { (sticker, design) ->
        sticker.id to "$assetFolder/$slug/${design.slug}.png"
    }
}

private fun String.searchKey(): String =
    Normalizer.normalize(lowercase(), Normalizer.Form.NFD).filter { it.isLetterOrDigit() }

internal object ArtistStickers {
    // Prototype IDs still resolve when opening an existing Vintage layout.
    private val previousPacks = listOf(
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
        ArtistPack("The Beatles", "the-beatles", listOf(
            ArtistDesign("yellow-submarine", 357, 285),
            ArtistDesign("strawberry-fields", 332, 334),
            ArtistDesign("paso-de-abbey-road", 366, 252),
        )),
    )
    private val packs = listOf(
        ArtistPack("Álvaro Díaz", "alvaro-diaz", listOf(
            ArtistDesign("sayonara", 1188, 245),
            ArtistDesign("omakase-plano", 621, 593),
            ArtistDesign("yoko", 768, 658),
            ArtistDesign("coco-y-coca", 775, 840),
            ArtistDesign("alvaro-diaz", 768, 354),
        ), assetFolder = "artist_stickers/approved"),
        ArtistPack("Bad Bunny", "bad-bunny", listOf(
            ArtistDesign("concho", 301, 531),
            ArtistDesign("corazon-uvst", 422, 367),
            ArtistDesign("ojo-x100pre", 417, 262),
            ArtistDesign("yhlqmdlg", 624, 87),
            ArtistDesign("conejo", 607, 784),
        ), assetFolder = "artist_stickers/approved"),
        ArtistPack("Canserbero", "canserbero", listOf(
            ArtistDesign("firma-triangular", 690, 595),
            ArtistDesign("ouroboros", 283, 282),
            ArtistDesign("can-zoo", 754, 589),
            ArtistDesign("cerbero", 309, 207),
        ), assetFolder = "artist_stickers/approved"),
        ArtistPack("Eladio Carrión", "eladio-carrion", listOf(
            ArtistDesign("monograma-corsa", 542, 288),
            ArtistDesign("sauce-boyz-rosa", 709, 784),
            ArtistDesign("mariposa-monarca", 834, 587),
            ArtistDesign("don-kbrn", 306, 527),
            ArtistDesign("wordmark-eladio", 591, 163),
        ), assetFolder = "artist_stickers/approved"),
        ArtistPack("Feid", "feid", listOf(
            ArtistDesign("lentes-ferxxo", 311, 181),
            ArtistDesign("mascota-ferxxo", 167, 165),
            ArtistDesign("la-mafia", 339, 272),
            ArtistDesign("ferxxo-19", 191, 184),
            ArtistDesign("sol-ferxxocalipsis", 478, 525),
        ), assetFolder = "artist_stickers/approved"),
        ArtistPack("Jhayco", "jhayco", listOf(
            ArtistDesign("murci", 358, 405),
            ArtistDesign("estrella", 337, 325),
            ArtistDesign("vida-rockstar", 475, 335),
            ArtistDesign("murcielago-solo", 524, 776),
            ArtistDesign("firma-jhay", 504, 248),
        ), assetFolder = "artist_stickers/approved"),
        ArtistPack("Milo J", "milo-j", listOf(
            ArtistDesign("logotipo-milo-j", 754, 295),
            ArtistDesign("angel-111", 635, 641),
            ArtistDesign("parche-lvemc", 431, 319),
            ArtistDesign("sello-166", 358, 353),
        ), assetFolder = "artist_stickers/approved"),
        ArtistPack("Rauw Alejandro", "rauw-alejandro", listOf(
            ArtistDesign("firma-rauw", 492, 96),
            ArtistDesign("el-zorro", 561, 470),
            ArtistDesign("cosa-nuestra", 754, 325),
            ArtistDesign("planeta-saturno", 430, 188),
            ArtistDesign("playa-saturno", 668, 526),
        ), assetFolder = "artist_stickers/approved"),
        ArtistPack("Tainy", "tainy", listOf(
            ArtistDesign("logotipo-tainy", 1001, 202),
            ArtistDesign("data", 227, 74),
            ArtistDesign("sena", 580, 784),
            ArtistDesign("data-loading", 776, 358),
            ArtistDesign("neon16", 784, 355),
        ), assetFolder = "artist_stickers/approved"),
        ArtistPack("The Weeknd", "the-weeknd", listOf(
            ArtistDesign("personaje", 216, 210),
            ArtistDesign("rostro", 245, 170),
            ArtistDesign("starboy", 784, 784),
            ArtistDesign("kiss-land", 784, 784),
        ), assetFolder = "artist_stickers/approved"),
        ArtistPack("Trueno", "trueno", listOf(
            ArtistDesign("firma-corona", 211, 158),
            ArtistDesign("dos-puentes", 469, 280),
            ArtistDesign("monograma-eub", 578, 816),
            ArtistDesign("bien-o-mal", 360, 83),
            ArtistDesign("firma-electrica", 345, 192),
        ), assetFolder = "artist_stickers/approved"),
    )

    val stickers = packs.flatMap { it.stickers }
    val paths = packs.flatMap { it.paths.entries }.associate { it.toPair() }

    val legacyPaths = previousPacks.flatMap { it.paths.entries }.associate { it.toPair() }

    fun search(query: String): List<ArtistPack> {
        if (query.isBlank()) return packs
        val key = query.searchKey()
        if (key.isEmpty()) return emptyList()
        return packs.filter { key in it.searchKey }
    }
}
