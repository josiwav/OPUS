// shared building blocks for every onboarding page, width is capped so tablets don't stretch them

package com.mochyy.mochymusic.ui.screens.setup.onboarding

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.border
import com.mochyy.mochymusic.ui.theme.OpusAccentForeground
import com.mochyy.mochymusic.ui.theme.OpusPanel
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
    androidx.compose.runtime.CompositionLocalProvider(LocalSetupStyle provides active) {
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
        @Composable get() = if (Refined) opusColor(Color(0xFF242426), Color.White) else opusColor(Color(0xFF2C2C2C), OpusPanel)
    val CardPressed: Color
        @Composable get() = opusColor(Color(0xFF353535), MaterialTheme.colorScheme.surfaceContainerHigh)
    val Field: Color
        @Composable get() = if (Refined) Card else opusColor(Color(0xFF2C2C2C), OpusPanel)
    val Title: Color
        @Composable get() = opusColor(Color.White, Color(0xFF0B0F1A))
    val Subtitle: Color
        @Composable get() = opusColor(Color(0xFFBDBDBD), Color(0xFF475366))
    val Muted: Color
        @Composable get() = if (Refined) Subtitle else opusColor(Color(0xFF8C8C8C), Color(0xFF526071))
    val Faint: Color
        @Composable get() = if (Refined) opusColor(Color(0xFFA6A6AC), Color(0xFF596171)) else opusColor(Color(0xFF6A6A6A), Color(0xFF637085))
    val ButtonPrimary: Color
        @Composable get() = Action
    val ButtonSecondary: Color
        @Composable get() = if (Refined) Card else opusColor(Color(0xFF353535), OpusPanel)
    val Badge: Color
        @Composable get() = if (Refined) opusColor(Color(0xFFD5E8FF), Color(0xFFDDEBFF)) else opusColor(Color(0xFFD9D9D9), Color(0xFFDCE7FA))

    /** wider than this and pages stop growing, centred, so a tablet doesn't get 1000dp lines */
    val MaxContentWidth = 560.dp

    /** room the sheet's handle needs above the page */
    val TopClearance = 52.dp
}

/** what went wrong, soft enough to sit on the dark pages */
internal val OnbError: Color
        @Composable get() = opusColor(Color(0xFFFF8A80), Color(0xFFB3261E))

/** title tracking as tight as home's headings, the old looser values made them read wider than the text around them */
internal val OnbTitleTracking = (-0.04).em
internal val OnbSubtitleTracking = (-0.035).em

/** side padding that shrinks on very narrow screens or big display-size settings */
@Composable
internal fun rememberSidePadding(maxWidth: Dp): Dp = remember(maxWidth) { if (maxWidth < 340.dp) 20.dp else 28.dp }

/** OPUS gradient shared by the setup pages and their profile and library entry points. */
@Composable
internal fun Modifier.setupSky(): Modifier {
    val dark = com.mochyy.mochymusic.ui.theme.LocalOpusDarkTheme.current
    return background(Onb.Page).background(Brush.verticalGradient(
        colors = listOf(
            Color(0xFF008FFA).copy(alpha = if (dark) .8f else .35f),
            Color(0xFF2563FF).copy(alpha = if (dark) .33f else .13f),
            Color.Transparent,
        ),
        endY = with(androidx.compose.ui.platform.LocalDensity.current) { 246.dp.toPx() },
    ))
}

