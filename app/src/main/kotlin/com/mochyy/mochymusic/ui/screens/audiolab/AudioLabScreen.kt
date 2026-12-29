// Audio Lab groups the live controls separately from output settings.

package com.mochyy.mochymusic.ui.screens.audiolab

import com.mochyy.mochymusic.ui.theme.OpusDivider
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.ui.theme.OpusPanel
import com.mochyy.mochymusic.ui.utils.stableStatusBarsPadding
import com.mochyy.mochymusic.LocalPlayerAwareWindowInsets
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.unit.em
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.AudioQuality
import com.mochyy.mochymusic.constants.AudioQualityKey
import com.mochyy.mochymusic.constants.MeteredCeilingKey
import com.mochyy.mochymusic.constants.UnmeteredCeilingKey
import com.mochyy.mochymusic.playback.StreamCeiling
import com.mochyy.mochymusic.utils.rememberDataSaverActive
import com.mochyy.mochymusic.utils.rememberMeteredConnection
import com.mochyy.mochymusic.constants.CrossmixMode
import com.mochyy.mochymusic.ui.screens.settings.rememberTransitionMode
import com.mochyy.mochymusic.eq.EqPresets
import com.mochyy.mochymusic.eq.EqSettings
import com.mochyy.mochymusic.playback.audio.AudioOutputs
import com.mochyy.mochymusic.ui.component.damageBoundary
import com.mochyy.mochymusic.ui.component.pressBounce
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import com.mochyy.mochymusic.ui.component.opusCardShadow
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import com.mochyy.mochymusic.utils.rememberEnumPreference
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.viewmodels.AudioLabViewModel
import kotlin.math.roundToInt
import kotlin.math.sin

private val Sketch: Color
    @Composable get() = opusColor(Color(0xFF99999F), Color(0xFF5F6168))

