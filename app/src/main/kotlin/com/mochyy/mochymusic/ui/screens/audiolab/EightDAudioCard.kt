package com.mochyy.mochymusic.ui.screens.audiolab

import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.padding
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.LocalAppContentObscured
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.eq.EightDSettings
import com.mochyy.mochymusic.ui.component.AppSwitch
import com.mochyy.mochymusic.ui.component.LocalNavAnimatedContentScope
import com.mochyy.mochymusic.ui.component.damageBoundary
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import com.mochyy.mochymusic.viewmodels.AudioLabViewModel
import kotlinx.coroutines.flow.first
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun EightDAudioCard(viewModel: AudioLabViewModel) {
    val settings by viewModel.eightD.collectAsState()
    val enabled = settings.enabled
    val space = when {
        settings.reverbLevel < 0.4f -> stringResource(R.string.eight_d_room_small)
        settings.reverbLevel < 0.75f -> stringResource(R.string.eight_d_room_medium)
        else -> stringResource(R.string.eight_d_room_large)
    }

    LabCard(padding = 11.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.eight_d_title),
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    color = LabColors.Primary,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    stringResource(R.string.eight_d_description),
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = LabColors.Secondary,
                )
            }
            IconButton(
                onClick = { viewModel.updateEightD { EightDSettings() } },
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.podium_retry),
                    contentDescription = stringResource(R.string.eight_d_reset),
                    tint = LabColors.Secondary,
                    modifier = Modifier.size(32.dp)
                        .background(LabColors.Row, CircleShape)
                        .border(1.dp, SettingsAppearance.edge, CircleShape)
                        .padding(7.dp),
                )
            }
            AppSwitch(
                checked = enabled,
                onCheckedChange = { on -> viewModel.updateEightD { it.copy(enabled = on) } },
            )
        }

        Spacer(Modifier.height(6.dp))
        LabStage(height = 98.dp) {
            FxDiagram(Diagram.Orbit, enabled, settings.rotationSpeedHz, settings.depth)
        }
        Spacer(Modifier.height(7.dp))
        val choices = listOf(Chill, Balanced, Extreme)
        val labels = listOf(R.string.eight_d_preset_chill, R.string.eight_d_preset_balanced, R.string.eight_d_preset_extreme)
        LabChips(
            rectangular = true,
            chips = labels.mapIndexed { i, label -> LabChip(i.toString(), stringResource(label)) },
            selectedKey = choices.indexOfFirst { settings.matches(it) }.toString(),
            onSelect = { key -> viewModel.updateEightD { choices[key.toInt()] } },
        )
        Spacer(Modifier.height(7.dp))
        LabPanel {
            LabSlider(
                label = stringResource(R.string.eight_d_rotation_speed),
                valueText = stringResource(
                    R.string.eight_d_rotation_value,
                    settings.rotationSpeedHz,
                    1f / settings.rotationSpeedHz,
                ),
                value = settings.rotationSpeedHz,
                onValueChange = { value ->
                    viewModel.updateEightD { it.copy(rotationSpeedHz = value) }
                },
                valueRange = 0.05f..0.5f,
                enabled = enabled,
                steps = 8,
            )
            LabSlider(
                label = stringResource(R.string.eight_d_spatial_depth),
                valueText = pct(settings.depth),
                value = settings.depth,
                onValueChange = { value -> viewModel.updateEightD { it.copy(depth = value) } },
                valueRange = 0f..1f,
                enabled = enabled,
            )
            LabSlider(
                label = stringResource(R.string.eight_d_room_reverb),
                valueText = "${pct(settings.reverbLevel)} · $space",
                value = settings.reverbLevel,
                onValueChange = { value -> viewModel.updateEightD { it.copy(reverbLevel = value) } },
                valueRange = 0f..1f,
                enabled = enabled,
            )
        }
    }
}

private fun EightDSettings.matches(preset: EightDSettings): Boolean =
    enabled && rotationSpeedHz == preset.rotationSpeedHz && depth == preset.depth && reverbLevel == preset.reverbLevel

private val Chill = EightDSettings(enabled = true, rotationSpeedHz = 0.08f, depth = 0.45f, reverbLevel = 0.2f)
private val Balanced = EightDSettings(enabled = true, rotationSpeedHz = 0.15f, depth = 0.85f, reverbLevel = 0.4f)
private val Extreme = EightDSettings(enabled = true, rotationSpeedHz = 0.5f, depth = 1f, reverbLevel = 0.85f)
