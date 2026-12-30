package com.mochyy.mochymusic.widget.studio

import android.graphics.Bitmap

/** Coordinates are in the cropped reference's own plane. The host scales both axes uniformly. */
internal enum class Design(val w: Int, val h: Int, val es: String, val en: String) {
    W01(560, 590, "Cromático", "Chromatic"),
    W02(558, 600, "Carpeta con letras", "Lyrics folder"),
    W03(530, 268, "Carbón", "Charcoal"),
    W04(532, 226, "Gris", "Grey"),
    W05(560, 246, "Nácar", "Pearl"),
    W06(494, 232, "Clásico plata", "Silver classic"),
    W07(486, 228, "Clásico grafito", "Graphite classic"),
    W08(532, 260, "Volumen", "Volume"),
    W09(486, 229, "Tocadiscos", "Turntable"),
    W10(282, 282, "Inmersivo", "Immersive"),
    W11A(288, 288, "Portada clara", "Light cover"),
    W11B(288, 288, "Cola clara", "Light queue"),
    W11C(288, 288, "Cola oscura", "Dark queue"),
    W11D(288, 288, "Portada oscura", "Dark cover"),
    W12(300, 300, "Vinilo y funda", "Record sleeve"),
    W13(505, 242, "Cromático ancho", "Wide chromatic");

    val wide get() = ratio > 1.5f
    val ratio get() = w.toFloat() / h
    val code get() = if (name.length == 4) "W11-" + name.last() else name
    fun title(spanish: Boolean) = code + " · " + if (spanish) es else en
}

internal enum class Format {
    ALL, SQUARE, WIDE;

    val designs get() = catalog.filter { this == ALL || it.wide == (this == WIDE) }

    private companion object {
        val catalog = listOf(
            Design.W01, Design.W10, Design.W02, Design.W12,
            Design.W11A, Design.W11D, Design.W11B, Design.W11C,
            Design.W13, Design.W06, Design.W07, Design.W09,
            Design.W03, Design.W04, Design.W05, Design.W08,
        )
    }
}

internal data class Track(
    val id: String, val title: String, val artist: String, val url: String?, val duration: Long,
    val index: Int = -1, val local: Boolean = false, val album: String = "", val cover: Bitmap? = null,
)

internal enum class Output { PHONE, WIRED, USB, BLUETOOTH, HDMI }
internal data class Frame(
    val song: Track? = null,
    val playing: Boolean = false, val position: Long = 0, val previous: Boolean = false,
    val next: Boolean = false, val liked: Boolean = false, val seekable: Boolean = false,
    val genre: String = "", val lines: List<String> = emptyList(), val synced: Boolean = false,
    val queue: List<Track> = emptyList(), val output: Output? = null, val device: String = "",
    val volume: Float? = null, val fixed: Boolean = false, val spanish: Boolean = true,
    val palette: Atmosphere = Atmosphere(), val headphones: Boolean = false,
    val source: Source? = null,
    val clock: String = "", val idle: String = "OPUS",
) {
    val duration get() = song?.duration ?: 0L
    val progress get() = if (duration > 0) (position.toFloat() / duration).coerceIn(0f,1f) else 0f
    val title get() = song?.title ?: idle
    val artist get() = song?.artist.orEmpty()
    val live get() = song != null
    val elapsed get() = if (live) time(position) else "–:––"
    val total get() = time(duration.takeIf { it > 0 } ?: -1)
    val remaining get() = if (duration > 0) "−" + time((duration - position).coerceAtLeast(0)) else "–:––"
}

internal fun time(ms: Long): String {
    if (ms < 0) return "–:––"
    val seconds = ms / 1000
    return (seconds / 60).toString() + ":" + (seconds % 60).toString().padStart(2, '0')
}

internal enum class Source { LOCAL, DOWNLOAD, CACHE, ONLINE }

internal enum class Action {
    PLAYER, LYRICS, EQUALIZER, VINTAGE_LIBRARY, VINTAGE_PLAYER,
    TOGGLE, BACK, NEXT, OUTPUT, SHARE, LIKE, LESS, MORE, VOLUME, TRACK, SEEK
}

internal data class Target(val action: Action, val left: Float, val top: Float, val right: Float,
                           val bottom: Float, val value: Int)
internal data class Drawing(val bitmap: Bitmap, val targets: List<Target>)

// Ignore changes which are not visible on this face, especially one-second progress on a static card.
internal fun Frame.forDesign(design: Design): Frame {
    val words = design == Design.W02 || design == Design.W09
    val list = design == Design.W11B || design == Design.W11C
    val outputIcon = design == Design.W01 || design in Design.W03..Design.W05
    return copy(
        position = if (design == Design.W01 || design == Design.W09) 0 else position,
        previous = design != Design.W01 && design != Design.W09 && previous,
        queue = if (list) queue else emptyList(),
        lines = if (words) listOf("", lines.getOrNull(1).orEmpty(), "") else emptyList(), synced = words && synced,
        clock = if (design == Design.W02) clock else "", source = source.takeIf { design == Design.W02 },
        liked = design == Design.W10 && liked, headphones = outputIcon && headphones,
        output = output.takeIf { design == Design.W08 }, volume = volume.takeIf { design == Design.W08 },
        device = if (design == Design.W08) device else "",
    )
}