@Composable
fun AudioLabScreen(
    navController: NavController,
    viewModel: AudioLabViewModel = hiltViewModel(),
) {
    val eq by viewModel.eq.collectAsState()
    val presets by viewModel.presets.collectAsState()
    val reverb by viewModel.reverb.collectAsState()
    val loudness by viewModel.loudness.collectAsState()
    val spatial by viewModel.spatial.collectAsState()
    val eightD by viewModel.eightD.collectAsState()
    val playback by viewModel.playback.collectAsState()
    val volume by viewModel.volume.collectAsState()
    val (selectedQuality) = rememberEnumPreference(AudioQualityKey, defaultValue = AudioQuality.AUTO)
    val metered = rememberMeteredConnection()
    val (ceiling, setCeiling) = rememberEnumPreference(if (metered) MeteredCeilingKey else UnmeteredCeilingKey, StreamCeiling.Default)
    val quality = ceiling.youtube(selectedQuality, metered, rememberDataSaverActive())
    val order by viewModel.sources.order.collectAsState()
    val modules by viewModel.sources.entries.collectAsState()
    val youTubeOn by viewModel.sources.youTubeEnabled.collectAsState()
    androidx.compose.runtime.LaunchedEffect(Unit) { viewModel.sources.refresh() }
    // whichever provider plays first sets what "quality" means
    val available = order.filter { id ->
        if (id == com.mochyy.mochymusic.modules.SourceModules.YouTubeId) youTubeOn
        else modules.any { it.module.info.id == id && it.enabled && it.account is com.mochyy.mochymusic.module.AccountState.SignedIn }
    }
    val firstProvider = available.firstOrNull(ceiling::permits)
    val mode = rememberTransitionMode()

    val stage by viewModel.stage.collectAsState()
    val effects = activeEffects(reverb, loudness, spatial, eightD, playback, volume, stage)

    val bottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()
    val scroller = rememberScrollState()
    Column(Modifier.fillMaxSize().background(SettingsAppearance.page).stableStatusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).heightIn(min = 42.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LabBackButton(onBack = { navController.navigateUp() })
            Text(stringResource(R.string.opus_audio_lab), color = OpusForeground, fontWeight = FontWeight.Bold, fontSize = 22.sp)
        }
        HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = OpusDivider)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 680.dp).fillMaxWidth().verticalScroll(scroller)
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottom + 20.dp),
            ) {
                val equalizer: @Composable (Modifier) -> Unit = { modifier ->
                    BigHubCard(
                        title = stringResource(R.string.lab_equalizer),
                        status = equalizerStatus(eq, presets.associate { it.id to it.name }),
                        on = eq.enabled,
                        onClick = { navController.navigate("equalizer") },
                        modifier = modifier,
                    ) { EqualizerSketch(eq) }
                }
                val effect: @Composable (Modifier) -> Unit = { modifier ->
                    BigHubCard(
                        title = stringResource(R.string.lab_audio_effect),
                        status = effectsStatus(effects),
                        on = effects.isNotEmpty(),
                        onClick = { navController.navigate("audio_fx") },
                        modifier = modifier,
                    ) { FxSketch(active = effects.isNotEmpty()) }
                }
                val qualityCard: @Composable (Modifier) -> Unit = { modifier ->
                    SmallHubCard(
                        title = stringResource(R.string.lab_audio_quality),
                        status = when (firstProvider) {
                            null -> stringResource(R.string.aq_nothing_on)
                            com.mochyy.mochymusic.modules.SourceModules.YouTubeId -> qualityName(quality, firstProvider)
                            else -> viewModel.sources.nameOf(firstProvider)
                        },
                        onClick = { navController.navigate("audio_quality") },
                        modifier = modifier,
                    ) { QualitySketch(quality, firstProvider) }
                }
                val transition: @Composable (Modifier) -> Unit = { modifier ->
                    SmallHubCard(
                        title = stringResource(R.string.lab_transition),
                        status = when (mode) {
                            CrossmixMode.OFF -> stringResource(R.string.lab_transition_off)
                            CrossmixMode.AUTO_CROSSFADE -> stringResource(R.string.lab_transition_auto)
                            CrossmixMode.MANUAL_CROSSFADE -> stringResource(R.string.lab_transition_manual)
                            CrossmixMode.CROSSMIX -> stringResource(R.string.lab_transition_crossmix)
                            CrossmixMode.AUTOMIX -> stringResource(R.string.transition_automix)
                        },
                        onClick = { navController.navigate("crossmix_settings") },
                        modifier = modifier,
                    ) { TransitionSketch(active = mode != CrossmixMode.OFF) }
                }

                val outputs = LocalPlayerConnection.current?.service?.audioOutputs
                val devices by remember(outputs) { outputs?.devices ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList()) }.collectAsState()
                val usbDac = devices.firstOrNull { it.kind == AudioOutputs.Kind.USB }
                val pass: @Composable (Modifier) -> Unit = { modifier ->
                    SmallHubCard(
                        title = stringResource(R.string.audiopass_hub_title),
                        status = when {
                            usbDac != null -> usbDac.name.ifBlank { stringResource(R.string.audiopass_kind_usb) }
                            devices.any { it.isActive && it.kind == AudioOutputs.Kind.BLUETOOTH } -> stringResource(R.string.audiopass_status_bluetooth)
                            else -> stringResource(R.string.audiopass_status_none)
                        },
                        onClick = { navController.navigate("audio_pass") },
                        modifier = modifier,
                    ) { PassSketch(plugged = usbDac != null) }
                }

                val shape = RoundedCornerShape(18.dp)
                // Same settings as Audio Effects, Audio Quality and the provider's own page.
                // These are requests for future streams, never badges for the currently playing codec.
                LabCard(padding = 12.dp) {
                    LabToggleRow(
                        title = stringResource(R.string.fx_atmos_title),
                        subtitle = null,
                        checked = spatial.surround,
                        onCheckedChange = { on -> viewModel.updateSpatial { it.copy(surround = on) } },
                    )
                    Text(
                        stringResource(R.string.opus_surround_note),
                        color = LabColors.Secondary, fontSize = 12.sp, lineHeight = 16.sp,
                        modifier = Modifier.padding(start = 6.dp, bottom = 10.dp),
                    )
                    HorizontalDivider(color = SettingsAppearance.divider)
                    Text(
                        stringResource(if (metered) R.string.opus_limit_metered else R.string.opus_limit_unmetered),
                        color = OpusForeground, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 6.dp, top = 10.dp, bottom = 8.dp),
                    )
                    androidx.compose.runtime.key(metered) {
                        LabChips(
                            chips = quickLimits(available, ceiling).map { tier ->
                                LabChip(tier.name, when (tier) {
                                    StreamCeiling.LOSSLESS -> stringResource(R.string.web_quality_lossless)
                                    StreamCeiling.HIGH -> stringResource(R.string.aq_quality_high)
                                    StreamCeiling.MEDIUM -> stringResource(R.string.aq_quality_medium)
                                    StreamCeiling.LOW -> stringResource(R.string.aq_quality_low)
                                    StreamCeiling.OPUS -> stringResource(R.string.ceiling_opus).substringBefore(" · ")
                                })
                            },
                            selectedKey = ceiling.name,
                            onSelect = { setCeiling(StreamCeiling.valueOf(it)) },
                        )
                    }
                    Text(
                        stringResource(if (firstProvider == null) R.string.ceiling_empty else R.string.opus_limit_note),
                        color = LabColors.Secondary, fontSize = 12.sp, lineHeight = 16.sp,
                        modifier = Modifier.padding(start = 6.dp, top = 6.dp),
                    )
                    // Never change the provider order or enable an account from a quality control.
                    for (entry in modules) {
                        if (entry.id !in available || !ceiling.permits(entry.id)) continue
                        for (choice in entry.module.choices) {
                            if (!quickAudioChoice(choice.id, choice.options.map { it.id })) continue
                            androidx.compose.runtime.key(entry.id, choice.id) {
                                Text(entry.module.info.name + " · " + choice.label, color = OpusForeground,
                                    fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp, top = 10.dp, bottom = 6.dp))
                                LabChips(
                                    chips = choice.options.map { LabChip(it.id, it.label) },
                                    selectedKey = entry.picks[choice.id]?.takeIf { p -> choice.options.any { it.id == p } }
                                        ?: choice.options.first().id,
                                    onSelect = { viewModel.sources.setPick(entry.id, choice.id, it) },
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min)
                        .opusCardShadow(shape).clip(shape)
                        .background(SettingsAppearance.card)
                        .border(1.dp, SettingsAppearance.edge, shape),
                ) {
                    equalizer(Modifier.weight(1f).fillMaxHeight())
                    VerticalDivider(
                        Modifier.fillMaxHeight().padding(vertical = 12.dp),
                        color = SettingsAppearance.divider,
                    )
                    effect(Modifier.weight(1f).fillMaxHeight())
                }
                Text(
                    text = stringResource(R.string.opus_audio_output_heading),
                    color = OpusForeground,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(start = 3.dp, top = 18.dp, bottom = 9.dp),
                )
                Column(
                    Modifier.opusCardShadow(shape).clip(shape)
                        .background(SettingsAppearance.card)
                        .border(1.dp, SettingsAppearance.edge, shape)
                        .padding(horizontal = 10.dp),
                ) {
                    qualityCard(Modifier)
                    HorizontalDivider(color = SettingsAppearance.divider)
                    transition(Modifier)
                    HorizontalDivider(color = SettingsAppearance.divider)
                    pass(Modifier)
                }
            }
        }
    }
}

