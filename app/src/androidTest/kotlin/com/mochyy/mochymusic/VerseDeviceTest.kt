package com.mochyy.mochymusic

import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import com.mochyy.mochymusic.ui.component.FrostedChromeGlass
import com.mochyy.mochymusic.ui.component.ChromeSurface
import com.mochyy.mochymusic.ui.component.LocalTopFadeEnabled
import com.mochyy.mochymusic.ui.component.rememberControlBackdrop
import com.mochyy.mochymusic.ui.component.captureControlBackdrop
import com.mochyy.mochymusic.ui.component.GlassState
import com.mochyy.mochymusic.ui.component.LocalControlBackdrop
import com.mochyy.mochymusic.ui.component.LocalLiquidMode
import com.mochyy.mochymusic.ui.component.MiniLens
import com.mochyy.mochymusic.ui.component.glassRoot
import com.mochyy.mochymusic.ui.component.TopFadeBlur
import com.mochyy.mochymusic.ui.screens.artist.ArtistReleasePager
import com.mochyy.mochymusic.viewmodels.ArtistRelease
import com.mochyy.mochymusic.homepicks.*
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.*
import com.mochyy.mochymusic.ui.player.PlayerMarquee
import com.mochyy.mochymusic.ui.player.rememberPlayerMarquee
import com.mochyy.mochymusic.ui.component.chromeMaterial
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import androidx.core.content.res.ResourcesCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mochyy.mochymusic.ui.player.share.ShareSong
import com.mochyy.mochymusic.ui.player.share.song.export.*
import com.mochyy.mochymusic.ui.player.share.verse.*
import com.mochyy.mochymusic.ui.theme.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(AndroidJUnit4::class)
class VerseDeviceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun fontsAndRestoration() = runBlocking {
        assumeTrue(context.packageName.endsWith(".ia2home6"))
        val faces = listOf(R.font.sf_pro_display_regular, R.font.sf_pro_display_medium,
            R.font.sf_pro_display_semibold, R.font.sf_pro_display_bold, R.font.sf_pro_display_heavy)
        faces.forEach { assertNotNull(ResourcesCompat.getFont(context, it)) }
        val original = AppFonts.state.config.global
        try {
            assertNull(AppFonts.resetRole(context, FontRole.GLOBAL))
            assertSame(BundledSfDisplay, AppFonts.resolvedFor(FontRole.GLOBAL).family)
            assertNull(AppFonts.updateRole(context, FontRole.GLOBAL) { RoleFontConfig(BuiltinSfDisplayClassicId) })
            assertSame(BundledSfDisplayClassic, AppFonts.resolvedFor(FontRole.GLOBAL).family)
            assertNull(AppFonts.updateRole(context, FontRole.GLOBAL) { RoleFontConfig(BuiltinDisplayId) })
            assertSame(BundledDisplay, AppFonts.resolvedFor(FontRole.GLOBAL).family)
        } finally {
            AppFonts.updateRole(context, FontRole.GLOBAL) { original }
        }
    }

    private val entry = LyricLine(0, "Test", listOf(LyricWord(0, 800, "Test")), 800)
    private val request = LyricsShareRequest(ShareSong("OPUS", "Test", null),
        listOf(LyricsShareLine("Test", "Prueba", startMs = 0, endMs = 900, timing = entry)))

    @Test fun cardAndStory() = runBlocking {
        for (story in listOf(false, true)) {
            val painter = lyricsCardPainter(context, request, story, showLogo = story)
            assertFalse(painter.render(0).sameAs(painter.render(800)))
            val result = exportVerses(context, painter, false, null, null, null, ShareExportJob())
            try {
                val uri = uriOf(context, result.file)
                val bitmap = context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it) }
                assertEquals(1080, bitmap.width)
                if (story) assertEquals(1920, bitmap.height) else assertTrue(bitmap.height < 1920)
            } finally {
                result.file.delete()
            }
        }
    }

    @Test fun mp4FromLocalSilence() = runBlocking {
        // One second of silent 16-bit mono PCM. The export must contain real audio and video tracks.
        val source = File.createTempFile("verse", ".wav", context.cacheDir)
        try {
            val wav = ByteBuffer.allocate(96044).order(ByteOrder.LITTLE_ENDIAN)
            wav.put("RIFF".toByteArray()).putInt(96036).put("WAVEfmt ".toByteArray()).putInt(16)
                .putShort(1).putShort(1).putInt(48000).putInt(96000).putShort(2).putShort(16)
                .put("data".toByteArray()).putInt(96000)
            source.writeBytes(wav.array())
            val painter = lyricsCardPainter(context, request, story = true)
            val result = withTimeout(150_000) {
                exportVerses(context, painter, true, shareTimeline(request.lines), Uri.fromFile(source), null, ShareExportJob())
            }
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(result.file.absolutePath)
                val types = (0 until extractor.trackCount).map { extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME) }
                assertTrue(types.contains("video/avc"))
                assertTrue(types.contains("audio/mp4a-latm"))
            } finally {
                extractor.release()
                result.file.delete()
            }
        } finally {
            source.delete()
        }
    }

    @Test fun renderEveryStationInBothFrames() {
        val scope = CanvasDrawScope()
        for (mood in TopPickMood.entries) {
            val cache = EmblemCache()
            for (h in listOf(216, 288)) {
                val bitmap = android.graphics.Bitmap.createBitmap(216, h, android.graphics.Bitmap.Config.ARGB_8888)
                val canvas = androidx.compose.ui.graphics.Canvas(bitmap.asImageBitmap())
                for (phase in listOf(0f, .35f, .78f)) {
                    scope.draw(androidx.compose.ui.unit.Density(2f), androidx.compose.ui.unit.LayoutDirection.Ltr,
                        canvas, androidx.compose.ui.geometry.Size(216f, h.toFloat())) {
                        drawMoodTile(mood, h == 216, phase, cache)
                    }
                    val pixels = IntArray(216 * h)
                    bitmap.getPixels(pixels, 0, 216, 0, 0, 216, h)
                    assertTrue("Missing drawing for $mood at $phase", pixels.count { it != pixels[0] } > 40)
                }
                bitmap.recycle()
            }
        }
    }

    @Test fun homeFavoritesFollowFirstAndLastLike() {
        assumeTrue(context.packageName.endsWith(".ia2home6"))
        val inst = InstrumentationRegistry.getInstrumentation()
        val activity = inst.startActivitySync(android.content.Intent(context, MainActivity::class.java)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        val db = (context.applicationContext as App).musicDatabase
        val song = com.mochyy.mochymusic.db.entities.SongEntity(
            id = "probe-" + java.util.UUID.randomUUID(), title = "UI probe", isLocal = true,
        ).localToggleLike()
        val topPicks = context.getString(R.string.bc_top_picks_for_you)
        val liked = context.getString(R.string.liked)
        fun expectBanner(visible: Boolean) {
            val until = android.os.SystemClock.elapsedRealtime() + 20000
            var stations = false
            var found = false
            fun inspect(node: android.view.accessibility.AccessibilityNodeInfo) {
                val lines = node.text?.toString()?.lines().orEmpty()
                if (topPicks in lines) stations = true
                if (liked in lines) found = true
                for (child in 0 until node.childCount) node.getChild(child)?.let { inspect(it) }
            }
            while (android.os.SystemClock.elapsedRealtime() < until) {
                android.os.SystemClock.sleep(350)
                val root = inst.uiAutomation.rootInActiveWindow ?: continue
                stations = false
                found = false
                inspect(root)
                if (stations && visible == found) return
            }
            fail("Expected favorites=$visible on Home, got favorites=$found stations=$stations")
        }
        try {
            expectBanner(false)
            assertTrue(db.insert(song) != -1L)
            expectBanner(true)
            db.update(song.localToggleLike())
            expectBanner(false)
        } finally {
            db.delete(song)
            inst.runOnMainSync { activity.finish() }
        }
    }

    @Test fun titleThenCreditsSkipShortLinesAndLoop() {
        assumeTrue(context.packageName.endsWith(".ia2home6"))
        val inst = InstrumentationRegistry.getInstrumentation()
        val activity = inst.startActivitySync(android.content.Intent(context, MainActivity::class.java)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        android.os.SystemClock.sleep(3500)
        val positions = java.util.concurrent.atomic.AtomicIntegerArray(6)
        inst.runOnMainSync {
            val view = androidx.compose.ui.platform.ComposeView(activity)
            view.setContent {
                Column(Modifier.padding(top = 48.dp)) {
                    listOf(136 to 148, 44 to 132, 132 to 48).forEachIndexed { i, widths ->
                        val lines = rememberPlayerMarquee(i, widths, true)
                        listOf(lines.title to widths.first, lines.credits to widths.second).forEachIndexed { j, line ->
                            PlayerMarquee(line.first, Modifier.width(100.dp)) {
                                Box(Modifier.width(line.second.dp).height(26.dp).onGloballyPositioned {
                                    // The entering copy is to the right of the origin.
                                    val x = it.positionInRoot().x.toInt()
                                    if (x <= 0) positions.set(2 * i + j, x)
                                })
                            }
                        }
                    }
                }
            }
            activity.addContentView(view, android.view.ViewGroup.LayoutParams(-1, -1))
        }
        try {
            val density = activity.resources.displayMetrics.density
            val until = android.os.SystemClock.elapsedRealtime() + 18000
            fun waitFor(condition: () -> Boolean) {
                while (!condition() && android.os.SystemClock.elapsedRealtime() < until) {
                    android.os.SystemClock.sleep(40)
                }
                assertTrue(condition())
            }
            waitFor { positions.get(0) < -4 }
            assertEquals(0, positions.get(1))
            waitFor { positions.get(1) < -4 }
            assertEquals(-36 * density, positions.get(0).toFloat(), 2f)
            assertEquals(0, positions.get(2))
            assertEquals(0, positions.get(5))
            // Each overflowing single line can already be in its next pass.
            assertTrue(positions.get(3) < 0 && positions.get(4) < 0)
            waitFor { positions.get(0) < -40 * density }
            assertEquals(-48 * density, positions.get(1).toFloat(), 2f)
            waitFor { positions.get(0) > -30 * density }
            assertEquals(-48 * density, positions.get(1).toFloat(), 2f)
        } finally { inst.runOnMainSync { activity.finish() } }
    }

    // A draw callback alone cannot detect Haze rejecting every area. Exercise
    // both nested captures and measure spatial contrast and live colour transfer.
    @Test fun frostedPlayerAndSwitchableHeaderSampleSiblingPixels() {
        assumeTrue(context.packageName.endsWith(".ia2home6"))
        val inst = InstrumentationRegistry.getInstrumentation()
        val activity = inst.startActivitySync(android.content.Intent(context, MainActivity::class.java)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        val page = GlassState()
        val player = GlassState()
        val enabled = androidx.compose.runtime.mutableStateOf(false)
        val blue = androidx.compose.runtime.mutableStateOf(false)
        android.os.SystemClock.sleep(4000)
        val density = activity.resources.displayMetrics.density
        inst.runOnMainSync {
            val view = androidx.compose.ui.platform.ComposeView(activity)
            view.setContent {
                androidx.compose.material3.MaterialTheme(colorScheme = androidx.compose.material3.darkColorScheme()) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        LocalLiquidMode provides MiniLens.Frost, LocalTopFadeEnabled provides enabled.value,
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            Box(Modifier.matchParentSize().glassRoot(page)) {
                                val feed = rememberControlBackdrop()
                                Box(Modifier.matchParentSize().captureControlBackdrop(feed).drawBehind {
                                    val stripe = 6.dp.toPx()
                                    drawRect(Color.Black)
                                    var x = 0f
                                    while (x < size.width) {
                                        drawRect(if (blue.value) Color.Blue else Color.Red,
                                            androidx.compose.ui.geometry.Offset(x, 0f),
                                            androidx.compose.ui.geometry.Size(stripe, size.height))
                                        x += stripe * 2
                                    }
                                })
                                feed?.topEdge?.let {
                                    TopFadeBlur(it, Color.Black, Modifier.fillMaxWidth().height(94.dp))
                                }
                            }
                            Box(Modifier.matchParentSize().glassRoot(player)) {
                                FrostedChromeGlass(page, false, Modifier.align(androidx.compose.ui.Alignment.Center)
                                    .width(292.dp).height(60.dp), surface = ChromeSurface.MiniPlayer)
                            }
                        }
                    }
                }
            }
            activity.addContentView(view, android.view.ViewGroup.LayoutParams(-1, -1))
        }
        data class RowSample(val contrast: Int, val tint: Int)
        fun measure(edge: Boolean, cool: Boolean): List<RowSample> {
            inst.runOnMainSync { enabled.value = edge; blue.value = cool }
            android.os.SystemClock.sleep(1600)
            val bitmap = checkNotNull(inst.uiAutomation.takeScreenshot())
            fun row(y: Int): RowSample {
                val radius = (density * 100).toInt()
                val values = (-radius until radius).map { x ->
                    val pixel = bitmap.getPixel(bitmap.width / 2 + x, y)
                    android.graphics.Color.red(pixel) - android.graphics.Color.blue(pixel)
                }.sorted()
                return RowSample(values[values.size * 9 / 10] - values[values.size / 10], values.average().toInt())
            }
            return try {
                listOf(row((density * 45).toInt()), row((density * 108).toInt()), row(bitmap.height / 2),
                    row((density * 89).toInt()))
            } finally { bitmap.recycle() }
        }
        try {
            val off = measure(false, false)
            val red = measure(true, false)
            val blueRows = measure(true, true)
            val restored = measure(false, true)
            val stats = "off=$off on=$red blue=$blueRows restored=$restored"
            android.util.Log.i("OpusBlurTest", stats)
            assertTrue("baseline $stats", off[0].contrast > 180 && restored[0].contrast > 180)
            assertTrue("mini $stats", listOf(off, red, blueRows, restored).all { it[2].contrast < 100 })
            assertTrue("header $stats", listOf(red, blueRows).all {
                it[0].contrast < 100 && it[3].contrast < 100 && it[1].contrast > it[3].contrast + 80
            })
            assertTrue("live $stats", red[0].tint - blueRows[0].tint > 70 && red[2].tint - blueRows[2].tint > 35)
        } finally { inst.runOnMainSync { activity.finish() } }
    }

    @Test fun realArtistCardsAndHeaderDrawInBothThemesAcrossModes() {
        assumeTrue(context.packageName.endsWith(".ia2home6"))
        val inst = InstrumentationRegistry.getInstrumentation()
        val activity = inst.startActivitySync(android.content.Intent(context, MainActivity::class.java)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        android.os.SystemClock.sleep(4500)
        val glass = GlassState(progressiveEdge = true)
        val release = ArtistRelease("Test", thumbnailUrl = null, dateLabel = null)
        val mode = androidx.compose.runtime.mutableStateOf(MiniLens.Frost)
        val dark = androidx.compose.runtime.mutableStateOf(false)
        val drawn = java.util.concurrent.atomic.AtomicInteger()
        inst.runOnMainSync {
            val view = androidx.compose.ui.platform.ComposeView(activity)
            view.setContent {
                val selected = mode.value
                val night = dark.value
                val scheme = if (night) DarkOpusScheme else LightOpusScheme
                val expected = if (night) Color(0xFF0D0D0F) else Color(0xFFF7F7F9)
                val thin = chromeMaterial(ChromeSurface.MiniPlayer, scheme.surface)
                val regular = chromeMaterial(ChromeSurface.NavBar, scheme.surface)
                check(thin.blurRadius == 24.dp && regular.blurRadius == 24.dp)
                check(thin.backgroundColor == expected && regular.backgroundColor == expected)
                check(thin.tints.single().color == expected.copy(alpha = if (night) .65f else .60f))
                check(regular.tints.single().color == expected.copy(alpha = if (night) .80f else .73f))
                androidx.compose.material3.MaterialTheme(colorScheme = scheme) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        LocalLiquidMode provides selected, LocalControlBackdrop provides glass,
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            Box(Modifier.matchParentSize().glassRoot(glass).background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(listOf(scheme.surface, scheme.primary))))
                            TopFadeBlur(glass, scheme.surface, Modifier.fillMaxWidth().height(82.dp))
                            Column(Modifier.padding(top = 100.dp)) {
                                repeat(2) { page ->
                                    ArtistReleasePager(
                                        release = release.takeIf { page == 0 }, bio = "Bio".takeIf { page == 1 },
                                        artistName = "Test", releaseSaved = false, isReleasePlaying = false,
                                        onReleaseClick = {}, onReleasePlay = {}, onReleaseSave = {}, onBioClick = {},
                                        modifier = Modifier.drawWithContent {
                                            drawContent()
                                            if (glass.backdropReady && size.minDimension > 0f) {
                                                val bit = (if (night) 6 else 0) + selected.ordinal * 2 + page
                                                drawn.getAndUpdate { it or (1 shl bit) }
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            activity.addContentView(view, android.view.ViewGroup.LayoutParams(-1, -1))
        }
        try {
            for (night in listOf(false, true)) {
                for (style in listOf(MiniLens.Soft, MiniLens.Deep, MiniLens.Frost)) {
                    inst.runOnMainSync { dark.value = night; mode.value = style }
                    val expected = 3 shl ((if (night) 6 else 0) + style.ordinal * 2)
                    val limit = android.os.SystemClock.uptimeMillis() + 7000
                    while ((drawn.get() and expected) != expected && android.os.SystemClock.uptimeMillis() < limit)
                        android.os.SystemClock.sleep(100)
                    assertEquals("Both cards, dark=$night, $style", expected, drawn.get() and expected)
                }
            }
        } finally { inst.runOnMainSync { activity.finish() } }
    }

    @Test fun actualPickerLimitsAndDrawer() {
        assumeTrue(context.packageName.endsWith(".ia2home6"))
        val inst = InstrumentationRegistry.getInstrumentation()
        val activity = inst.startActivitySync(android.content.Intent(context, MainActivity::class.java)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        android.os.SystemClock.sleep(4500)
        val meta = com.mochyy.mochymusic.models.MediaMetadata("local", "X", emptyList(), 4)
        val picker = VersePicker()
        val lines = listOf("A", "B".repeat(250), "C").mapIndexed { index, text ->
            com.mochyy.mochymusic.lyrics.LyricsEntry(index * 1500L, text)
        }
        val drew = java.util.concurrent.atomic.AtomicBoolean()
        try {
            inst.runOnMainSync {
                fun toggle(i: Int) = picker.toggle(context, i,
                    com.mochyy.mochymusic.ui.player.ShownLyric(lines[i], null, null, null))
                toggle(0)
                assertTrue(picker.canSend)
                toggle(1)
                assertFalse(picker.canSend)
                assertEquals(setOf(0), picker.choices.keys)
                toggle(2)
                assertTrue(picker.canSend)
                picker.prepare(meta, lines, true, 0L)
                val card = checkNotNull(picker.request)
                assertTrue(card.lines[1].isGap)
                val view = androidx.compose.ui.platform.ComposeView(activity)
                view.setContent {
                    val source = androidx.compose.runtime.remember { GlassState() }
                    Box(Modifier.fillMaxSize()) {
                        Box(Modifier.matchParentSize().glassRoot(source).background(Color.DarkGray))
                        VerseSheet(meta, source.hazeState, card, picker::back, Modifier.drawWithContent {
                            drawContent()
                            if (size.minDimension > 0f) drew.set(true)
                        })
                    }
                }
                activity.addContentView(view, android.view.ViewGroup.LayoutParams(-1, -1))
            }
            android.os.SystemClock.sleep(3500)
            assertTrue("No drawer draw", drew.get())
            inst.runOnMainSync { picker.back() }
            assertFalse(picker.active)
            assertNull(picker.request)
        } finally { inst.runOnMainSync { activity.finish() } }
    }
}
