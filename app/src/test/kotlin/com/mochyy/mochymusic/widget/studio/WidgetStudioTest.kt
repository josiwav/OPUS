package com.mochyy.mochymusic.widget.studio

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import javax.imageio.ImageIO
import javax.xml.parsers.DocumentBuilderFactory

class WidgetStudioTest {
    @Test fun everyDesignHasItsOwnHomeScreenProviderAndPreview() {
        val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        val manifest = xml.parse(File("src/main/AndroidManifest.xml")).getElementsByTagName("receiver")
        val names = (0 until manifest.length).map { manifest.item(it).attributes.getNamedItem("android:name").nodeValue }
        assertEquals(16,Design.entries.size)
        assertEquals(Design.entries.toSet(),providers.keys)
        assertEquals(listOf("W11-A","W11-B","W11-C","W11-D"),Design.entries.map { it.code }.filter { it.startsWith("W11") })
        val previews = providers.map { (design, provider) ->
            assertTrue(names.contains(".widget.studio." + provider.simpleName))
            val name = "opus_" + design.name.lowercase()
            val config = xml.parse(File("src/main/res/xml/" + name + ".xml")).documentElement
            assertEquals("home_screen",config.getAttribute("android:widgetCategory"))
            assertEquals("@drawable/" + name,config.getAttribute("android:previewImage"))
            val image = ImageIO.read(File("src/main/res/drawable-nodpi/" + name + ".png"))
            assertEquals(design.ratio,image.width.toFloat()/image.height,0.01f)
            assertEquals(0,image.getRGB(0,0) ushr 24)
            image.getRGB(0,0,image.width,image.height,null,0,image.width).contentHashCode()
        }
        assertEquals(16,previews.distinct().size)
    }

    @Test fun missingStateDoesNotShowInventedTimesOrQueue() {
        val empty = Frame()
        assertFalse(empty.live)
        assertTrue(empty.queue.isEmpty())
        assertEquals("–:––",empty.elapsed)
        val live = empty.copy(song=Track("test","local","",null,-1),position=65000)
        assertEquals("1:05",live.elapsed)
        assertEquals(0f,live.progress)
        assertEquals("–:––",live.total)
        assertEquals("–:––",live.remaining)
    }

    @Test fun progressNeverOverflowsAndRemainingDoesNotGoNegative() {
        val frame = Frame(song=Track("test","local","",null,180000),position=45000)
        assertEquals(0.25f,frame.progress)
        assertEquals("−2:15",frame.remaining)
        assertEquals("3:00",frame.total)
        val late = frame.copy(position=181500)
        assertEquals(1f,late.progress)
        assertEquals("−0:00",late.remaining)
    }
}
