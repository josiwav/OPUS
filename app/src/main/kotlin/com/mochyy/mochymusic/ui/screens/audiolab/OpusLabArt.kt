package com.mochyy.mochymusic.ui.screens.audiolab

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.mochyy.mochymusic.LocalPlayerAwareWindowInsets
import com.mochyy.mochymusic.ui.component.*
import com.mochyy.mochymusic.ui.theme.*
import com.mochyy.mochymusic.ui.utils.stableStatusBars
import kotlin.math.*

@Composable
internal fun FxPage(onBack: () -> Unit, modifier: Modifier, title: String, showHero: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val scroll = rememberScrollState()
    val bottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()
    CompositionLocalProvider(
        LocalFxPage provides true, LocalRedesignedSettings provides true,
        LocalSettingsScroll provides remember(scroll) { SettingsScroll(scroll, 12.dp) },
    ) {
        Column(modifier.fillMaxSize().background(opusColor(Color(0xFF101011), SettingsAppearance.page))
            .padding(top = WindowInsets.stableStatusBars.asPaddingValues().calculateTopPadding())) {
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically) {
                LabBackButton(onBack)
                Text(title, Modifier.padding(start = 10.dp), color = OpusForeground, fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 22.sp, letterSpacing = (-.7).sp)
            }
            HorizontalDivider(color = SettingsAppearance.edge)
            Column(Modifier.fillMaxWidth().verticalScroll(scroll).padding(horizontal = 20.dp, vertical = 10.dp)) {
                if (showHero) LabCard(padding = 12.dp) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 102.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(start = 6.dp)) {
                            Text(title.substringBeforeLast(" "), color = OpusForeground, fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 28.sp)
                            Text("FX", color = OpusForeground, fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Black, fontSize = 55.sp, lineHeight = 56.sp)
                        }
                        LabIllustration(LabArt.Effects, Modifier.weight(1.3f).height(98.dp))
                    }
                }
                if (showHero) Spacer(Modifier.height(12.dp))
                content()
                Spacer(Modifier.height(bottom + 26.dp))
            }
        }
    }
}

internal enum class LabArt { Dac, Quality, Effects }

// The same five strokes as the signal mark, carried through each instrument.
@Composable
internal fun LabIllustration(art: LabArt, modifier: Modifier) {
    val ink = LabColors.Primary
    val blue = opusColor(Color(0xFF60BCFF), Color(0xFF0069D0))
    val mint = opusColor(Color(0xFF71E5CD), Color(0xFF007F84))
    val panel = LabColors.Card
    Canvas(modifier) {
        val unit = min(size.width / 130, size.height / 100)
        translate(center.x - 65 * unit, center.y - 50 * unit) {
            scale(unit, unit, Offset.Zero) {
                drawCircle(Brush.radialGradient(listOf(blue.copy(alpha=.23f), Color.Transparent), Offset(65f,50f),62f), 62f, Offset(65f,50f))
                fun signal(x: Float, y: Float, step: Float) {
                    listOf(4,10,16,8,5).forEachIndexed { i, h ->
                        val dx = x + (i-2)*step
                        val dy = h*step/6
                        drawLine(lerp(blue,mint,i/4f),Offset(dx,y-dy),Offset(dx,y+dy),step*.55f,StrokeCap.Round)
                    }
                }
                when (art) {
                    LabArt.Dac -> {
                        repeat(7) { i ->
                            val at = 29f + i*7
                            for (side in listOf(-1,1)) {
                                drawLine(blue,Offset(65f+side*32,at),Offset(65f+side*42,at),2f)
                                drawLine(mint,Offset(at+15,50f+side*32),Offset(at+15,50f+side*41),2f)
                            }
                        }
                        drawRoundRect(panel,Offset(32f,17f),Size(66f,66f),CornerRadius(9f))
                        drawRoundRect(blue,Offset(32f,17f),Size(66f,66f),CornerRadius(9f),style=Stroke(1.4f))
                        drawRoundRect(ink.copy(alpha=.3f),Offset(38f,23f),Size(54f,54f),CornerRadius(6f),style=Stroke(1f))
                        signal(65f,50f,7f)
                    }
                    LabArt.Effects -> {
                        for (i in 2 downTo 0) rotate(-9f*i+6,Offset(65f,72f)) {
                            val origin = Offset(39f-i*6,17f-i*3)
                            drawRoundRect(panel,origin,Size(67f,72f),CornerRadius(11f))
                            drawRoundRect(lerp(blue,mint,i*.5f),origin,Size(67f,72f),CornerRadius(11f),style=Stroke(1.4f))
                            signal(72f,46f,7f)
                            drawLine(ink.copy(alpha=.4f),Offset(49f,74f),Offset(96f,74f),1f)
                            drawCircle(mint,3f,Offset(81f,74f))
                        }
                    }
                    LabArt.Quality -> {
                        repeat(3) { i ->
                            drawArc(lerp(blue,mint,i*.5f),-51f,102f,false,Offset(28f-i*10,28f-i*10),
                                Size(44f+i*20,44f+i*20),style=Stroke(2.4f,cap=StrokeCap.Round))
                        }
                        signal(40f,50f,8f)
                        drawLine(blue,Offset(12f,50f),Offset(18f,50f),2f)
                        drawLine(mint,Offset(98f,50f),Offset(117f,50f),2f)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FxSlider(
    value: Float, change: (Float) -> Unit, range: ClosedFloatingPointRange<Float>, steps: Int, enabled: Boolean,
) {
    val ink = LabColors.Primary.copy(alpha = if (enabled) 1f else .55f)
    val fraction = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    Slider(
        value = value.coerceIn(range.start, range.endInclusive), onValueChange = change,
        valueRange = range, steps = steps, enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(26.dp),
        thumb = { Box(Modifier.size(14.dp).background(ink, androidx.compose.foundation.shape.CircleShape)) },
        track = {
            Box(Modifier.fillMaxWidth().height(4.dp).background(ink.copy(alpha=.13f))) {
                Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(ink.copy(alpha=if(enabled) .68f else .25f)))
            }
        },
    )
}