/** the effects status line, first names then "and 2 more" as in the mock */
@Composable
private fun effectsStatus(effects: List<ActiveEffect>): String {
    val names = effects.map { stringResource(effectLabelRes(it.key)).uppercase() }
    return when {
        names.isEmpty() -> stringResource(R.string.lab_status_all_off)
        names.size <= 2 -> names.joinToString(", ")
        else -> stringResource(R.string.lab_effects_and_more, names.take(2).joinToString(", "), names.size - 2)
    }
}

@Composable
private fun equalizerStatus(eq: EqSettings, userPresets: Map<String, String>): String {
    if (!eq.enabled) return stringResource(R.string.lab_status_off)
    val custom = stringResource(R.string.lab_status_custom)
    val curve = eq.presetId?.let { id -> EqPresets.BuiltIn.firstOrNull { it.id == id }?.name ?: userPresets[id] } ?: custom
    val correction = eq.correction?.takeIf { eq.correctionEnabled }?.model
    return (if (correction != null) "$curve · $correction" else curve).uppercase()
}

@Composable
private fun qualityName(q: AudioQuality, firstProvider: String?): String = when (firstProvider) {
    com.mochyy.mochymusic.module.monochrome.MonochromeModule.Id -> stringResource(R.string.lab_quality_monochrome)
    com.mochyy.mochymusic.module.applemusic.AppleMusicModule.Id -> stringResource(R.string.lab_quality_apple_music)
    else -> stringResource(
        R.string.lab_quality_youtube,
        stringResource(
            when (q) {
                AudioQuality.LOW -> R.string.lab_quality_low
                AudioQuality.MEDIUM -> R.string.lab_quality_medium
                AudioQuality.HIGH -> R.string.lab_quality_high
                else -> R.string.lab_quality_auto
            },
        ),
    )
}

