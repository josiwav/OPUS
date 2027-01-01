package com.mochyy.mochymusic.widget.studio

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.widget.RemoteViews
import com.mochyy.mochymusic.MainActivity
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.playback.audio.AudioOutputs
import kotlin.math.min
import kotlin.math.roundToInt

internal fun AudioOutputs.Device.label(ctx: Context): String = name.ifBlank {
    when (kind) {
        AudioOutputs.Kind.PHONE -> ctx.getString(R.string.ps_device_this_phone)
        AudioOutputs.Kind.WIRED -> ctx.getString(R.string.wired_headphones)
        else -> kind.name
    }
}

// Static faces deliberately drop position updates. Do not announce a synthetic 0:00 on them.
internal fun Frame.accessibleLabel(d: Design) = buildList {
    add(title)
    if (artist.isNotBlank()) add(artist)
    if (live && d != Design.W01 && d != Design.W09) add(elapsed)
    if (synced && (d == Design.W02 || d == Design.W09)) {
        lines.getOrNull(1)?.takeIf { it.isNotBlank() }?.let { add(it) }
    }
}.joinToString(" ")

private fun Target.description(ctx: Context, f: Frame) = when (action) {
    Action.PLAYER, Action.VINTAGE_PLAYER -> ctx.getString(R.string.now_playing)
    Action.VINTAGE_LIBRARY -> ctx.getString(R.string.opus_vintage_library)
    Action.LYRICS -> ctx.getString(R.string.lyrics)
    Action.EQUALIZER -> ctx.getString(R.string.player_menu_equalizer)
    Action.TOGGLE -> ctx.getString(if (f.playing) R.string.pause else R.string.play)
    Action.BACK -> ctx.getString(R.string.widget_np_previous)
    Action.NEXT -> ctx.getString(R.string.widget_np_next)
    Action.TRACK -> f.queue[value].title
    Action.LIKE -> ctx.getString(if (f.liked) R.string.action_remove_like else R.string.action_like)
    Action.OUTPUT -> ctx.getString(R.string.ps_device_change_playback) + " " + f.device
    Action.SHARE -> ctx.getString(R.string.share)
    Action.SEEK -> time(f.duration * (2 * value + 1) / 16)
    Action.LESS -> ctx.getString(R.string.volume) + " −"
    Action.MORE -> ctx.getString(R.string.volume) + " +"
    Action.VOLUME -> ctx.getString(R.string.volume)
}

private fun Target.command(context: Context, f: Frame): PendingIntent {
    val screen = action in destinations
    val selected = if (action == Action.TRACK) f.queue[value] else f.song
    val intent = Intent(context, if (screen) MainActivity::class.java else CommandReceiver::class.java)
        .setAction(if (screen) OPEN_WIDGET + action.name else action.name)
        .apply { if (screen) addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP) }
        .setData(Uri.Builder().scheme("opus-widget").authority(action.name).appendPath(value.toString())
            .appendPath(selected?.id.orEmpty()).build())
        .putExtra("id",selected?.id)
        .putExtra("value",if (action == Action.TRACK) selected!!.index else value)
    val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    return if (screen) PendingIntent.getActivity(context,0,intent,flags)
        else PendingIntent.getBroadcast(context,0,intent,flags)
}

