// Theme.kt

package com.mochyy.mochymusic.ui.theme

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavBackStackEntry
import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.platform.LocalContext
import app.podium.opusArtworkLoader
import app.podium.core.designsystem.artwork.LocalArtworkLoader
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

val DefaultThemeColor = Color(0xFF8E8E8E)

internal val LocalOpusDarkTheme = compositionLocalOf { true }

// TeamBitChord/BitChord 7709344, ui/theme/Theme.kt (GPL-3.0, see NOTICE).
// The same surface colour is also the tint input to HazeMaterials.
private val OpusInk = Color.Black
internal val OpusAccent: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.primary

@Composable
internal fun rememberOpusAccent(): Color {
    val (selected) = com.mochyy.mochymusic.utils.rememberPreference(
        com.mochyy.mochymusic.constants.SelectedThemeColorKey, defaultValue = OpusAccent.toArgb(),
    )
    return if (LocalLibraryPalette.current) OpusAccent else Color(selected)
}


// Active playback glyphs need a distinct colour beside white transport controls.
internal val OpusAccentForeground = Color(0xFF65B9F2)

// The existing remove swipe and the high-contrast light-theme error ink.
internal val OpusDestructive: Color
    @Composable get() = opusColor(Color(0xFFFF453A), Color(0xFFB3261E))

// Keep Library neutral, including shared filters and the active song. The
// player and sheets outside the destination retain the global appearance.
private val LocalLibraryPalette = staticCompositionLocalOf { false }

internal fun ColorScheme.libraryPalette() = copy(primary = onBackground, onPrimary = background)

@Composable
internal fun LibraryPalette(content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    CompositionLocalProvider(LocalLibraryPalette provides true) {
        MaterialTheme(colorScheme = remember(scheme) { scheme.libraryPalette() }, content = content)
    }
}

private fun opusScheme(dark: Boolean): ColorScheme {
    val background = if (dark) Color.Black else Color.White
    val foreground = if (dark) Color.White else Color.Black
    val surface = if (dark) Color(0xFF0D0D0F) else Color(0xFFF7F7F9)
    val panel = if (dark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
    val secondaryInk = if (dark) Color(0xFF8E8E93) else Color(0xFF6E6E73)
    val line = if (dark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = OpusAccentForeground, onPrimary = Color.Black,
        primaryContainer = panel, onPrimaryContainer = foreground,
        secondary = secondaryInk, onSecondary = background,
        secondaryContainer = panel, onSecondaryContainer = foreground,
        tertiary = foreground, onTertiary = background,
        tertiaryContainer = panel, onTertiaryContainer = foreground,
        background = background, onBackground = foreground,
        surface = surface, onSurface = foreground, surfaceTint = surface,
        surfaceVariant = panel, onSurfaceVariant = secondaryInk,
        surfaceContainerLowest = background, surfaceContainerLow = surface,
        surfaceContainer = surface, surfaceContainerHigh = panel, surfaceContainerHighest = panel,
        surfaceBright = if (dark) panel else background,
        surfaceDim = if (dark) background else panel,
        outline = line, outlineVariant = line, inversePrimary = background,
        inverseSurface = foreground, inverseOnSurface = background,
    )
}

internal val DarkOpusScheme = opusScheme(true)
internal val LightOpusScheme = opusScheme(false)

@Composable
@ReadOnlyComposable
internal fun opusColor(dark: Color, light: Color): Color =
    if (LocalOpusDarkTheme.current) dark else light

internal val LocalArtworkBackdrop = compositionLocalOf<androidx.compose.runtime.State<Color>?> { null }
internal val LocalArtworkForeground = compositionLocalOf<Color?> { null }
internal val LocalDarkArtworkEntries = staticCompositionLocalOf<SnapshotStateMap<String, Unit>?> { null }

/** Keep system glyphs readable on a dark artwork destination, including during tab changes. */
@Composable
internal fun DarkArtworkSystemBars(active: Boolean) {
    if (!active) return
    val entries = LocalDarkArtworkEntries.current ?: return
    val entry = LocalViewModelStoreOwner.current as? NavBackStackEntry ?: return
    DisposableEffect(entries, entry.id) {
        entries[entry.id] = Unit
        onDispose { entries.remove(entry.id) }
    }
}
private val LocalOpusSecondaryInk = compositionLocalOf { DarkOpusScheme.onSurfaceVariant }

/** Readable foreground chosen from the actual artwork, not the app's theme. */
internal fun transitioningArtworkForeground(backdrop: Color, lightInk: Color = OpusInk): Color {
    val level = backdrop.luminance()
    // At the polarity switch (L = .179) the 4.5:1 ranges end at #fdfdfd and #020202.
    // Ease inside those ranges. Clamping each frame separately reverses the fade near the switch.
    fun ease(value: Float): Float {
        val t = value.coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
    return when {
        level <= 0.145f -> Color.White
        level <= 0.179f -> lerp(Color.White, Color(0xFFFDFDFD), ease((level - 0.145f) / 0.034f))
        level < 0.213f -> lerp(Color(0xFF020202), lightInk, ease((level - 0.179f) / 0.034f))
        else -> lightInk
    }
}

internal fun artworkForeground(color: Color): Color =
    if (color.luminance() > 0.179f) Color.Black else Color.White

/** Check the visible color, including transparency. Preserve already legible colors exactly. */
internal fun readableInk(ink: Color, background: Color, ratio: Float = 4.56f): Color {
    val visible = if (ink.alpha == 1f) ink else ink.compositeOver(background)
    val adjusted = readableArtworkColor(visible, artworkForeground(background), background, ratio)
    return if (adjusted == visible) ink else adjusted
}

@Composable
internal fun rememberPlaybackInk(): Color {
    val accent = rememberOpusAccent()
    val backdrop = LocalArtworkBackdrop.current?.value ?: OpusPanel
    return remember(accent, backdrop) { readableInk(accent, backdrop) }
}

internal val OpusForeground: Color
    @Composable @ReadOnlyComposable get() = LocalArtworkForeground.current ?: MaterialTheme.colorScheme.onSurface

internal val OpusBackground: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.background

internal val OpusSecondaryForeground: Color
    @Composable @ReadOnlyComposable get() = LocalArtworkForeground.current?.let { ink ->
        val muted = ink.copy(alpha = 0.78f)
        LocalArtworkBackdrop.current?.value?.let { readableInk(muted, it) } ?: muted
    } ?: LocalOpusSecondaryInk.current

internal val OpusPage: Color
    @Composable @ReadOnlyComposable get() = OpusBackground

internal val OpusPanel: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surfaceVariant

internal val OpusDivider: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.outline

/** Keep the artwork hue while leaving room for dark text and controls over light surfaces. */
internal fun lightArtworkTint(artwork: Color, surface: Color): Color =
    readableArtworkColor(artwork.copy(alpha = 0.18f).compositeOver(surface), surface, LightOpusScheme.onSurfaceVariant)

/** Give a dynamic backdrop as much artwork colour as its foreground contrast allows. */
internal fun readableArtworkColor(artwork: Color, surface: Color, foreground: Color, ratio: Float = 4.5f): Color {
    val foregroundLuminance = foreground.luminance() + 0.05f
    fun contrast(color: Color): Float {
        val luminance = color.luminance() + 0.05f
        return maxOf(luminance, foregroundLuminance) / minOf(luminance, foregroundLuminance)
    }
    if (contrast(artwork) >= ratio) return artwork
    var safe = 0f
    var unsafe = 1f
    repeat(9) {
        val weight = (safe + unsafe) / 2f
        if (contrast(lerp(surface, artwork, weight)) >= ratio) safe = weight else unsafe = weight
    }
    return lerp(surface, artwork, safe)
}

/** Artwork hue stays intact; light/dark tonal values are calibrated against the Podium reference. */
internal fun podiumInspiredArtworkTone(artwork: Color, surface: Color, foreground: Color, dark: Boolean): Color {
    val hsl = FloatArray(3)
    androidx.core.graphics.ColorUtils.colorToHSL(artwork.toArgb(), hsl)
    val saturation = (hsl[1] * (if (dark) 0.94f else 0.83f)).coerceIn(0f, 1f)
    val lightness = if (dark) (0.16f + hsl[2] * 0.25f).coerceIn(0.16f, 0.38f)
        else (0.67f + hsl[2] * 0.22f).coerceIn(0.67f, 0.89f)
    val tone = Color(androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(hsl[0], saturation, lightness)))
    return readableArtworkColor(tone, surface, foreground)
}

/** The expanded player uses the established dark presentation while its surroundings keep the app theme. */
@Composable
internal fun OpusPlayerTheme(pureBlack: Boolean = false, content: @Composable () -> Unit) {
    val scheme = remember(pureBlack) { DarkOpusScheme.pureBlack(pureBlack) }
    ProvideOpusColors(scheme, darkTheme = true, content = content)
}

@Composable
internal fun ProvideOpusColors(scheme: ColorScheme, darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalOpusDarkTheme provides darkTheme,
            LocalArtworkForeground provides null,
            LocalArtworkBackdrop provides null,
            LocalContentColor provides scheme.onSurface,
            LocalOpusSecondaryInk provides scheme.onSurfaceVariant,
            content = content,
        )
    }
}

