// shared building blocks for every onboarding page, width is capped so tablets don't stretch them

package com.mochyy.mochymusic.ui.screens.setup.onboarding

import com.mochyy.mochymusic.ui.theme.OpusCardSurface
import com.mochyy.mochymusic.ui.theme.LightControls
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.draw.clipToBounds
import com.mochyy.mochymusic.importer.account.AccountService
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.mochyy.mochymusic.ui.component.ReadableAccent
import com.mochyy.mochymusic.ui.component.SettingsInk
import com.mochyy.mochymusic.ui.theme.readableArtworkColor
import androidx.compose.ui.graphics.compositeOver
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.border
import com.mochyy.mochymusic.ui.theme.OpusAccentForeground
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.theme.OpusForeground
import androidx.compose.ui.unit.em
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.ui.component.AppSwitch
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import com.mochyy.mochymusic.ui.component.RemoteFocus

// Shared import pages can draw the sky inside Library without entering the setup wizard.
private val LocalSetupNavigation = androidx.compose.runtime.compositionLocalOf { false }
private val LocalSetupStyle = androidx.compose.runtime.compositionLocalOf { false }

@Composable
internal fun SetupAppearance(active: Boolean = true, content: @Composable () -> Unit) {
    val dark = if (active) androidx.compose.foundation.isSystemInDarkTheme()
        else com.mochyy.mochymusic.ui.theme.LocalOpusDarkTheme.current
    val scheme = when {
        !active -> MaterialTheme.colorScheme
        dark -> com.mochyy.mochymusic.ui.theme.DarkOpusScheme
        else -> com.mochyy.mochymusic.ui.theme.LightOpusScheme
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalSetupStyle provides active, LocalSetupNavigation provides active) {
        com.mochyy.mochymusic.ui.theme.ProvideOpusColors(scheme, dark, content)
    }
}

internal object Onb {
    val Refined: Boolean
        @Composable get() = LocalSetupStyle.current
    val SetupSurface: Color
        @Composable get() = if (com.mochyy.mochymusic.ui.theme.LocalOpusDarkTheme.current) Color.Black else Color(0xFFF2F2F7)
    val Action: Color
        @Composable get() = OpusAccentForeground
    val Page: Color
        @Composable get() = if (Refined) SetupSurface else opusColor(Color.Black, Color.White)
    val Card: Color
        @Composable get() = OpusCardSurface
    val CardPressed: Color
        @Composable get() = opusColor(MaterialTheme.colorScheme.outline, LightControls.button)
    val Field: Color
        @Composable get() = MaterialTheme.colorScheme.surface
    val Title: Color
        @Composable get() = MaterialTheme.colorScheme.onBackground
    val Subtitle: Color
        @Composable get() = Title.copy(alpha = .78f)
    val Muted: Color
        @Composable get() = SettingsInk
    val Faint: Color
        @Composable get() = SettingsInk
    val ButtonPrimary: Color
        @Composable get() = Action
    val ButtonSecondary: Color
        @Composable get() = Title.copy(alpha = if (com.mochyy.mochymusic.ui.theme.LocalOpusDarkTheme.current) .16f else .15f)
    val Badge: Color
        @Composable get() = Card

    /** wider than this and pages stop growing, centred, so a tablet doesn't get 1000dp lines */
    val MaxContentWidth = 520.dp

    /** room the sheet's handle needs above the page */
    val TopClearance = 52.dp
}

/** what went wrong, soft enough to sit on the dark pages */
internal val OnbError: Color
        @Composable get() = opusColor(Color(0xFFFF8A80), Color(0xFFB3261E))

/** title tracking as tight as home's headings, the old looser values made them read wider than the text around them */
internal val OnbTitleTracking = (-.03).em
internal val OnbSubtitleTracking = 0.em

/** side padding that shrinks on very narrow screens or big display-size settings */
@Composable
internal fun rememberSidePadding(maxWidth: Dp): Dp = remember(maxWidth) { if (maxWidth < 340.dp) 20.dp else 28.dp }

