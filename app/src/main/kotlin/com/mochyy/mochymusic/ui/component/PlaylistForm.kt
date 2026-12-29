// PlaylistForm.kt

package com.mochyy.mochymusic.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.podium.core.model.PlaylistCovers as DiscCovers
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.playlistcover.CoverChoice
import com.mochyy.mochymusic.playlistcover.PlaylistCoverGenerator
import com.mochyy.mochymusic.playlistcover.PlaylistCoverStyle
import com.mochyy.mochymusic.playlistcover.PlaylistCovers
import com.mochyy.mochymusic.ui.player.menu.MenuRowSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal const val MaxNameLength = 80
internal const val MaxDescriptionLength = 300

/** Both playlist dialogs use this draft. Only explicit choices replace existing artwork. */
@Stable
internal class PlaylistFormState(name: String, description: String) {
    var name by mutableStateOf(name)
    var description by mutableStateOf(description)

    /** Null keeps the current artwork when editing an existing playlist. */
    var choice by mutableStateOf<CoverChoice?>(null)

    /** Whether a new playlist is created on YouTube Music as well. */
    var sync by mutableStateOf(false)

    /** Set while the work runs after Create/Done - the button is off and the sheet can't be closed. */
    var busy by mutableStateOf(false)

    companion object {
        val saver = listSaver<PlaylistFormState, String>(
            save = { form ->
                listOf(
                    form.name, form.description,
                    (form.choice as? CoverChoice.Disc)?.key.orEmpty(),
                    (form.choice as? CoverChoice.Generated)?.style?.key.orEmpty(),
                    (form.choice as? CoverChoice.Picked)?.uri?.toString().orEmpty(),
                )
            },
            restore = { values ->
                PlaylistFormState(values[0], values[1]).apply {
                    choice = when {
                        values[4].isNotBlank() -> CoverChoice.Picked(android.net.Uri.parse(values[4]))
                        values[3].isNotBlank() -> PlaylistCoverStyle.fromKey(values[3])?.let { CoverChoice.Generated(it) }
                        else -> values[2].takeIf { it in DiscCovers.keys }?.let { CoverChoice.Disc(it) }
                    }
                }
            },
        )
    }
}

@Composable
internal fun PlaylistFormCover(choice: CoverChoice?, title: String, seed: String, artworkUrl: String?, current: String?) {
    val context = LocalContext.current.applicationContext
    val shape = RoundedCornerShape(8.dp)
    val tile = Modifier.size(48.dp).clip(shape).background(MenuRowSurface)
    if (choice == null) {
        if (current == null) {
            Box(tile, contentAlignment = Alignment.Center) { SheetIcon(R.drawable.podium_playlist_play) }
        } else {
            AsyncImage(current, contentDescription = null, modifier = tile, contentScale = ContentScale.Crop)
        }
    } else if (choice is CoverChoice.Disc) {
        AsyncImage(DiscCovers.assetUri(choice.key), contentDescription = null, modifier = tile, contentScale = ContentScale.Crop)
    } else if (choice is CoverChoice.Picked) {
        AsyncImage(choice.uri, contentDescription = null, modifier = tile, contentScale = ContentScale.Crop)
    } else {
        val style = (choice as? CoverChoice.Generated)?.style ?: PlaylistCoverStyle.GRADIENT_TOP
        val artwork by produceState<android.graphics.Bitmap?>(null, artworkUrl) {
            value = PlaylistCovers.loadArtwork(context, artworkUrl)
        }
        val cover by produceState<ImageBitmap?>(null, style, title, seed, artwork) {
            delay(100)
            value = withContext(Dispatchers.Default) {
                val palette = PlaylistCovers.paletteFor(artwork, seed)
                PlaylistCoverGenerator.render(style, title, palette, artwork, size = 144).asImageBitmap()
            }
        }
        val preview = cover
        if (preview != null) {
            Image(preview, contentDescription = null, modifier = tile, contentScale = ContentScale.Crop)
        } else {
            Box(tile, contentAlignment = Alignment.Center) { SheetIcon(R.drawable.podium_playlist_play) }
        }
    }
}
