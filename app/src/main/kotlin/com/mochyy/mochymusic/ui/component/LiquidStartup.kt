package com.mochyy.mochymusic.ui.component

import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import com.mochyy.mochymusic.BuildConfig
import com.mochyy.mochymusic.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

internal val LocalGlassRecovery = staticCompositionLocalOf { false }

internal class LiquidStartup {
    var mode by mutableStateOf(MiniLens.Frost)
    var recovering by mutableStateOf(false)
}

/**
 * Restore glass only once the intro has released its layers and a page frame
 * exists. Never tie the preference to later onStop / full-player discards.
 */
@Composable
internal fun rememberLiquidStartup(root: GlassState, introDone: Boolean): LiquidStartup {
    val requested = rememberLiquidMode()
    val state = remember(root, requested) { LiquidStartup() }
    if (!introDone || requested == MiniLens.Frost) return state
    val context = LocalContext.current.applicationContext
    LaunchedEffect(state) {
        snapshotFlow { root.captureEnabled && root.backdropReady }.first { it }
        withFrameNanos { }
        // Native rendering failures can terminate the process without reaching
        // CrashHandler. A marker left during activation buys a safe next launch.
        val marker = withContext(Dispatchers.IO) { File(context.noBackupFilesDir, "starting-glass-${requested.name}") }
        var armed = false
        try {
            withContext(NonCancellable + Dispatchers.IO) {
                armed = try { marker.createNewFile() } catch (_: IOException) { false }
            }
            if (!armed) {
                state.recovering = true
                if (BuildConfig.DEBUG) Log.i("OpusGlass", "Recovery")
                Toast.makeText(context, R.string.lens_recovery, Toast.LENGTH_LONG).show()
                return@LaunchedEffect
            }
            state.mode = requested
            repeat(6) { withFrameNanos { } }
            if (BuildConfig.DEBUG) Log.i("OpusGlass", "Active ${requested.name}")
        } finally {
            withContext(NonCancellable + Dispatchers.IO) { marker.delete() }
        }
    }
    return state
}
