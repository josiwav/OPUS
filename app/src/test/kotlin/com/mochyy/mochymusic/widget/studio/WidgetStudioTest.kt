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
            assertEquals(if (design.wide) "4" else "2",config.getAttribute("android:targetCellWidth"))
            assertEquals("2",config.getAttribute("android:targetCellHeight"))
            assertEquals("none",config.getAttribute("android:resizeMode"))
            assertEquals("home_screen",config.getAttribute("android:widgetCategory"))
            assertEquals("@drawable/" + name,config.getAttribute("android:previewImage"))
            val image = ImageIO.read(File("src/main/res/drawable-nodpi/" + name + ".png"))
            assertEquals(design.ratio,image.width.toFloat()/image.height,0.01f)
            assertEquals(0,image.getRGB(0,0) ushr 24)
            image.getRGB(0,0,image.width,image.height,null,0,image.width).contentHashCode()
        }
        assertEquals(16,previews.distinct().size)
    }

    @Test fun catalogIsCompleteAndFiltersAreDisjoint() {
        val squares = Format.SQUARE.designs
        val wide = Format.WIDE.designs
        assertEquals(8,squares.size)
        assertEquals(8,wide.size)
        assertEquals(Design.W01,squares.first())
        assertEquals(Design.W13,wide.first())
        assertEquals(Format.ALL.designs,squares + wide)
        assertEquals(Design.entries.toSet(),Format.ALL.designs.toSet())
        assertTrue(squares.takeLast(4).all { it.name.startsWith("W11") })
    }

    @Test fun onlyCurrentCueAndVisibleOutputAffectTheFrame() {
        val active = Frame(synced=true,lines=listOf("past","current","next"))
        for (design in listOf(Design.W02,Design.W09)) {
            val face = active.forDesign(design)
            assertEquals(listOf("","current",""),face.lines)
            assertEquals(face,active.copy(lines=listOf("a","current","b")).forDesign(design))
        }
        val connected = active.copy(headphones=true)
        assertEquals(active.forDesign(Design.W13),connected.forDesign(Design.W13))
        assertNotEquals(active.forDesign(Design.W01),connected.forDesign(Design.W01))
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

    @Test fun onlyRelevantChangesInvalidateTheFace() {
        val track = Track("id","Track","Artist",null,90_000,index=0)
        val active = Frame(song=track, playing=true, position=2000, queue=listOf(track),
            lines=listOf("00:01","00:02","00:03"), synced=true, source=Source.LOCAL)
        val tick = active.copy(position=3000,clock="01:32")
        assertEquals(active.forDesign(Design.W09),tick.forDesign(Design.W09))
        assertNotEquals(active.forDesign(Design.W02),tick.forDesign(Design.W02))
        val change = active.copy(lines=listOf("00:02","00:03","00:04"))
        assertEquals(setOf(Design.W02,Design.W09),Design.entries.filter {
            active.forDesign(it) != change.forDesign(it)
        }.toSet())
        assertEquals(listOf(track),active.forDesign(Design.W11B).queue)
        assertTrue(active.forDesign(Design.W11A).queue.isEmpty())
    }

    @Test fun navigationCannotBeMistakenForTransport() {
        assertEquals(setOf(Action.LYRICS,Action.OUTPUT,Action.PLAYER,Action.EQUALIZER,
            Action.SHARE,Action.VINTAGE_LIBRARY,Action.VINTAGE_PLAYER),destinations)
        assertFalse(Action.TOGGLE in destinations)
        assertFalse(Action.TRACK in destinations)
    }

    @Test fun accessibleLabelsOnlyAnnounceRealMeasurements() {
        val frame = Frame(song=Track("id","Track","Artist",null,90000),position=61000,
            lines=listOf("previous","current","next"),synced=true)
        for (d in Design.entries) {
            val description = frame.forDesign(d).accessibleLabel(d)
            assertFalse(description.contains("0:00"))
            assertEquals(d != Design.W01 && d != Design.W09, description.contains("1:01"))
            assertEquals(d == Design.W02 || d == Design.W09, description.contains("current"))
        }
    }

    @Test fun pausedStateAlwaysStopsMotion() {
        val active = Frame(playing=true)
        for (d in Design.entries) {
            assertNotEquals(active.forDesign(d),active.copy(playing=false).forDesign(d))
        }
    }
}
