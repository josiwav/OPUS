package com.mochyy.mochymusic.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.lyrics.GoogleTranslateEngine
import com.mochyy.mochymusic.utils.OfflineMode
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.coroutineContext
import java.util.Locale

internal fun musicDescriptionLanguage(locale: Locale): String = when {
    locale.language == "zh" && (locale.script == "Hant" || locale.country in setOf("TW", "HK", "MO")) -> "zh-TW"
    locale.language == "zh" -> "zh-CN"
    locale.language == "he" -> "iw"
    else -> locale.language
}

private data class DescriptionKey(val entity: String, val source: String, val text: String, val locale: String)

private val translatedDescriptions = object : LinkedHashMap<DescriptionKey, String>(32, .75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<DescriptionKey, String>?) = size > 48
}

/** Uses the existing translator for public descriptions only. The provider's original stays intact. */
@Composable
internal fun localizedMusicDescription(
    entity: String,
    source: String,
    original: String?,
    publicText: Boolean,
    sourceLanguage: String? = null,
): String? {
    if (original.isNullOrBlank() || !publicText) return original
    val locale = LocalConfiguration.current.locales[0] ?: Locale.ENGLISH
    val target = musicDescriptionLanguage(locale)
    val knownLanguage = sourceLanguage?.let { musicDescriptionLanguage(Locale.forLanguageTag(it)) }
    if (knownLanguage == target) return original
    val key = remember(entity, source, original, locale) { DescriptionKey(entity, source, original, locale.toLanguageTag()) }
    var translated by remember(key) {
        mutableStateOf(synchronized(translatedDescriptions) { translatedDescriptions[key] })
    }
    var failed by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key) {
        if (translated != null) return@LaunchedEffect
        if (OfflineMode.isOn || target.isBlank()) {
            failed = true
            return@LaunchedEffect
        }
        val result = withTimeoutOrNull(20_000) {
            // Separate paragraphs and cap each input to the existing engine's safe request size.
            val blocks = original.split("\n\n").flatMap { paragraph ->
                if (paragraph.length <= 1_450) listOf(paragraph)
                else paragraph.chunked(1_450)
            }
            GoogleTranslateEngine.translate(blocks, target, knownLanguage ?: "auto")?.joinToString("\n\n")
        }
        coroutineContext.ensureActive()
        if (result.isNullOrBlank()) {
            failed = true
        } else {
            val display = if (result.split(Regex("\\s+")) == original.split(Regex("\\s+"))) original else result
            synchronized(translatedDescriptions) { translatedDescriptions[key] = display }
            translated = display
        }
    }
    return translated ?: if (failed) "${stringResource(R.string.module_settings_original)}\n\n$original" else original
}
