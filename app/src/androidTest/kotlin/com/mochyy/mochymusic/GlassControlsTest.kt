package com.mochyy.mochymusic

import android.content.Intent
import android.graphics.Rect
import android.os.SystemClock
import android.view.MotionEvent
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mochyy.mochymusic.ui.component.LiquidEdgeKey
import com.mochyy.mochymusic.ui.component.MiniLensKey
import com.mochyy.mochymusic.ui.component.PreviousLensKey
import com.mochyy.mochymusic.ui.screens.gesture.GlassControls
import com.mochyy.mochymusic.utils.dataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Exercise the real settings rows above a running Modern activity on the isolated AVD. */
@RunWith(AndroidJUnit4::class)
class GlassControlsTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    private fun await(label: String, predicate: () -> Boolean) {
        val limit = SystemClock.uptimeMillis() + 12_000
        while (!predicate()) {
            check(SystemClock.uptimeMillis() < limit) { "Timed out waiting for $label" }
            SystemClock.sleep(150)
        }
    }

    private fun row(label: String): AccessibilityNodeInfo? {
        fun visit(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
            if (node.text?.toString() == label || node.contentDescription?.toString() == label) {
                var item: AccessibilityNodeInfo? = node
                // Compose removes ACTION_CLICK on a selected radio button.
                while (item != null && !item.isClickable && !item.isCheckable && !item.isSelected) {
                    item = item.parent
                }
                return item
            }
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                visit(child)?.let { return it }
            }
            return null
        }
        if (android.os.Build.VERSION.SDK_INT >= 33) instrumentation.uiAutomation.clearCache()
        return instrumentation.uiAutomation.rootInActiveWindow?.let { visit(it) }
    }

    private fun tap(label: String, thumb: Boolean = false) {
        await(label) { row(label)?.let { it.isEnabled && it.isClickable } == true }
        val bounds = Rect()
        checkNotNull(row(label)).getBoundsInScreen(bounds)
        val x = if (thumb) bounds.right - 32 * context.resources.displayMetrics.density else bounds.exactCenterX()
        val start = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, x, bounds.exactCenterY(), 0)
            instrumentation.sendPointerSync(event)
            event.recycle()
        }
    }

    private fun saved(mode: String, edge: Boolean) {
        await("$mode and edge=$edge") {
            val prefs = runBlocking { context.dataStore.data.first() }
            prefs[MiniLensKey] == mode && prefs[LiquidEdgeKey] == edge
        }
        instrumentation.waitForIdleSync()
    }

    @Test fun bothSwitchesCommitImmediatelyAndRememberRefraction() {
        assumeTrue(context.packageName.endsWith(".ia2switches"))
        runBlocking {
            context.dataStore.edit {
                it[MiniLensKey] = "Frost"
                it.remove(PreviousLensKey)
                it[LiquidEdgeKey] = false
            }
        }
        val activity = instrumentation.startActivitySync(
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        // Let the launch intro release the activity content before attaching the test panel.
        SystemClock.sleep(5000)
        val title = activity.getString(R.string.lens_title)
        val edge = activity.getString(R.string.lens_edge)
        val soft = activity.getString(R.string.lens_soft)
        val deep = activity.getString(R.string.lens_deep)
        instrumentation.runOnMainSync {
            val controls = ComposeView(activity)
            controls.setContent { Box(Modifier.padding(top = 48.dp)) { GlassControls() } }
            activity.addContentView(controls, ViewGroup.LayoutParams(-1, -1))
        }
        try {
            await("independent header switch") { row(edge) != null && row(title) != null }
            check(row(soft) == null && row(deep) == null)
            tap(edge, thumb = true)
            saved("Frost", true)
            tap(title, thumb = true)
            saved("Soft", true)
            await("Rendimiento selected") { row(soft)?.isChecked == true }
            await("Refraction available") { row(deep)?.isClickable == true }
            tap(deep)
            saved("Deep", true)
            tap(title)
            saved("Frost", true)
            await("hidden modes") { row(soft) == null && row(deep) == null && row(edge) != null }
            tap(title)
            saved("Deep", true)
            await("Restored refraction") { row(deep)?.isChecked == true }
            tap(edge)
            saved("Deep", false)
            tap(soft)
            saved("Soft", false)
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }
}
