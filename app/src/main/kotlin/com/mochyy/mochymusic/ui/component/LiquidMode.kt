package com.mochyy.mochymusic.ui.component

import kotlin.math.roundToInt

/** Preserve the original stored names. Hardware fallback never rewrites a choice. */
internal enum class MiniLens {
    Frost, Soft, Deep;

    fun effective(api: Int, accelerated: Boolean, blurEnabled: Boolean, moduleGlass: Boolean): MiniLens = when {
        this == Frost || api < 31 || !accelerated || !blurEnabled || moduleGlass -> Frost
        api < 33 -> Soft
        else -> this
    }

    companion object {
        fun read(raw: String) = entries.firstOrNull { it.name == raw } ?: Frost
    }
}

// BitChord keeps the photograph clear until 55% of the artist header has passed.
internal fun artistEdgeOpacity(progress: Float): Float =
    ((progress - 0.55f) / 0.30f).coerceIn(0f, 1f)

internal fun headerBlurHeight(headerPx: Int, collapsedPx: Float, fadePx: Int): Int {
    if (headerPx <= 0) return 0
    val hidden = if (collapsedPx.isFinite()) collapsedPx.roundToInt().coerceIn(0, headerPx) else 0
    return headerPx - hidden + fadePx
}
