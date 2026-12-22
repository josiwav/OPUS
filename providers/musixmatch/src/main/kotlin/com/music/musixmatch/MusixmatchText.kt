package com.music.musixmatch

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import java.net.URLDecoder
import java.text.Normalizer
import java.util.Locale

// small text and json helpers the app api and the song page both read with

private val LatinDiacritics = Regex("""(?<=\p{IsLatin})\p{M}+""")
private val WordSeparators = Regex("""[^\p{L}\p{M}\p{N}]+""")

internal fun normalize(text: String): String =
    Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(LatinDiacritics, "")
        .let { Normalizer.normalize(it, Normalizer.Form.NFC) }
        .replace(WordSeparators, " ")
        .trim()

internal fun decodeUrl(value: String): String = runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)

internal fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject

internal fun JsonObject.string(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

internal fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.intOrNull

internal fun JsonObject.bool(key: String): Boolean? =
    (this[key] as? JsonPrimitive)?.let { it.booleanOrNull ?: it.intOrNull?.let { n -> n == 1 } }

private val FeaturedArtists = Regex("""\s*[(（\[]\s*(?:feat\.?|ft\.?|featuring)\s+[^)）\]]+[)）\]]\s*$""", RegexOption.IGNORE_CASE)
private val BilingualParenthesis = Regex("""^(.+?)\s*[(（\[](.+?)[)）\]]\s*$""")
private val BilingualSeparator = Regex("""\s+[-–—/|]\s+|\s*[／｜]\s*""")

internal fun titleKey(title: String): String = normalize(title.replace(FeaturedArtists, ""))

// Keep bilingual catalogue titles searchable by either script. Same-script suffixes may name a different edition.
internal fun titleVariants(title: String): List<String> {
    val variants = mutableListOf(title)
    val uncredited = title.replace(FeaturedArtists, "").trim()
    variants += uncredited
    val parts = BilingualParenthesis.find(uncredited)?.groupValues?.drop(1) ?: uncredited.split(BilingualSeparator)
    if (parts.size == 2) {
        val scripts = parts.map { part ->
            part.mapNotNull { char -> Character.UnicodeScript.of(char.code).takeIf { char.isLetter() } }.toSet()
        }
        val latin = setOf(Character.UnicodeScript.LATIN)
        if ((scripts[0] == latin && scripts[1].isNotEmpty() && Character.UnicodeScript.LATIN !in scripts[1]) ||
            (scripts[1] == latin && scripts[0].isNotEmpty() && Character.UnicodeScript.LATIN !in scripts[0])
        ) variants += parts
    }
    return variants.map { it.trim() }.filter { titleKey(it).isNotEmpty() }.distinct()
}
