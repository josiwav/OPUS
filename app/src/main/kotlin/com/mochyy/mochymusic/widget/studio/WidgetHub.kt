package com.mochyy.mochymusic.widget.studio

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.os.Bundle
import android.content.*
import android.database.ContentObserver
import android.graphics.Bitmap
import android.widget.RemoteViews
import androidx.core.content.res.ResourcesCompat
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.format.DateFormat
import androidx.core.content.ContextCompat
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
    private val folder get() = galleries > 0 || Design.W02 in installed
    val lyrics get() = folder || Design.W09 in installed
    val lyricObservers = MutableStateFlow(false)
    private var connections: List<com.mochyy.mochymusic.playback.audio.AudioOutputs.Device>? = null
    private var headphones = false
    private var reading: Job? = null
    private var sourceItem: androidx.media3.common.MediaItem? = null
    private var source: Source? = null
    private var lastCheck = -30_000L

    private fun updateSource(s: MusicService, item: androidx.media3.common.MediaItem?) {
        val selected = item.takeIf { folder }
        val time = android.os.SystemClock.elapsedRealtime()
        if (selected == sourceItem && (selected == null || reading?.isActive == true ||
                source == Source.LOCAL || time-lastCheck < 20_000L)) return
        if (selected != sourceItem) source = null
        sourceItem = selected
        reading?.cancel()
        if (selected == null) return
        lastCheck = time
        reading = scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { s.widgetSource(selected) }.getOrNull() }
            if (sourceItem == selected && service === s && source != result) {
                source = result
                refresh(s)
            }
        }
    }

    private data class Update(val ctx: Context, val revision: Int, val ids: Map<Design,List<Int>>, val frame: Frame)
    // W02 is the only face with a wall clock. A time-tick broadcast can time out
    // while Android is starting OPUS, even when no clock is visible.
    private var minute: Job? = null
    private fun scheduleClock(app: Context) {
        if (!folder || service == null) {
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
        connections = null
        headphones = false
        updateSource(s,null)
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
        lyricObservers.value = lyrics && service != null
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
    private fun Player.visibleQueue(): List<Track> = buildList {
        val timeline = currentTimeline
        var i = currentMediaItemIndex
        if (i !in 0 until timeline.windowCount) return@buildList
        track(i)?.let { add(it) }
        for (n in 1..3) {
            i = timeline.getNextWindowIndex(i,if (repeatMode==Player.REPEAT_MODE_ALL) repeatMode else Player.REPEAT_MODE_OFF,shuffleModeEnabled)
            if (i==C.INDEX_UNSET || any { it.index == i }) break
            track(i)?.let { add(it) }
        }
        // At the end of the queue, fill remaining rows from the actual previous items.
        i = currentMediaItemIndex
        while (size < 4) {
            i = timeline.getPreviousWindowIndex(i,Player.REPEAT_MODE_OFF,shuffleModeEnabled)
            if (i == C.INDEX_UNSET || any { it.index == i }) break
            track(i)?.let { add(0,it) }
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
        updateSource(s,p.currentMediaItem)
        val devices = s.audioOutputs.devices.value
        val output = devices.firstOrNull { it.id == observed }
            ?: devices.firstOrNull { it.isActive }
            ?: devices.singleOrNull()
        if (connections != devices) {
            connections = devices
            headphones = false
            scope.launch {
                val detected = withContext(Dispatchers.IO) { hasHeadset(s,devices) }
                if (service === s && connections == devices && headphones != detected) {
                    headphones = detected
                    refresh(s)
                }
            }
        }
        emit(s.applicationContext,Frame(
            song=now, playing=p.isPlaying && now != null, position=p.currentPosition.coerceAtLeast(0),
            previous=p.hasPreviousMediaItem() || (p.isCurrentMediaItemSeekable && p.currentPosition>0),
            next=p.hasNextMediaItem(), liked=db?.song?.liked ?: p.currentMediaItem?.metadata?.liked ?: false,
            seekable=now != null && p.isCurrentMediaItemSeekable, genre=db?.song?.genre.orEmpty(),
            lines=listOf(cue.previous,cue.current,cue.next), synced=cue.synced,
            queue=if (galleries>0 || Design.W11B in installed || Design.W11C in installed) p.visibleQueue() else emptyList(),
            source=source, headphones=headphones,
            device=output?.label(s).orEmpty(),output=output?.let { Output.valueOf(it.kind.name) },
        ))
    }
    private fun emit(app: Context, f: Frame) {
        updates.trySend(Update(app,revision,installed,f))
    }

    // URLs in this bounded working set are limited to the current song and four visible queue rows.
    private val artwork = mutableMapOf<String,Bitmap>()
    private val colors = mutableMapOf<String,Atmosphere>()
    private val attempts = mutableMapOf<String,Long>()
    @Volatile private var mark: WidgetArt? = null
    fun logo(ctx: Context) = mark ?: WidgetArt(ctx.applicationContext).also { mark=it }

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
                val result = withContext(Dispatchers.IO) {
                    withTimeoutOrNull(15_000L) { ctx.imageLoader.execute(request).image?.toBitmap() }
                }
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

    private data class Posted(
        val frame: Frame,
        val revision: Int,
        val preview: Bitmap,
        val options: Bundle,
        val commands: MutableMap<Pair<Action, Int>, PendingIntent>?,
    )

    // A slow host must not put a timed cue behind a full round of progress updates.
    // Each consumer owns its last posted state. Only immutable frame snapshots cross lanes.
    private fun deliveries() = Channel<Update>(Channel.CONFLATED).also { pending ->
        scope.launch(Dispatchers.Default) {
            val posted = mutableMapOf<Int,Posted>()
            for (u in pending) try {
                deliver(u,posted)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e,"Widget delivery failed")
            }
        }
    }
    private val folderUpdates = deliveries()
    private val recordUpdates = deliveries()
    private val otherUpdates = deliveries()

    private var fontsLoaded = false

    private fun deliver(u: Update, posted: MutableMap<Int,Posted>) {
        if (u.revision != revision) return
        if (u.ids.isEmpty()) {
            posted.clear()
            return
        }
        val f = u.frame
        val ctx = u.ctx
        val mgr = AppWidgetManager.getInstance(ctx)
        val dm = ctx.resources.displayMetrics
        posted.keys.retainAll(u.ids.values.flatten().toSet())
        for ((design,ids) in u.ids) {
            val faceState = f.forDesign(design)
            for (id in ids) try {
                if (u.revision != revision) return
                val last = posted[id]?.takeIf { it.revision == u.revision }
                val old = last?.frame
                if (old == faceState) continue
                // Placement or option changes invalidate the revision in discover().
                val options = last?.options ?: mgr.getAppWidgetOptions(id)
                val commands = if (design == Design.W02 || design == Design.W09) {
                    last?.commands?.takeIf { old?.song?.id == faceState.song?.id } ?: mutableMapOf()
                } else null
                val dp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
                // Leave room in the launcher's bitmap budget for one fade and a small rotating disc.
                val limit = min(700,sqrt(dm.widthPixels.toDouble()*dm.heightPixels*design.ratio*.55).toInt())
                val width = (if (dp>0) (dp*dm.density).roundToInt() else design.w).coerceIn(168,limit.coerceAtLeast(168))
                val face = Painter(design,faceState,width,logo(ctx),animated=true).render()
                val fade = old != null && (old.palette != faceState.palette || old.song?.cover !== faceState.song?.cover ||
                    (old.song?.id == faceState.song?.id && old.lines != faceState.lines))
                if (old != null && !fade && old.copy(position=faceState.position,clock=faceState.clock,
                        volume=faceState.volume,source=faceState.source) == faceState) {
                    // A progress tick must not recreate touch targets or restart the launcher's animation.
                    mgr.partiallyUpdateAppWidget(id, RemoteViews(ctx.packageName,R.layout.opus_studio).apply {
                        setImageViewBitmap(R.id.studio_face,face.bitmap)
                        setContentDescription(R.id.studio_face,faceState.accessibleLabel(design))
                    })
                } else {
                    mgr.updateAppWidget(id,face.remote(ctx,design,faceState,options,if (fade) last.preview else null,commands))
                }
                val small = min(width,300)
                posted[id] = Posted(faceState,u.revision,Bitmap.createScaledBitmap(face.bitmap,small,
                    (small/design.ratio).roundToInt(),true),options,commands)
            } catch (e: RuntimeException) {
                Timber.w(e,"Could not update %s / %d",design,id)
            }
        }
    }

    init {
        images.launch {
            for (u in updates) try {
                val ctx = u.ctx
                if (!fontsLoaded) {
                    ResourcesCompat.getFont(ctx,R.font.inter_extrabold)?.let { Painter.sung = it }
                    ResourcesCompat.getFont(ctx,R.font.inter_bold)?.let { Painter.resting = it }
                    fontsLoaded = true
                }
                val wanted = (u.frame.queue.map { it.url }+u.frame.song?.url).filterNotNull().distinct()
                for (url in fetching.keys - wanted.toSet()) fetching.remove(url)?.cancel()
                artwork.keys.retainAll(wanted)
                attempts.keys.retainAll(wanted)
                colors.keys.retainAll(wanted)
                for (url in wanted.asReversed()) load(ctx,url)
                val palette = u.frame.song?.url?.let { url ->
                    artwork[url]?.let { colors.getOrPut(url) { Atmosphere.from(it) } }
                } ?: Atmosphere()
                val sound = ctx.getSystemService(AudioManager::class.java)
                val f = u.frame.copy(
                    localeTag=ctx.resources.configuration.locales[0].toLanguageTag(),
                    clock=DateFormat.getTimeFormat(ctx).format(Date()), palette=palette,
                    volume=sound?.let { it.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()/it.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) },
                    fixed=sound?.isVolumeFixed != false,
                    idle=if (ctx.resources.configuration.locales[0].language=="es") "Sin pista" else "No track",
                    device=u.frame.device.ifBlank { ctx.getString(R.string.ps_device_change_playback) },
                )
                fun withImages() = f.copy(song=f.song?.let { it.copy(cover=artwork[it.url]) },
                    queue=f.queue.map { it.copy(cover=artwork[it.url]) })
                if (u.revision != revision) continue
                val ready = withImages()
                current.value = ready
                // An empty update also releases previews and pending intents after removal.
                folderUpdates.trySend(u.copy(frame=ready,ids=u.ids.filterKeys { it == Design.W02 }))
                recordUpdates.trySend(u.copy(frame=ready,ids=u.ids.filterKeys { it == Design.W09 }))
                otherUpdates.trySend(u.copy(frame=ready,ids=u.ids - Design.W02 - Design.W09))
            } catch (e: Exception) {
                Timber.w(e,"Widget update failed")
            }
        }
    }
}
