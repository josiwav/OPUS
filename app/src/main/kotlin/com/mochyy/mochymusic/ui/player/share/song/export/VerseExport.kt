// Adapted from BitChord LyricsShareVideo.kt (7709344) using OPUS's existing Media3 pipeline.
package com.mochyy.mochymusic.ui.player.share.song.export

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import com.mochyy.mochymusic.ui.player.canvasMimeType
import com.mochyy.mochymusic.ui.player.share.song.clippedItem
import com.mochyy.mochymusic.ui.player.share.verse.LyricsCardPainter
import com.mochyy.mochymusic.ui.player.share.verse.ShareTimeline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// The preview pauses while exporting. Only the GL thread mutates the painter and its scratch bitmap.
internal suspend fun exportVerses(
    context: Context,
    painter: LyricsCardPainter,
    video: Boolean,
    timeline: ShareTimeline?,
    localAudio: Uri?,
    clip: String?,
    job: ShareExportJob,
): ShareFile {
    val file = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "song_share/verses").apply { mkdirs() }
        dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 86_400_000L }?.forEach { it.delete() }
        File(dir, "OPUS-${System.currentTimeMillis()}." + if (video) "mp4" else "png")
    }
    try {
        if (!video) {
            withContext(Dispatchers.IO) {
                file.outputStream().use { check(painter.render(null).compress(Bitmap.CompressFormat.PNG, 100, it)) }
            }
            return ShareFile(file, "image/png")
        }
        val duration = timeline?.durationMs ?: 10_000L
        val fps = ShareEncoders.frameRateFor(ShareQuality.FullHd)
        val width = painter.width
        val height = painter.height
        val frame = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val overlay = ForegroundEffect { timeUs ->
            FrameImage(painter.render(timeline?.trackMsAt(timeUs), frame), width, height)
        }
        val carrierUri = withContext(Dispatchers.IO) { Uri.fromFile(carrierImage(context)) }
        val still = MediaItem.Builder().setUri(carrierUri).setImageDurationMs(duration).build()
        val fit = Presentation.createForWidthAndHeight(width, height, Presentation.LAYOUT_STRETCH_TO_FIT)
        val carrier = EditedMediaItem.Builder(still).setFrameRate(fps)
            .setEffects(Effects(emptyList(), if (clip == null) listOf(fit, overlay) else listOf(fit))).build()
        val tracks = mutableListOf(EditedMediaItemSequence.Builder(carrier).build())
        if (clip != null) {
            val bg = MediaItem.Builder().setUri(clip).setMimeType(canvasMimeType(clip)).build()
            // BitChord LyricsShareVideo.clipEffects, before the lyric layer.
            fun fit(w: Int, h: Int) = Presentation.createForWidthAndHeight(w, h, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)
            val moving = EditedMediaItem.Builder(bg).setRemoveAudio(true)
                .setEffects(Effects(emptyList(), listOf(
                    fit((width / 4) and 1.inv(), (height / 4) and 1.inv()),
                    androidx.media3.effect.GaussianBlur(12f),
                    fit(width, height),
                    androidx.media3.effect.RgbAdjustment.Builder()
                        .setRedScale(0.6f).setGreenScale(0.6f).setBlueScale(0.6f).build(),
                ))).build()
            tracks.add(EditedMediaItemSequence.Builder(moving).setIsLooping(true).build())
        }
        if (timeline != null && localAudio != null) {
            require(localAudio.scheme == "file" || localAudio.scheme == "content")
            val audio = timeline.segments.map { (from, to) ->
                EditedMediaItem.Builder(clippedItem(MediaItem.Builder().setUri(localAudio), from, to - from))
                    .setRemoveVideo(true).build()
            }
            tracks.add(EditedMediaItemSequence.Builder(*audio.toTypedArray()).build())
        }
        val composition = Composition.Builder(tracks).apply {
            if (clip != null) {
                setVideoCompositorSettings(CarrierUnderVideo(androidx.media3.common.util.Size(width, height)))
                setEffects(Effects(emptyList(), listOf(overlay)))
            }
        }.build()
        withContext(Dispatchers.Main.immediate) {
            runTransformer(context, composition, file, webSources(context, emptyMap()), ShareQuality.FullHd, fps, job, true)
        }
        return ShareFile(file, "video/mp4")
    } catch (failure: Throwable) {
        file.delete()
        throw failure
    }
}
