package com.mochyy.mochymusic.ui.component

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