@Composable
internal fun OnboardingPage(
    badge: @Composable () -> Unit,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    sky: Boolean = false,
    centered: Boolean = false,
    /** space above the badge, a popup sheet has its own handle row so it needs less */
    contentTop: Dp? = null,
    footer: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit = {},
) {
    androidx.compose.runtime.CompositionLocalProvider(LocalSetupStyle provides (sky || Onb.Refined)) {
        BoxWithConstraints(modifier = modifier.fillMaxSize().then(if (sky) Modifier.setupSky() else Modifier)) {
            val fullPage = Onb.Refined && contentTop == null
            val side = if (Onb.Refined) (if (maxWidth < 340.dp) 16.dp else 24.dp) else rememberSidePadding(maxWidth)
            val hero = fullPage && scrollable
            val compact = maxHeight < 520.dp || maxWidth < 340.dp
            val centerTitle = centered || hero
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
                        .padding(top = contentTop ?: if (fullPage) 22.dp else Onb.TopClearance + 18.dp, bottom = 16.dp),
                    // Only the two content blocks share extra height. Both scroll together under the IME.
                    verticalArrangement = if (hero) Arrangement.SpaceEvenly else Arrangement.Top,
                    horizontalAlignment = if (centerTitle) Alignment.CenterHorizontally else Alignment.Start,
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(bottom = if (hero && !compact) 30.dp else 18.dp),
                        horizontalAlignment = if (centerTitle) Alignment.CenterHorizontally else Alignment.Start,
                    ) {
                        badge()
                        Spacer(Modifier.height(if (compact) 10.dp else 16.dp))
                        Text(
                            text = title, color = Onb.Title,
                            fontSize = if (compact || !scrollable) 26.sp else 32.sp,
                            textAlign = if (centerTitle) TextAlign.Center else TextAlign.Start,
                            lineHeight = if (compact || !scrollable) 31.sp else 37.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = OnbTitleTracking,
                        )
                        if (subtitle != null) {
                            Spacer(Modifier.height(if (compact) 7.dp else 12.dp))
                            Text(
                                text = subtitle, color = Onb.Subtitle,
                                fontSize = if (compact) 15.sp else 17.sp,
                                textAlign = if (centerTitle) TextAlign.Center else TextAlign.Start,
                                lineHeight = if (compact) 20.sp else 23.sp,
                                fontWeight = if (Onb.Refined) FontWeight.Normal else FontWeight.Bold,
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
        Icon(icon, contentDescription = null, tint = if (Onb.Refined) Color(0xFF0757AA) else Color(0xFF1C1C1C), modifier = Modifier.size(size * 0.50f))
    }
}

internal enum class OnbButtonStyle { Primary, Secondary }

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
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .graphicsLayer {
                val s = if (pressed && enabled) 0.97f else 1f
                scaleX = s
                scaleY = s
                // a button that can't be pressed yet sinks well back into the page, so it never reads as ready
                alpha = if (enabled || refined) 1f else 0.25f
            }
            .clip(CircleShape)
            .background(when {
                refined && !enabled -> Onb.Title.copy(alpha = 0.08f)
                style == OnbButtonStyle.Primary -> Onb.ButtonPrimary
                else -> Onb.ButtonSecondary
            })
            .then(if (refined && enabled) Modifier.border(.8.dp, Onb.Title.copy(alpha = .11f), CircleShape) else Modifier)
            .clickable(interactionSource = interaction, indication = RemoteFocus, enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = when {
                refined && !enabled -> Onb.Faint
                style == OnbButtonStyle.Primary -> MaterialTheme.colorScheme.onPrimary
                refined -> Onb.Title
                else -> Onb.Muted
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
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(color = OpusForeground, fontFamily = InterFontFamily, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.03).em),
        cursorBrush = SolidColor(if (Onb.Refined) Onb.Action else OpusForeground),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
        keyboardActions = if (onDone != null) KeyboardActions(onDone = { onDone() }) else KeyboardActions.Default,
        modifier = modifier,
        decorationBox = { inner ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(if (Onb.Refined) RoundedCornerShape(20.dp) else CircleShape)
                    .background(Onb.Field)
                    .border(1.dp, Onb.Title.copy(alpha = 0.12f), if (Onb.Refined) RoundedCornerShape(20.dp) else CircleShape)
                    .padding(start = 20.dp, end = if (trailing != null) 8.dp else 20.dp)
                    .heightIn(min = 56.dp),
            ) {
                leading?.invoke()
                Box(modifier = Modifier.weight(1f).padding(vertical = 14.dp)) {
                    if (value.isEmpty()) Text(placeholder, color = Onb.Faint, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    shape: RoundedCornerShape = RoundedCornerShape(26.dp),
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
            .then(surface ?: Modifier.background(if (pressed) Onb.CardPressed else Onb.Card.copy(alpha = if (outlined) .74f else .96f)))
            .then(if (outlined || Onb.Refined) Modifier.border(.85.dp, Onb.Title.copy(alpha = if (outlined) .16f else .09f), shape) else Modifier)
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
                    Text(title, color = OpusForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    if (description.isNotEmpty()) {
                        Spacer(Modifier.height(3.dp))
                        Text(description, color = Onb.Muted, fontSize = 13.sp, lineHeight = 18.sp)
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
