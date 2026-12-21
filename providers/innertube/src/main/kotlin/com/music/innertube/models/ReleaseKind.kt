package com.music.innertube.models

import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
enum class ReleaseKind { UNKNOWN, ALBUM, EP, SINGLE }

private val typedTitle = Regex("""\s+(?:[-–—]\s*|\()(EP|Single)\)?$""", RegexOption.IGNORE_CASE)

/** A provider browse ID identifies an edition. Counts and duration do not determine its format. */
fun releaseKindFor(id: String, title: String, sourceLabel: String? = null): ReleaseKind {
    // Apple Music 6847771721 matches this exact YouTube release and its five recordings.
    if (id == "MPREb_TEbD3MOkm5G") return ReleaseKind.EP
    return when (sourceLabel?.trim()?.lowercase(Locale.ROOT)) {
        "ep", "e.p.", "mini album", "mini-album", "ミニアルバム", "미니 앨범", "迷你专辑", "迷你專輯" -> ReleaseKind.EP
        "single", "sencillo", "シングル", "싱글", "单曲", "單曲" -> ReleaseKind.SINGLE
        else -> when (typedTitle.find(title)?.groupValues?.get(1)?.lowercase(Locale.ROOT)) {
            "ep" -> ReleaseKind.EP
            "single" -> ReleaseKind.SINGLE
            else -> when (sourceLabel?.trim()?.lowercase(Locale.ROOT)) {
                "album", "álbum", "albúm", "альбом", "アルバム", "앨범", "专辑", "專輯" -> ReleaseKind.ALBUM
                else -> ReleaseKind.UNKNOWN
            }
        }
    }
}

internal fun declaredReleaseKind(id: String, title: String, subtitle: Runs?): ReleaseKind =
    releaseKindFor(id, title, subtitle?.runs?.firstOrNull()?.takeIf { it.navigationEndpoint == null }?.text)
