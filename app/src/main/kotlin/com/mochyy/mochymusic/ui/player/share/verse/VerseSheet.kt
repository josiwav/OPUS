// Adapted from TeamBitChord/BitChord 7709344, GPL-3.0. See NOTICE.
package com.mochyy.mochymusic.ui.player.share.verse
import com.mochyy.mochymusic.ui.component.ReadableAccent
import com.mochyy.mochymusic.ui.player.share.ShareActions
import com.mochyy.mochymusic.ui.player.share.ShareGroup
import com.mochyy.mochymusic.ui.player.share.ShareOptions
import com.mochyy.mochymusic.ui.player.share.ShareFill
import com.mochyy.mochymusic.ui.player.share.shareLabel
import com.mochyy.mochymusic.ui.theme.*
import androidx.compose.runtime.CompositionLocalProvider
import com.mochyy.mochymusic.ui.component.AppSwitch
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.models.MediaMetadata
import com.mochyy.mochymusic.ui.player.share.song.export.*
import com.mochyy.mochymusic.utils.rememberPreference
import android.content.ClipData
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.datastore.preferences.core.booleanPreferencesKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.delay


import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The picked lines, drawn, with the two things you can do to the picture.
 *
 * Built on [PlayerDrawer] rather than on a `ModalBottomSheet` for the same reason
 * as every other sheet in this package: it is inside the player, which is itself
 * already a modal sheet, and nesting the two leaves the inner one with nothing
 * to be modal over. It also means this drawer gets the player's own frosted
 * material, the drag-to-dismiss gesture and the scrim fade for free.
 *
 * The render happens on a background dispatcher and the preview is a plain
 * `Image` of the result — no second layout pass, no offscreen Compose, and the
 * identical pixels that the Save and Share buttons then write to disk.
 */
