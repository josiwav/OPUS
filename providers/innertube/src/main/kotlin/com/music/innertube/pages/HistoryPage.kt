package com.music.innertube.pages

import com.music.innertube.models.MusicResponsiveListItemRenderer
import com.music.innertube.models.MusicShelfRenderer
import com.music.innertube.models.SongItem
import com.music.innertube.models.getItems

data class HistoryPage(
    val sections: List<HistorySection>?,
) {
    data class HistorySection(
        val title: String,
        val songs: List<SongItem>
    )

    companion object {
        // null for a shelf with no title; one shelf like that used to fail the whole history
        fun fromMusicShelfRenderer(renderer: MusicShelfRenderer): HistorySection? {
            val title = renderer.title?.runs?.joinToString("") { it.text }?.takeIf { it.isNotBlank() } ?: return null
            return HistorySection(title = title, songs = songsOf(renderer.contents.orEmpty()))
        }

        fun songsOf(contents: List<MusicShelfRenderer.Content>): List<SongItem> =
            contents.getItems().mapNotNull { fromMusicResponsiveListItemRenderer(it) }

        private fun fromMusicResponsiveListItemRenderer(renderer: MusicResponsiveListItemRenderer): SongItem? =
            AlbumPage.getSong(renderer)
    }
}