/** the equalizer's and effects' card, a green dot and the state in small type with the name under it */
@Composable
private fun BigHubCard(
    title: String,
    status: String,
    on: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sketch: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val stageShape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .pressBounce(interaction, pressedScale = 0.98f)
            .clickable(interaction, null, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = OpusForeground, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
            Icon(painterResource(R.drawable.podium_chevron_right), null, tint = OpusForeground, modifier = Modifier.size(13.dp))
        }
        StatusLine(status, on)
        Box(
            Modifier.fillMaxWidth().height(85.dp).clip(stageShape)
                .background(SettingsAppearance.field)
                .border(1.dp, SettingsAppearance.divider, stageShape)
                .damageBoundary(),
            content = sketch,
        )
    }
}

@Composable
private fun SmallHubCard(
    title: String,
    status: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sketch: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 62.dp)
            .pressBounce(interaction, pressedScale = 0.99f)
            .clickable(interaction, null, onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = OpusForeground, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(status, color = OpusSecondaryForeground, fontSize = 11.sp)
        }
        Box(
            Modifier.width(72.dp).height(39.dp).padding(end = 5.dp)
                .clip(RoundedCornerShape(9.dp)).background(SettingsAppearance.field).damageBoundary(),
            content = sketch,
        )
        Icon(
            painter = painterResource(R.drawable.podium_chevron_right),
            contentDescription = null,
            tint = OpusSecondaryForeground,
            modifier = Modifier.size(15.dp),
        )
    }
}