@Composable
internal fun VerseSheet(
    song: MediaMetadata,
    hazeState: HazeState,
    request: LyricsShareRequest,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current

    // The 9:16 story is what these are mostly made for, so it is where the
    // sheet opens; the card cut to its lines is one tap away.
    var story by remember(request) { mutableStateOf(true) }
    // Remembered across shares: someone who takes the mark off wants it off.
    var showLogo by rememberPreference(logoKey, true)

    var fill by remember(request) { mutableStateOf(ShareFill.Blur) }
    var style by remember(request) { mutableStateOf(VerseStyle.Original) }
    var solidCard by remember(request) { mutableStateOf(false) }
    val solid = style != VerseStyle.Original && solidCard
    val timeline = remember(request) { shareTimeline(request.lines) }
    var isVideo by remember(request) { mutableStateOf(timeline != null) }
    // Saving runs from the tap until the file is in the gallery: the export,
    // then the copy. "Saved!" only once both are done.
    var saving by remember(request) { mutableStateOf(false) }

    // The card laid out once and drawable at any moment of the song: the
    // preview runs it on the song's own clock, so what is shared is what was
    // seen. [image] is the still card, for the frame's shape and for a PNG.
    var image by remember(request, story, showLogo, fill, style, solid, isVideo) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(request, story, showLogo, fill, style, solid, isVideo) { mutableStateOf(false) }
    var saved by remember(request, story, showLogo, fill, style, solid, isVideo) { mutableStateOf(false) }
    var painter by remember(request, story, showLogo, fill, style, solid, isVideo) { mutableStateOf<LyricsCardPainter?>(null) }
    // Decode once per selection. Preview and encoder use the same cover but separate mutable paints.
    val cover = remember(request) {
        scope.async(start = kotlinx.coroutines.CoroutineStart.LAZY) {
            try {
                request.song.thumbnailUrl?.let { loadVerseCover(context, it) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
    }
    suspend fun newPainter(): LyricsCardPainter {
        val art = cover.await()
        return withContext(Dispatchers.Default) { composeVerses(context, request, art, story, showLogo, fill, style, solid) }
    }
    LaunchedEffect(request, story, showLogo, fill, style, solid, isVideo) {
        runCatching {
            val paint = newPainter()
            image = withContext(Dispatchers.Default) { paint.render(null) }
            painter = paint
        }.onFailure {
            if (it is CancellationException) throw it
            failed = true
        }
    }

    // One export per look, reused by Save and Share alike.
    var exporting by remember(request) { mutableStateOf(false) }
    var exportProgress by remember(request) { mutableStateOf<Int?>(null) }
    val audio = song.localUri?.let(Uri::parse)?.takeIf { it.scheme == "content" || it.scheme == "file" }
    var exported by remember(request, story, showLogo, fill, style, solid, isVideo) { mutableStateOf<ShareFile?>(null) }
    var pending by remember { mutableStateOf<ShareFile?>(null) }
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
                saved = ok
                notifyResult(ok)
            }
        }
    }

    fun send(save: Boolean) {
        if (image == null || saving || exporting) return
        saving = save
        exporting = true
        failed = false
        val job = ShareExportJob()
        val progress = scope.launch {
            while (true) {
                exportProgress = (100 * job.progress).toInt().coerceIn(0, 100)
                delay(100)
            }
        }
        scope.launch {
            try {
                val output = exported?.takeIf { it.file.isFile } ?: run {
                    // The preview owns its own bitmap and painter while the encoder draws.
                    val ready = newPainter()
                    exportVerses(context, ready, isVideo, timeline, audio, null, job)
                }.also { exported = it }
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
                    saved = saveToGallery(context, output)
                    if (!saved) notifyResult(false)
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
                failed = true
                notifyResult(false)
            } finally {
                job.cancelled = true
                progress.cancel()
                exportProgress = null
                exporting = false
                saving = false
            }
        }
    }


    androidx.activity.compose.BackHandler(onBack = onDismiss)
    CompositionLocalProvider(LocalArtworkForeground provides null) {
        PlayerDrawer(
            hazeState = hazeState,
            title = shareLabel("Compartir la letra", "Share lyrics"),
            onDismiss = onDismiss,
            modifier = modifier,
            titleGap = 2.dp,
            // Tall enough that Save and Share are on screen without a scroll.
            maxHeight = (LocalConfiguration.current.screenHeightDp * DRAWER_SCREEN_SHARE).dp,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ShareOptions(
                    listOf(shareLabel("Vídeo", "Video"), shareLabel("Imagen", "Image")),
                    if (isVideo) 0 else 1, !exporting,
                ) { isVideo = it == 0 }

                val bitmap = image
                // The card is only as tall as its lines, so the frame follows it:
                // a strip comes out wide, a full verse narrow. Sized off the
                // screen's height so the whole drawer, actions and all, fits.
                val ratio = bitmap?.let { it.width.toFloat() / it.height } ?: (9f / 16f)
                val previewH = (LocalConfiguration.current.screenHeightDp * PREVIEW_SCREEN_SHARE).dp
                val preview = Modifier
                    .fillMaxWidth(0.92f)
                    .wrapContentWidth()
                    .heightIn(max = previewH)
                    .aspectRatio(ratio, matchHeightConstraintsFirst = true)
                    .clip(RoundedCornerShape(18.dp))
                if (bitmap == null && failed) {
                    Text(stringResource(R.string.verse_render_error), color = MaterialTheme.colorScheme.error)
                } else if (bitmap == null) {
                    Box(
                        modifier = preview
                            .background(OpusPanel),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 2.5.dp,
                            color = ReadableAccent,
                        )
                    }
                } else {
                    Box(modifier = preview, contentAlignment = Alignment.Center) {
                        CardPreview(painter, bitmap, timeline.takeIf { isVideo }, Modifier.matchParentSize())
                        if (exporting) ExportSpinner(exportProgress)
                    }
                }

                ShareGroup {
                    ShareOptions(
                        listOf("Original", shareLabel("Horizontal", "Wide"), shareLabel("Grande", "Bold")),
                        style.ordinal, !exporting, shareLabel("Tarjeta", "Card"),
                    ) { style = VerseStyle.entries[it] }
                    if (style != VerseStyle.Original) {
                        ShareOptions(listOf(shareLabel("Transparente", "Transparent"), shareLabel("Sólido", "Solid")),
                            if (solidCard) 1 else 0, !exporting, shareLabel("Acabado de la tarjeta", "Card finish")) {
                            solidCard = it == 1
                        }
                    }
                    if (story || !solid) ShareOptions(
                        listOf(shareLabel("Degradado", "Gradient"), shareLabel("Ambiental", "Ambient"),
                            shareLabel("Sólido", "Solid")),
                        fill.ordinal, !exporting, shareLabel("Fondo", "Background"),
                    ) { fill = ShareFill.entries[it] }
                }

                // Opens as a story; this switches between the two shapes.
                ShareAction(
                    label = stringResource(if (story) R.string.lyrics_share_story_revert else R.string.lyrics_share_story),
                    icon = if (story) Icons.Rounded.Image else ImageVector.vectorResource(R.drawable.bc_story),
                    accent = false,
                    enabled = image != null && !exporting,
                    plainFill = OpusPanel,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        story = !story
                    },
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(OpusPanel)
                        .toggleable(
                            value = showLogo,
                            enabled = !exporting,
                            role = Role.Switch,
                            onValueChange = {
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                showLogo = it
                            },
                        )
                        .padding(start = 18.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.lyrics_share_show_logo),
                        style = MaterialTheme.typography.bodyLarge,
                        color = OpusForeground,
                        modifier = Modifier.weight(1f),
                    )
                    // The row is the toggle; the switch only shows its state.
                    AppSwitch(checked = showLogo, onCheckedChange = null, enabled = !exporting)
                }

                if (isVideo && (audio == null || timeline == null)) {
                    Text(stringResource(R.string.verse_silent), color = OpusSecondaryForeground,
                        style = MaterialTheme.typography.bodySmall)
                }
                if (failed && bitmap != null) {
                    Text(
                        text = stringResource(R.string.couldnt_draw_picture),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }

                ShareActions { action ->
                    ShareAction(
                        label = shareLabel("Guardar", stringResource(R.string.save)),
                        icon = Icons.Rounded.Download,
                        accent = false,
                        enabled = image != null && !exporting && !saving,
                        plainFill = OpusPanel,
                        modifier = action,
                        // Once the file is in the gallery the button says so
                        // itself — a check and "Saved!" — so the line under the
                        // card does not have to. Until then it says it's working.
                        saved = saved,
                        savedLabel = stringResource(R.string.saved_bang),
                        busy = saving,
                        busyLabel = if (exportProgress != null && exportProgress!! > 0) {
                            stringResource(R.string.save)
                        } else {
                            stringResource(R.string.lyrics_share_saving)
                        },
                        progress = if (saving) exportProgress else null,
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            send(true)
                        },
                    )
                    ShareAction(
                        label = stringResource(R.string.share),
                        icon = Icons.Rounded.IosShare,
                        accent = true,
                        enabled = image != null && !exporting && !saving,
                        modifier = action,
                        busy = exporting && !saving,
                        busyLabel = if (exportProgress != null && exportProgress!! > 0) {
                            stringResource(R.string.share)
                        } else {
                            stringResource(R.string.lyrics_share_saving)
                        },
                        progress = if (exporting && !saving) exportProgress else null,
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            send(false)
                        },
                    )
                }
            }
        }
    }
}

