package app.podium.stickers

import java.text.Normalizer

internal data class ArtistDesign(val slug: String, val width: Int, val height: Int)

internal class ArtistPack(
    val name: String,
    val slug: String,
    designs: List<ArtistDesign>,
) {
    val searchKey = name.searchKey()

    // Slugs are stable storage keys. Changing a display name must never orphan a placement.
    val stickers = designs.map { design ->
        Sticker("artist-$slug-${design.slug}", StickerBorder.NONE, 0f, design.width, design.height, 0L)
    }
    val paths = stickers.zip(designs).associate { (sticker, design) ->
        sticker.id to "artist_stickers/approved/$slug/${design.slug}.png"
    }
}

private fun String.searchKey(): String =
    Normalizer.normalize(lowercase(), Normalizer.Form.NFD).filter { it.isLetterOrDigit() }

internal object ArtistStickers {
    private val packs = listOf(
        ArtistPack("Álvaro Díaz", "alvaro-diaz", listOf(
            ArtistDesign("sayonara", 1188, 245),
            ArtistDesign("omakase-plano", 621, 593),
            ArtistDesign("yoko", 768, 658),
            ArtistDesign("coco-y-coca", 775, 840),
            ArtistDesign("alvaro-diaz", 768, 354),
        )),
        ArtistPack("Bad Bunny", "bad-bunny", listOf(
            ArtistDesign("concho", 301, 531),
            ArtistDesign("corazon-uvst", 422, 367),
            ArtistDesign("ojo-x100pre", 417, 262),
            ArtistDesign("yhlqmdlg", 624, 87),
            ArtistDesign("conejo", 607, 784),
        )),
        ArtistPack("Canserbero", "canserbero", listOf(
            ArtistDesign("firma-triangular", 690, 595),
            ArtistDesign("ouroboros", 283, 282),
            ArtistDesign("can-zoo", 754, 589),
            ArtistDesign("cerbero", 309, 207),
        )),
        ArtistPack("Eladio Carrión", "eladio-carrion", listOf(
            ArtistDesign("monograma-corsa", 542, 288),
            ArtistDesign("sauce-boyz-rosa", 709, 784),
            ArtistDesign("mariposa-monarca", 834, 587),
            ArtistDesign("don-kbrn", 306, 527),
            ArtistDesign("wordmark-eladio", 591, 163),
        )),
        ArtistPack("Feid", "feid", listOf(
            ArtistDesign("lentes-ferxxo", 311, 181),
            ArtistDesign("mascota-ferxxo", 167, 165),
            ArtistDesign("la-mafia", 339, 272),
            ArtistDesign("ferxxo-19", 191, 184),
            ArtistDesign("sol-ferxxocalipsis", 478, 525),
        )),
        ArtistPack("Jhayco", "jhayco", listOf(
            ArtistDesign("murci", 358, 405),
            ArtistDesign("estrella", 337, 325),
            ArtistDesign("vida-rockstar", 475, 335),
            ArtistDesign("murcielago-solo", 524, 776),
            ArtistDesign("firma-jhay", 504, 248),
        )),
        ArtistPack("Milo J", "milo-j", listOf(
            ArtistDesign("logotipo-milo-j", 754, 295),
            ArtistDesign("angel-111", 635, 641),
            ArtistDesign("parche-lvemc", 431, 319),
            ArtistDesign("sello-166", 358, 353),
        )),
        ArtistPack("Rauw Alejandro", "rauw-alejandro", listOf(
            ArtistDesign("firma-rauw", 492, 96),
            ArtistDesign("el-zorro", 561, 470),
            ArtistDesign("cosa-nuestra", 754, 325),
            ArtistDesign("planeta-saturno", 430, 188),
            ArtistDesign("playa-saturno", 668, 526),
        )),
        ArtistPack("Tainy", "tainy", listOf(
            ArtistDesign("logotipo-tainy", 1001, 202),
            ArtistDesign("data", 227, 74),
            ArtistDesign("sena", 580, 784),
            ArtistDesign("data-loading", 776, 358),
            ArtistDesign("neon16", 784, 355),
        )),
        ArtistPack("The Weeknd", "the-weeknd", listOf(
            ArtistDesign("personaje", 216, 210),
            ArtistDesign("rostro", 245, 170),
            ArtistDesign("starboy", 784, 784),
            ArtistDesign("kiss-land", 784, 784),
        )),
        ArtistPack("Trueno", "trueno", listOf(
            ArtistDesign("firma-corona", 211, 158),
            ArtistDesign("dos-puentes", 469, 280),
            ArtistDesign("monograma-eub", 578, 816),
            ArtistDesign("bien-o-mal", 360, 83),
            ArtistDesign("firma-electrica", 345, 192),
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
