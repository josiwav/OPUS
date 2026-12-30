package com.mochyy.mochymusic.widget.studio

import android.content.Intent
import androidx.compose.runtime.staticCompositionLocalOf

// A single, consumable navigation request. It never changes the saved startup mode.
internal class WidgetRoute(val action: Action, val songId: String?, val consume: () -> Unit)
internal val LocalWidgetRoute = staticCompositionLocalOf<WidgetRoute?> { null }
internal const val OPEN_WIDGET = "com.mochyy.mochymusic.widget.OPEN."
internal val destinations = setOf(Action.PLAYER, Action.LYRICS, Action.EQUALIZER, Action.OUTPUT,
    Action.VINTAGE_LIBRARY, Action.VINTAGE_PLAYER, Action.SHARE)

internal fun Intent.widgetDestination(): Action? {
    val verb = action?.takeIf { it.startsWith(OPEN_WIDGET) } ?: return null
    return destinations.firstOrNull { it.name == verb.removePrefix(OPEN_WIDGET) }
}
internal val LocalModernWidget = staticCompositionLocalOf { false }