private val logoKey = booleanPreferencesKey("verseShareLogo")

/** Over the preview while the video is being made. */
@Composable
private fun ExportSpinner(progress: Int? = null) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        if (progress != null && progress > 0) {
            CircularProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.size(36.dp),
                strokeWidth = 3.dp,
                color = Color.White,
            )
            Text(
                text = "$progress%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        } else {
            CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                strokeWidth = 2.5.dp,
                color = Color.White.copy(alpha = 0.85f),
            )
        }
    }
}

/**
 * The card as the video will play it: [painter] drawn every frame at the
 * moment of the song the loop has reached — the syllable sweep, the lifts and
 * the held words, as in the player. The still [card] when there's no vocal to
 * follow, or until the painter is ready.
 */
@Composable
private fun CardPreview(
    painter: LyricsCardPainter?,
    card: Bitmap,
    timeline: ShareTimeline?,
    modifier: Modifier,
) {
    val description = stringResource(R.string.your_lyrics_card)
    if (painter == null || timeline == null) {
        Image(bitmap = card.asImageBitmap(), contentDescription = description, modifier = modifier)
        return
    }
    var elapsedNanos by remember(painter, timeline) { mutableLongStateOf(0L) }
    LaunchedEffect(painter, timeline) {
        val start = withFrameNanos { it }
        val lengthNanos = ((timeline.durationMs + PREVIEW_REST_MS).coerceAtLeast(1L)) * 1_000_000L
        while (true) withFrameNanos { elapsedNanos = (it - start) % lengthNanos }
    }
    val previewBitmap = remember(painter) {
        Bitmap.createBitmap(painter.width, painter.height, Bitmap.Config.ARGB_8888)
    }
    Canvas(modifier.semantics { contentDescription = description }) {
        val elapsedUs = elapsedNanos / 1000L
        val at = timeline.trackMsAt(elapsedUs)
        painter.render(at, previewBitmap)
        drawImage(
            image = previewBitmap.asImageBitmap(),
            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
            filterQuality = FilterQuality.Low,
        )
    }
}

/** How much of the screen the drawer may take: enough for every control. */
private const val DRAWER_SCREEN_SHARE = 0.92f

/** The preview's height, as a share of the screen's. */
private const val PREVIEW_SCREEN_SHARE = 0.3f

/** A beat on the finished verse before the preview loops back to the start. */
private const val PREVIEW_REST_MS = 1_200L
