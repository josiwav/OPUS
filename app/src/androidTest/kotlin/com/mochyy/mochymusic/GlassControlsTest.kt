package com.mochyy.mochymusic

import android.content.Intent
import android.os.SystemClock
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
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

    private lateinit var controls: ComposeView

    // Read the live semantics of this panel only. Accessibility caches on API 33 can
    // keep the tree from before the mode rows were inserted or removed.
    private data class RowState(val bounds: androidx.compose.ui.geometry.Rect, val selected: Boolean, val clickable: Boolean)

    private fun row(label: String): RowState? {
        fun visit(node: SemanticsNode): RowState? {
            val config = node.config
            if (config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true) {
                return RowState(
                    node.boundsInWindow,
                    config.getOrNull(SemanticsProperties.Selected) == true,
                    SemanticsActions.OnClick in config && SemanticsProperties.Disabled !in config,
                )
            }
            return node.children.firstNotNullOfOrNull { visit(it) }
        }
        var result: RowState? = null
        instrumentation.runOnMainSync {
            val root = controls.getChildAt(0) as? RootForTest
            result = root?.semanticsOwner?.rootSemanticsNode?.let { visit(it) }
        }
        return result
    }

    private fun tap(label: String, thumb: Boolean = false) {
        await(label) { row(label)?.clickable == true }
        val bounds = checkNotNull(row(label)).bounds
        val x = if (thumb) bounds.right - 32 * context.resources.displayMetrics.density else bounds.center.x
        val start = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, x, bounds.center.y, 0)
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
                it[com.mochyy.mochymusic.constants.DisableBlurKey] = false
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
            controls = ComposeView(activity)
            controls.setContent { Box(Modifier.background(Color.White).padding(top = 48.dp)) { GlassControls() } }
            activity.addContentView(controls, ViewGroup.LayoutParams(-1, -1))
        }
        try {
            await("progressive hidden until Glass is active") { row(edge) == null && row(title) != null }
            check(row(soft) == null && row(deep) == null)
            tap(title, thumb = true)
            // A fresh preference defaults to refraction, before a performance choice is saved.
            saved("Deep", true)
            await("Refraction selected by default") { row(deep)?.selected == true }
            tap(soft)
            saved("Soft", true)
            await("Rendimiento selected") { row(soft)?.selected == true }
            await("Refraction available") { row(deep)?.clickable == true }
            tap(deep)
            saved("Deep", true)
            tap(title)
            saved("Frost", false)
            await("hidden modes") { row(soft) == null && row(deep) == null && row(edge) == null }
            tap(title)
            saved("Deep", true)
            await("Restored refraction") { row(deep)?.selected == true }
            tap(edge)
            saved("Deep", false)
            tap(soft)
            saved("Soft", false)
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }
}
