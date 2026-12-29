// shared pieces of every audio lab page (cards, stage, toggle rows, sliders, chips, segments) so the hub, equalizer and audio fx read as one set

package com.mochyy.mochymusic.ui.screens.audiolab
import com.mochyy.mochymusic.ui.theme.OpusDestructive
import com.mochyy.mochymusic.R

import androidx.compose.material3.MaterialTheme
import com.mochyy.mochymusic.ui.theme.OpusAccent
import androidx.compose.foundation.selection.selectableGroup
import com.mochyy.mochymusic.ui.theme.opusColor
import androidx.compose.animation.AnimatedVisibility
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.Role
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.LocalAppContentObscured
import com.mochyy.mochymusic.eq.audio.AudioTap
import com.mochyy.mochymusic.ui.component.AppSwitch
import com.mochyy.mochymusic.ui.component.LocalRedesignedSettings
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import com.mochyy.mochymusic.ui.component.opusCardShadow
import com.mochyy.mochymusic.ui.component.DefaultPlayerSeekBarSlider
import com.mochyy.mochymusic.ui.component.LocalNavAnimatedContentScope
import com.mochyy.mochymusic.ui.component.damageBoundary
import com.mochyy.mochymusic.ui.component.reveal
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import kotlinx.coroutines.flow.first
import com.mochyy.mochymusic.ui.component.RemoteFocus

internal val LocalFxPage = androidx.compose.runtime.staticCompositionLocalOf { false }

object LabColors {
    val Card: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceVariant
    val Stage: Color
        @Composable get() = MaterialTheme.colorScheme.surface
    val StageLine: Color
        @Composable get() = MaterialTheme.colorScheme.outline
    val Row: Color
        @Composable get() = MaterialTheme.colorScheme.surface
    val RowSelected: Color
        @Composable get() = MaterialTheme.colorScheme.outline
    val Chip: Color
        @Composable get() = MaterialTheme.colorScheme.surface
    val Primary: Color
        @Composable get() = MaterialTheme.colorScheme.onSurface
    val Secondary: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val Faint: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val Ink: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

    /** the equalizer's node colours, soft enough to sit on mochy's greys and apart enough to tell */
    val Nodes = listOf(
        Color(0xFFF28BA8), Color(0xFFF2A46B), Color(0xFFF2D46B), Color(0xFF8FD98B),
        Color(0xFF6BD9C4), Color(0xFF6BBAF2), Color(0xFF8C9EF2), Color(0xFFB98CF2),
        Color(0xFFE08CF2), Color(0xFFF26B6B),
    )

    fun node(index: Int) = Nodes[index.mod(Nodes.size)]
}

@Composable
fun LabCard(
    modifier: Modifier = Modifier,
    padding: Dp = 14.dp,
    verticalPadding: Dp = padding,
    content: @Composable ColumnScope.() -> Unit,
) {
    val redesigned = LocalRedesignedSettings.current
    val shape = RoundedCornerShape(if (redesigned) 21.dp else 26.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (redesigned) Modifier.opusCardShadow(shape, opacity = 0.06f) else Modifier)
            .clip(shape)
            .background(LabColors.Card)
            .then(if (redesigned) Modifier.border(1.dp, SettingsAppearance.edge, shape) else Modifier)
            .padding(horizontal = padding, vertical = verticalPadding),
        content = content,
    )
}

/** outlined dark box for a live picture, bounded so its animation repaints only itself and not the page and glass over it */
@Composable
fun LabStage(
    modifier: Modifier = Modifier,
    height: Dp = 132.dp,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val redesigned = LocalRedesignedSettings.current
    val shape = RoundedCornerShape(if (redesigned) 11.dp else 18.dp)
    val surface = if (redesigned) {
        Modifier.background(
            Brush.linearGradient(
                listOf(
                    opusColor(Color(0xFF252529), Color(0xFFF9F9FB)),
                    opusColor(Color(0xFF181819), Color(0xFFE9E9EE)),
                ),
            ),
        )
    } else {
        Modifier.background(LabColors.Stage)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .then(surface)
            .border(1.dp, if (redesigned) SettingsAppearance.edge else LabColors.StageLine, shape)
            .damageBoundary(),
    ) {
        content()
    }
}

