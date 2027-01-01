// SongBackgroundControls.kt

package com.mochyy.mochymusic.ui.player.share.song

import com.mochyy.mochymusic.ui.player.share.shareLabel
import com.mochyy.mochymusic.ui.player.share.ShareOptions
import com.mochyy.mochymusic.ui.theme.OpusForeground
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.component.PopupSheetState
import com.mochyy.mochymusic.ui.component.TopToaster
import com.mochyy.mochymusic.ui.menu.songedit.showYouTubeVideoPicker
import com.mochyy.mochymusic.ui.player.share.ColourBackgroundControls
import com.mochyy.mochymusic.ui.player.share.PictureBackgroundControls
import com.mochyy.mochymusic.ui.player.share.ShareBackground
import com.mochyy.mochymusic.ui.player.share.ShareBasicColours
import com.mochyy.mochymusic.ui.player.share.ShareHint
import com.mochyy.mochymusic.ui.screens.audiolab.LabCard
import com.mochyy.mochymusic.ui.screens.audiolab.LabSlider
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private enum class BackgroundPage {
    Music, Ambient, Picture, Colour, LiquidCover, AnimatedCover, MusicVideo, YouTubeVideo, OwnVideo
}

private fun pageOf(background: SongBackground): BackgroundPage = when (background) {
    is SongBackground.Video -> when (background.source) {
        ShareVideoSource.LiquidCover -> BackgroundPage.LiquidCover
        is ShareVideoSource.Own -> BackgroundPage.OwnVideo
        ShareVideoSource.MusicVideo -> BackgroundPage.MusicVideo
        ShareVideoSource.YouTube -> BackgroundPage.YouTubeVideo
        ShareVideoSource.AnimatedCover -> BackgroundPage.AnimatedCover
    }
    is SongBackground.Still -> when (background.background) {
        ShareBackground.FromMusic -> BackgroundPage.Music
        is ShareBackground.Picture -> BackgroundPage.Picture
        is ShareBackground.Solid -> BackgroundPage.Colour
    }
}

