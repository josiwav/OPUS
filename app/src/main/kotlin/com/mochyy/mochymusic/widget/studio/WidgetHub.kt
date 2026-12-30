package com.mochyy.mochymusic.widget.studio

import android.appwidget.AppWidgetManager
import android.content.*
import android.database.ContentObserver
import android.graphics.Bitmap
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.format.DateFormat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.media3.common.C
import androidx.media3.common.Player
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.db.entities.Song
import com.mochyy.mochymusic.extensions.metadata
import com.mochyy.mochymusic.playback.MusicService
import com.mochyy.mochymusic.widget.WidgetLyricTracker
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import timber.log.Timber
import java.util.Date
import kotlin.math.*

/** One subscription per process, regardless of how many sizes and faces are on the launcher. */
internal object WidgetHub {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var installed = emptyMap<Design, List<Int>>()
    private var galleries = 0
    private var observing = false
    @Volatile private var revision = 0
    private val updates = Channel<Update>(Channel.CONFLATED)
    val current = MutableStateFlow(Frame())
    var service: MusicService? = null
        private set
    private var request: (() -> Unit)? = null
    val active get() = galleries > 0 || installed.isNotEmpty()
    val lyrics get() = galleries > 0 || Design.W02 in installed

    private data class Update(val ctx: Context, val revision: Int, val ids: Map<Design,List<Int>>, val frame: Frame)
    // W02 is the only face with a wall clock. A time-tick broadcast can time out
    // while Android is starting OPUS, even when no clock is visible.
    private var minute: Job? = null
    private fun scheduleClock(app: Context) {
        if (!lyrics || service == null) {
            minute?.cancel()
            minute = null
        } else if (minute == null) {
            minute = scope.launch {
                while (isActive) {
                    delay(60_000L - System.currentTimeMillis() % 60_000L)
                    refresh(app)
                }
            }
        }
    }
    private val clock = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refresh(context)
    }
    private val volume = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(self: Boolean) {
            service?.let { if (Design.W08 in installed || galleries>0) refresh(it) }
        }
    }

    fun attach(s: MusicService, onUpdate: () -> Unit) {
        service = s
        request = onUpdate
        discover(s.applicationContext)
    }
    fun detach(s: MusicService) {
        if (service !== s) return
        service = null
        request = null
        refresh(s)
    }
    fun gallery(ctx: Context, on: Boolean) {
        galleries = (galleries + if (on) 1 else -1).coerceAtLeast(0)
        refresh(ctx)
    }
    private var discovery = 0
    fun discover(ctx: Context, done: () -> Unit = {}) {
        val generation = ++discovery
        scope.launch {
            try {
                val ids = withContext(Dispatchers.IO) {
                    val mgr = AppWidgetManager.getInstance(ctx)
                    providers.mapValues { (_, cl) -> mgr.getAppWidgetIds(ComponentName(ctx,cl)).toList() }
                        .filterValues { it.isNotEmpty() }
                }
                if (generation == discovery) {
                    installed = ids
                    revision++
                    refresh(ctx)
                }
            } catch (e: Exception) {
                Timber.w(e,"Widget discovery")
            } finally { done() }
        }
    }

    fun refresh(ctx: Context) {
        val app = ctx.applicationContext
        scheduleClock(app)
        if (observing != active) {
            observing = active
            if (observing) {
                ContextCompat.registerReceiver(app,clock,IntentFilter().apply {
                    addAction(Intent.ACTION_TIME_CHANGED)
                    addAction(Intent.ACTION_TIMEZONE_CHANGED)
                    addAction(Intent.ACTION_SCREEN_ON)
                    addAction(Intent.ACTION_LOCALE_CHANGED)
                },ContextCompat.RECEIVER_NOT_EXPORTED)
                app.contentResolver.registerContentObserver(Settings.System.CONTENT_URI,true,volume)
            } else {
                app.unregisterReceiver(clock)
                app.contentResolver.unregisterContentObserver(volume)
                current.value = Frame()
                updates.trySend(Update(app,++revision,emptyMap(),Frame()))
            }
        }
        if (!active) return
        request?.invoke() ?: emit(app, Frame())
    }

    private fun Player.track(i: Int): Track? {
        if (i !in 0 until mediaItemCount) return null
        val item = getMediaItemAt(i)
        val meta = item.metadata
        val raw = item.mediaMetadata
        return Track(item.mediaId,meta?.title ?: raw.title?.toString() ?: return null,
            meta?.artists?.joinToString { it.name } ?: raw.artist?.toString().orEmpty(),
            meta?.thumbnailUrl ?: raw.artworkUri?.toString(),meta?.duration?.toLong()?.times(1000) ?: -1,
            i,meta?.localUri != null,meta?.album?.title ?: raw.albumTitle?.toString().orEmpty())
    }
    private fun Player.upNext(): List<Track> = buildList {
        val timeline = currentTimeline
        var i = currentMediaItemIndex
        if (i !in 0 until timeline.windowCount) return@buildList
        for (n in 1..4) {
            i = timeline.getNextWindowIndex(i,if (repeatMode==Player.REPEAT_MODE_ALL) repeatMode else Player.REPEAT_MODE_OFF,shuffleModeEnabled)
            if (i==C.INDEX_UNSET || i==currentMediaItemIndex) break
            track(i)?.let { add(it) }
        }
    }

    /** All Player reads belong on its application looper. Heavy image work is downstream. */
    fun publish(s: MusicService, song: Song?, cue: WidgetLyricTracker.Cue) {
        if (!active || s !== service) return
        val p = s.player
        val item = p.track(p.currentMediaItemIndex)
        val db = song?.takeIf { it.id == item?.id }
        val now = item?.copy(
            title=db?.song?.title ?: item.title,
            artist=db?.artists?.joinToString { it.name }?.takeIf { it.isNotEmpty() } ?: item.artist,
            duration=p.duration.takeIf { it>0 } ?: item.duration,
            url=db?.song?.thumbnailUrl ?: item.url, local=db?.song?.isLocal ?: item.local,
        )
        val observed = s.inspectorOf(p)?.observedDevice?.value
        val output = s.audioOutputs.devices.value.firstOrNull { it.id==observed }
        emit(s.applicationContext,Frame(
            song=now, playing=p.isPlaying && now != null, position=p.currentPosition.coerceAtLeast(0),
            previous=p.hasPreviousMediaItem() || (p.isCurrentMediaItemSeekable && p.currentPosition>0),
            next=p.hasNextMediaItem(), liked=db?.song?.liked ?: p.currentMediaItem?.metadata?.liked ?: false,
            seekable=now != null && p.isCurrentMediaItemSeekable, genre=db?.song?.genre.orEmpty(),
            lines=listOf(cue.previous,cue.current,cue.next), synced=cue.synced,
            queue=if (galleries>0 || Design.W11B in installed || Design.W11C in installed) p.upNext() else emptyList(),
            device=output?.label(s).orEmpty(),output=output?.let { Output.valueOf(it.kind.name) },
        ))
    }
    private fun emit(app: Context, f: Frame) {
        updates.trySend(Update(app,revision,installed,f))
    }

    // URLs in this bounded working set are limited to the current song and four visible queue rows.
    private val artwork = mutableMapOf<String,Bitmap>()
    private val attempts = mutableMapOf<String,Long>()
    @Volatile private var mark: Bitmap? = null
    fun logo(ctx: Context) = mark ?: ContextCompat.getDrawable(ctx,R.drawable.ic_launcher_mark)
        ?.toBitmap(192,192)?.also { mark=it }

    private val images = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))
    private val fetching = mutableMapOf<String,Job>()
    private fun load(ctx: Context, url: String) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (url in fetching || url in artwork || now-(attempts[url] ?: -60000L)<30000L) return
        attempts[url] = now
        // Fetch independently. A slow queue image must never block transport, time or lyrics.
        fetching[url] = images.launch {
            try {
                val request = ImageRequest.Builder(ctx).data(url).size(640,640).allowHardware(false).build()
                val result = withTimeoutOrNull(8000L) { ctx.imageLoader.execute(request).image?.toBitmap() }
                ensureActive()
                if (result != null) {
                    artwork[url] = result
                    scope.launch { refresh(ctx) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e,"Loading widget cover")
            } finally {
                if (fetching[url] == coroutineContext[Job]) fetching.remove(url)
            }
        }
    }

    private var previous: Frame? = null
    private var lastRevision = -1

    private suspend fun deliver(u: Update, f: Frame) {
        if (u.revision!=revision) return
        current.value = f
        val old = previous.takeIf { u.revision==lastRevision }
        if (old == f) return
        val ctx = u.ctx
        val mgr = AppWidgetManager.getInstance(ctx)
        val dm = ctx.resources.displayMetrics
        for ((design,ids) in u.ids) {
            if (design in listOf(Design.W01,Design.W09) && old?.copy(position=f.position,clock=f.clock,
                    queue=f.queue,lines=f.lines,previous=f.previous) == f) continue
            for (id in ids) try {
                val options = mgr.getAppWidgetOptions(id)
                val dp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
                val limit = min(780,sqrt(dm.widthPixels.toDouble()*dm.heightPixels*design.ratio*.8).toInt())
                val width = (if (dp>0) (dp*dm.density).roundToInt() else design.w).coerceIn(180,limit.coerceAtLeast(180))
                val face = Painter(design,f,width,logo(ctx)).render()
                mgr.updateAppWidget(id,face.remote(ctx,design,f,options))
            } catch (e: RuntimeException) {
                Timber.w(e,"Could not update %s / %d",design,id)
            }
        }
        previous=f
        lastRevision=u.revision
    }

    init {
        images.launch {
            for (u in updates) try {
                val ctx = u.ctx
                val wanted = (u.frame.queue.map { it.url }+u.frame.song?.url).filterNotNull().distinct()
                for (url in fetching.keys - wanted.toSet()) fetching.remove(url)?.cancel()
                artwork.keys.retainAll(wanted)
                attempts.keys.retainAll(wanted)
                val sound = ctx.getSystemService(AudioManager::class.java)
                val f = u.frame.copy(
                    spanish=ctx.resources.configuration.locales[0].language=="es",
                    clock=if (u.frame.live) DateFormat.getTimeFormat(ctx).format(Date()) else "",
                    volume=sound?.let { it.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()/it.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) },
                    fixed=sound?.isVolumeFixed != false,
                    idle=if (ctx.resources.configuration.locales[0].language=="es") "Sin pista" else "No track",
                    device=u.frame.device.ifBlank { ctx.getString(R.string.ps_device_change_playback) },
                )
                fun withImages() = f.copy(song=f.song?.let { it.copy(cover=artwork[it.url]) },
                    queue=f.queue.map { it.copy(cover=artwork[it.url]) })
                deliver(u,withImages())
                for (url in wanted.asReversed()) load(ctx,url)
            } catch (e: Exception) {
                Timber.w(e,"Widget update failed")
            }
        }
    }
}
