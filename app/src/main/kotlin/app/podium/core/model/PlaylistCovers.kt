package app.podium.core.model

/** Stable keys shared by both playlist editors. The database stores the Android asset URI. */
object PlaylistCovers {
    const val DEFAULT = "disc_default"
    private const val PREFIX = "podium-playlist-cover://"
    private const val ASSET = "file:///android_asset/playlist_covers/"

    val keys = listOf(
        DEFAULT, "cd", "disc_15_common", "disc_10-aura", "disc_5-redliquid",
        "disc_2-blue", "disc_6-silver", "disc_8-disco", "disc_11-fire", "disc_14-city",
        "cover_13", "cover_14", "cover_15", "cover_16", "cover_17",
        "md_hispace_cyan", "md_hispace_violet", "md_hispace_rose", "md_hispace_green", "md_hispace_silver",
        "cover_12", "md_ocean", "md_sailor", "md_scouter_black", "md_neige",
    )

    // Older playlists must still resolve their artwork, even when it is outside the new grid.
    private val known = keys.toSet() + listOf(
        "disc_3-blue", "disc_4-platinium", "disc_7-tatto", "disc_13-vicecity",
        "disc_9-error", "disc_12-minecraft", "airpods", "die", "headphone", "music_curse", "supreme",
    ) + (12..22).map { "cover_$it" }

    fun assetUri(key: String?): String? = key?.takeIf(known::contains)?.let { "$ASSET$it.jpg" }

    fun keyFromAsset(url: String?): String? = url?.takeIf { it.startsWith(ASSET) && it.endsWith(".jpg") }
        ?.removePrefix(ASSET)?.removeSuffix(".jpg")?.takeIf(known::contains)

    fun uri(key: String?): String? = key?.takeIf(known::contains)?.let { PREFIX + it }

    fun assetPath(uri: String): String? = uri.takeIf { it.startsWith(PREFIX) }
        ?.removePrefix(PREFIX)?.takeIf(known::contains)?.let { "playlist_covers/$it.jpg" }
}