@Composable
internal fun SongBackgroundControls(session: SongShareSession, popup: PopupSheetState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pages = BackgroundPage.entries.filter {
        when (it) {
            BackgroundPage.MusicVideo -> session.musicVideo is Fetched.Found
            BackgroundPage.AnimatedCover -> session.animatedCover is Fetched.Found
            else -> true
        }
    }
    // the last picture, colour and video are kept while you swipe, so coming back to a page finds it as you left it
    var picture by remember { mutableStateOf(session.lastStill as? ShareBackground.Picture) }
    var colour by remember { mutableStateOf((session.lastStill as? ShareBackground.Solid)?.color ?: session.palette.firstOrNull() ?: ShareBasicColours[0]) }
    var dim by remember { mutableFloatStateOf((session.background as? SongBackground.Video)?.dim ?: session.lastVideo?.dim ?: 0.85f) }
    val pictureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val next = ShareBackground.Picture(uri, blur = picture?.blur ?: true, opacity = picture?.opacity ?: 0.85f)
            picture = next
            session.setStill(next)
        }
    }
    val videoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val duration = videoDurationMs(context, uri)
            if (duration <= 0L) return@launch
            val own = ShareVideoSource.Own(uri, startMs = 0L, lengthMs = duration.coerceAtMost(OwnVideoLongestMs), durationMs = duration)
            session.lastOwnVideo = own
            session.setVideo(SongBackground.Video(own, dim))
            // a video longer than the clip asks which part to use
            if (duration > OwnVideoLongestMs) popup.showVideoPart(session)
        }
    }
    val pickPicture = { pictureLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    val pickVideo = { videoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }
    val pickYouTubeVideo: () -> Unit = {
        val initialQuery = "${session.song.title} ${session.share.artist}".trim()
        popup.showYouTubeVideoPicker(
            initialQuery = initialQuery,
            currentVideoId = session.pickedYouTubeVideo.found?.videoId,
            currentTitle = session.pickedYouTubeTitle,
            subtitle = context.getString(R.string.song_share_bg_youtube_picker_subtitle),
        ) { videoId, title ->
            val ok = loadPickedYouTubeVideo(session, videoId, title)
            if (ok) {
                session.setVideo(SongBackground.Video(ShareVideoSource.YouTube, dim))
            } else {
                TopToaster.show(context.getString(R.string.song_share_bg_youtube_failed))
            }
            ok
        }
    }
    val setDim: (Float) -> Unit = { value ->
        dim = value
        val shown = session.background
        if (shown is SongBackground.Video) session.setVideo(shown.copy(dim = value))
    }
    val page = pageOf(session.background).let {
        if (it == BackgroundPage.Music && session.ambient) BackgroundPage.Ambient else it
    }
    val labels = pages.map {
        when (it) {
            BackgroundPage.Music -> shareLabel("Degradado", "Gradient")
            BackgroundPage.Ambient -> shareLabel("Ambiental", "Ambient")
            BackgroundPage.Picture -> shareLabel("Foto", "Photo")
            BackgroundPage.Colour -> "Color"
            BackgroundPage.LiquidCover -> shareLabel("Fluido", "Flow")
            BackgroundPage.AnimatedCover -> shareLabel("Portada animada", "Animated cover")
            BackgroundPage.MusicVideo -> shareLabel("Videoclip", "Music video")
            BackgroundPage.YouTubeVideo -> "YouTube"
            BackgroundPage.OwnVideo -> shareLabel("Mi vídeo", "My video")
        }
    }
    ShareOptions(labels, pages.indexOf(page)) { index ->
        when (val choice = pages[index]) {
            BackgroundPage.Music, BackgroundPage.Ambient -> {
                session.ambient = choice == BackgroundPage.Ambient
                session.setStill(ShareBackground.FromMusic)
            }
            BackgroundPage.Picture -> picture?.let(session::setStill) ?: pickPicture()
            BackgroundPage.Colour -> session.setStill(ShareBackground.Solid(colour))
            BackgroundPage.LiquidCover -> session.setVideo(SongBackground.Video(ShareVideoSource.LiquidCover, dim))
            BackgroundPage.AnimatedCover -> session.setVideo(SongBackground.Video(ShareVideoSource.AnimatedCover, dim))
            BackgroundPage.MusicVideo -> session.setVideo(SongBackground.Video(ShareVideoSource.MusicVideo, dim))
            BackgroundPage.OwnVideo -> session.lastOwnVideo?.let { session.setVideo(SongBackground.Video(it, dim)) } ?: pickVideo()
            BackgroundPage.YouTubeVideo -> if (session.pickedYouTubeVideo is Fetched.Found) {
                session.setVideo(SongBackground.Video(ShareVideoSource.YouTube, dim))
            } else pickYouTubeVideo()
        }
    }
    if (page == BackgroundPage.Music || page == BackgroundPage.Ambient) return
    Column(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        when (page) {
            BackgroundPage.OwnVideo -> if (session.lastOwnVideo == null) {
                ShareHint(stringResource(R.string.song_share_bg_own_video_hint))
            } else {
                DimCard(dim, setDim) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                        TextAction(stringResource(R.string.song_share_bg_which_part)) { popup.showVideoPart(session) }
                        TextAction(stringResource(R.string.song_share_bg_change_video), onClick = pickVideo)
                    }
                }
            }
            BackgroundPage.YouTubeVideo -> if (session.pickedYouTubeVideo !is Fetched.Found) {
                ShareHint(stringResource(R.string.song_share_bg_youtube_video_hint))
            } else {
                session.pickedYouTubeTitle?.takeIf { it.isNotBlank() }?.let { pickedTitle ->
                    ShareHint(pickedTitle)
                    Spacer(Modifier.height(12.dp))
                }
                DimCard(dim, setDim) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                        TextAction(stringResource(R.string.song_share_bg_change_video), onClick = pickYouTubeVideo)
                    }
                }
            }
            BackgroundPage.LiquidCover, BackgroundPage.MusicVideo, BackgroundPage.AnimatedCover -> DimCard(dim, setDim) {}
            BackgroundPage.Music, BackgroundPage.Ambient -> Unit
            BackgroundPage.Picture -> {
                val chosen = picture
                if (chosen == null) {
                    ShareHint(stringResource(R.string.song_share_bg_picture_hint))
                } else {
                    PictureBackgroundControls(
                        picture = chosen,
                        onChange = { next ->
                            picture = next
                            session.setStill(next)
                        },
                        onPickAnother = pickPicture,
                    )
                }
            }
            BackgroundPage.Colour -> ColourBackgroundControls(colour, session.palette) { picked ->
                colour = picked
                session.setStill(ShareBackground.Solid(picked))
            }
        }
    }
}

@Composable
private fun DimCard(dim: Float, onDim: (Float) -> Unit, extra: @Composable () -> Unit) {
    LabCard(padding = 10.dp) {
        LabSlider(
            label = stringResource(R.string.song_share_bg_brightness),
            valueText = "${(dim * 100).roundToInt()}%",
            value = dim,
            onValueChange = onDim,
            valueRange = 0.2f..1f,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
        )
        extra()
    }
}

@Composable
private fun TextAction(text: String, onClick: () -> Unit) {
    Text(
        text,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        color = OpusForeground,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
    )
}

internal suspend fun videoDurationMs(context: Context, uri: Uri): Long = withContext(Dispatchers.IO) {
    runCatching {
        MediaMetadataRetriever().run {
            try {
                setDataSource(context, uri)
                extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            } finally {
                release()
            }
        }
    }.getOrDefault(0L)
}
