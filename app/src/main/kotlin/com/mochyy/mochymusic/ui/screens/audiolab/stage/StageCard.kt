// 3d sims' card on the audio fx page: a small room that sways with the music, a switch, and the way into the full room

package com.mochyy.mochymusic.ui.screens.audiolab.stage

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.screens.audiolab.FxDiagram
import com.mochyy.mochymusic.ui.screens.audiolab.Diagram
import com.mochyy.mochymusic.eq.stage.StageSettings
import com.mochyy.mochymusic.eq.stage.StageSource
import com.mochyy.mochymusic.ui.screens.audiolab.EffectCard
import com.mochyy.mochymusic.ui.screens.audiolab.LabColors
import com.mochyy.mochymusic.ui.screens.audiolab.LabTextAction
import com.mochyy.mochymusic.ui.screens.audiolab.LabToggleRow
import com.mochyy.mochymusic.ui.screens.audiolab.PictureCanvas
import com.mochyy.mochymusic.viewmodels.AudioLabViewModel
import kotlin.math.min
import kotlin.math.sin

@Composable
internal fun StageCard(viewModel: AudioLabViewModel, onOpen: () -> Unit) {
    val stage by viewModel.stage.collectAsState()
    EffectCard(
        picture = { Box(Modifier.fillMaxSize().clickable(onClick = onOpen)) { FxDiagram(Diagram.Room, stage.enabled) } },
        header = {
            LabToggleRow(
                title = stringResource(R.string.stage_card_title),
                subtitle = stringResource(R.string.stage_card_sub),
                checked = stage.enabled,
                onCheckedChange = { on -> viewModel.updateStage { it.copy(enabled = on) } },
            )
        },
        expanded = false,
        options = {},
        footer = {
            Row(Modifier.fillMaxWidth()) {
                Spacer(Modifier.weight(1f))
                LabTextAction(stringResource(R.string.stage_open), R.drawable.arrow_forward, onClick = onOpen)
            }
        },
    )
}
