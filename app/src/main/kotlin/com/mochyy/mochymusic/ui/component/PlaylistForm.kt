// PlaylistForm.kt

package com.mochyy.mochymusic.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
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

/** How far the carousel overflows the sheet's side padding - the sheet pads its content by 20dp. */
private val SheetSidePadding = 20.dp

/** The creation screen and the edit sheet share the same draft fields. */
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
        val creationSaver = listSaver<PlaylistFormState, String>(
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
                        else -> CoverChoice.Disc(values[2].takeIf { it in DiscCovers.keys } ?: DiscCovers.DEFAULT)
                    }
                }
            },
        )
    }
}

/** Edit an existing playlist without replacing its artwork until the carousel is used. */
@Composable
internal fun PlaylistFormContent(
    form: PlaylistFormState,
    seed: String,
    artworkUrl: String?,
    startPage: Int,
    existingImage: String?,
    keepAllowed: Boolean,
    extra: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            // room for the sheet's handle inside the scroll, so the covers slide up under its fade
            .padding(top = sheetHandleRoom(), bottom = 12.dp)
    ) {
        PlaylistCoverCarousel(
            title = form.name.ifBlank { stringResource(R.string.pc_playlist_default_title) },
            seed = seed,
            artworkUrl = artworkUrl,
            startPage = startPage,
            existingImage = existingImage,
            keepAllowed = keepAllowed,
            onChoice = { form.choice = it },
            modifier = Modifier.bleedHorizontally(SheetSidePadding),
        )

        Spacer(Modifier.height(22.dp))

        SheetLabel(stringResource(R.string.pc_playlist_title))
        Spacer(Modifier.height(8.dp))
        SheetTextField(
            value = form.name,
            onValueChange = { form.name = it.take(MaxNameLength) },
            placeholder = stringResource(R.string.pc_playlist_name_hint),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
        )

        Spacer(Modifier.height(18.dp))

        SheetLabel(stringResource(R.string.pc_playlist_desc))
        Spacer(Modifier.height(8.dp))
        SheetTextField(
            value = form.description,
            onValueChange = { form.description = it.take(MaxDescriptionLength) },
            placeholder = stringResource(R.string.pc_playlist_desc_hint),
            singleLine = false,
            maxLines = 4,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )

        if (extra != null) {
            Spacer(Modifier.height(18.dp))
            extra()
        }
    }
}

@Composable
internal fun PlaylistFormCover(choice: CoverChoice?, title: String, seed: String, artworkUrl: String?) {
    val context = LocalContext.current.applicationContext
    val shape = RoundedCornerShape(8.dp)
    val tile = Modifier.size(48.dp).clip(shape).background(MenuRowSurface)
    if (choice is CoverChoice.Disc) {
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
