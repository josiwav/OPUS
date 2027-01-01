// SongBackgroundControls.kt

package com.mochyy.mochymusic.ui.player.share.song

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.player.share.*
import com.mochyy.mochymusic.ui.screens.audiolab.LabSlider
import kotlin.math.roundToInt

internal enum class SongFill { Gradient, Ambient, Color, Flow }

@Composable
internal fun SongBackgroundControls(session: SongShareSession) {
    val video = session.background as? SongBackground.Video
    val solid = (session.background as? SongBackground.Still)?.background as? ShareBackground.Solid
    val selected = when {
        video != null -> SongFill.Flow
        solid != null -> SongFill.Color
        session.ambient -> SongFill.Ambient
        else -> SongFill.Gradient
    }
    ShareOptions(listOf(shareLabel("Degradado", "Gradient"), shareLabel("Ambiental", "Ambient"),
        "Color", shareLabel("Fluido", "Flow")), selected.ordinal, title = shareLabel("Fondo", "Background")) {
        when (val choice = SongFill.entries[it]) {
            SongFill.Gradient, SongFill.Ambient -> {
                session.ambient = choice == SongFill.Ambient
                session.setStill(ShareBackground.FromMusic)
            }
            SongFill.Color -> session.setStill(ShareBackground.Solid(
                session.customBackground ?: session.palette.firstOrNull() ?: ShareBasicColours.first()))
            SongFill.Flow -> session.setVideo(SongBackground.Video(ShareVideoSource.LiquidCover,
                session.lastVideo?.dim ?: .85f))
        }
    }
    if (solid != null) ColourBackgroundControls(solid.color, session.palette) {
        session.customBackground = it
        session.setStill(ShareBackground.Solid(it))
    }
    if (video != null) LabSlider(
        label = shareLabel("Brillo", stringResource(R.string.song_share_bg_brightness)),
        valueText = "${(video.dim * 100).roundToInt()}%",
        value = video.dim,
        onValueChange = { session.setVideo(video.copy(dim = it)) },
        valueRange = .2f..1f,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}
