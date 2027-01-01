// StreamFacts.kt

package com.mochyy.mochymusic.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import com.mochyy.mochymusic.db.entities.FormatEntity

/** What a song is actually playing as, for the player's format badge. */
data class StreamFacts(
    /** "OPUS", "AAC", "FLAC"...: the input format observed by Media3, never the requested tier */
    val codec: String? = null,
    /** samples per second, as the decoder is given them */
    val sampleRate: Int? = null,
    /** from a source module, so the song's YouTube format record doesn't describe it */
    val fromModule: Boolean = false,
) {
    /**
     * "OPUS · 160 kbps" for Discord's {quality}. The bitrate comes from YouTube's record of the
     * stream; without one (lossless files, modules) the sample rate stands in: "FLAC · 44.1 kHz".
     */
    fun describe(youtubeFormat: FormatEntity?): String? {
        val kbps = youtubeFormat?.takeUnless { fromModule }?.bitrate?.takeIf { it > 0 }?.let { "${(it + 500) / 1000} kbps" }
        val rate = sampleRate?.let { String.format(java.util.Locale.US, "%.1f kHz", it / 1000f) }
        return listOfNotNull(codec, kbps ?: rate).joinToString(" · ").ifEmpty { null }
    }

    companion object {
        /** the badge's names for a decoder format */
        fun codecOf(mimeType: String?, codecs: String? = null): String? {
            val mime = mimeType?.lowercase().orEmpty()
            val codec = codecs?.lowercase().orEmpty()
            // A manifest/codec hint may describe a different representation. The sample
            // MIME supplied to the decoder wins, including ordinary E-AC-3 vs JOC.
            val he = codec == "mp4a.40.5" || codec == "mp4a.40.29"
            return when (mime) {
                MimeTypes.AUDIO_OPUS -> "OPUS"
                MimeTypes.AUDIO_FLAC -> "FLAC"
                MimeTypes.AUDIO_ALAC -> "ALAC"
                MimeTypes.AUDIO_E_AC3_JOC -> "DOLBY ATMOS"
                MimeTypes.AUDIO_E_AC3 -> "E-AC-3"
                MimeTypes.AUDIO_AC3 -> "AC-3"
                MimeTypes.AUDIO_AC4 -> "AC-4"
                MimeTypes.AUDIO_AAC -> if (he) "HE-AAC" else "AAC"
                MimeTypes.AUDIO_VORBIS -> "VORBIS"
                MimeTypes.AUDIO_MPEG -> "MP3"
                MimeTypes.AUDIO_RAW -> "PCM"
                else -> when {
                    codec.startsWith("opus") -> "OPUS"
                    he -> "HE-AAC"
                    codec.startsWith("mp4a") -> "AAC"
                    codec == "ec-3" -> "E-AC-3"
                    codec == "ac-3" -> "AC-3"
                    codec.startsWith("ac-4") -> "AC-4"
                    codec == "vorbis" -> "VORBIS"
                    codec == "mp3" -> "MP3"
                    mime == "audio/webm" -> "OPUS"
                    mime == "audio/mp4" && codec.isEmpty() -> "AAC"
                    else -> null
                }
            }
        }

        fun input(format: Format, fromModule: Boolean): StreamFacts {
            val codec = codecOf(format.sampleMimeType, format.codecs)
            val rate = format.sampleRate.takeIf { it > 0 }
            return StreamFacts(codec, rate, fromModule)
        }

        /** from YouTube's record of the format it handed over */
        fun of(format: FormatEntity): StreamFacts = StreamFacts(
            // A saved download row can describe an older stream of this song.
            codec = codecOf(format.mimeType, format.codecs)?.takeUnless {
                it == "FLAC" || it == "ALAC" || it == "PCM" || it == "DOLBY ATMOS"
            },
            sampleRate = format.sampleRate?.takeIf { it > 0 },
        )

        /** the selected audio track's format, as the player has it */
        @OptIn(UnstableApi::class)
        fun selectedAudio(tracks: Tracks): Format? {
            for (group in tracks.groups) {
                if (group.type != C.TRACK_TYPE_AUDIO) continue
                for (i in 0 until group.length) if (group.isTrackSelected(i)) return group.getTrackFormat(i)
            }
            return null
        }
    }
}
