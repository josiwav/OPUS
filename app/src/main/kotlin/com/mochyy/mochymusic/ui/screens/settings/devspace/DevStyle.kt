// colours, type and small helpers shared by the dev spaces page

package com.mochyy.mochymusic.ui.screens.settings.devspace

import com.mochyy.mochymusic.ui.theme.OpusCardRule
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.theme.LightControls
import com.mochyy.mochymusic.ui.theme.OpusCardSurface
import com.mochyy.mochymusic.ui.component.SettingsInk
import androidx.compose.material3.MaterialTheme
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.ui.theme.InterFontFamily

// the mock's measures: 34dp page sides, 24dp cards
internal val DevSideInset = 34.dp
internal val DevCardCorner = 24.dp
internal val DevCardPad = 20.dp

internal val DevCard: Color @Composable get() = OpusCardSurface
internal val DevRow: Color @Composable get() = MaterialTheme.colorScheme.surface
internal val DevMuted: Color @Composable get() = SettingsInk
internal val DevPill: Color @Composable get() = opusColor(MaterialTheme.colorScheme.outline, LightControls.button)
internal val DevRule: Color @Composable get() = OpusCardRule
internal val DevLinkText: Color @Composable get() = SettingsInk

@Composable
internal fun devText(
    size: Float,
    weight: FontWeight = FontWeight.Bold,
    color: Color = MaterialTheme.colorScheme.onSurface,
    tracking: Float = -0.4f,
) = TextStyle(fontFamily = InterFontFamily, fontWeight = weight, fontSize = size.sp, letterSpacing = tracking.sp, color = color)

/** a big figure's size in dp, so it follows the card's width rather than the font-size setting */
@Composable
internal fun devFigureSp(dp: Float): TextUnit = with(LocalDensity.current) { dp.dp.toSp() }

internal fun Context.openDevUrl(url: String) {
    val clean = url.trim()
    val parsed = runCatching { Uri.parse(clean) }.getOrNull() ?: return
    val scheme = parsed.scheme?.lowercase()
    // never let a module or bad link fire intent://, file://, or javascript:
    if (scheme != "https" && scheme != "http") return
    if (parsed.host.isNullOrBlank()) return
    runCatching {
        startActivity(Intent(Intent.ACTION_VIEW, parsed).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
