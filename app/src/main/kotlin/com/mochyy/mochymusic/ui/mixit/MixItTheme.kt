// MixItTheme.kt

package com.mochyy.mochymusic.ui.mixit

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.CrossmixMode
import com.mochyy.mochymusic.mixit.MixItFallbackMode
import kotlin.math.roundToInt

/**
 * Studio palette & lightweight formatting helpers for Mix It.
 * Warm DJ amber-gold accents over deep obsidian surfaces, matching Mochy's dark glass aesthetic.
 */
internal object MixItColors {
    val SheetSurface = Color(0xFF101013)
    val DeckBackground = Color(0xFF15151A)
    val CardSurface = Color(0xFF1B1B21)
    val CardSurfaceElevated = Color(0xFF23232B)
    val Hairline = Color.White.copy(alpha = 0.09f)

    // Signature DJ Gold from the Transition Editor concept
    val Gold = Color(0xFFF5D64B)
    val GoldBright = Color(0xFFFFE97D)
    val GoldSoft = Color(0xFFF5D64B).copy(alpha = 0.16f)
    val GoldBorder = Color(0xFFF5D64B).copy(alpha = 0.72f)
    val OnGold = Color(0xFF13120D)

    // Distinct yet cohesive waveform colors for Track 1 (Outgoing) and Track 2 (Incoming)
    val Track1Wave = Color(0xFFE9E6DC).copy(alpha = 0.72f)
    val Track1WaveActive = Color(0xFFFFF4BD)
    val Track2Wave = Color(0xFFD2DBE8).copy(alpha = 0.72f)
    val Track2WaveActive = Color(0xFFEAF3FF)

    // Cool cyan hint for beat-lock / incoming curve contrast
    val SyncAccent = Color(0xFF7BE3FF)

    val TextPrimary = Color.White
    val TextSecondary = Color.White.copy(alpha = 0.62f)
    val TextMuted = Color.White.copy(alpha = 0.58f)
}

internal fun formatMixClock(ms: Long): String {
    val clamped = ms.coerceAtLeast(0L)
    val totalSeconds = clamped / 1_000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}

@Composable
internal fun formatMixDuration(durationMs: Long, beatMs: Double?): String {
    val sec = durationMs / 1_000.0
    val secLabel = if (kotlin.math.abs(sec - sec.roundToInt()) < 0.12) "${sec.roundToInt()}s" else "%.1fs".format(sec)
    if (beatMs != null && beatMs in 250.0..1_200.0) {
        val beats = (durationMs / beatMs).roundToInt().coerceAtLeast(1)
        return "${mixItBeats(beats)} · $secLabel"
    }
    return secLabel
}

@Composable
internal fun fallbackDisplayLabel(
    fallback: MixItFallbackMode,
    appMode: CrossmixMode,
    manualCrossfadeSeconds: Int,
): String = when (fallback) {
    MixItFallbackMode.CROSSMIX -> "CrossMix"
    MixItFallbackMode.AUTO_CROSSFADE -> stringResource(R.string.transition_auto)
    MixItFallbackMode.OFF -> stringResource(R.string.mixit_no_transition)
    MixItFallbackMode.APP_DEFAULT -> when (appMode) {
        CrossmixMode.CROSSMIX -> "CrossMix"
        CrossmixMode.AUTOMIX -> "AutoMix"
        CrossmixMode.AUTO_CROSSFADE -> stringResource(R.string.transition_auto)
        CrossmixMode.MANUAL_CROSSFADE -> "${stringResource(R.string.crossfade)} · ${manualCrossfadeSeconds}s"
        CrossmixMode.OFF -> stringResource(R.string.mixit_no_transition)
    }
}

@Composable
internal fun mixItBeats(count: Int): String = pluralStringResource(R.plurals.mixit_beats, count, count)

// Preset names are persisted as part of a transition. Only translate them at presentation time.
@Composable
internal fun mixItName(name: String): String {
    val resource = when (name) {
        "None" -> R.string.none
        "Crossfade" -> R.string.crossfade
        "Echo" -> R.string.xmix_effect_echo
        "Dub Echo" -> R.string.mixit_dub_echo
        "Reverb Wash" -> R.string.xmix_effect_reverb
        "Low-Pass Sweep" -> R.string.mixit_low_pass
        "High-Pass Lift" -> R.string.mixit_high_pass
        "Vinyl Backspin" -> R.string.mixit_backspin
        "Tape Stop" -> R.string.xmix_effect_tape_stop
        "Loop Roll" -> R.string.mixit_loop_roll
        "Stutter Gate" -> R.string.mixit_stutter
        "Energy Riser" -> R.string.mixit_riser
        "Phaser Glide" -> R.string.mixit_phaser
        "Lo-Fi Melt" -> R.string.mixit_lofi
        "3D Orbit" -> R.string.mixit_orbit
        "Fade to Far" -> R.string.xmix_effect_far_away
        "Your Transition Setting" -> R.string.mixit_default_transition
        "Auto Crossfade" -> R.string.transition_auto
        "No Transition" -> R.string.mixit_no_transition
        "Bass Swap" -> R.string.mixit_bass_swap
        "Custom Fade" -> R.string.mixit_custom_fade
        "Smooth Blend" -> R.string.mixit_smooth
        "Club Bass Swap" -> R.string.mixit_club
        "Echo Drop" -> R.string.mixit_drop
        "Filter Ride" -> R.string.mixit_filter
        "Dreamy Reverb" -> R.string.mixit_dream
        "Hype Loop Roll" -> R.string.mixit_hype
        else -> return name
    }
    return stringResource(resource)
}