// Build the light field in colour first. Mask it once, so only the tail picks
// up the page surface. Both the sheet and the full page use local coordinates.
internal fun DrawScope.drawDaylight(edge: Color, light: Color, height: Float, opacity: Float = 1f) {
    if (height <= 0f || size.width <= 0f || opacity <= 0f) return
    val clamp = android.graphics.Shader.TileMode.CLAMP
    // Ease into the highlight well before the centre, with a slight falloff at the far edge.
    val field = android.graphics.LinearGradient(0f, 0f, size.width, 0f,
        floatArrayOf(0f, .43f, .68f, .88f, 1f, .91f).map {
            androidx.compose.ui.graphics.lerp(edge, light, it).toArgb()
        }.toIntArray(), floatArrayOf(0f, .23f, .38f, .55f, .78f, 1f), clamp)
    val fade = android.graphics.LinearGradient(0f, 0f, 0f, height,
        intArrayOf(-1, -1, 0xF8FFFFFF.toInt(), 0xE5FFFFFF.toInt(), 0xD2FFFFFF.toInt(),
            0xBFFFFFFF.toInt(), 0x91FFFFFF.toInt(), 0x6BFFFFFF, 0x47FFFFFF, 0x28FFFFFF, 0x0BFFFFFF, 0),
        floatArrayOf(0f, .2f, .28f, .37f, .45f, .50f, .58f, .65f, .72f, .79f, .90f, 1f), clamp)
    val paint = android.graphics.Paint(android.graphics.Paint.DITHER_FLAG).apply {
        shader = android.graphics.ComposeShader(field, fade, android.graphics.PorterDuff.Mode.DST_IN)
        alpha = (opacity.coerceIn(0f, 1f) * 255f).toInt()
    }
    drawContext.canvas.nativeCanvas.drawRect(0f, 0f, size.width, height, paint)
}

/** The light source lies off-centre, in a wide ellipse that follows the actual panel. */
internal fun DrawScope.drawSetupLight(dark: Boolean, service: AccountService? = null, height: Float = size.height, opacity: Float = 1f) {
    val (edge, glow) = when (service) {
        AccountService.SPOTIFY -> Color(0xFF044332) to Color(0xFF14A954)
        AccountService.APPLE_MUSIC -> Color(0xFF590C25) to Color(0xFFD9204C)
        AccountService.YOUTUBE_MUSIC -> Color(0xFF510809) to Color(0xFFE51017)
        AccountService.TIDAL -> if (dark) Color(0xFF44464D) to Color(0xFFBFC3CA)
            else Color(0xFF656770) to Color.Black
        else -> Color(0xFF062A58) to Color(0xFF0AA7F0)
    }
    if (height <= 0f || size.width <= 0f) return
    if (!dark) {
        val tones = when (service) {
            null -> Color(0xFF0C5382) to Color(0xFF0F8DC5)
            AccountService.TIDAL -> Color(0xFF38383D) to Color.Black
            else -> edge to glow
        }
        drawDaylight(tones.first, tones.second, height, opacity)
        return
    }
    val strength = opacity
    drawRect(Brush.verticalGradient(
        0f to edge.copy(alpha = .66f), .23f to edge, .53f to edge.copy(alpha = .67f),
        .82f to edge.copy(alpha = .16f), 1f to edge.copy(alpha = 0f), endY = height,
    ), alpha = strength)
    val center = Offset(size.width * .78f, height * .18f)
    // Scale the brush around the luminous band, keeping the lower edge transparent.
    scale(1f, height / size.width * .66f, pivot = center) {
        drawRect(Brush.radialGradient(
            0f to glow.copy(alpha = .72f), .35f to glow.copy(alpha = .58f),
            .72f to glow.copy(alpha = .19f), 1f to glow.copy(alpha = 0f),
            center = center, radius = size.width * 1.12f,
        ), topLeft = center - Offset(size.width * 1.12f, size.width * 1.12f),
            size = androidx.compose.ui.geometry.Size(size.width * 2.24f, size.width * 2.24f), alpha = strength)
    }
}

@Composable
internal fun Modifier.setupSky(provider: AccountService? = null): Modifier {
    val dark = com.mochyy.mochymusic.ui.theme.LocalOpusDarkTheme.current
    return background(if (dark || provider != null) Onb.Page else Color.White).clipToBounds().drawWithCache {
        val extent = when {
            dark -> minOf(248.dp.toPx(), size.height * .52f)
            provider != null -> minOf(212.dp.toPx(), size.height * .45f)
            else -> minOf(285.dp.toPx(), size.height * .59f)
        }
        onDrawBehind { drawSetupLight(dark, provider, extent) }
    }
}