@Composable
private fun StatusLine(status: String, on: Boolean, modifier: Modifier = Modifier) {
    val dot by androidx.compose.animation.animateColorAsState(
        if (on) opusColor(Color(0xFF8BE07A), Color(0xFF35702B)) else OpusSecondaryForeground,
        tween(300), label = "dot",
    )
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(dot))
        Spacer(Modifier.width(8.dp))
        Text(
            status,
            fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = OpusSecondaryForeground,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** the sketch's own clock: still unless it's on screen and something should move */
@Composable
private fun sketchTime(moving: () -> Boolean = { true }): androidx.compose.runtime.State<Float> {
    val onScreen = rememberOnScreen()
    val held = rememberPicturesHeld(onScreen)
    return rememberLabTime(held, moving)
}

/** three sliders on a tilted panel, set to your curve's lows, mids and highs */
@Composable
private fun BoxScope.EqualizerSketch(eq: EqSettings) {
    fun band(from: Double, to: Double): Float {
        if (!eq.enabled) return 0f
        val inBand = eq.nodes.filter { it.enabled && it.frequency >= from && it.frequency < to }
        return if (inBand.isEmpty()) 0f else (inBand.sumOf { it.gain } / inBand.size).toFloat()
    }
    val low by animateFloatAsState(band(0.0, 250.0), spring(dampingRatio = 0.6f, stiffness = 140f), label = "low")
    val mid by animateFloatAsState(band(250.0, 4000.0), spring(dampingRatio = 0.6f, stiffness = 140f), label = "mid")
    val high by animateFloatAsState(band(4000.0, 30_000.0), spring(dampingRatio = 0.6f, stiffness = 140f), label = "high")
    val level = remember { LevelFollower() }
    val time = sketchTime { eq.enabled && com.mochyy.mochymusic.eq.audio.AudioTap.isLive }
    val last = remember { floatArrayOf(-1f) }
    val stroke = Sketch
    val fill = OpusPanel
    Canvas(Modifier.fillMaxSize()) {
        val t = time.value
        if (t != last[0]) {
            level.update(0.016f)
            last[0] = t
        }
        val step = size.width.coerceAtMost(size.height * 1.65f) * 0.29f
        val top = 11.dp.toPx()
        val bottom = size.height - top
        val handle = Size(21.dp.toPx(), 12.dp.toPx())
        for (index in 0..2) {
            val gain = when (index) {
                0 -> low
                1 -> mid
                else -> high
            }
            val x = center.x + (index - 1) * step
            val resting = when (index) {
                0 -> 0.55f
                1 -> 0.30f
                else -> 0.67f
            }
            val fraction = (resting - gain / 25f + level.punch * 0.04f * sin(t * 9f + index * 2f)).coerceIn(0.15f, 0.85f)
            val y = top + (bottom - top) * fraction
            drawLine(stroke.copy(alpha = 0.36f), Offset(x, top), Offset(x, bottom), 3.dp.toPx(), StrokeCap.Round)
            drawLine(stroke, Offset(x, y), Offset(x, bottom), 3.dp.toPx(), StrokeCap.Round)
            for (tick in 0..6) {
                val mark = top + (bottom - top) * tick / 6f
                val length = if (tick == 3) 6.dp.toPx() else 3.dp.toPx()
                val right = x - 14.dp.toPx()
                drawLine(stroke.copy(alpha = 0.6f), Offset(right - length, mark), Offset(right, mark), 1.dp.toPx())
            }
            val origin = Offset(x - handle.width / 2, y - handle.height / 2)
            drawRoundRect(fill, origin, handle, CornerRadius(4.dp.toPx()))
            drawRoundRect(stroke, origin, handle, CornerRadius(4.dp.toPx()), style = Stroke(1.6.dp.toPx()))
            drawLine(stroke, Offset(x - 5.dp.toPx(), y), Offset(x + 5.dp.toPx(), y), 2.dp.toPx(), StrokeCap.Round)
        }
    }
}

/** big outlined FX letters off the edge; a light runs through them while an effect is on */
@Composable
private fun BoxScope.FxSketch(active: Boolean) {
    val measurer = rememberTextMeasurer()
    val glow by animateFloatAsState(if (active) 1f else 0f, tween(500), label = "fx")
    val time = sketchTime { active }
    val sketch = Sketch
    val shimmer = OpusForeground
    Canvas(Modifier.fillMaxSize()) {
        val style = TextStyle(
            fontFamily = InterFontFamily, fontWeight = FontWeight.Bold,
            fontSize = (size.height / density * 0.72f).sp,
            drawStyle = Stroke(width = 1.6.dp.toPx()),
        )
        val layout = measurer.measure("FX", style)
        val topLeft = Offset((size.width - layout.size.width) / 2f, (size.height - layout.size.height) / 2f)
        val depth = 5.dp.toPx()
        for (layer in 4 downTo 1) {
            val fraction = layer / 4f
            drawText(
                layout,
                color = sketch.copy(alpha = 0.14f + 0.25f * (1f - fraction)),
                topLeft = topLeft + Offset(depth * fraction, -depth * fraction),
            )
        }
        drawText(layout, color = sketch, topLeft = topLeft)
        if (glow > 0.01f) {
            val sweep = (time.value * 0.35f) % 1f
            val x = topLeft.x + layout.size.width * (sweep * 1.6f - 0.3f)
            drawText(
                layout,
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, shimmer.copy(alpha = 0.85f * glow), Color.Transparent),
                    startX = x - 60.dp.toPx(), endX = x + 60.dp.toPx(),
                ),
                topLeft = topLeft,
            )
        }
    }
}

