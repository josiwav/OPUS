// the reverb card on audio fx: room presets and every slider, and a picture of waves bouncing off a wall that moves with room size

package com.mochyy.mochymusic.ui.screens.audiolab

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.eq.ReverbPresets
import com.mochyy.mochymusic.eq.ReverbSettings
import com.mochyy.mochymusic.eq.audio.AudioTap
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import com.mochyy.mochymusic.viewmodels.AudioLabViewModel
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

@Composable
internal fun ReverbCard(viewModel: AudioLabViewModel) {
    val reverb by viewModel.reverb.collectAsState()
    EffectCard(
        picture = { FxDiagram(Diagram.Tail, reverb.enabled, reverb.roomSize) },
        header = {
            LabToggleRow(stringResource(R.string.fx_reverb_title), stringResource(R.string.fx_reverb_sub), reverb.enabled, { on -> viewModel.updateReverb { it.copy(enabled = on) } })
        },
        expanded = reverb.enabled,
        options = {
            LabChips(
                chips = ReverbPresets.All.map { LabChip(it.id, reverbPresetName(it)) } +
                    (if (reverb.presetId == null) listOf(LabChip("custom", stringResource(R.string.fx_reverb_custom))) else emptyList()),
                selectedKey = reverb.presetId ?: "custom",
                onSelect = { id -> ReverbPresets.All.firstOrNull { it.id == id }?.let { p -> viewModel.updateReverb { it.withPreset(p) } } },
            )
            Spacer(Modifier.height(10.dp))
            LabPanel {
                LabSlider(stringResource(R.string.fx_mix), pct(reverb.mix), reverb.mix, { v -> viewModel.updateReverb { it.copy(mix = v, presetId = null) } }, 0f..1f)
                LabSlider(stringResource(R.string.fx_room_size), pct(reverb.roomSize), reverb.roomSize, { v -> viewModel.updateReverb { it.copy(roomSize = v, presetId = null) } }, 0f..1f)
                LabSlider(stringResource(R.string.fx_damping), pct(reverb.damping), reverb.damping, { v -> viewModel.updateReverb { it.copy(damping = v, presetId = null) } }, 0f..1f)
                LabSlider(stringResource(R.string.fx_wet), pct(reverb.wet), reverb.wet, { v -> viewModel.updateReverb { it.copy(wet = v, presetId = null) } }, 0f..1f)
                FineTuneLabel()
                LabSlider(stringResource(R.string.fx_dry), pct(reverb.dry), reverb.dry, { v -> viewModel.updateReverb { it.copy(dry = v, presetId = null) } }, 0f..1f)
                LabSlider(stringResource(R.string.fx_width), pct(reverb.width), reverb.width, { v -> viewModel.updateReverb { it.copy(width = v, presetId = null) } }, 0f..1f)
                LabSlider(stringResource(R.string.fx_pre_delay), "${reverb.preDelayMs.roundToInt()} ms", reverb.preDelayMs,
                    { v -> viewModel.updateReverb { it.copy(preDelayMs = v.roundToInt().toFloat(), presetId = null) } }, 0f..120f)
                LabSlider(stringResource(R.string.fx_low_cut), "${reverb.lowCutHz.roundToInt()} Hz", log10(reverb.lowCutHz),
                    { v -> viewModel.updateReverb { it.copy(lowCutHz = 10f.pow(v).roundToInt().toFloat(), presetId = null) } },
                    log10(20f)..log10(1000f))
            }
        },
    )
}

@Composable
private fun reverbPresetName(preset: ReverbPresets.Preset): String = when (preset.id) {
    "room" -> stringResource(R.string.fx_reverb_room)
    "studio" -> stringResource(R.string.fx_reverb_studio)
    "bathroom" -> stringResource(R.string.fx_reverb_bathroom)
    "plate" -> stringResource(R.string.fx_reverb_plate)
    "hall" -> stringResource(R.string.fx_reverb_hall)
    "cathedral" -> stringResource(R.string.fx_reverb_cathedral)
    "stadium" -> stringResource(R.string.fx_reverb_stadium)
    "dream" -> stringResource(R.string.fx_reverb_dream)
    else -> preset.name
}

@Composable
private fun FineTuneLabel() {
    Text(
        stringResource(R.string.fx_fine_tune),
        fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 1.3.sp,
        color = LabColors.Secondary, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
    )
}
