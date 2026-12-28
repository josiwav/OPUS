package com.mochyy.mochymusic.ui.menu

import com.mochyy.mochymusic.ui.component.homeArtwork
import com.mochyy.mochymusic.models.artistCreditText

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.models.MediaMetadata

@Composable
internal fun SongOptionsHeader(song: MediaMetadata) {
    val artist = song.artistCreditText()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = song.thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(52.dp).homeArtwork(RoundedCornerShape(com.mochyy.mochymusic.constants.ThumbnailCornerRadius)),
        )
        Column(Modifier.weight(1f)) {
            Text(song.title, color = OpusForeground, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (artist.isNotBlank()) {
                Text(artist, color = OpusSecondaryForeground, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            song.album?.title?.takeIf { it.isNotBlank() }?.let { album ->
                Text(album, color = OpusSecondaryForeground, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
