// the equalizer's graph tab: drag nodes for frequency and gain, double tap to add one

package com.mochyy.mochymusic.ui.screens.equalizer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.eq.audio.AudioTap
import com.mochyy.mochymusic.eq.audio.ResponseCurve
import com.mochyy.mochymusic.eq.audio.SpectrumAnalyzer
import com.mochyy.mochymusic.eq.data.FilterType
import com.mochyy.mochymusic.eq.data.ParametricEQBand
import com.mochyy.mochymusic.ui.component.AppSwitch
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import com.mochyy.mochymusic.ui.component.opusCardShadow
import com.mochyy.mochymusic.ui.component.damageBoundary
import com.mochyy.mochymusic.ui.screens.audiolab.LabCard
import com.mochyy.mochymusic.ui.screens.audiolab.LabChip
import com.mochyy.mochymusic.ui.screens.audiolab.LabChips
import com.mochyy.mochymusic.ui.screens.audiolab.LabColors
import com.mochyy.mochymusic.ui.screens.audiolab.LabSlider
import com.mochyy.mochymusic.ui.screens.audiolab.rememberLabTime
import com.mochyy.mochymusic.ui.screens.audiolab.rememberOnScreen
import com.mochyy.mochymusic.ui.screens.audiolab.rememberPicturesHeld
import com.mochyy.mochymusic.ui.screens.audiolab.trackOnScreen
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground
import androidx.compose.ui.graphics.compositeOver
import com.mochyy.mochymusic.ui.theme.readableArtworkColor
import com.mochyy.mochymusic.ui.theme.opusColor
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

internal const val GraphRangeDb = 12.0
private const val MinLog = 1.30103 // log10(20)
private const val MaxLog = 4.30103 // log10(20000)
private val GraphTop = 18.dp
internal val GraphFrequencies: DoubleArray = ResponseCurve.logSpaced(220)
private val SpectrumBands = ResponseCurve.logSpaced(56, 24.0, 18_000.0)
private val GridFrequencies = listOf(20.0, 50.0, 100.0, 200.0, 500.0, 1000.0, 2000.0, 5000.0, 10_000.0, 20_000.0)
private val GridLabels = listOf("20", "50", "100", "200", "500", "1k", "2k", "5k", "10k", "20k")

/** where things sit inside the plot */
internal class Plot(val left: Float, val top: Float, val right: Float, val bottom: Float, val rangeDb: Double = GraphRangeDb) {
    fun x(f: Double): Float = left + ((log10(f) - MinLog) / (MaxLog - MinLog)).toFloat() * (right - left)
    fun frequencyAt(x: Float): Double = 10.0.pow(MinLog + ((x - left) / (right - left)).coerceIn(0f, 1f) * (MaxLog - MinLog))
    fun y(db: Double): Float = top + ((rangeDb - db) / (2 * rangeDb)).toFloat() * (bottom - top)
    fun gainAt(y: Float): Double = rangeDb - ((y - top) / (bottom - top)).coerceIn(0f, 1f) * 2 * rangeDb
}

private fun filterTypeRes(type: FilterType): Int = when (type) {
    FilterType.PK -> R.string.eqx_filter_peak
    FilterType.LSC -> R.string.eqx_filter_low_shelf
    FilterType.HSC -> R.string.eqx_filter_high_shelf
    FilterType.LPQ -> R.string.eqx_filter_low_pass
    FilterType.HPQ -> R.string.eqx_filter_high_pass
}

/** the pass filters have no gain, so their node rides the 0 dB line */
private fun ParametricEQBand.nodeGain(): Double = when (filterType) {
    FilterType.LPQ, FilterType.HPQ -> 0.0
    else -> gain
}

