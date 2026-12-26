package com.mochyy.mochymusic.playback

/** Never treat missing measurements as evidence of room for an automatic overlap. */
internal fun preserveBoundary(
    album: String?, nextAlbum: String?, tailMs: Long?, leadMs: Long?,
): Boolean = !album.isNullOrBlank() && album == nextAlbum &&
    (tailMs == null || leadMs == null || (tailMs <= 400 && leadMs <= 400))
