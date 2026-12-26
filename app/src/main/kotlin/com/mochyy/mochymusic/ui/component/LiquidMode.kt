package com.mochyy.mochymusic.ui.component

import kotlin.math.roundToInt

/** Preserve the original stored names. Hardware fallback never rewrites a choice. */
internal enum class MiniLens {
    Frost, Soft, Deep;

    // Frost is the existing stored "off" value. Disabling keeps the last
    // lens in PreviousLensKey, so older preferences and undo still work.
    fun switched(on: Boolean, previous: String): MiniLens = when {
        !on -> Frost
        this != Frost -> this
        read(previous) == Deep -> Deep
        else -> Soft
    }

    fun effective(api: Int, accelerated: Boolean, blurEnabled: Boolean, moduleGlass: Boolean): MiniLens = when {
        this == Frost || !headerBlurSupported(api, accelerated, blurEnabled) || moduleGlass -> Frost
        api < 33 -> Soft
        else -> this
    }

    companion object {
        fun read(raw: String) = entries.firstOrNull { it.name == raw } ?: Frost
    }
}

// Page headers sample their own sibling, independently of the chrome material.
internal fun headerBlurSupported(api: Int, accelerated: Boolean, blurEnabled: Boolean) =
    api >= 31 && accelerated && blurEnabled

// BitChord keeps the photograph clear until 55% of the artist header has passed.
internal fun artistEdgeOpacity(progress: Float): Float =
    ((progress - 0.55f) / 0.30f).coerceIn(0f, 1f)

internal fun headerBlurHeight(headerPx: Int, collapsedPx: Float, fadePx: Int): Int {
    if (headerPx <= 0) return 0
    val hidden = if (collapsedPx.isFinite()) collapsedPx.roundToInt().coerceIn(0, headerPx) else 0
    return headerPx - hidden + fadePx
}