@Composable
fun EqGraphSection(
    nodes: List<ParametricEQBand>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onMove: (index: Int, frequency: Double, gain: Double) -> Unit,
    onAdd: (frequency: Double, gain: Double) -> Unit,
    onUpdate: (index: Int, transform: (ParametricEQBand) -> ParametricEQBand) -> Unit,
    onRemove: (Int) -> Unit,
    canAdd: Boolean,
    afterGraph: @Composable () -> Unit = {},
) {
    val index = selected.coerceIn(0, (nodes.size - 1).coerceAtLeast(0))
    val locale = equalizerLocale()
    LabCard(padding = 11.dp) {
        val node = nodes.getOrNull(index)
        EqualizerPanelHeading(stringResource(R.string.eqx_freq_response).lowercase().replaceFirstChar { it.titlecase() }, "20 Hz — 20 kHz")
        val stageShape = RoundedCornerShape(11.dp)
        Spacer(Modifier.height(11.dp))
        Column(
            Modifier.fillMaxWidth().clip(stageShape).background(equalizerStageBrush())
                .border(1.dp, SettingsAppearance.edge, stageShape),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 25.dp, end = 13.dp, top = 12.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.width(14.dp).height(2.dp).background(OpusForeground))
                    Text(stringResource(R.string.eqx_legend_total), fontSize = 10.sp, color = OpusForeground)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (color in LabColors.Nodes.take(3)) Box(Modifier.size(3.dp).background(color, CircleShape))
                    Text(stringResource(R.string.eqx_tab_bands), fontSize = 10.sp, color = OpusSecondaryForeground)
                }
            }
            EqGraph(nodes = nodes, selected = index, onSelect = onSelect, onMove = onMove, onAdd = onAdd)
        }
        if (node != null) {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(7.dp).background(LabColors.node(index), CircleShape))
                Text(equalizerFrequencyLabel(node.frequency, locale, decimals = 2), color = OpusForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(equalizerGainLabel(node.nodeGain(), locale), color = EqualizerAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text(
            stringResource(R.string.eqx_graph_hint),
            fontFamily = InterFontFamily, fontSize = 10.sp, lineHeight = 14.sp, color = OpusSecondaryForeground,
        )
    }
    Spacer(Modifier.height(12.dp))
    afterGraph()

    // the nodes, by frequency, plus one to add
    val order = nodes.indices.sortedBy { nodes[it].frequency }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        LabChips(
            chips = order.map { LabChip(it.toString(), equalizerFrequencyLabel(nodes[it].frequency, locale), LabColors.node(it)) },
            selectedKey = index.toString(),
            onSelect = { onSelect(it.toInt()) },
            rectangular = true,
            modifier = Modifier.weight(1f),
        )
        if (canAdd) {
            Box(
                Modifier.size(36.dp)
                    .opusCardShadow(RoundedCornerShape(7.dp), radius = 3.dp)
                    .clip(RoundedCornerShape(7.dp)).background(LabColors.Card)
                    .border(1.dp, SettingsAppearance.edge, RoundedCornerShape(7.dp))
                    .clickable { onAdd(freeFrequency(nodes), 0.0) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.podium_add), stringResource(R.string.eqx_add_band), tint = OpusForeground, modifier = Modifier.size(15.dp))
            }
        }
    }
    Spacer(Modifier.height(12.dp))

    val node = nodes.getOrNull(index) ?: return
    NodeDetail(
        node = node,
        color = LabColors.node(index),
        canRemove = nodes.size > 1,
        onUpdate = { onUpdate(index, it) },
        onRemove = { onRemove(index) },
    )
}

/** halfway across the widest gap between bands, on a log scale */
private fun freeFrequency(nodes: List<ParametricEQBand>): Double {
    val logs = (nodes.map { log10(it.frequency) } + MinLog + MaxLog).sorted()
    var best = 3.0
    var widest = -1.0
    for (i in 0 until logs.size - 1) {
        val gap = logs[i + 1] - logs[i]
        if (gap > widest) {
            widest = gap
            best = (logs[i] + logs[i + 1]) / 2
        }
    }
    return 10.0.pow(best).roundToInt().toDouble()
}

