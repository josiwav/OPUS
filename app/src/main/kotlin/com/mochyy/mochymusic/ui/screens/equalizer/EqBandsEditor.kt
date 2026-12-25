// the equalizer's bands tab: the graph's bands as sliders, one sweep of a finger draws the curve

package com.mochyy.mochymusic.ui.screens.equalizer

import com.mochyy.mochymusic.ui.theme.OpusForeground
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.eq.data.FilterType
import com.mochyy.mochymusic.eq.data.ParametricEQBand
import com.mochyy.mochymusic.ui.screens.audiolab.LabCard
import com.mochyy.mochymusic.ui.screens.audiolab.LabColors
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun EqBandsSection(
    nodes: List<ParametricEQBand>,
    onGain: (index: Int, gain: Double) -> Unit,
) {
    val locale = equalizerLocale()
    LabCard(padding = 11.dp) {
        val frequencies = nodes.map { it.frequency }
        val span = frequencies.minOrNull()?.let { low ->
            val high = frequencies.maxOrNull() ?: low
            "${equalizerFrequencyLabel(low, locale)} — ${equalizerFrequencyLabel(high, locale, decimals = if (high % 1000.0 == 0.0) 0 else 1)}"
        }
        EqualizerPanelHeading(stringResource(R.string.eqx_tab_bands), span)
        Spacer(Modifier.height(5.dp))
        BandSliders(nodes, onGain)
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.eqx_bands_hint),
            fontFamily = InterFontFamily, fontSize = 10.sp, color = OpusSecondaryForeground,
        )
    }
}