@Composable
fun LabToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingDot: Boolean = false,
    highlightKey: String? = null,
    checkedTrackColor: Color? = null,
) {
    val fx = LocalFxPage.current
    val (hideDescriptions) = com.mochyy.mochymusic.utils.rememberPreference(
        com.mochyy.mochymusic.constants.HideSettingsDescriptionsKey,
        defaultValue = true,
    )
    val requester = remember { BringIntoViewRequester() }
    val settingsScroll = com.mochyy.mochymusic.ui.component.LocalSettingsScroll.current
    val density = LocalDensity.current
    val placement = remember { com.mochyy.mochymusic.ui.component.SettingsPlacement() }
    LaunchedEffect(highlightKey) {
        if (highlightKey == null) return@LaunchedEffect
        snapshotFlow { com.mochyy.mochymusic.ui.component.SettingsHighlight.pending }.collect { pending ->
            if (pending != highlightKey) return@collect
            com.mochyy.mochymusic.ui.component.SettingsHighlight.pending = null
            com.mochyy.mochymusic.ui.component.SettingsHighlight.active = highlightKey
            kotlinx.coroutines.delay(320)
            val target = placement.coords
            if (settingsScroll != null && target != null) {
                settingsScroll.reveal(target, density)
            } else {
                requester.bringIntoView()
            }
            kotlinx.coroutines.delay(2400)
            if (com.mochyy.mochymusic.ui.component.SettingsHighlight.active == highlightKey) {
                com.mochyy.mochymusic.ui.component.SettingsHighlight.active = null
            }
        }
    }
    val isFlashing = highlightKey != null && com.mochyy.mochymusic.ui.component.SettingsHighlight.active == highlightKey
    val highlightAlpha by animateFloatAsState(
        targetValue = if (isFlashing) 1f else 0f,
        animationSpec = tween(durationMillis = 450),
        label = "labHighlight",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (highlightKey != null) Modifier.bringIntoViewRequester(requester).onPlaced { placement.coords = it } else Modifier)
            .clip(RoundedCornerShape(16.dp))
            .drawBehind {
                if (highlightAlpha > 0.01f) {
                    drawRect(color = Color.White.copy(alpha = 0.16f * highlightAlpha))
                }
            }
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .heightIn(min = 48.dp).padding(horizontal = if (fx) 2.dp else 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingDot) {
            val dot = animateColorAsState(if (checked) Color.White else Color(0xFFD9D9DE), tween(200), label = "dot")
            Box(
                Modifier
                    .size(if (fx) 8.dp else 20.dp)
                    .clip(CircleShape)
                    .drawBehind { drawRect(dot.value) }
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = if (enabled) LabColors.Primary else LabColors.Faint,
            )
            if (subtitle != null && (fx || !hideDescriptions)) {
                Text(
                    text = subtitle,
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    color = if (enabled) LabColors.Secondary else LabColors.Faint,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        AppSwitch(
            checked = checked, onCheckedChange = onCheckedChange, enabled = enabled,
            checkedTrackColor = checkedTrackColor ?: if (fx) Color(0xFF225CD5) else null,
        )
    }
}

/** a slider with its name on the left and its value on the right, like the Audio FX design */
@Composable
fun LabSlider(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    steps: Int = 0,
) {
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = if (enabled || LocalFxPage.current) LabColors.Primary else LabColors.Faint,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueText,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = if (enabled || LocalFxPage.current) LabColors.Primary else LabColors.Faint,
            )
        }
        if (LocalFxPage.current) FxSlider(value, onValueChange, valueRange, steps, enabled)
        else DefaultPlayerSeekBarSlider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
        )
    }
}

/** the inner darker panel the sliders sit in */
@Composable
fun LabPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (LocalFxPage.current) opusColor(Color(0xFF262628), Color(0xFFF8F8FA)) else LabColors.Row)
            .then(if (LocalFxPage.current) Modifier.border(1.dp, SettingsAppearance.edge, RoundedCornerShape(18.dp)) else Modifier)
            .padding(horizontal = if (LocalFxPage.current) 10.dp else 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

/** options that fold away while their effect is off */
@Composable
fun LabCollapsible(visible: Boolean, content: @Composable ColumnScope.() -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(220, 60)),
        exit = shrinkVertically(spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium)) + fadeOut(tween(140)),
    ) {
        Column(Modifier.fillMaxWidth()) { content() }
    }
}

@Composable
fun LabSectionLabel(text: String, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text.uppercase(),
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            letterSpacing = 1.4.sp,
            color = LabColors.Secondary,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}

