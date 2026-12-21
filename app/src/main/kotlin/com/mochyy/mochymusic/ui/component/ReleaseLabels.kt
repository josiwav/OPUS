package com.mochyy.mochymusic.ui.component

import androidx.annotation.StringRes
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.db.entities.AlbumEntity
import com.music.innertube.models.ReleaseKind
import com.music.innertube.models.releaseKindFor

internal fun AlbumEntity.displayReleaseKind(): ReleaseKind =
    if (isLocal) ReleaseKind.ALBUM else releaseKind?.let { saved ->
        ReleaseKind.entries.firstOrNull { it.name == saved }
    } ?: releaseKindFor(id, title)

@StringRes
internal fun releaseKindLabel(kind: ReleaseKind): Int = when (kind) {
    ReleaseKind.ALBUM -> R.string.item_kind_album
    ReleaseKind.EP -> R.string.opus_format_ep
    ReleaseKind.SINGLE -> R.string.opus_format_single
    ReleaseKind.UNKNOWN -> R.string.opus_format_release
}

@StringRes
internal fun viewReleaseLabel(kind: ReleaseKind): Int = when (kind) {
    ReleaseKind.EP -> R.string.opus_view_ep
    ReleaseKind.ALBUM -> R.string.opus_view_album
    else -> R.string.opus_view_release
}

@StringRes
internal fun releaseEndLabel(kind: ReleaseKind): Int = when (kind) {
    ReleaseKind.EP -> R.string.opus_end_of_ep
    ReleaseKind.ALBUM -> R.string.pc_end_of_album
    else -> R.string.opus_end_of_release
}
