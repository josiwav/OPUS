// Port of BitChord AppSettings.ceilingFor and AudioQuality.permits (GPL-3.0).
// See NOTICE. OPUS keeps its own source IDs and adds an opt-out for each network.
package com.mochyy.mochymusic.playback

import androidx.datastore.preferences.core.Preferences
import com.mochyy.mochymusic.constants.MeteredCeilingKey
import com.mochyy.mochymusic.constants.UnmeteredCeilingKey
import com.mochyy.mochymusic.extensions.toEnum
import com.mochyy.mochymusic.constants.AudioQuality
import com.mochyy.mochymusic.module.applemusic.AppleMusicModule
import com.mochyy.mochymusic.module.jiosaavn.JioSaavnModule
import com.mochyy.mochymusic.modules.SourceModules

internal enum class StreamCeiling {
    LOW, MEDIUM, HIGH, LOSSLESS, OPUS;

    fun permits(id: String): Boolean = when (this) {
        LOSSLESS, OPUS -> true
        // OPUS has two known AAC-only modules. Unknown modules may serve lossless.
        HIGH -> id == SourceModules.YouTubeId || id == JioSaavnModule.Id || id == AppleMusicModule.Id
        MEDIUM, LOW -> id == SourceModules.YouTubeId
    }

    // Keep explicit lower preferences and use OPUS's own Low format for both backends.
    fun youtube(selected: AudioQuality, metered: Boolean, saver: Boolean): AudioQuality = when {
        saver || this == LOW -> AudioQuality.LOW
        this == MEDIUM && selected != AudioQuality.LOW -> AudioQuality.MEDIUM
        selected == AudioQuality.AUTO && this == OPUS && metered -> AudioQuality.MEDIUM
        selected == AudioQuality.AUTO || selected.usesMonochrome -> AudioQuality.HIGH
        else -> selected
    }

    companion object {
        // BitChord defaults both network classes to LOSSLESS. No enabled source is
        // excluded, and a manually selected lower tier still wins.
        val Default = LOSSLESS

        fun from(preferences: Preferences, mobile: Boolean) = ceilingFor(
            preferences[UnmeteredCeilingKey].toEnum(Default),
            preferences[MeteredCeilingKey].toEnum(Default),
            mobile,
        )

        fun ceilingFor(wifi: StreamCeiling, cellular: StreamCeiling, metered: Boolean?): StreamCeiling =
            if (metered == true) cellular else wifi
    }
}