@Composable
internal fun OnboardingPage(
    badge: (@Composable () -> Unit)?,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    sky: Boolean = false,
    provider: AccountService? = null,
    centered: Boolean = false,
    bottomActions: Boolean = false,
    /** space above the badge, a popup sheet has its own handle row so it needs less */
    contentTop: Dp? = null,
    footer: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit = {},
) {
    androidx.compose.runtime.CompositionLocalProvider(LocalSetupStyle provides (sky || Onb.Refined)) {
        BoxWithConstraints(modifier = modifier.fillMaxSize().then(if (sky) Modifier.setupSky(provider) else Modifier)) {
            val fullPage = Onb.Refined && contentTop == null
            val side = rememberSidePadding(maxWidth)
            val hero = fullPage && scrollable
            val compact = maxHeight < 520.dp || maxWidth < 340.dp
            val centerTitle = centered && !fullPage
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = Onb.MaxContentWidth)
                    .fillMaxSize()
                    .then(if (fullPage) Modifier.safeDrawingPadding() else Modifier),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                        .padding(horizontal = side)
                        .padding(top = contentTop ?: if (fullPage && !compact && scrollable) 56.dp else if (fullPage) 20.dp else Onb.TopClearance + 18.dp, bottom = 16.dp),
                    // Only the two content blocks share extra height. Both scroll together under the IME.
                    verticalArrangement = if (hero && bottomActions) Arrangement.SpaceBetween else Arrangement.Top,
                    horizontalAlignment = if (centerTitle) Alignment.CenterHorizontally else Alignment.Start,
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(bottom = if (hero && !compact) 30.dp else 18.dp),
                        horizontalAlignment = if (centerTitle) Alignment.CenterHorizontally else Alignment.Start,
                    ) {
                        if (badge != null) {
                            badge()
                            Spacer(Modifier.height(if (compact || !scrollable) 12.dp else 24.dp))
                        }
                        Text(
                            text = title, color = Onb.Title,
                            fontSize = if (compact || !scrollable) 30.sp else 40.sp,
                            textAlign = if (centerTitle) TextAlign.Center else TextAlign.Start,
                            lineHeight = if (compact || !scrollable) 34.sp else 44.sp,
                            fontWeight = FontWeight.ExtraBold, letterSpacing = OnbTitleTracking,
                        )
                        if (subtitle != null) {
                            Spacer(Modifier.height(if (compact) 7.dp else 12.dp))
                            Text(
                                text = subtitle, color = Onb.Subtitle,
                                fontSize = if (compact) 15.sp else 17.sp,
                                textAlign = if (centerTitle) TextAlign.Center else TextAlign.Start,
                                lineHeight = if (compact) 20.sp else 23.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = OnbSubtitleTracking,
                            )
                        }
                    }
                    if (hero) {
                        Column(Modifier.fillMaxWidth(), content = content)
                    } else {
                        // The provider grid uses this ColumnScope to claim the remaining height.
                        content()
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = side)
                        .padding(bottom = 18.dp, top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = footer,
                )
            }
        }
    }
}

/** the light circle top-left of every page, holding the page's own glyph */
@Composable
internal fun PageBadge(icon: Painter, size: Dp = 60.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Onb.Badge),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Onb.Title, modifier = Modifier.size(size * 0.50f))
    }
}

internal enum class OnbButtonStyle { Primary, Secondary, Back, Next, SignIn, ProviderBack }

@Composable
internal fun navigationFill(enabled: Boolean): Color =
    if (enabled) Onb.Action else Onb.Title.copy(alpha = .08f).compositeOver(opusColor(Color.Black, Color.White))

@Composable
internal fun navigationInk(enabled: Boolean): Color =
    if (enabled) Color.Black else readableArtworkColor(Onb.Faint, Onb.Title, navigationFill(false), 4.56f)