@Composable
fun MochyTheme(
    darkTheme: Boolean = true,
    pureBlack: Boolean = false,
    content: @Composable () -> Unit,
) {
    val target = remember(pureBlack, darkTheme) {
        if (darkTheme) DarkOpusScheme.pureBlack(pureBlack) else LightOpusScheme
    }
    val transition = tween<Color>(180)
    val page = animateColorAsState(target.background, transition, label = "Theme background").value
    val surface = animateColorAsState(target.surface, transition, label = "Theme surface").value
    val secondary = animateColorAsState(
        target.onSurfaceVariant,
        transition,
        label = "Theme secondary text",
    ).value
    val ink = transitioningArtworkForeground(surface, LightOpusScheme.onSurface)
    val variantInk = readableInk(secondary, surface, 4.5f)
    val colorScheme = remember(target, page, surface, ink, variantInk) {
        target.copy(background = page, surface = surface, onBackground = ink, onSurface = ink, onSurfaceVariant = variantInk)
    }
    val context = LocalContext.current.applicationContext
    val loader = remember(context) { opusArtworkLoader(context) }

    val resolvedFonts = AppFonts.resolvedFonts()
    val typography = remember(resolvedFonts) { appTypography(resolvedFonts) }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
    ) {
        CompositionLocalProvider(
            LocalOpusDarkTheme provides darkTheme,
            LocalArtworkForeground provides null,
            LocalArtworkBackdrop provides null,
            LocalContentColor provides colorScheme.onSurface,
            LocalArtworkLoader provides loader,
            LocalOpusSecondaryInk provides variantInk,
        ) {
            ProvideTextStyle(value = typography.bodyLarge, content = content)
        }
    }
}

fun Bitmap.extractThemeColor(): Color = vintageCoverColors().side


fun ColorScheme.pureBlack(apply: Boolean) =
    if (apply) copy(
        surface = Color.Black,
        background = Color.Black
    ) else this

val ColorSaver = object : Saver<Color, Int> {
    override fun restore(value: Int): Color = Color(value)
    override fun SaverScope.save(value: Color): Int = value.toArgb()
}