@Composable
private fun EqGraph(
    nodes: List<ParametricEQBand>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onMove: (index: Int, frequency: Double, gain: Double) -> Unit,
    onAdd: (frequency: Double, gain: Double) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val curve = remember { ResponseCurve(GraphFrequencies) }
    val perNode = remember(nodes) {
        nodes.map { n -> DoubleArray(GraphFrequencies.size).also { if (n.enabled) curve.accumulate(n, it) } }
    }
    val total = remember(perNode) {
        DoubleArray(GraphFrequencies.size).also { sum -> perNode.forEach { r -> for (i in sum.indices) sum[i] += r[i] } }
    }
    val analyzer = remember { SpectrumAnalyzer(SpectrumBands) }
    val onScreen = rememberOnScreen()
    val held = rememberPicturesHeld(onScreen)
    // only the spectrum moves on its own: idle while nothing plays and it has settled
    val time = rememberLabTime(held) { AudioTap.isLive || analyzer.levels.any { it > -89f } }
    // plain memory, not state: written while drawing
    val lastSpectrumTime = remember { floatArrayOf(-1f) }

    val currentNodes by rememberUpdatedState(nodes)
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnAdd by rememberUpdatedState(onAdd)
    var dragging by remember { mutableIntStateOf(-1) }
    val selectedPulse by animateFloatAsState(if (dragging >= 0) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 500f), label = "drag")

    val disabledNodeColor = LabColors.Faint
    val ink = OpusForeground
    val selectedInk = EqualizerAccent
    val filterLabel = nodes.getOrNull(selected)?.filterType?.let { stringResource(filterTypeRes(it)).substringBefore(" (") }
    val filterBubble = LabColors.Card
    val filterStyle = TextStyle(fontFamily = InterFontFamily, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = selectedInk)
    val stage = opusColor(Color(0xFF222126), Color(0xFFFAFAFC))
    val labelStyle = TextStyle(fontFamily = InterFontFamily, fontSize = 9.sp, color = OpusSecondaryForeground)
    val plotOf: DrawScope.() -> Plot = {
        Plot(left = 30.dp.toPx(), top = GraphTop.toPx(), right = size.width - 10.dp.toPx(), bottom = size.height - 24.dp.toPx())
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(284.dp)
            .damageBoundary()
            .trackOnScreen(onScreen)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { pos ->
                        val plot = Plot(30.dp.toPx(), GraphTop.toPx(), size.width - 10.dp.toPx(), size.height - 24.dp.toPx())
                        val hit = nearest(currentNodes, plot, pos, 44.dp.toPx())
                        if (hit >= 0) currentOnSelect(hit)
                    },
                    onDoubleTap = { pos ->
                        val plot = Plot(30.dp.toPx(), GraphTop.toPx(), size.width - 10.dp.toPx(), size.height - 24.dp.toPx())
                        if (nearest(currentNodes, plot, pos, 30.dp.toPx()) < 0) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentOnAdd(plot.frequencyAt(pos.x).roundToInt().toDouble(), snap(plot.gainAt(pos.y)))
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                // a press on a node grabs it (the page doesn't scroll); anywhere else falls through
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val plot = Plot(30.dp.toPx(), GraphTop.toPx(), size.width - 10.dp.toPx(), size.height - 24.dp.toPx())
                    val hit = nearest(currentNodes, plot, down.position, 30.dp.toPx())
                    if (hit < 0) return@awaitEachGesture
                    down.consume()
                    currentOnSelect(hit)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    dragging = hit
                    val grabbed = currentNodes[hit]
                    val dx = down.position.x - plot.x(grabbed.frequency)
                    val dy = down.position.y - plot.y(grabbed.nodeGain())
                    var wasZero = abs(grabbed.nodeGain()) < 0.05
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            val f = plot.frequencyAt(change.position.x - dx).roundToInt().toDouble()
                            val g = snap(plot.gainAt(change.position.y - dy))
                            val isZero = g == 0.0
                            if (isZero && !wasZero) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            wasZero = isZero
                            currentOnMove(hit, f, g)
                        }
                    } finally {
                        dragging = -1
                    }
                }
            },
    ) {
        val plot = plotOf()
        drawGrid(plot, measurer, labelStyle)
        val unit = measurer.measure("dB", labelStyle)
        drawText(unit, topLeft = Offset(plot.left - unit.size.width - 6.dp.toPx(), 0f))

        // the music, faintly, so you can see what you're shaping
        val t = time.value
        if (t != lastSpectrumTime[0]) {
            lastSpectrumTime[0] = t
            analyzer.update()
        }
        drawSpectrum(plot, analyzer.levels, ink)

        clipRect(plot.left, plot.top, plot.right, plot.bottom) {
            val zero = plot.y(0.0)
            perNode.forEachIndexed { i, response ->
                if (!nodes[i].enabled) return@forEachIndexed
                val color = LabColors.node(i)
                val emphasis = if (i == selected) 1f else 0.55f
                val path = curvePath(plot, response)
                val fill = Path().apply {
                    addPath(path)
                    lineTo(plot.right, zero)
                    lineTo(plot.left, zero)
                    close()
                }
                drawPath(fill, color.copy(alpha = 0.16f * emphasis))
                drawPath(path, color.copy(alpha = 0.75f * emphasis), style = Stroke(width = 1.2.dp.toPx()))
            }
            // the sound you hear: every band summed
            drawPath(
                curvePath(plot, total),
                ink,
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        nodes.forEachIndexed { i, n ->
            val center = Offset(plot.x(n.frequency), plot.y(n.nodeGain().coerceIn(-GraphRangeDb, GraphRangeDb)))
            val color = if (n.enabled) LabColors.node(i) else disabledNodeColor
            val isSelected = i == selected
            val r = (if (isSelected) 8.5.dp else 6.5.dp).toPx() + if (isSelected) 3.dp.toPx() * selectedPulse else 0f
            if (isSelected) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))
                val guide = selectedInk.copy(alpha = 0.45f)
                drawLine(guide, Offset(center.x, plot.top), Offset(center.x, plot.bottom), strokeWidth = 1.dp.toPx(), pathEffect = dash)
                drawLine(guide, Offset(plot.left, center.y), Offset(plot.right, center.y), strokeWidth = 1.dp.toPx(), pathEffect = dash)
                drawCircle(color.copy(alpha = 0.18f + 0.1f * selectedPulse), r * 1.8f, center)
            }
            drawCircle(stage, r + 1.5.dp.toPx(), center)
            drawCircle(color, r, center)
            drawCircle(if (isSelected) selectedInk else ink.copy(alpha = 0.7f), r, center, style = Stroke(1.dp.toPx()))
            if (isSelected) drawCircle(selectedInk, r + 2.dp.toPx(), center, style = Stroke(1.2.dp.toPx()))
        }
        val active = nodes.getOrNull(selected)
        if (active != null && filterLabel != null) {
            val label = measurer.measure(filterLabel, filterStyle)
            val horizontal = 8.dp.toPx()
            val vertical = 4.dp.toPx()
            val width = label.size.width + horizontal * 2
            val height = label.size.height + vertical * 2
            if (width <= plot.right - plot.left && height <= plot.bottom - plot.top) {
                val x = plot.x(active.frequency)
                val y = plot.y(active.nodeGain().coerceIn(-GraphRangeDb, GraphRangeDb))
                val left = (x - width / 2).coerceIn(plot.left, plot.right - width)
                val top = (y - height - 16.dp.toPx()).coerceIn(plot.top, plot.bottom - height)
                val corner = CornerRadius(6.dp.toPx())
                val origin = Offset(left, top)
                drawRoundRect(filterBubble, origin, Size(width, height), corner)
                drawRoundRect(selectedInk.copy(alpha = 0.45f), origin, Size(width, height), corner, style = Stroke(1.dp.toPx()))
                drawText(label, topLeft = origin + Offset(horizontal, vertical))
            }
        }
    }
}

