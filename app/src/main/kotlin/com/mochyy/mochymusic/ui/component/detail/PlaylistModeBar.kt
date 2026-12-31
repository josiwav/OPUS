// PlaylistModeBar.kt

package com.mochyy.mochymusic.ui.component.detail

import com.mochyy.mochymusic.ui.component.controlGlass
import androidx.compose.animation.core.spring
import com.mochyy.mochymusic.ui.theme.artworkForeground
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.component.GlassPillBackground
import com.mochyy.mochymusic.ui.component.GlassState
import com.mochyy.mochymusic.ui.component.pressBounce
import com.mochyy.mochymusic.ui.utils.resize
import com.mochyy.mochymusic.ui.component.RemoteFocus

/**
 * what the playlist top bar shows instead of back and the dots while a song list is in a mode.
 * the screen keeps the state; the bar only draws it and reports taps.
 */
sealed interface PlaylistModeBar {
    /** picking songs after a long press. [onMore] is where the actions for the picked songs live */
    class Select(
        val count: Int,
        val restoring: Boolean,
        val onToggleAll: () -> Unit,
        val onMore: () -> Unit,
        val onClose: () -> Unit,
    ) : PlaylistModeBar

    /** dragging songs into a new order. the tick locks the order again */
    class EditOrder(
        val onMore: (() -> Unit)?,
        val onDone: () -> Unit,
    ) : PlaylistModeBar

    /** Mix It DJ transition editing mode for a playlist */
    class MixIt(
        val customCount: Int,
        val onOptions: () -> Unit,
        val onDone: () -> Unit,
    ) : PlaylistModeBar
}

private val ModePillShape = RoundedCornerShape(17.dp)

