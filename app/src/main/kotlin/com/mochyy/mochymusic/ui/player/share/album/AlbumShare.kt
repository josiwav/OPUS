package com.mochyy.mochymusic.ui.player.share.album

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import com.mochyy.mochymusic.ui.player.share.verse.ShareAction
import com.mochyy.mochymusic.ui.player.share.song.export.linkIntent
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.mochyy.mochymusic.LocalDatabase
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.db.MusicDatabase
import com.mochyy.mochymusic.ui.player.share.*
import com.mochyy.mochymusic.ui.player.share.song.export.ShareFile
import com.mochyy.mochymusic.ui.player.share.song.export.saveToGallery
import com.mochyy.mochymusic.ui.player.share.song.export.uriOf
import com.mochyy.mochymusic.ui.theme.*
import com.mochyy.mochymusic.ui.utils.resize
import com.music.innertube.YouTube
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.io.File

internal data class AlbumTarget(
    val id: String, val title: String, val artwork: String?, val link: String?, val online: Boolean,
    val artist: String? = null, val year: Int? = null, val description: String? = null,
)

internal object AlbumShare {
    var target by mutableStateOf<AlbumTarget?>(null)
        private set

    fun open(item: com.music.innertube.models.AlbumItem) {
        target = AlbumTarget(item.id, item.title, item.thumbnail, item.shareLink.takeIf { item.playlistId.isNotBlank() },
            true, item.artists?.firstOrNull()?.name, item.year, item.description)
    }

    fun open(id: String, title: String, artwork: String?, playlist: String?, online: Boolean) {
        val link = playlist?.takeIf { online && it.isNotBlank() }?.let { "https://music.youtube.com/playlist?list=$it" }
        target = AlbumTarget(id, title, artwork, link, online)
    }

    fun close() { target = null }
}

internal fun creditedField(description: String?, names: Set<String>): String? =
    description?.lineSequence()?.firstNotNullOfOrNull { line ->
        if (line.substringBefore(':').trim().lowercase() in names)
            line.substringAfter(':', "").trim().takeIf { it.isNotEmpty() }
        else null
    }

internal fun trackDuration(seconds: List<Int?>): Long? =
    seconds.takeIf { it.isNotEmpty() && it.all { value -> value != null && value > 0 } }
        ?.sumOf { requireNotNull(it).toLong() }

private suspend fun AlbumTarget.read(database: MusicDatabase): Pair<AlbumPrint, String?> {
    val local = database.albumWithSongs(id).first()
    val album = local?.album
    val songs = local?.songs.orEmpty()
    val remote = if (online && songs.isEmpty()) YouTube.album(id).getOrNull() else null
    val info = album?.description ?: description ?: remote?.description ?: remote?.album?.description
    val order = database.albumArtistMaps(id).associate { it.artistId to it.order }
    val primary = local?.artists?.minByOrNull { order[it.id] ?: Int.MAX_VALUE }?.name
        ?: artist ?: remote?.album?.artists?.firstOrNull()?.name
    val tracks = if (songs.isNotEmpty()) songs.map { it.title } else remote?.songs.orEmpty().map { it.title }
    val seconds = album?.duration?.takeIf { it > 0 }?.toLong() ?: when {
        songs.isNotEmpty() && songs.size >= (album?.songCount ?: 0) -> trackDuration(songs.map { it.song.duration })
        else -> trackDuration(remote?.songs.orEmpty().map { it.duration })
    }
    val print = AlbumPrint(
        title = title, artist = primary.orEmpty(), tracks = tracks,
        year = (album?.year ?: year ?: remote?.album?.year)?.takeIf { it > 0 }, seconds = seconds,
        date = creditedField(info, setOf("release date", "released", "fecha de lanzamiento", "fecha de publicación")),
        label = creditedField(info, setOf("label", "record label", "sello", "sello discográfico")),
    )
    return print to (artwork?.takeIf { it.isNotBlank() } ?: album?.thumbnailUrl ?: remote?.album?.thumbnail
        ?: songs.firstNotNullOfOrNull { it.thumbnailUrl })
}

private suspend fun Context.albumArt(url: String?): Bitmap? {
    if (url.isNullOrBlank()) return null
    for (source in listOf(url.resize(1800, 1800), url).distinct()) {
        val request = ImageRequest.Builder(this).data(source).size(2048).allowHardware(false).build()
        imageLoader.execute(request).image?.toBitmap()?.let { return it }
    }
    return null
}

@Composable
internal fun AlbumShareHost() {
    val target = AlbumShare.target ?: return
    val database = LocalDatabase.current
    val context = LocalContext.current
    var album by remember(target) { mutableStateOf<AlbumPrint?>(null) }
    var cover by remember(target) { mutableStateOf<Bitmap?>(null) }
    var loading by remember(target) { mutableStateOf(true) }
    LaunchedEffect(target) {
        try {
            val (data, url) = withContext(Dispatchers.IO) { target.read(database) }
            album = data
            cover = context.albumArt(url)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            cover = null
        } finally { loading = false }
    }
    Dialog(onDismissRequest = AlbumShare::close, properties = DialogProperties(
        usePlatformDefaultWidth = false, decorFitsSystemWindows = false,
    )) {
        CompositionLocalProvider(LocalArtworkForeground provides null) {
            AlbumEditor(target, album, cover, loading, AlbumShare::close)
        }
    }
}