private fun snap(db: Double): Double {
    val g = (db * 10).roundToInt() / 10.0
    return if (abs(g) < 0.35) 0.0 else g.coerceIn(-GraphRangeDb, GraphRangeDb)
}

private fun nearest(nodes: List<ParametricEQBand>, plot: Plot, pos: Offset, radius: Float): Int {
    var best = -1
    var bestD = radius
    nodes.forEachIndexed { i, n ->
        val d = hypot(pos.x - plot.x(n.frequency), pos.y - plot.y(n.nodeGain().coerceIn(-GraphRangeDb, GraphRangeDb)))
        if (d < bestD) {
            bestD = d
            best = i
        }
    }
    return best
}

internal fun curvePath(plot: Plot, response: DoubleArray, frequencies: DoubleArray = GraphFrequencies): Path {
    val path = Path()
    for (i in frequencies.indices) {
        val x = plot.x(frequencies[i])
        val y = plot.y(response[i])
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    return path
}

internal fun DrawScope.drawGrid(
    plot: Plot,
    measurer: androidx.compose.ui.text.TextMeasurer,
    style: TextStyle,
    yLabels: List<Pair<Double, String>> = listOf(12.0 to "+12", 6.0 to "+6", 0.0 to "0", -6.0 to "-6", -12.0 to "-12"),
) {
    val line = style.color.copy(alpha = 0.14f)
    yLabels.forEach { (db, label) ->
        val y = plot.y(db)
        drawLine(if (db == 0.0) style.color.copy(alpha = 0.32f) else line, Offset(plot.left, y), Offset(plot.right, y), 1.dp.toPx())
        val layout = measurer.measure(label, style)
        drawText(layout, topLeft = Offset(plot.left - layout.size.width - 6.dp.toPx(), y - layout.size.height / 2f))
    }
    val tickSize = minOf(style.fontSize.toPx(), (plot.right - plot.left) / (GridLabels.size * 2.5f))
    val tickStyle = style.copy(fontSize = tickSize.toSp())
    GridFrequencies.forEachIndexed { i, f ->
        val x = plot.x(f)
        drawLine(line, Offset(x, plot.top), Offset(x, plot.bottom), 1.dp.toPx())
        val layout = measurer.measure(GridLabels[i], tickStyle)
        val lx = (x - layout.size.width / 2f).coerceIn(0f, (size.width - layout.size.width).coerceAtLeast(0f))
        drawText(layout, topLeft = Offset(lx, plot.bottom + 6.dp.toPx()))
    }
}

private fun DrawScope.drawSpectrum(plot: Plot, levels: FloatArray, ink: Color) {
    val height = (plot.bottom - plot.top) * 0.55f
    val path = Path()
    var any = false
    for (i in levels.indices) {
        val v = ((levels[i] + 78f) / 66f).coerceIn(0f, 1f)
        if (v > 0.01f) any = true
        val x = plot.x(SpectrumBands[i])
        val y = plot.bottom - v * height
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    if (!any) return
    val stroke = Path().apply { addPath(path) }
    path.lineTo(plot.right, plot.bottom)
    path.lineTo(plot.left, plot.bottom)
    path.close()
    drawPath(
        path,
        Brush.verticalGradient(
            listOf(ink.copy(alpha = 0.09f), ink.copy(alpha = 0.01f)),
            startY = plot.bottom - height,
            endY = plot.bottom,
        ),
    )
    drawPath(stroke, ink.copy(alpha = 0.12f), style = Stroke(1.dp.toPx()))
}

@Composable
private fun NodeDetail(
    node: ParametricEQBand,
    color: Color,
    canRemove: Boolean,
    onUpdate: ((ParametricEQBand) -> ParametricEQBand) -> Unit,
    onRemove: () -> Unit,
) {
    val locale = equalizerLocale()
    val frequency = equalizerFrequencyLabel(node.frequency, locale, decimals = 2)
    LabCard(padding = 11.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(10.dp))
            Text(
                stringResource(R.string.eqx_node_title, frequency),
                fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = OpusForeground,
                modifier = Modifier.weight(1f),
            )
            AppSwitch(
                checked = node.enabled,
                onCheckedChange = { on -> onUpdate { it.copy(enabled = on) } },
                checkedTrackColor = opusColor(Color(0xFF74568D), Color(0xFF5E3D87)),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(FilterType.LSC, FilterType.PK, FilterType.HSC).forEach { type ->
                val picked = node.filterType == type
                val accent = EqualizerAccent
                val bg by animateColorAsState(if (picked) accent.copy(alpha = 0.16f) else LabColors.Row, tween(160), label = "type")
                val fg by animateColorAsState(if (picked) accent else OpusForeground, tween(160), label = "typeText")
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(bg)
                        .border(1.dp, if (picked) accent.copy(alpha = 0.35f) else SettingsAppearance.divider, RoundedCornerShape(7.dp))
                        .drawBehind {
                            if (picked) {
                                val inset = 5.dp.toPx()
                                val y = size.height - 1.dp.toPx()
                                drawLine(accent, Offset(inset, y), Offset(size.width - inset, y), 1.5.dp.toPx(), StrokeCap.Round)
                            }
                        }
                        .clickable {
                            onUpdate {
                                it.copy(
                                    filterType = type,
                                    q = if (type == FilterType.PK) it.q else 0.7,
                                )
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val label = stringResource(filterTypeRes(type))
                    val secondary = label.substringAfter(" (", "").removeSuffix(")")
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 3.dp)) {
                        Text(
                            label.substringBefore(" ("), fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp, color = fg, textAlign = TextAlign.Center,
                        )
                        if (secondary.isNotEmpty()) {
                            Text(
                                secondary, fontSize = 9.sp, textAlign = TextAlign.Center,
                                color = readableArtworkColor(LabColors.Secondary, OpusForeground, bg.compositeOver(LabColors.Card), 4.56f),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val horizontalControls = maxWidth < 241.dp || LocalDensity.current.fontScale > 1.25f
            val controls: @Composable (Modifier) -> Unit = { tile ->
                NodeParameter(
                    label = stringResource(R.string.eqx_gain),
                    valueText = equalizerGainLabel(node.gain, locale),
                    value = node.gain.toFloat(),
                    onValueChange = { v -> onUpdate { it.copy(gain = snap(v.toDouble())) } },
                    range = -GraphRangeDb.toFloat()..GraphRangeDb.toFloat(),
                    horizontal = horizontalControls,
                    modifier = tile,
                )
                NodeParameter(
                    label = stringResource(R.string.eqx_frequency),
                    valueText = frequency,
                    value = log10(node.frequency).toFloat(),
                    onValueChange = { v -> onUpdate { it.copy(frequency = 10.0.pow(v.toDouble()).roundToInt().toDouble()) } },
                    range = MinLog.toFloat()..MaxLog.toFloat(),
                    horizontal = horizontalControls,
                    modifier = tile,
                )
                NodeParameter(
                    label = "Q",
                    valueText = String.format(locale, "%.2f", node.q),
                    value = log10(node.q).toFloat(),
                    onValueChange = { v -> onUpdate { it.copy(q = (10.0.pow(v.toDouble()) * 100).roundToInt() / 100.0) } },
                    range = -1f..1f,
                    horizontal = horizontalControls,
                    modifier = tile,
                )
            }
            if (horizontalControls) {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) { controls(Modifier.fillMaxWidth()) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { controls(Modifier.weight(1f)) }
            }
        }
        if (canRemove) {
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, SettingsAppearance.divider, RoundedCornerShape(8.dp))
                    .background(LabColors.Card)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.eqx_remove_node), fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
                    color = opusColor(Color(0xFFFF8A80), Color(0xFF963935)))
            }
        }
    }
}

@Composable
internal fun EqualizerPanelHeading(title: String, detail: String? = null) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, color = OpusForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        if (detail != null) Text(detail, color = OpusSecondaryForeground, fontSize = 10.sp)
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun NodeParameter(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    horizontal: Boolean,
    modifier: Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    val top = opusColor(Color(0xFF2B2B2F), Color(0xFFF6F6F8))
    val bottom = opusColor(Color(0xFF242427), Color(0xFFEBEBF0))
    val field = Brush.verticalGradient(listOf(top, bottom))
    Column(
        modifier.clip(shape).background(field).border(1.dp, SettingsAppearance.divider, shape).padding(7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (horizontal) {
            LabSlider(label, valueText, value, onValueChange, range)
        } else {
            Text(
                label.lowercase().replaceFirstChar { it.titlecase() },
                fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = readableArtworkColor(LabColors.Secondary, OpusForeground, opusColor(top, bottom), 4.56f),
            )
            Text(valueText, fontSize = 12.sp, color = OpusForeground, fontWeight = FontWeight.Bold)
            val accent = EqualizerAccent
            val inactiveTrack = OpusForeground.copy(alpha = 0.16f)
            Slider(
                value = value.coerceIn(range.start, range.endInclusive),
                onValueChange = onValueChange,
                valueRange = range,
                colors = SliderDefaults.colors(activeTrackColor = accent, inactiveTrackColor = inactiveTrack),
                track = { state ->
                    Box(Modifier.fillMaxWidth().height(3.dp).drawBehind {
                        val progress = ((state.value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
                        val center = size.height / 2f
                        val end = size.width * progress
                        drawLine(inactiveTrack, Offset(0f, center), Offset(size.width, center), size.height, StrokeCap.Round)
                        drawLine(accent, Offset(0f, center), Offset(end, center), size.height, StrokeCap.Round)
                        for (tick in 0..6) {
                            val x = size.width * tick / 6f
                            drawLine(inactiveTrack, Offset(x, center - 5.dp.toPx()), Offset(x, center), 0.7.dp.toPx())
                        }
                    })
                },
                thumb = {
                    val cap = RoundedCornerShape(3.dp)
                    val face = Brush.horizontalGradient(
                        listOf(opusColor(Color(0xFF8F899B), Color(0xFFCBCCD4)), Color(0xFFF7F7F8)),
                    )
                    Box(
                        Modifier.size(10.dp, 22.dp).opusCardShadow(cap, radius = 3.dp, opacity = 0.19f)
                            .background(face, cap)
                            .border(1.dp, Color(0xFFBFBFC4), cap),
                    )
                },
                modifier = Modifier
                    .semantics { contentDescription = label }
                    .layout { measurable, constraints ->
                        val height = constraints.constrainHeight(106.dp.roundToPx())
                        val width = constraints.constrainWidth(46.dp.roundToPx())
                        val slider = measurable.measure(Constraints.fixed(height, width))
                        layout(width, height) { slider.placeRelative((width - height) / 2, (height - width) / 2) }
                    }
                    .graphicsLayer { rotationZ = -90f },
            )
        }
    }
}

@Composable
internal fun equalizerStageBrush(): Brush = Brush.verticalGradient(
    listOf(
        opusColor(Color(0xFF28272C), Color.White),
        opusColor(Color(0xFF1D1C20), Color(0xFFF3F3F6)),
    ),
)

@Composable
internal fun equalizerLocale(): Locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()

internal fun equalizerFrequencyLabel(hz: Double, locale: Locale, decimals: Int = 1): String {
    if (hz < 1000.0) return "${hz.roundToInt()} Hz"
    return String.format(locale, "%.${decimals}f kHz", hz / 1000.0)
}

private fun equalizerGainLabel(db: Double, locale: Locale): String {
    val sign = if (db > 0.04) "+" else if (db < -0.04) "−" else ""
    return sign + String.format(locale, "%.1f dB", abs(db))
}