/** the row inside the top bar while a mode is on. sits on the same frost as the normal bar */
@Composable
internal fun PlaylistModeBarRow(
    mode: PlaylistModeBar,
    glassState: GlassState,
    coverUrl: String?,
    cover: (@Composable (Modifier) -> Unit)?,
    tint: State<Color>,
    modifier: Modifier = Modifier,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        when (mode) {
            is PlaylistModeBar.Select -> {
                BoxWithConstraints {
                    val ink = artworkForeground(tint.value)
                    val compact = maxWidth < 345.dp * LocalDensity.current.fontScale
                    val maxPillWidth = (maxWidth * 0.42f).coerceAtLeast(48.dp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start,
                    ) {
                        SelectTitle(count = mode.count, ink = ink, modifier = Modifier.weight(1f))
                        SelectAllPill(mode.restoring, mode.onToggleAll, ink, compact, glassState,
                            Modifier.widthIn(max = maxPillWidth))
                        ModeCircleButton(
                            icon = R.drawable.podium_more,
                            contentDescription = stringResource(R.string.pc_mode_actions),
                            enabled = mode.count > 0,
                            onClick = mode.onMore,
                            touchSize = 48.dp,
                            selectionGlass = glassState,
                            ink = ink,
                        )
                        ModeCircleButton(
                            icon = R.drawable.podium_close,
                            contentDescription = stringResource(R.string.pc_mode_stop),
                            onClick = mode.onClose,
                            touchSize = 48.dp,
                            selectionGlass = glassState,
                            ink = ink,
                        )
                    }
                }
            }

            is PlaylistModeBar.EditOrder -> {
                EditOrderPill(
                    glassState = glassState,
                    coverUrl = coverUrl,
                    cover = cover,
                    tint = tint,
                    label = stringResource(R.string.pc_mode_edit_order),
                )
                Spacer(Modifier.weight(1f))
                if (mode.onMore != null) {
                    ModeCircleButton(
                        icon = R.drawable.podium_more,
                        contentDescription = stringResource(R.string.options),
                        onClick = mode.onMore,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                ModeCircleButton(
                    icon = R.drawable.podium_check,
                    contentDescription = stringResource(R.string.done),
                    filled = true,
                    onClick = mode.onDone,
                )
            }

            is PlaylistModeBar.MixIt -> {
                EditOrderPill(
                    glassState = glassState,
                    coverUrl = coverUrl,
                    cover = cover,
                    tint = tint,
                    label = if (mode.customCount > 0) {
                        "${stringResource(R.string.mixit_title)} · ${mode.customCount}"
                    } else {
                        stringResource(R.string.mixit_title)
                    },
                    accentDot = Color(0xFFF5D64B),
                    mixIt = true,
                )
                Spacer(Modifier.weight(1f))
                ModeCircleButton(
                    icon = R.drawable.tune,
                    contentDescription = stringResource(R.string.mixit_playlist_settings_title),
                    onClick = mode.onOptions,
                    ink = artworkForeground(tint.value),
                    touchSize = 44.dp,
                    selectionGlass = glassState,
                )
                Spacer(Modifier.width(8.dp))
                ModeCircleButton(
                    icon = R.drawable.podium_check,
                    contentDescription = stringResource(R.string.done),
                    filled = true,
                    onClick = mode.onDone,
                )
            }
        }
    }
}

@Composable
private fun SelectTitle(count: Int, ink: Color, modifier: Modifier = Modifier) {
    val description = if (count == 0) stringResource(R.string.pc_mode_select)
        else stringResource(R.string.pc_mode_n_selected, count)
    val style = PlaylistTitleStyle.copy(fontSize = 16.sp)
    val measurer = rememberTextMeasurer()
    val locale = LocalConfiguration.current.locales[0]
    BoxWithConstraints(modifier.clearAndSetSemantics { contentDescription = description }) {
        val maxPixels = with(LocalDensity.current) { maxWidth.roundToPx() }
        val fits = measurer.measure(description, style, maxLines = 1, softWrap = false).size.width <= maxPixels
        val compact = remember(count, locale) { java.text.NumberFormat.getIntegerInstance(locale).format(count) }
        Text(if (fits) description else compact, style = style, color = ink, maxLines = 1, softWrap = false,
            overflow = TextOverflow.Clip)
    }
}

@Composable
private fun SelectAllPill(restoring: Boolean, onClick: () -> Unit, ink: Color, compact: Boolean, glassState: GlassState, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val label = stringResource(if (restoring) R.string.pc_mode_restore_selection else R.string.pc_mode_select_all)
    val style = PillLabelStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold)
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .pressBounce(interaction)
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .clip(ModePillShape)
            .clickable(interactionSource = interaction, indication = RemoteFocus, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Button
                this.onClick { onClick(); true }
            },
    ) {
        val labelWidth = with(LocalDensity.current) {
            (measurer.measure(label, style, maxLines = 1, softWrap = false).size.width + 16.dp.roundToPx()).toDp()
        }
        val iconOnly = compact || labelWidth > maxWidth
        Box(
            Modifier.height(30.dp).widthIn(min = 38.dp)
                .clip(ModePillShape)
                .controlGlass(Modifier.background(ink.copy(alpha = 0.18f)), glassState, ModePillShape)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (iconOnly) {
                Icon(painterResource(if (restoring) R.drawable.undo else R.drawable.select_all),
                    contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
            } else {
                Text(label, style = style, color = ink, textAlign = TextAlign.Center, maxLines = 1)
            }
        }
    }
}

/**
 * a 30dp round button, the size of the dots on the normal bar. [filled] is the white one that
 * confirms, so the way out of a mode is the brightest thing up there.
 */
