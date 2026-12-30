package com.music.innertube.pages

import com.music.innertube.models.Album
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ReleaseKind
import com.music.innertube.models.declaredReleaseKind
import com.music.innertube.models.Artist
import com.music.innertube.models.MusicResponsiveHeaderRenderer
import com.music.innertube.models.MusicResponsiveListItemRenderer
import com.music.innertube.models.SongItem
import com.music.innertube.models.Run
import com.music.innertube.models.MusicTwoRowItemRenderer
import com.music.innertube.models.response.BrowseResponse
import com.music.innertube.models.splitBySeparator
import com.music.innertube.utils.parseTime

data class AlbumPage(
    val album: AlbumItem,
    val songs: List<SongItem>,
    val otherVersions: List<AlbumItem>,
    val releasesForYou: List<AlbumItem> = emptyList(),
    val description: String? = null,
    val descriptionRuns: List<com.music.innertube.models.Run>? = null,
    // Keep both provider listings for OPUS's strict favourite and playback identity checks.
    val editionSongs: List<SongItem>? = null,
    val backingSongs: List<SongItem>? = null,
) {
    companion object {
        // Adapted from TeamBitChord/BitChord 7709344, InnertubeParser and YtMusicRepository (GPL-3.0).
        fun getPlaylistId(response: BrowseResponse): String? {
            val play = getHeader(response)?.buttons?.firstNotNullOfOrNull {
                it.musicPlayButtonRenderer?.playNavigationEndpoint?.anyWatchEndpoint?.playlistId
            } ?: response.header?.musicDetailHeaderRenderer?.menu?.menuRenderer?.topLevelButtons
                ?.firstNotNullOfOrNull { it.buttonRenderer?.navigationEndpoint?.anyWatchEndpoint?.playlistId }
            val canonical = response.microformat?.microformatDataRenderer?.urlCanonical
                ?.substringAfter('?', "")?.split('&')?.firstOrNull { it.startsWith("list=") }?.removePrefix("list=")
            return (play?.takeIf { it.isNotBlank() } ?: canonical)?.removePrefix("VL")?.takeIf { it.isNotBlank() }
        }

        fun getTitle(response: BrowseResponse): String? {
            val title = getHeader(response)?.title ?: response.header?.musicDetailHeaderRenderer?.title
            return title?.runs?.joinToString("") { it.text }?.takeIf { it.isNotBlank() }
        }

        fun getReleaseKind(response: BrowseResponse, id: String): ReleaseKind = declaredReleaseKind(
            id, getTitle(response).orEmpty(),
            getHeader(response)?.subtitle ?: response.header?.musicDetailHeaderRenderer?.subtitle,
        )

        fun getYear(response: BrowseResponse): Int? {
            val title = getHeader(response)?.subtitle ?: response.header?.musicDetailHeaderRenderer?.subtitle
            return title?.runs?.lastOrNull()?.text?.toIntOrNull()
        }

        fun getThumbnail(response: BrowseResponse): String? {
            return getHeader(response)?.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl()
                ?: response.background?.musicThumbnailRenderer?.getThumbnailUrl() ?: response.header?.musicDetailHeaderRenderer?.thumbnail
                ?.croppedSquareThumbnailRenderer?.getThumbnailUrl()
        }

        fun getArtists(response: BrowseResponse): List<Artist> {
            val credits = getHeader(response)?.straplineTextOne?.runs
                ?: response.header?.musicDetailHeaderRenderer?.subtitle?.runs?.splitBySeparator()?.getOrNull(1)
            return songCredits(listOf(credits.orEmpty()))
        }

        private fun getHeader(response: BrowseResponse): MusicResponsiveHeaderRenderer? {
            val tabs = response.contents?.singleColumnBrowseResultsRenderer?.tabs
                ?: response.contents?.twoColumnBrowseResultsRenderer?.tabs
            return tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents
                ?.firstNotNullOfOrNull { it.musicResponsiveHeaderRenderer }
        }

        fun editionShelf(response: BrowseResponse): com.music.innertube.models.MusicShelfRenderer? {
            val tabs = response.contents?.singleColumnBrowseResultsRenderer?.tabs ?: response.contents?.twoColumnBrowseResultsRenderer?.tabs
            return response.contents?.twoColumnBrowseResultsRenderer?.secondaryContents?.sectionListRenderer?.contents
                ?.firstNotNullOfOrNull { it.musicShelfRenderer }
                ?: tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents
                    ?.firstNotNullOfOrNull { it.musicShelfRenderer }
        }

        fun playlistShelf(response: BrowseResponse): com.music.innertube.models.MusicPlaylistShelfRenderer? {
            val columns = response.contents?.twoColumnBrowseResultsRenderer
            val tabs = response.contents?.singleColumnBrowseResultsRenderer?.tabs ?: columns?.tabs
            return columns?.secondaryContents?.sectionListRenderer?.contents?.firstNotNullOfOrNull { it.musicPlaylistShelfRenderer }
                ?: tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents
                    ?.firstNotNullOfOrNull { it.musicPlaylistShelfRenderer }
        }

        fun selectSongs(edition: List<SongItem>, backing: List<SongItem>?): List<SongItem> {
            if (backing.isNullOrEmpty() || backing.size < edition.size) return edition
            val byId = edition.associateBy { it.id }
            return backing.map { row ->
                val source = byId[row.id] ?: return@map row
                row.copy(
                    artists = orderRecordingCredits(row.id, row.artists, source.artists),
                    thumbnail = row.thumbnail.ifBlank { source.thumbnail },
                    duration = row.duration ?: source.duration,
                    creditsBrowseId = row.creditsBrowseId ?: source.creditsBrowseId,
                    catalogueAudioId = row.catalogueAudioId ?: source.catalogueAudioId,
                    musicVideoType = row.musicVideoType ?: source.musicVideoType,
                )
            }
        }

        private val tally = Regex(
            """[\d.,]+\s*(?:[KMB]|mil)?\s+(?:plays|views|likes|songs|tracks|subscribers|reproducciones|visualizaciones|vistas|escuchas)\b.*""",
            RegexOption.IGNORE_CASE,
        )
        private val types = setOf("song", "video", "album", "single", "ep", "artist", "playlist", "podcast", "episode",
            "canción", "vídeo", "álbum", "sencillo", "artista", "episodio")

        fun getSong(renderer: MusicTwoRowItemRenderer): SongItem? {
            val endpoint = renderer.navigationEndpoint.watchEndpoint ?: return null
            val id = endpoint.videoId ?: return null
            val runs = renderer.subtitle?.runs.orEmpty()
            val segments = runs.splitBySeparator()
            return SongItem(
                id = id,
                title = renderer.title.runs?.joinToString("") { it.text }?.ifBlank { null } ?: return null,
                artists = orderRecordingCredits(id, songCredits(segments, artistSegment(segments))),
                album = linkedAlbum(runs),
                duration = runs.lastOrNull()?.text?.parseTime(),
                thumbnail = renderer.thumbnailRenderer.musicThumbnailRenderer?.getThumbnailUrl().orEmpty(),
                musicVideoType = renderer.musicVideoType,
                creditsBrowseId = PageHelper.trackCreditsBrowseId(renderer.menu),
                explicit = renderer.subtitleBadges?.any { it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE" } == true,
                endpoint = endpoint,
            )
        }

        private fun artistSegment(segments: List<List<Run>>) = segments.indexOfFirst { segment ->
            val text = segment.joinToString("") { it.text }.trim()
            text.isNotBlank() && text.lowercase() !in types && !text.matches(tally) && text.parseTime() == null
        }

        fun getSong(
            renderer: MusicResponsiveListItemRenderer,
            album: AlbumItem? = null,
            fallbackArtist: Artist? = null,
        ): SongItem? {
            val libraryTokens = PageHelper.extractLibraryTokensFromMenuItems(renderer.menu?.menuRenderer?.items)

            val play = renderer.overlay?.musicItemThumbnailOverlayRenderer?.content
                ?.musicPlayButtonRenderer?.playNavigationEndpoint
            val recordingId = renderer.playlistItemData?.videoId?.takeIf(String::isNotBlank)
                ?: play?.anyWatchEndpoint?.videoId ?: renderer.navigationEndpoint?.anyWatchEndpoint?.videoId ?: return null
            val audioId = play?.anyWatchEndpoint?.videoId?.takeIf {
                album != null && play.musicVideoType == "MUSIC_VIDEO_TYPE_ATV"
            }
            val columns = renderer.flexColumns.map { it.musicResponsiveListItemFlexColumnRenderer.text?.runs.orEmpty() }
            val title = columns.firstOrNull()?.joinToString("") { it.text }?.trim()?.ifEmpty { null } ?: return null
            val secondary = columns.getOrNull(1).orEmpty().splitBySeparator()
            val groups = secondary + columns.drop(2).flatMap { it.splitBySeparator() }
            val artists = songCredits(groups, if (fallbackArtist == null) artistSegment(secondary) else null)
                .ifEmpty {
                    // An album credit by itself is not a track credit. Some shelves expose
                    // the track artist ID only through that row's "Go to artist" action.
                    val ids = renderer.menu?.menuRenderer?.items.orEmpty().mapNotNull {
                        it.menuNavigationItemRenderer?.takeIf { action -> action.icon.iconType == "ARTIST" }
                            ?.navigationEndpoint?.browseEndpoint?.browseId?.takeIf { id -> id.isYouTubeArtistProfileId() }
                    }
                    val profiles = album?.artists.orEmpty() + listOfNotNull(fallbackArtist)
                    if (ids.isEmpty()) listOfNotNull(fallbackArtist)
                    else ids.mapNotNull { id -> profiles.firstOrNull { it.id == id } }
                }
            return SongItem(
                id = recordingId,
                title = title,
                artists = orderRecordingCredits(recordingId, artists),
                album = album?.let { Album(it.title, it.browseId) } ?: linkedAlbum(groups.flatten()),
                duration = secondary.lastOrNull()?.joinToString("") { it.text }?.parseTime()
                    ?: renderer.fixedColumns?.firstNotNullOfOrNull { column ->
                        column.musicResponsiveListItemFlexColumnRenderer.text?.runs?.joinToString("") { it.text }?.parseTime()
                    },
                musicVideoType = renderer.musicVideoType,
                thumbnail = renderer.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl() ?: album?.thumbnail.orEmpty(),
                explicit = renderer.badges?.find {
                    it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE"
                } != null,
                endpoint = play?.watchEndpoint,
                setVideoId = renderer.playlistItemData?.playlistSetVideoId,
                historyRemoveToken = renderer.menu?.menuRenderer?.items?.find {
                    it.menuServiceItemRenderer?.icon?.iconType == "REMOVE_FROM_HISTORY"
                }?.menuServiceItemRenderer?.serviceEndpoint?.feedbackEndpoint?.feedbackToken,
                libraryAddToken = libraryTokens.addToken,
                libraryRemoveToken = libraryTokens.removeToken,
                creditsBrowseId = PageHelper.trackCreditsBrowseId(renderer.menu),
                catalogueAudioId = audioId,
            )
        }
    }
}

internal fun linkedAlbum(runs: List<Run>): Album? = runs.firstNotNullOfOrNull { run ->
    run.navigationEndpoint?.browseEndpoint?.takeIf {
        it.isAlbumEndpoint || it.browseId.startsWith("MPRE") || it.browseId.startsWith("FEmusic_library_privately_owned_release_detail")
    }?.let { Album(run.text, it.browseId) }
}
