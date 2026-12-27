package com.mochyy.mochymusic

import android.graphics.BitmapFactory
import com.mochyy.mochymusic.homepicks.*
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.*
import com.mochyy.mochymusic.ui.player.PlayerMarquee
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
        assumeTrue(context.packageName.endsWith(".ia2home4"))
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

    @Test fun twoPlayerLinesCompleteIndependentTrips() {
        assumeTrue(context.packageName.endsWith(".ia2home4"))
        val inst = InstrumentationRegistry.getInstrumentation()
        val activity = inst.startActivitySync(android.content.Intent(context, MainActivity::class.java)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        android.os.SystemClock.sleep(4500)
        val positions = java.util.concurrent.atomic.AtomicIntegerArray(3)
        inst.runOnMainSync {
            val view = androidx.compose.ui.platform.ComposeView(activity)
            view.setContent {
                Column(Modifier.padding(top = 48.dp)) {
                    // At 32 dp/s, 16 dp overflows twice while 192 dp is still travelling.
                    listOf(116, 292, 48).forEachIndexed { i, width ->
                        PlayerMarquee(i, Modifier.width(100.dp)) {
                            Box(Modifier.width(width.dp).height(32.dp).onGloballyPositioned {
                                positions.set(i, it.positionInRoot().x.toInt())
                            })
                        }
                    }
                }
            }
            activity.addContentView(view, android.view.ViewGroup.LayoutParams(-1, -1))
        }
        try {
            var returns = 0
            var departed = false
            var previousLong = 0
            val until = android.os.SystemClock.elapsedRealtime() + 14000
            while (returns < 2 && android.os.SystemClock.elapsedRealtime() < until) {
                android.os.SystemClock.sleep(50)
                val long = positions.get(1)
                if (positions.get(0) < -6) departed = true
                if (departed && positions.get(0) == 0) {
                    assertTrue("long line must continue moving", long < previousLong)
                    previousLong = long
                    departed = false
                    returns++
                }
                assertEquals(0, positions.get(2))
            }
            assertEquals(2, returns)
        } finally {
            inst.runOnMainSync { activity.finish() }
        }
    }
}