@Composable
private fun BandSliders(nodes: List<ParametricEQBand>, onGain: (Int, Double) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val locale = equalizerLocale()
    // columns left to right by frequency; the pass filters have no gain to slide
    val columns = remember(nodes) {
        nodes.indices.filter { nodes[it].filterType != FilterType.LPQ && nodes[it].filterType != FilterType.HPQ }
            .sortedBy { nodes[it].frequency }
    }
    val currentNodes by rememberUpdatedState(nodes)
    val currentColumns by rememberUpdatedState(columns)
    val currentOnGain by rememberUpdatedState(onGain)
    var active by remember { mutableIntStateOf(-1) }

    val disabledBandColor = LabColors.Faint
    val ink = OpusForeground
    val thumbTop = opusColor(Color(0xFFF2F0F7), Color.White)
    val thumbBottom = opusColor(Color(0xFF96919F), Color(0xFFDCDDE3))
    val trackColor = opusColor(Color(0xFF3D3B44), Color(0xFFD5D4DF))
    val trackEdge = opusColor(Color(0xFF54515E), Color(0xFFBDBCC9))
    val shadow = opusColor(Color.Black.copy(alpha = 0.24f), Color.Black.copy(alpha = 0.16f))
    val stageShape = RoundedCornerShape(9.dp)
    val axisStyle = TextStyle(fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 9.sp, color = OpusSecondaryForeground)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .clip(stageShape)
            .background(equalizerStageBrush())
            .border(1.dp, SettingsAppearance.divider, stageShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val top = 30.dp.toPx()
                    val bottom = size.height - 30.dp.toPx()
                    val cols = currentColumns
                    if (cols.isEmpty()) return@awaitEachGesture
                    val axis = 20.dp.toPx()
                    val colWidth = (size.width - axis - 3.dp.toPx()).coerceAtLeast(1f) / cols.size
                    fun columnAt(x: Float) = ((x - axis) / colWidth).toInt().coerceIn(0, cols.size - 1)
                    fun gainAt(y: Float): Double {
                        val g = GraphRangeDb - ((y - top) / (bottom - top)).coerceIn(0f, 1f) * 2 * GraphRangeDb
                        val r = (g * 2).roundToInt() / 2.0
                        return if (abs(r) < 0.5) 0.0 else r
                    }
                    var lastCol = columnAt(down.position.x)
                    var lastGain = gainAt(down.position.y)
                    active = lastCol
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentOnGain(cols[lastCol], lastGain)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            val col = columnAt(change.position.x)
                            val gain = gainAt(change.position.y)
                            // a quick sweep can skip columns: fill them in along the line
                            if (col != lastCol) {
                                val dir = if (col > lastCol) 1 else -1
                                var c = lastCol + dir
                                while (c != col) {
                                    val t = (c - lastCol).toDouble() / (col - lastCol)
                                    currentOnGain(cols[c], ((lastGain + (gain - lastGain) * t) * 2).roundToInt() / 2.0)
                                    c += dir
                                }
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            if (currentNodes[cols[col]].gain != gain) currentOnGain(cols[col], gain)
                            lastCol = col
                            lastGain = gain
                            active = col
                        }
                    } finally {
                        active = -1
                    }
                }
            },
    ) {
        if (columns.isEmpty()) return@Canvas
        val top = 30.dp.toPx()
        val bottom = size.height - 30.dp.toPx()
        val axis = 20.dp.toPx()
        val colWidth = (size.width - axis - 3.dp.toPx()).coerceAtLeast(1f) / columns.size
        // Keep the same drag geometry. Dense labels can share two rows in the axis margins.
        val stagger = colWidth < 9.sp.toPx() * 2.7f
        val labelWidth = colWidth * (if (stagger) 2f else 1f)
        val labelSize = minOf(9.sp.toPx(), 9.dp.toPx(), labelWidth / 2.7f)
        val freqStyle = axisStyle.copy(fontSize = labelSize.toSp())
        val valueStyle = freqStyle
        fun y(db: Double) = top + ((GraphRangeDb - db) / (2 * GraphRangeDb)).toFloat() * (bottom - top)
        val zero = y(0.0)
        val unitX = 4.dp.toPx()
        val unitDb = measurer.measure("dB", freqStyle)
        val unitHz = measurer.measure("Hz", freqStyle)
        drawText(unitDb, topLeft = Offset(unitX, top - unitDb.size.height - 8.dp.toPx()))
        drawText(unitHz, topLeft = Offset(unitX, bottom + 9.dp.toPx()))

        for (db in listOf(12.0, 6.0, 0.0, -6.0, -12.0)) {
            val gy = y(db)
            val zeroLine = db == 0.0
            drawLine(
                ink.copy(alpha = if (zeroLine) 0.20f else 0.09f),
                Offset(axis, gy), Offset(size.width - 7.dp.toPx(), gy), 1.dp.toPx(),
                pathEffect = if (zeroLine) PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 2.dp.toPx())) else null,
            )
            val label = measurer.measure(if (db > 0) "+${db.toInt()}" else db.toInt().toString(), freqStyle, overflow = TextOverflow.Clip)
            drawText(label, topLeft = Offset(3.dp.toPx(), gy - label.size.height / 2f))
        }

        // Link the actual gains without showing overshoots between the controls.
        val points = columns.mapIndexed { c, i -> Offset(axis + colWidth * (c + 0.5f), y(nodes[i].gain)) }
        if (points.size > 1) {
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (point in points.drop(1)) lineTo(point.x, point.y)
            }
            drawPath(path, ink.copy(alpha = 0.58f), style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round))
        }

        val trackWidth = 4.dp.toPx()
        columns.forEachIndexed { c, i ->
            val node = nodes[i]
            val cx = axis + colWidth * (c + 0.5f)
            val isActive = c == active
            val color = if (node.enabled) LabColors.node(i) else disabledBandColor
            val trackStart = Offset(cx - trackWidth / 2, top)
            val trackSize = Size(trackWidth, bottom - top)
            val trackCorner = CornerRadius(trackWidth / 2)
            drawRoundRect(trackColor, trackStart, trackSize, trackCorner)
            drawRoundRect(trackEdge, trackStart, trackSize, trackCorner, style = Stroke(0.65.dp.toPx()))
            val gy = y(node.gain)
            drawRoundRect(
                color.copy(alpha = if (node.enabled) 0.9f else 0.4f),
                Offset(cx - trackWidth / 2, minOf(gy, zero)), Size(trackWidth, abs(gy - zero)), CornerRadius(trackWidth / 2),
            )
            val thumbW = minOf((if (isActive) 25.dp else 21.dp).toPx(), colWidth * 0.87f)
            val thumbH = (if (isActive) 10.dp else 8.dp).toPx()
            val thumbStart = Offset(cx - thumbW / 2, gy - thumbH / 2)
            val thumbSize = Size(thumbW, thumbH)
            val thumbCorner = CornerRadius(3.dp.toPx())
            drawRoundRect(
                shadow.copy(alpha = 0.08f),
                thumbStart + Offset(-1.4.dp.toPx(), 0.3.dp.toPx()),
                Size(thumbW + 2.8.dp.toPx(), thumbH + 2.8.dp.toPx()), thumbCorner,
            )
            drawRoundRect(
                shadow, thumbStart + Offset(0f, 1.5.dp.toPx()), thumbSize, thumbCorner,
            )
            drawRoundRect(
                Brush.verticalGradient(listOf(thumbTop, thumbBottom), startY = thumbStart.y, endY = thumbStart.y + thumbH),
                thumbStart, thumbSize, thumbCorner,
            )
            drawRoundRect(trackEdge, thumbStart, thumbSize, thumbCorner, style = Stroke(0.65.dp.toPx()))
            drawLine(
                color,
                Offset(cx - thumbW * 0.24f, gy), Offset(cx + thumbW * 0.24f, gy),
                1.15.dp.toPx(), StrokeCap.Round,
            )
            val value = measurer.measure(
                (if (node.gain > 0) "+" else "") + (if (node.gain == node.gain.roundToInt().toDouble()) node.gain.roundToInt().toString()
                else String.format(locale, "%.1f", node.gain)),
                if (isActive) valueStyle.copy(color = ink) else valueStyle,
            )
            val inset = if (!stagger) 8.dp else if (c % 2 == 0) 5.dp else 17.dp
            fun labelX(width: Int) = (cx - width / 2f).coerceIn(axis, (size.width - width).coerceAtLeast(axis))
            drawText(value, topLeft = Offset(labelX(value.size.width), top - value.size.height - inset.toPx()))
            val axisText = if (node.frequency < 1000) node.frequency.roundToInt().toString()
                else String.format(locale, if (node.frequency >= 10_000) "%.0fk" else "%.1fk", node.frequency / 1000)
            val freq = measurer.measure(axisText, freqStyle)
            drawText(freq, topLeft = Offset(labelX(freq.size.width), bottom + inset.toPx()))
        }
    }
}
