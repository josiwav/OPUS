package com.mochyy.mochymusic.playback

internal const val AlbumAudioCachePrefix = "album-audio|"

/** Format keys from versions that allowed a substitute cannot certify the album recording. */
internal fun albumAudioCacheKey(recordingId: String) = AlbumAudioCachePrefix + recordingId

internal class AlbumAudioUnavailable(cause: Throwable? = null) : java.io.IOException(cause)