/** [busy] spins the icon and holds off taps, so a press that waits on the network shows it's working */
@Composable
fun LabTextAction(text: String, iconRes: Int? = null, enabled: Boolean = true, busy: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled && !busy, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val open = LocalFxPage.current && iconRes == R.drawable.arrow_forward
        if (iconRes != null && !open) {
            // the turn is read in the layer, so spinning never recomposes the row
            val turn = if (busy) rememberInfiniteTransition(label = "busy")
                .animateFloat(0f, 360f, infiniteRepeatable(tween(800, easing = LinearEasing)), label = "turn") else null
            Icon(
                painterResource(iconRes), null, tint = if (!enabled) LabColors.Faint else if (iconRes == R.drawable.delete) OpusDestructive else LabColors.Primary,
                modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = turn?.value ?: 0f },
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(text, fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
            color = if (!enabled) LabColors.Faint else if (iconRes == R.drawable.delete) OpusDestructive else LabColors.Primary)
        if (open) Icon(painterResource(R.drawable.podium_chevron_right), null,
            tint = LabColors.Primary, modifier = Modifier.padding(start = 6.dp).size(12.dp))
    }
}

data class LabChip(val key: String, val label: String, val dot: Color? = null)

/** a scrolling row of pills; the picked one is white */
@Composable
fun LabChips(
    chips: List<LabChip>,
    selectedKey: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: ((String) -> Unit)? = null,
    rectangular: Boolean = false,
    leading: @Composable RowScope.() -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(if (rectangular) 5.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        chips.forEach { chip ->
            // keyed, so taking a chip out of the middle doesn't hand its colour to the one after it
            key(chip.key) { LabChipPill(chip, chip.key == selectedKey, onSelect, onLongPress, rectangular) }
        }
        trailing()
    }
}