/** a little waveform, as coarse as what's streaming */
@Composable
private fun BoxScope.QualitySketch(quality: AudioQuality, firstProvider: String?) {
    val fine = when {
        firstProvider == com.mochyy.mochymusic.module.monochrome.MonochromeModule.Id -> 1f
        firstProvider == com.mochyy.mochymusic.module.applemusic.AppleMusicModule.Id -> 0.65f
        quality == AudioQuality.LOW -> 0f
        quality == AudioQuality.MEDIUM -> 0.35f
        else -> 0.65f
    }
    val resolution by animateFloatAsState(fine, tween(600), label = "res")
    val sketch = Sketch
    Canvas(Modifier.fillMaxSize().padding(horizontal = 7.dp, vertical = 5.dp)) {
        val count = 9 + 2 * (resolution * 6).roundToInt()
        val step = size.width / count
        val pen = step * 0.54f
        repeat(count) { index ->
            val x = (index + 0.5f) * step
            val phase = x / size.width
            val envelope = sin(phase * kotlin.math.PI.toFloat())
            val pulse = 0.58f + 0.28f * sin(phase * 21f) + 0.14f * sin(phase * 38f)
            val half = (0.02f + 0.45f * envelope * pulse) * size.height
            drawLine(sketch, Offset(x, center.y - half), Offset(x, center.y + half), pen, StrokeCap.Round)
        }
    }
}

/** A wired signal from a plug to the output node. */
@Composable
private fun BoxScope.PassSketch(plugged: Boolean) {
    val on by animateFloatAsState(if (plugged) 1f else 0.4f, tween(400), label = "plug")
    val sketch = Sketch
    Canvas(Modifier.fillMaxSize().padding(horizontal = 7.dp, vertical = 6.dp)) {
        val w = size.width
        val h = size.height
        val color = sketch.copy(alpha = on)
        val pen = 1.9.dp.toPx()
        val line = Stroke(pen, cap = StrokeCap.Round)
        drawRoundRect(color, Offset(w * 0.03f, h * 0.42f), Size(w * 0.16f, h * 0.26f),
            CornerRadius(1.dp.toPx()), style = line)
        drawRoundRect(color, Offset(w * 0.19f, h * 0.28f), Size(w * 0.25f, h * 0.54f),
            CornerRadius(3.dp.toPx()), style = line)
        drawPath(Path().apply {
            moveTo(w * 0.44f, h * 0.55f)
            cubicTo(w * 0.68f, h * 0.55f, w * 0.53f, h * 0.25f, w * 0.77f, h * 0.25f)
        }, color, style = line)
        drawCircle(color, h * 0.14f, Offset(w * 0.85f, h * 0.25f), style = line)
        repeat(3) { i ->
            val x = w * (0.71f + 0.09f * i)
            val half = h * (if (i == 1) 0.17f else 0.08f)
            drawLine(color, Offset(x, h * 0.75f - half), Offset(x, h * 0.75f + half), pen, StrokeCap.Round)
        }
    }
}

/** The two overlapping gain envelopes of a crossfade. */
@Composable
private fun BoxScope.TransitionSketch(active: Boolean) {
    val on by animateFloatAsState(if (active) 1f else 0.4f, tween(400), label = "t")
    val sketch = Sketch
    Canvas(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 8.dp)) {
        val w = size.width
        val h = size.height
        val color = sketch.copy(alpha = on)
        for (incoming in listOf(false, true)) {
            val start = if (incoming) h else 0f
            val end = h - start
            val curve = Path().apply {
                moveTo(0f, start)
                cubicTo(w * 0.48f, start, w * 0.52f, end, w, end)
            }
            drawPath(curve, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            curve.lineTo(w, h)
            curve.lineTo(0f, h)
            curve.close()
            drawPath(curve, color.copy(alpha = on * 0.19f))
            drawCircle(color, 2.5.dp.toPx(), Offset(if (incoming) w else 0f, 0f))
        }
    }
}

// Keep the current setting visible if a source is temporarily unavailable.
// Respect the same eligibility rules and classic override as CeilingPicker.
internal fun quickLimits(available: List<String>, current: StreamCeiling) =
    listOf(StreamCeiling.LOSSLESS, StreamCeiling.HIGH, StreamCeiling.MEDIUM, StreamCeiling.LOW, StreamCeiling.OPUS)
        .filter { it == current || it == StreamCeiling.OPUS || available.any(it::permits) }

internal fun quickAudioChoice(id: String, options: List<String>): Boolean = when (id) {
    "mix" -> "atmos" in options && "stereo" in options
    "quality" -> "lossless" in options && options.size > 1
    else -> false
}