/** the pill buttons, pressing dips the pill like the app's other buttons */
@Composable
internal fun OnbButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: OnbButtonStyle = OnbButtonStyle.Primary,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val refined = Onb.Refined
    val navigation = LocalSetupNavigation.current &&
        (!enabled || style == OnbButtonStyle.Back || style == OnbButtonStyle.Next)
    val fill = when {
        enabled && style == OnbButtonStyle.SignIn -> Color.White
        enabled && style == OnbButtonStyle.ProviderBack -> opusColor(Color(0xFF333336), LightControls.button)
        navigation -> navigationFill(enabled)
        !enabled -> Onb.Title.copy(alpha = 0.08f)
        style == OnbButtonStyle.Primary || style == OnbButtonStyle.Next -> Onb.ButtonPrimary
        else -> Onb.ButtonSecondary
    }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .graphicsLayer {
                val s = if (pressed && enabled) 0.97f else 1f
                scaleX = s
                scaleY = s
            }
            .clip(CircleShape)
            .background(fill)
            .clickable(interactionSource = interaction, indication = RemoteFocus, enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = when {
                enabled && style == OnbButtonStyle.SignIn -> Color(0xFF141416)
                navigation -> navigationInk(enabled)
                !enabled -> readableArtworkColor(Onb.Faint, Onb.Title, fill.compositeOver(Onb.Page), 4.56f)
                style == OnbButtonStyle.Primary || style == OnbButtonStyle.Next -> MaterialTheme.colorScheme.onPrimary
                else -> Onb.Title
            },
            fontSize = if (refined) 17.sp else 15.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = if (refined) 2 else 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** round single-line field, for the username on the profile pages and the import's playlist link */
@Composable
internal fun OnbTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    onDone: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    nameField: Boolean = false,
    centeredName: Boolean = false,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(
            color = OpusForeground,
            fontFamily = InterFontFamily,
            fontSize = when {
                centeredName -> 18.sp
                nameField -> 26.sp
                else -> 16.sp
            },
            fontWeight = FontWeight.SemiBold,
            letterSpacing = if (nameField) (-.6).sp else 0.sp,
            textAlign = if (centeredName) TextAlign.Center else TextAlign.Unspecified,
        ),
        cursorBrush = SolidColor(ReadableAccent),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
        keyboardActions = if (onDone != null) KeyboardActions(onDone = { onDone() }) else KeyboardActions.Default,
        modifier = modifier,
        decorationBox = { inner ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(Onb.Field)
                    .padding(start = 24.dp, end = if (trailing != null) 8.dp else 24.dp)
                    .heightIn(min = if (nameField) 64.dp else 52.dp),
            ) {
                leading?.invoke()
                Box(
                    modifier = Modifier.weight(1f).padding(vertical = if (centeredName) 8.dp else 14.dp),
                    contentAlignment = if (centeredName) Alignment.Center else Alignment.TopStart,
                    propagateMinConstraints = centeredName,
                ) {
                    if (value.isEmpty()) Text(
                        placeholder, color = Onb.Faint, fontSize = 16.sp, maxLines = 1,
                        textAlign = if (centeredName) TextAlign.Center else TextAlign.Unspecified,
                        overflow = TextOverflow.Ellipsis,
                    )
                    inner()
                }
                trailing?.invoke()
            }
        },
    )
}

/** a tappable card that dims a touch while pressed */
@Composable
internal fun OnbCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: RoundedCornerShape = SettingsAppearance.groupShape,
    outlined: Boolean = false,
    surface: Modifier? = null,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .graphicsLayer {
                val s = if (pressed) 0.985f else 1f
                scaleX = s
                scaleY = s
            }
            .clip(shape)
            .then(surface ?: Modifier.background(when {
                pressed -> Onb.CardPressed
                outlined -> Onb.ButtonSecondary
                else -> Onb.Card
            }))
            .then(
                if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = RemoteFocus, onClick = onClick)
                else Modifier
            ),
    ) {
        content()
    }
}

/** a setting with a switch, optionally with an illustration above it */
@Composable
internal fun OnbToggleCard(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    header: (@Composable () -> Unit)? = null,
) {
    OnbCard(modifier = modifier.fillMaxWidth(), onClick = { onCheckedChange(!checked) }) {
        Column(modifier = Modifier.padding(18.dp)) {
            if (header != null) {
                header()
                Spacer(Modifier.height(14.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (leading != null) {
                    leading()
                    Spacer(Modifier.width(14.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = OpusForeground, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    if (description.isNotEmpty()) {
                        Spacer(Modifier.height(3.dp))
                        Text(description, color = Onb.Muted, fontSize = 14.sp, lineHeight = 19.sp)
                    }
                }
                Spacer(Modifier.width(12.dp))
                AppSwitch(checked = checked, onCheckedChange = onCheckedChange)
            }
        }
    }
}

/** soft fade at the bottom of scrolling content so it slides under the buttons instead of ending in a hard line */
internal val BottomFade: Brush
    @Composable get() {
        val page = Onb.Page
        return androidx.compose.runtime.remember(page) {
            Brush.verticalGradient(listOf(Color.Transparent, page))
        }
    }
