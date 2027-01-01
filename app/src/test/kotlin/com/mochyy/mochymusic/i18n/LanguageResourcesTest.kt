package com.mochyy.mochymusic.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Check the selector and localized format strings against the actual resource tree. */
class LanguageResourcesTest {
    private val resDir = listOf(File("src/main/res"), File("app/src/main/res"))
        .first { it.isDirectory }

    private fun children(file: File): List<Element> {
        val factory = DocumentBuilderFactory.newInstance().apply {
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        }
        val nodes = factory.newDocumentBuilder().parse(file).documentElement.childNodes
        return (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }
    }

    private fun values(folder: File): Map<String, Element> = folder.listFiles().orEmpty()
        .filter { it.extension == "xml" }
        .flatMap(::children)
        .filter { it.tagName in setOf("string", "plurals") && it.getAttribute("translatable") != "false" }
        .associateBy { it.getAttribute("name") }

    @Test fun `picker lists exactly the app translated resource locales`() {
        val array = children(File(resDir, "values/app_language_tags.xml"))
            .single { it.tagName == "string-array" && it.getAttribute("name") == "app_language_tags" }
        val nodes = array.childNodes
        val tags = (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }
            .map { it.textContent.trim() }
        val locales = resDir.listFiles().orEmpty()
            .filter { it.isDirectory && it.name.startsWith("values-") && values(it).isNotEmpty() }
            .map { folder ->
                val qualifier = folder.name.removePrefix("values-")
                val tag = if (qualifier.startsWith("b+")) qualifier.removePrefix("b+").replace('+', '-')
                    else qualifier.replace("-r", "-")
                when (tag) { "in" -> "id"; "iw" -> "he"; else -> tag }
            }.toSet() + "en"
        assertEquals("Duplicate language tags", tags.size, tags.toSet().size)
        assertEquals(locales, tags.toSet())
    }

    @Test fun sharedActionsWidgetsAndMixControlsAreAvailableInEverySelectableLanguage() {
        val required = setOf(
            "play", "pause", "next", "previous", "repeat", "shuffle", "lyrics", "queue", "album_art",
            "home", "your_library", "opus_vintage_mode", "search", "settings", "songs", "artists", "playlists", "albums", "done", "cancel", "history",
            "action_like", "action_remove_like", "play_next", "add_to_queue", "share", "add_to_playlist",
            "settings_playback_category", "settings_customisation_category", "settings_audio_lab_category",
            "integrations", "remove_download_playlist_confirm", "add_to_queue_desc", "play_next_desc",
            "settings_now_playing", "settings_app_behaviour", "settings_clear_search", "signal_unknown",
            "widget_np_next", "widget_np_previous", "filter_all", "profile_period_total", "n_song", "tv_song_count",
        ) + listOf("widget_gallery", "mixit_controls").flatMap { file ->
            children(File(resDir, "values/$file.xml")).map { it.getAttribute("name") }
        }
        val directories = resDir.listFiles().orEmpty().filter { it.isDirectory && it.name.startsWith("values-") }
        val keys = directories.associate { it.name to values(it).keys }
        for ((name, localized) in keys) {
            if (localized.isEmpty() || name == "values-en-rCA") continue
            val fallback = keys[name.substringBefore("-r")].orEmpty()
            val missing = required - localized - fallback
            assertTrue("$name missing $missing", missing.isEmpty())
        }
    }

    @Test fun translationsPreserveContentsAndArguments() {
        val defaults = values(File(resDir, "values"))
        val token = Regex("""%%|%n|%(?:(\d+)\$)?[-#+ 0,(<]*\d*(?:\.\d+)?([a-zA-Z])""")
        fun arguments(text: String): Set<Pair<Int, String>> {
            var implicit = 0
            return token.findAll(text).mapNotNull { m ->
                val type = m.groupValues[2].lowercase()
                if (type.isEmpty()) null else (m.groupValues[1].toIntOrNull() ?: ++implicit) to type
            }.toSet()
        }

        fun variants(element: Element): Map<String, String> {
            if (element.tagName == "string") return mapOf("" to element.textContent)
            val items = element.getElementsByTagName("item")
            return (0 until items.length).associate {
                val item = items.item(it) as Element
                item.getAttribute("quantity") to item.textContent
            }
        }

        val problems = mutableListOf<String>()
        resDir.listFiles().orEmpty().filter { it.isDirectory && it.name.startsWith("values-") }.forEach { dir ->
            for ((key, localized) in values(dir)) {
                val reference = defaults[key] ?: continue
                val source = variants(reference)
                val target = variants(localized)
                val id = "$dir/$key"
                if (source.containsKey("other") && "other" !in target) problems.add("$id missing other")
                for ((quantity, value) in target) {
                    val original = source[quantity] ?: source.getValue("other")
                    if (original.isNotBlank() && value.isBlank()) problems.add("$id [$quantity] empty")
                    if ((key.startsWith("onb_") || key.startsWith("tutorial_") ||
                            key in setOf("pause", "next", "app_language", "widget_np_next", "search_in_playlist")) &&
                        "\\n" !in original && "\\n" in value
                    ) problems.add("$id unexpected extra line")
                    // A fixed count may be implicit in the noun (e.g. the Arabic dual).
                    // English also spells out "1 minute" where other locales use %d.
                    val expected = arguments(original)
                    val actual = arguments(value)
                    val implicitNumber = quantity in setOf("zero", "one", "two") &&
                        (expected + actual) == setOf(1 to "d")
                    if (!implicitNumber && expected != actual) problems.add("$id [$quantity] $actual vs $expected")
                }
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test fun `Indonesian strings preserve the default format arguments`() {
        val english = values(File(resDir, "values"))
        val indonesian = values(File(resDir, "values-in"))
        val argument = Regex("%(?!%)(?:\\d+\\$)?[a-zA-Z]")
        fun placeholders(element: Element): List<String> {
            val text = if (element.tagName == "plurals") {
                val nodes = element.childNodes
                (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }
                    .first { it.getAttribute("quantity") == "other" }.textContent
            } else element.textContent
            return argument.findAll(text).map { it.value }.sorted().toList()
        }
        (english.keys intersect indonesian.keys).forEach { key ->
            val en = english.getValue(key)
            val id = indonesian.getValue(key)
            assertEquals("Type of $key", en.tagName, id.tagName)
            assertEquals("Formatting in $key", placeholders(en), placeholders(id))
        }
        assertTrue("Expected Indonesian resources", indonesian.size > 1000)
    }
}
