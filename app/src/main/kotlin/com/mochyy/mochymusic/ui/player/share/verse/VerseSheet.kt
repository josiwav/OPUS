// OPUS host for BitChord's lyric card and timed video. See NOTICE.
package com.mochyy.mochymusic.ui.player.share.verse

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.models.MediaMetadata
import com.mochyy.mochymusic.ui.player.CanvasArtworkPlayer
import com.mochyy.mochymusic.ui.player.findCanvasCached
import com.mochyy.mochymusic.ui.player.share.song.export.*
import com.mochyy.mochymusic.utils.rememberPreference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val logoKey = booleanPreferencesKey("verseShareLogo")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VerseSheet(
    song: MediaMetadata,
    request: LyricsShareRequest,
    onDismiss: () -> Unit,
    onEditor: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val timeline = remember(request) { shareTimeline(request.lines) }
    var story by remember { mutableStateOf(true) }
    var logo by rememberPreference(logoKey, defaultValue = true)
    var wantVideo by remember { mutableStateOf(timeline != null) }
    var canvas by remember { mutableStateOf<String?>(null) }
    var useCanvas by remember { mutableStateOf(false) }
    val local = remember(song.localUri) {
        song.localUri?.let(Uri::parse)?.takeIf { it.scheme == "content" || it.scheme == "file" }
    }
    var sound by remember { mutableStateOf(local != null) }
    val clip = canvas.takeIf { wantVideo && (useCanvas || timeline == null) }
    val video = wantVideo && (timeline != null || clip != null)
    val audio = local.takeIf { sound && video && timeline != null }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var exported by remember(request, story, logo, video, clip, audio) { mutableStateOf<ShareFile?>(null) }
    var painter by remember(request, story, logo, clip) { mutableStateOf<LyricsCardPainter?>(null) }
    var pending by remember { mutableStateOf<ShareFile?>(null) }

    LaunchedEffect(song.id) {
        // An unavailable cover must never block the gradient and PNG options.
        try {
            canvas = findCanvasCached(context, song.id, song.title, request.song.artist,
                song.duration.takeIf { it > 0 })?.preferredAnimationUrl?.takeIf { it.isNotBlank() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            canvas = null
        }
    }
    LaunchedEffect(request, story, logo, clip) {
        failed = false
        try {
            painter = lyricsCardPainter(context, request, story, logo, transparent = clip != null)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        }
    }

    fun notifyResult(ok: Boolean) {
        Toast.makeText(context, if (ok) R.string.saved else R.string.verse_error, Toast.LENGTH_LONG).show()
    }
    val document = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val target = result.data?.data
        val source = pending
        pending = null
        if (target != null && source != null && result.resultCode == android.app.Activity.RESULT_OK) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(target)?.use { out ->
                            source.file.inputStream().use { it.copyTo(out) }
                        } != null
                    }.getOrDefault(false)
                }
                notifyResult(ok)
            }
        }
    }

    fun send(save: Boolean) {
        val ready = painter ?: return
        if (busy) return
        busy = true
        scope.launch {
            try {
                val output = exported?.takeIf { it.file.isFile } ?: exportVerses(
                    context, ready, video, timeline, audio, clip, ShareExportJob()
                ).also { exported = it }
                if (!save) {
                    val uri = uriOf(context, output.file)
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = output.mimeType
                        putExtra(Intent.EXTRA_STREAM, uri)
                        clipData = ClipData.newRawUri("OPUS", uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(send, context.getString(R.string.share_lyrics)))
                } else if (Build.VERSION.SDK_INT >= 29) {
                    notifyResult(saveToGallery(context, output))
                } else {
                    pending = output
                    document.launch(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = output.mimeType
                        putExtra(Intent.EXTRA_TITLE, output.file.name)
                    })
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                notifyResult(false)
            } finally {
                busy = false
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.share_lyrics), style = MaterialTheme.typography.titleLarge)
            if (timeline != null || canvas != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(video, { wantVideo = true }, { Text(stringResource(R.string.verse_video)) }, enabled = !busy)
                    FilterChip(!video, { wantVideo = false }, { Text(stringResource(R.string.verse_image)) }, enabled = !busy)
                }
            }
            val ready = painter
            when {
                failed -> Text(stringResource(R.string.verse_render_error))
                ready == null || busy -> Box(Modifier.height(260.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                else -> VersePreview(ready, timeline.takeIf { video }, clip)
            }
            if (video && canvas != null && timeline != null) {
                Option(R.string.verse_canvas, useCanvas, !busy) { useCanvas = it }
            }
            Option(R.string.verse_story, story, !busy) { story = it }
            Option(R.string.verse_logo, logo, !busy) { logo = it }
            if (video) {
                if (local != null && timeline != null) {
                    Option(R.string.verse_sound, sound, !busy) { sound = it }
                } else {
                    Text(stringResource(R.string.verse_silent), style = MaterialTheme.typography.bodySmall)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { send(true) }, enabled = !busy && ready != null) {
                    Text(stringResource(R.string.save))
                }
                Button(onClick = { send(false) }, enabled = !busy && ready != null) {
                    Text(stringResource(R.string.share))
                }
            }
            TextButton(onClick = onEditor, enabled = !busy) { Text(stringResource(R.string.verse_editor)) }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun Option(label: Int, checked: Boolean, enabled: Boolean, change: (Boolean) -> Unit) {
    val name = stringResource(label)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(name, modifier = Modifier.weight(1f))
        Switch(checked, change, enabled = enabled, modifier = Modifier.semantics { contentDescription = name })
    }
}

@Composable
private fun VersePreview(painter: LyricsCardPainter, timeline: ShareTimeline?, clip: String?) {
    val time = remember(painter, timeline) { mutableStateOf<Long?>(null) }
    LaunchedEffect(painter, timeline) {
        if (timeline == null) return@LaunchedEffect
        val start = android.os.SystemClock.elapsedRealtime()
        while (isActive) {
            val elapsed = (android.os.SystemClock.elapsedRealtime() - start) % (timeline.durationMs + 1200)
            time.value = if (elapsed < timeline.durationMs) timeline.trackMsAt(elapsed * 1000) else null
            delay(33)
        }
    }
    val label = stringResource(R.string.share_lyrics)
    Box(Modifier.heightIn(max = 312.dp).widthIn(max = 360.dp).aspectRatio(painter.width.toFloat() / painter.height)
        .clip(RoundedCornerShape(14.dp)).background(Color.Black)) {
        if (clip != null) {
            CanvasArtworkPlayer(clip, null, true, Modifier.matchParentSize())
        }
        Canvas(Modifier.matchParentSize().semantics { contentDescription = label }) {
            val native = drawContext.canvas.nativeCanvas
            val save = native.save()
            try {
                native.scale(size.width / painter.width, size.height / painter.height)
                painter.drawOn(native, time.value)
            } finally {
                native.restoreToCount(save)
            }
        }
    }
}