@Composable
private fun LabChipPill(chip: LabChip, selected: Boolean, onSelect: (String) -> Unit, onLongPress: ((String) -> Unit)?, rectangular: Boolean) {
    val fx = LocalFxPage.current && rectangular
    val bg by animateColorAsState(
        if (fx) {
            if (selected) LabColors.Primary else opusColor(Color(0xFF29292D), Color(0xFFE4E4E9))
        } else if (rectangular) {
            if (selected) OpusAccent else LabColors.Row
        } else if (selected) OpusAccent else LabColors.Chip,
        tween(180),
        label = "chipBg",
    )
    val fg by animateColorAsState(if (fx && selected) LabColors.Stage else if (selected) MaterialTheme.colorScheme.onPrimary else LabColors.Primary, tween(180), label = "chipFg")
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(if (rectangular) 7.dp else 19.dp)
    Row(
        modifier = Modifier
            .height(if (rectangular) 30.dp else 38.dp)
            .clip(shape)
            .background(bg)
            .then(if (rectangular && !selected) Modifier.border(1.dp, SettingsAppearance.edge, shape) else Modifier)
            .then(
                if (onLongPress != null) Modifier.combinedClickableCompat(
                    interaction, onClick = { onSelect(chip.key) }, onLongClick = { onLongPress(chip.key) },
                ) else Modifier.clickable(interaction, null) { onSelect(chip.key) }
            )
            .padding(horizontal = if (rectangular) 10.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (chip.dot != null) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(chip.dot))
            Spacer(Modifier.width(8.dp))
        }
        Text(chip.label, fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = if (rectangular) 11.sp else 14.sp, color = fg, maxLines = 1)
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableCompat(
    interaction: MutableInteractionSource,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
): Modifier = this.then(
    Modifier.combinedClickable(interactionSource = interaction, indication = RemoteFocus, onClick = onClick, onLongClick = onLongClick)
)

/** a track with a white pill that slides to the picked option */
@Composable
fun LabSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    rectangular: Boolean = false,
) {
    val shape = RoundedCornerShape(if (rectangular) 10.dp else height / 2)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(if (rectangular) SettingsAppearance.field else LabColors.Card)
            .border(1.dp, if (rectangular) SettingsAppearance.divider else LabColors.StageLine, shape)
            .padding(4.dp),
    ) {
        val segment = maxWidth / options.size
        val offset by animateDpAsState(segment * selectedIndex, spring(dampingRatio = 0.82f, stiffness = 520f), label = "segment")
        Box(
            Modifier
                .offset(x = offset)
                .width(segment)
                .fillMaxHeight()
                .then(if (rectangular) Modifier.opusCardShadow(RoundedCornerShape(6.dp), radius = 3.dp, offset = 1.dp) else Modifier)
                .clip(RoundedCornerShape(if (rectangular) 6.dp else height / 2))
                .background(if (rectangular) SettingsAppearance.card else OpusAccent)
        )
        Row(Modifier.fillMaxWidth().fillMaxHeight().selectableGroup()) {
            options.forEachIndexed { index, label ->
                val color by animateColorAsState(if (index == selectedIndex && !rectangular) MaterialTheme.colorScheme.onPrimary else LabColors.Primary, tween(160), label = "segText")
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(height / 2))
                        .selectable(
                            selected = index == selectedIndex,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.RadioButton,
                            onClick = { onSelect(index) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = color,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** the 32dp light circle with a dark glyph that mochy's settings rows lead with */
@Composable
fun LabGlyph(iconRes: Int, modifier: Modifier = Modifier, size: Dp = 32.dp) {
    Box(
        modifier = modifier.size(size).clip(CircleShape).background(Color(0xFFE5E5EA)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(iconRes), null, tint = Color.Black, modifier = Modifier.size(size * 0.55f))
    }
}

/** dims a section while what it belongs to is off, without removing it */
fun Modifier.dimmedWhen(off: Boolean, alpha: Float): Modifier = graphicsLayer { this.alpha = if (off) alpha else 1f }

@Composable
fun animatedDim(off: Boolean): Float =
    animateFloatAsState(if (off) 0.45f else 1f, tween(220), label = "dim").value

/** whether pictures should move: not while the player covers the app, the page is opening or closing, or it is scrolled out of view */
@Composable
fun rememberPicturesHeld(onScreen: State<Boolean>): State<Boolean> {
    val obscured = LocalAppContentObscured.current
    val navTransition = LocalNavAnimatedContentScope.current?.transition
    return remember(obscured, navTransition, onScreen) {
        derivedStateOf {
            !onScreen.value || obscured.value || (navTransition != null &&
                (navTransition.currentState != EnterExitState.Visible || navTransition.targetState != EnterExitState.Visible))
        }
    }
}

/** seconds, advancing every frame while the picture is free to move, or checking back a few times a second when moving says no */
@Composable
fun rememberLabTime(held: State<Boolean>, moving: () -> Boolean = { true }): State<Float> {
    val time = remember { mutableFloatStateOf(0f) }
    val currentMoving by androidx.compose.runtime.rememberUpdatedState(moving)
    LaunchedEffect(held) {
        var last = 0L
        while (true) {
            if (held.value) {
                snapshotFlow { held.value }.first { !it }
                last = 0L
            }
            if (!currentMoving()) {
                kotlinx.coroutines.delay(250)
                last = 0L
                continue
            }
            withFrameNanos { now ->
                if (last != 0L) time.floatValue += ((now - last) / 1e9f).coerceAtMost(0.05f)
                last = now
            }
        }
    }
    return time
}

/** true while any part of this is inside the window; written only when it flips */
@Composable
fun Modifier.trackOnScreen(state: MutableState<Boolean>): Modifier {
    val view = LocalView.current
    return onGloballyPositioned { coords ->
        val bounds = coords.boundsInWindow()
        val visible = bounds.height > 0f && bounds.bottom > 0f && bounds.top < view.height
        if (visible != state.value) state.value = visible
    }
}

/** asks the audio tap to fill while this page shows a live picture */
@Composable
fun ListenToAudio() {
    DisposableEffect(Unit) {
        AudioTap.listen()
        onDispose { AudioTap.stopListening() }
    }
}

/** a smoothed music level 0..1 for pictures to breathe with, updated from the frame clock */
class LevelFollower {
    private val scratch = FloatArray(1024)
    var level = 0f
        private set
    var punch = 0f
        private set
    private var slow = 0f

    /** call once per frame with the seconds since the last one */
    fun update(dt: Float) {
        val now = AudioTap.level(scratch)
        level += (now - level) * (if (now > level) 0.5f else 0.12f)
        slow += (now - slow) * 0.03f
        // how far above its own recent average it is: a kick or a downbeat
        val p = ((now - slow * 1.25f) * 6f).coerceIn(0f, 1f)
        punch = if (p > punch) p else (punch - dt * 3f).coerceAtLeast(0f)
    }
}

@Composable
fun rememberOnScreen(): MutableState<Boolean> = remember { mutableStateOf(true) }

@Composable
fun dpToPx(dp: Dp): Float = with(LocalDensity.current) { dp.toPx() }

/** a discord style select: the choice on the left and a chevron on the right, and opening it unrolls the list right under it as one box with the picked row lit and checked; the first option is the "none" one and reads muted */
@Composable
fun LabSelect(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    mutedIndex: Int = 0,
    maxListHeight: Dp = 264.dp,
    compact: Boolean = false,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val chevron by animateFloatAsState(if (open) 180f else 0f, spring(dampingRatio = 0.8f, stiffness = 420f), label = "chevron")
    val shape = if (compact) RoundedCornerShape(9.dp) else LabSelectShape
    val surface = if (compact) SettingsAppearance.card else LabSelectColor
    val closedEdge = if (compact) SettingsAppearance.edge else LabSelectEdge
    val edge by animateColorAsState(if (open) LabSelectEdgeOpen else closedEdge, tween(180), label = "selectEdge")
    val listScroll = rememberScrollState()
    val rowHeight = with(LocalDensity.current) { LabSelectRowHeight.roundToPx() }
    val bringIntoView = remember { BringIntoViewRequester() }

    // back closes the list before it leaves the page
    BackHandler(enabled = open) { open = false }
    LaunchedEffect(open) {
        if (!open) return@LaunchedEffect
        // open with the picked row in sight, then make room for the list once it has unrolled
        listScroll.scrollTo(((selectedIndex - 2) * rowHeight).coerceAtLeast(0))
        kotlinx.coroutines.delay(LabSelectUnrollMs.toLong())
        bringIntoView.bringIntoView()
    }

    Column(
        modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoView)
            .then(if (compact) Modifier.opusCardShadow(shape, radius = 3.dp, offset = 2.dp) else Modifier)
            .clip(shape)
            .background(surface)
            .border(1.dp, edge, shape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (compact) Modifier.heightIn(min = 44.dp) else Modifier.height(50.dp))
                .clickable { open = !open }
                .padding(start = if (compact) 12.dp else 16.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = options.getOrNull(selectedIndex).orEmpty(),
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (compact) 12.sp else 15.sp,
                color = if (compact || selectedIndex != mutedIndex) LabColors.Primary else LabColors.Secondary,
                maxLines = if (compact) 3 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painter = painterResource(com.mochyy.mochymusic.R.drawable.expand_more),
                contentDescription = contentDescription,
                tint = if (open) LabColors.Primary else LabColors.Secondary,
                modifier = Modifier.size(if (compact) 16.dp else 22.dp).graphicsLayer { rotationZ = chevron },
            )
        }
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(tween(LabSelectUnrollMs, easing = FastOutSlowInEasing), expandFrom = Alignment.Top) + fadeIn(tween(160, 40)),
            exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top) + fadeOut(tween(120)),
        ) {
            Column {
                Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(1.dp).background(closedEdge))
                Column(
                    Modifier
                        .heightIn(max = maxListHeight)
                        .verticalScroll(listScroll)
                        .padding(6.dp),
                ) {
                    options.forEachIndexed { index, label ->
                        LabSelectRow(
                            label = label,
                            picked = index == selectedIndex,
                            onClick = {
                                onSelect(index)
                                open = false
                            },
                        )
                    }
                }
            }
        }
    }
}

// one option in the open list: the picked one sits on a lighter row with a filled check at its end
@Composable
private fun LabSelectRow(label: String, picked: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(LabSelectRowHeight)
            .clip(RoundedCornerShape(10.dp))
            .background(if (picked) LabColors.Row else Color.Transparent)
            .selectable(selected = picked, role = Role.RadioButton, onClick = onClick)
            .padding(start = 10.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontWeight = if (picked) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 15.sp,
            color = if (picked) LabColors.Primary else LabColors.Secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (picked) {
            Box(Modifier.size(20.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Icon(painterResource(com.mochyy.mochymusic.R.drawable.podium_check), contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
            }
        }
    }
}

private const val LabSelectUnrollMs = 240
private val LabSelectRowHeight = 44.dp
private val LabSelectShape = RoundedCornerShape(16.dp)
private val LabSelectColor: Color
        @Composable get() = opusColor(Color(0xFF141416), Color(0xFFF1F4F8))
private val LabSelectEdge: Color
        @Composable get() = opusColor(Color(0xFF2A2A2F), Color(0xFFCCD5E3))
private val LabSelectEdgeOpen: Color
        @Composable get() = opusColor(Color(0xFF3C3C42), Color(0xFF899AB2))
