package com.mochyy.mochymusic.eq.audio

/** Stereo-linked sample ceiling. Release must also be checked against this frame. */
internal fun limitedGain(peak: Float, previous: Float, release: Float): Float {
    val candidate = previous + (1f - previous) * release
    return if (peak * candidate > 0.944f) 0.944f / peak else candidate
}