/** Fit-center is also used by the ImageView. The unused margins never trigger transport commands. */
internal fun Drawing.remote(
    ctx: Context, d: Design, f: Frame, options: Bundle,
    previous: android.graphics.Bitmap? = null,
    cachedCommands: MutableMap<Pair<Action, Int>, PendingIntent>? = null,
): RemoteViews {
    val density = ctx.resources.displayMetrics.density
    fun size(key: String, fallback: Int) = (options.getInt(key).takeIf { it>0 } ?: fallback)*density
    val width = size(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, if (d.ratio>1.5) 250 else 125)
    val height = size(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,(width/density/d.ratio).roundToInt())
    val wide = size(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,(width/density).roundToInt())
    val short = size(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,(height/density).roundToInt())
    val open = PendingIntent.getActivity(ctx,0,Intent(ctx,MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE)
    val commands = targets.map { target ->
        // The queue index is mutable. Never reuse a track command across queue changes.
        if (cachedCommands == null || target.action == Action.TRACK) target.command(ctx,f)
        else cachedCommands.getOrPut(target.action to target.value) { target.command(ctx,f) }
    }
    val motion = Motion(ctx,d,f)
    fun layout(w: Float, h: Float): RemoteViews {
        val scale = min(w/d.w,h/d.h)
        val dx = (w-d.w*scale)/2
        val dy = (h-d.h*scale)/2
        return RemoteViews(ctx.packageName,R.layout.opus_studio).apply {
            setImageViewBitmap(R.id.studio_face,bitmap)
            setContentDescription(R.id.studio_face,f.accessibleLabel(d))
            setOnClickPendingIntent(R.id.studio_face,open)
            motion.applyTo(this,dx,dy,scale,previous)
            removeAllViews(R.id.studio_zones)
            targets.forEachIndexed { index, t ->
                val layoutId = if (d == Design.W11A && t.action == Action.TOGGLE) {
                    R.layout.opus_card_target
                } else R.layout.opus_target
                val view = RemoteViews(ctx.packageName,layoutId)
                view.setViewPadding(R.id.studio_bounds,
                    (dx+t.left*scale).roundToInt(),(dy+t.top*scale).roundToInt(),
                    (dx+(d.w-t.right)*scale).roundToInt(),(dy+(d.h-t.bottom)*scale).roundToInt())
                view.setContentDescription(R.id.studio_target,t.description(ctx,f))
                view.setOnClickPendingIntent(R.id.studio_target,commands[index])
                addView(R.id.studio_zones,view)
            }
        }
    }
    val portrait = layout(width,height)
    return if (width==wide && height==short) portrait else RemoteViews(layout(wide,short),portrait)
}

/** Private receiver. Validate a delayed row/seek against the current queue before acting. */
class CommandReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val command = Action.entries.firstOrNull { it.name == intent.action } ?: return
        val audio = context.getSystemService(AudioManager::class.java) ?: return
        if (command in listOf(Action.LESS,Action.MORE,Action.VOLUME)) {
            val direction = when (command) {
                Action.LESS -> AudioManager.ADJUST_LOWER
                Action.MORE -> AudioManager.ADJUST_RAISE
                else -> AudioManager.ADJUST_SAME
            }
            runCatching { audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,direction,AudioManager.FLAG_SHOW_UI) }
            WidgetHub.refresh(context)
            return
        }
        val service = WidgetHub.service ?: return WidgetHub.refresh(context)
        val player = service.player
        val id = intent.getStringExtra("id")
        val value = intent.getIntExtra("value",-1)
        if (command != Action.TRACK && player.currentMediaItem?.mediaId != id) return WidgetHub.refresh(context)
        when (command) {
            Action.TOGGLE -> if (player.isPlaying || player.playWhenReady && player.playbackState == androidx.media3.common.Player.STATE_BUFFERING)
                player.pause() else {
                    if (player.playbackState == androidx.media3.common.Player.STATE_ENDED) player.seekToDefaultPosition()
                    if (player.playbackState == androidx.media3.common.Player.STATE_IDLE) player.prepare()
                    player.play()
                }
            Action.NEXT -> if (player.hasNextMediaItem()) player.seekToNextMediaItem()
            Action.BACK -> if (player.hasPreviousMediaItem()) player.seekToPreviousMediaItem()
                else if (player.isCurrentMediaItemSeekable) player.seekTo(0L)
            Action.SEEK -> if (player.isCurrentMediaItemSeekable && player.duration>0 && value in 0..7)
                player.seekTo(player.duration*(2L*value+1)/16)
            Action.TRACK -> if (value in 0 until player.mediaItemCount && player.getMediaItemAt(value).mediaId==id) {
                player.seekToDefaultPosition(value)
                player.play()
            }
            Action.LIKE -> service.toggleLike()
            else -> Unit
        }
        WidgetHub.refresh(context)
    }
}