@Composable
private fun ModeCircleButton(
    icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    filled: Boolean = false,
    touchSize: androidx.compose.ui.unit.Dp = 30.dp,
    selectionGlass: GlassState? = null,
    ink: Color = Color.White,
) {
    val interaction = remember { MutableInteractionSource() }
    val alpha by animateFloatAsState(if (enabled) 1f else 0.4f, label = "modeButtonAlpha")
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .pressBounce(interaction)
            .graphicsLayer { this.alpha = alpha }
            .size(touchSize)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = RemoteFocus,
                enabled = enabled,
                onClick = onClick,
            ),
    ) {
        Box(Modifier.size(if (selectionGlass != null) 36.dp else 30.dp)
            .controlGlass(Modifier.background(if (filled) PillFill else ink.copy(alpha = 0.24f), CircleShape), selectionGlass),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                tint = if (filled) PillContent else ink,
                modifier = Modifier.size(if (filled) 17.dp else 18.dp),
            )
        }
    }
}

/** the frosted fill and hairline of the edit pill; the theme colour is read here so only this recomposes */
@Composable
private fun BoxScope.EditOrderGlass(glassState: GlassState, tint: State<Color>) {
    GlassPillBackground(
        state = glassState,
        blurRadius = { 28f },
        tint = Color.White.copy(alpha = 0.12f),
        foundationColor = tint.value,
        shape = ModePillShape,
        modifier = Modifier.matchParentSize(),
    )
    Box(
        modifier = Modifier
            .matchParentSize()
            .border(1.dp, Color.White.copy(alpha = 0.12f), ModePillShape)
    )
}

/** the frosted pill from the mock: a small copy of the cover and what you're doing */
@Composable
private fun EditOrderPill(
    glassState: GlassState,
    coverUrl: String?,
    cover: (@Composable (Modifier) -> Unit)?,
    tint: State<Color>,
    label: String = stringResource(R.string.pc_mode_edit_order),
    accentDot: Color? = null,
    mixIt: Boolean = false,
) {
    Box(modifier = Modifier.height(47.dp)) {
        if (mixIt) {
            Box(Modifier.matchParentSize().clip(ModePillShape)
                .controlGlass(Modifier.background(Color.Black.copy(alpha = 0.36f)), glassState, ModePillShape)
                .background(Color.Black.copy(alpha = 0.32f)))
        } else EditOrderGlass(glassState = glassState, tint = tint)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 5.dp, end = 14.dp),
        ) {
            val miniModifier = Modifier
                .size(37.dp)
                .clip(TrackShape)
            when {
                cover != null -> cover(miniModifier)
                !coverUrl.isNullOrEmpty() -> AsyncImage(
                    model = coverUrl.resize(240, 240),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = miniModifier,
                )
            }
            if (accentDot != null) {
                Box(
                    modifier = Modifier
                        .padding(start = 9.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentDot),
                )
            }
            Text(
                text = label,
                style = PillLabelStyle,
                color = Color.White,
                maxLines = 1,
                modifier = Modifier.padding(start = if (accentDot != null) 6.dp else 9.dp),
            )
        }
    }
}

/**
 * the round tick a song row shows while picking. empty it's a thin ring; picked, a white disc
 * pops in with the check on it.
 */
@Composable
fun PlaylistSelectTick(checked: Boolean, modifier: Modifier = Modifier) {
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 700f),
        label = "selectTick",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(36.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .drawBehind {
                    val p = progress.coerceIn(0f, 1f)
                    val ring = 1.5.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f * (1f - p)),
                        radius = (size.minDimension - ring) / 2f,
                        style = Stroke(ring),
                    )
                    // the spring overshoots, so the disc swells a hair past its size and settles
                    drawCircle(color = Color.White, radius = size.minDimension / 2f * progress.coerceAtLeast(0f))
                },
        ) {
            Icon(
                painter = painterResource(R.drawable.podium_check),
                contentDescription = stringResource(if (checked) R.string.pc_mode_selected else R.string.pc_mode_not_selected),
                tint = PillContent,
                modifier = Modifier
                    .size(14.dp)
                    .graphicsLayer {
                        val p = progress.coerceAtLeast(0f)
                        alpha = p.coerceAtMost(1f)
                        scaleX = 0.4f + 0.6f * p
                        scaleY = 0.4f + 0.6f * p
                    },
            )
        }
    }
}
