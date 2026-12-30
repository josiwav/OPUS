package com.mochyy.mochymusic.ui.menu

import com.mochyy.mochymusic.ui.component.homeArtwork
import com.mochyy.mochymusic.models.artistCreditText

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.models.MediaMetadata

@Composable
internal fun SongOptionsHeader(song: MediaMetadata) {
    com.mochyy.mochymusic.ui.component.SheetHeaderRow(
        title = song.title, subtitle = song.artistCreditText(), detail = song.album?.title,
        modifier = Modifier, trailing = null,
    ) {
        AsyncImage(
            model = song.thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(52.dp).homeArtwork(RoundedCornerShape(8.dp)),
        )
    }
}
