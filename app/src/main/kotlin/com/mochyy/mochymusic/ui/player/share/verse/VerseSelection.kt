// Adapted from TeamBitChord/BitChord 7709344 (GPL-3.0). See NOTICE.
package com.mochyy.mochymusic.ui.player.share.verse

import com.mochyy.mochymusic.lyrics.LyricsEntry

internal data class LyricsShareLine(
    val text: String,
    val subText: String?,
    val isGap: Boolean = false,
    val startMs: Long? = null,
    val endMs: Long? = null,
    val timing: LyricLine? = null,
)

internal const val SHARE_CARD_CHAR_BUDGET = 250

internal fun fitsOnCard(taken: Int, text: String?): Boolean =
    !text.isNullOrBlank() && taken + text.length <= SHARE_CARD_CHAR_BUDGET

internal fun LyricsEntry.forShare(offsetMs: Long): LyricLine {
    val stamps = words.orEmpty().mapNotNull { word ->
        val start = (word.startTime * 1000).toLong() - offsetMs
        val end = (word.endTime * 1000).toLong() - offsetMs
        if (word.text.isBlank() || end <= start || end <= 0) return@mapNotNull null
        val pieces = mutableListOf<LyricSyllable>()
        var cursor = 0
        syllables.orEmpty().forEach { syllable ->
            if (syllable.startTime < word.startTime || syllable.startTime >= word.endTime) return@forEach
            val text = syllable.text.trim()
            val at = word.text.indexOf(text, cursor)
            if (at < 0 || text.isEmpty()) return@forEach
            cursor = at + text.length
            pieces += LyricSyllable((syllable.startTime * 1000).toLong() - offsetMs,
                (syllable.endTime * 1000).toLong() - offsetMs, at, cursor)
        }
        LyricWord(start.coerceAtLeast(0), end, word.text, LyricSyllable.normalized(pieces, word.text.length))
    }
    return LyricLine((time - offsetMs).coerceAtLeast(0), text, stamps, stamps.lastOrNull()?.endMs)
}

internal fun selectedVerses(
    source: List<LyricLine>,
    subLines: Map<Int, String?>,
    picks: Set<Int>,
    synced: Boolean,
): List<LyricsShareLine> {
    val chosen = picks.sorted().filter { source.getOrNull(it)?.text?.isNotBlank() == true }
    if (chosen.sumOf { source[it].text.length } > SHARE_CARD_CHAR_BUDGET) return emptyList()
    return buildList<LyricsShareLine> {
        chosen.forEachIndexed { position, index ->
            val prevIndex = if (position > 0) chosen[position - 1] else -1
            val isSkipped = position > 0 && index > prevIndex + 1
            val prevWindow = if (position > 0 && synced) singWindow(source, prevIndex, index) else null
            val gapStart: Long? = prevWindow?.second
            val currStart: Long? = source.getOrNull(index)?.timeMs?.coerceAtLeast(0L)
            val hasInterlude = synced && gapStart != null && currStart != null && (currStart - gapStart) >= 1_500L

            if (isSkipped || hasInterlude) {
                val gStart: Long?
                val gEnd: Long?
                if (synced && gapStart != null && currStart != null && currStart > gapStart) {
                    val dur = currStart - gapStart
                    if (dur <= MAX_GAP_SHARE_MS) {
                        gStart = gapStart
                        gEnd = currStart
                    } else {

                        gStart = currStart - MAX_GAP_SHARE_MS
                        gEnd = currStart
                    }
                } else {
                    gStart = null
                    gEnd = null
                }
                add(LyricsShareLine(text = "", subText = null, isGap = true, startMs = gStart, endMs = gEnd))
            }
            val line = source.getOrNull(index) ?: return@forEachIndexed
            val sub = subLines[index]
            val window = if (synced) singWindow(source, index, chosen.getOrNull(position + 1)) else null
            add(
                LyricsShareLine(
                    text = line.text,
                    subText = sub?.takeIf { it.isNotBlank() && it != line.text },
                    startMs = window?.first,
                    endMs = window?.second,
                    timing = line.takeIf { synced },
                ),
            )
        }
    }.filter { it.isGap || it.text.isNotBlank() }

}
internal fun singWindow(lines: List<LyricLine>, index: Int, nextPicked: Int?): Pair<Long, Long>? {
    val line = lines.getOrNull(index) ?: return null
    val start = line.timeMs.coerceAtLeast(0L)
    val nextStamp = lines.getOrNull(index + 1)?.timeMs?.takeIf { it > start }
    val sungUntil = line.sungUntilMs?.takeIf { it > start }
    val hasInterlude = sungUntil != null && nextStamp != null && (nextStamp - sungUntil) >= 3_000L

    val end = if (nextPicked == index + 1 && nextStamp != null && !hasInterlude) {
        nextStamp
    } else {
        val tail = sungUntil?.plus(SHARE_TAIL_MS)
            ?: nextStamp
            ?: (start + SHARE_LINE_FALLBACK_MS)
        minOf(tail, nextStamp ?: Long.MAX_VALUE, start + SHARE_LINE_MAX_MS)
    }
    return start to end
}

private const val SHARE_TAIL_MS = 600L

private const val SHARE_LINE_FALLBACK_MS = 5_000L

private const val SHARE_LINE_MAX_MS = 9_000L

private const val MAX_GAP_SHARE_MS = 20_000L
internal class ShareTimeline(

    val segments: List<Pair<Long, Long>>,

    val windows: List<LineWindow>,
    val durationMs: Long,
) {

    fun trackMsAt(outputUs: Long): Long {
        var left = (outputUs / 1000).coerceAtLeast(0L)
        for ((start, end) in segments) {
            val length = end - start
            if (left < length) return start + left
            left -= length
        }
        return segments.lastOrNull()?.second ?: 0L
    }
}

internal class LineWindow(val line: Int, val fromUs: Long, val toUs: Long)

internal fun shareTimeline(lines: List<LyricsShareLine>): ShareTimeline? {
    val segments = mutableListOf<Pair<Long, Long>>()
    val windows = mutableListOf<LineWindow>()
    var cursor = 0L
    lines.forEachIndexed { index, line ->
        val start: Long = line.startMs
            ?: (if (line.isGap) lines.take(index).lastOrNull { !it.isGap && (it.endMs != null || it.startMs != null) }?.let { it.endMs ?: it.startMs } else null)
            ?: return@forEachIndexed

        val rawEnd: Long = line.endMs
            ?: (if (line.isGap) lines.drop(index + 1).firstOrNull { !it.isGap && it.startMs != null }?.startMs else null)
            ?: return@forEachIndexed

        val room = MAX_SHARE_MS - cursor
        if (room <= MIN_LINE_MS) return@forEachIndexed
        val end = minOf(rawEnd, start + room)
        if (end - start < MIN_LINE_MS) return@forEachIndexed
        val last = segments.lastOrNull()
        if (last != null && last.second == start) {
            segments[segments.lastIndex] = last.first to end
        } else {
            segments += start to end
        }
        windows += LineWindow(index, cursor * 1000, (cursor + end - start) * 1000)
        cursor += end - start
    }
    return if (windows.isEmpty()) null else ShareTimeline(segments, windows, cursor)
}

private const val MAX_SHARE_MS = 180_000L

private const val MIN_LINE_MS = 300L