internal fun writeAlbumPng(context: Context, bitmap: Bitmap): ShareFile {
    val dir = File(context.cacheDir, "song_share/albums").apply { mkdirs() }
    dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 86_400_000L }?.forEach { it.delete() }
    val file = File.createTempFile("OPUS-", ".png", dir)
    file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
    return ShareFile(file, "image/png")
}

@Composable
internal fun AlbumEditor(
    target: AlbumTarget, album: AlbumPrint?, cover: Bitmap?, loading: Boolean, close: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var style by remember { mutableStateOf(AlbumStyle.Cover) }
    var fill by remember { mutableStateOf(ShareFill.Blur) }
    var dark by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember(style, fill, dark) { mutableStateOf(false) }
    var preview by remember(album, cover, style, fill, dark) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(album, cover, style, fill, dark) {
        if (cover != null && album != null) {
            try {
                preview = withContext(Dispatchers.Default) { albumImage(album, cover, style, fill, dark) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) { error = true }
        }
    }
    fun result(ok: Boolean) {
        Toast.makeText(context, if (ok) R.string.saved else R.string.verse_error, Toast.LENGTH_SHORT).show()
    }
    val document = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        val picture = preview
        if (uri == null || picture == null) busy = false
        else scope.launch {
            try {
                val saved = withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
                result(saved == true)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) { result(false) } finally { busy = false }
        }
    }
    fun send(save: Boolean, link: String? = null) {
        val picture = preview ?: return
        if (busy) return
        busy = true
        scope.launch {
            var waiting = false
            try {
                if (save && Build.VERSION.SDK_INT < 29) {
                    document.launch("OPUS-${System.currentTimeMillis()}.png")
                    waiting = true
                } else {
                    val file = withContext(Dispatchers.IO) { writeAlbumPng(context, picture) }
                    if (save) result(saveToGallery(context, file))
                    else {
                        val uri = uriOf(context, file.file)
                        val intent = if (link != null) linkIntent(link, uri) else Intent(Intent.ACTION_SEND).apply {
                            type = file.mimeType
                            putExtra(Intent.EXTRA_STREAM, uri)
                            clipData = ClipData.newRawUri("OPUS", uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, target.title))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) { result(false) } finally { if (!waiting) busy = false }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(OpusBackground).safeDrawingPadding(),
        contentAlignment = Alignment.Center) {
        val height = (maxHeight * .36f).coerceIn(210.dp, 540.dp)
        Column(Modifier.widthIn(max = 550.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(shareLabel("Compartir álbum", "Share album"), style = MaterialTheme.typography.headlineSmall, fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold, color = OpusForeground)
                    Text(target.title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = OpusSecondaryForeground)
                }
                TextButton(onClick = close) { Text(stringResource(R.string.cancel)) }
            }
            Box(Modifier.fillMaxWidth().height(height).background(OpusPanel, RoundedCornerShape(24.dp))
                .shareSwipe(!busy) { step ->
                    style = AlbumStyle.entries[(style.ordinal + step).coerceIn(0, AlbumStyle.entries.lastIndex)]
                }.padding(12.dp), contentAlignment = Alignment.Center) {
                val image = preview
                when {
                    error -> Text(stringResource(R.string.couldnt_draw_picture), color = OpusForeground)
                    !loading && cover == null -> Text(shareLabel("Portada no disponible", "Cover unavailable"), color = OpusForeground)
                    image != null -> Image(image.asImageBitmap(), target.title, Modifier.fillMaxSize())
                    else -> CircularProgressIndicator()
                }
            }
            ShareGroup {
                ShareOptions(listOf(shareLabel("Portada", "Cover"), shareLabel("Póster I", "Poster I"),
                    shareLabel("Póster II", "Poster II"), shareLabel("Vinilo", "Vinyl")), style.ordinal, !busy, shareLabel("Diseño", "Design")) {
                    style = AlbumStyle.entries[it]
                }
                when (style) {
                    AlbumStyle.Cover -> Unit
                    AlbumStyle.Vinyl -> ShareOptions(listOf(shareLabel("Degradado", "Gradient"),
                        shareLabel("Ambiental", "Ambient"), shareLabel("Sólido", "Solid")), fill.ordinal, !busy, shareLabel("Fondo", "Background")) {
                        fill = ShareFill.entries[it]
                    }
                    else -> {
                        ShareOptions(listOf(shareLabel("Papel claro", "Light paper"), shareLabel("Papel oscuro", "Dark paper")),
                            if (dark) 1 else 0, !busy) { dark = it == 1 }
                        if (!loading && album?.tracks.isNullOrEmpty()) Text(
                            shareLabel("Lista de pistas no disponible", "Track list unavailable"), color = OpusSecondaryForeground)
                    }
                }
            }
            LinkActions(target.link, !busy, preview != null) { link, withImage ->
                if (withImage) send(false, link)
                else try {
                    context.startActivity(Intent.createChooser(linkIntent(link), target.title))
                } catch (_: RuntimeException) { result(false) }
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            ShareActions { action ->
                ShareAction(shareLabel("Guardar", stringResource(R.string.save)), Icons.Rounded.Download,
                    accent = false, enabled = !busy && preview != null, plainFill = OpusPanel,
                    modifier = action) { send(true) }
                ShareButton(action, !busy && preview != null) { send(false) }
            }
        }
    }
}
