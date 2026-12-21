// ArtistViewModel.kt

package com.mochyy.mochymusic.viewmodels

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.music.innertube.YouTube
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ReleaseKind
import com.music.innertube.models.SongItem
import com.music.innertube.models.filterExplicit
import com.music.innertube.models.filterVideoSongs
import com.music.innertube.models.filterYoutubeShorts
import com.music.innertube.pages.ArtistPage
import com.mochyy.mochymusic.canvas.AppleArtistEditorial
import com.mochyy.mochymusic.canvas.AppleMusicArtistBackgroundProvider
import com.mochyy.mochymusic.canvas.appleArtworkUrl
import com.mochyy.mochymusic.constants.HideExplicitKey
import com.mochyy.mochymusic.constants.HideVideoSongsKey
import com.mochyy.mochymusic.constants.HideYoutubeShortsKey
import com.mochyy.mochymusic.constants.ShowArtistVideoKey
import com.mochyy.mochymusic.db.MusicDatabase
import com.mochyy.mochymusic.db.entities.ArtistEntity
import com.mochyy.mochymusic.extensions.filterExplicit
import com.mochyy.mochymusic.extensions.filterExplicitAlbums
import com.mochyy.mochymusic.utils.ArtistImageResolver
import com.mochyy.mochymusic.utils.ArtistHeader
import com.mochyy.mochymusic.utils.ArtistBannerLook
import com.mochyy.mochymusic.utils.ArtistPageCache
import com.mochyy.mochymusic.utils.dataStore
import com.mochyy.mochymusic.utils.get
import com.mochyy.mochymusic.utils.reportException
import com.mochyy.mochymusic.ui.utils.resize
import com.mochyy.mochymusic.ui.component.displayReleaseKind
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import com.mochyy.mochymusic.artistvideo.ArtistVideoCanvasProvider
import com.mochyy.mochymusic.extensions.filterVideoSongs as filterVideoSongsLocal

/**
 * the card under the artist's buttons: their newest release, or, for an artist with none listed,
 * their top song. [album] or [song] is what the card's play and save act on.
 */
data class ArtistRelease(
    val title: String,
    val subtitle: String? = null,
    val trackCount: Int? = null,
    val thumbnailUrl: String?,
    val dateLabel: String?,
    val album: AlbumItem? = null,
    val song: SongItem? = null,
)

internal fun artistProfilePhotos(
    artistId: String,
    page: com.music.innertube.pages.ArtistPage?,
    stored: ArtistEntity?,
    appleProfilePhoto: String? = null,
): List<String> {
    val artistPage = page?.takeIf { it.artist.id == artistId }
    // Older versions also saved Apple album covers in this column.
    val savedPhoto = stored?.takeIf { it.id == artistId }?.thumbnailUrl
        ?.takeUnless { stored?.isLocal != true && it.contains(".mzstatic.com/") }
    return listOfNotNull(appleProfilePhoto, artistPage?.profilePhotoUrl, artistPage?.artist?.thumbnail, savedPhoto)
        .filter { it.isNotBlank() }
        .distinct()
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ArtistViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: MusicDatabase,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    val artistId = savedStateHandle.get<String>("artistId")!!

    // a page opened a moment ago comes straight back while the fresh copy loads
    private val _page = MutableStateFlow(ArtistPageCache.page(artistId))
    val page: StateFlow<ArtistPage?> = _page

    private val _loadFailed = MutableStateFlow(false)
    val loadFailed: StateFlow<Boolean> = _loadFailed

    private val _apple = MutableStateFlow<AppleArtistEditorial?>(null)
    val apple: StateFlow<AppleArtistEditorial?> = _apple

    // a song's canvas, only looked for when Apple has no motion for the banner
    private val _canvasMotion = MutableStateFlow<String?>(null)

    // null until apple and the canvas search have both answered, so the page knows whether the banner stays the bare photo
    private val _bannerLook = MutableStateFlow(ArtistPageCache.bannerLook(artistId))
    val bannerLook: StateFlow<ArtistBannerLook?> = _bannerLook

    private val _subscribed = MutableStateFlow<Boolean?>(null)
    val subscribed: StateFlow<Boolean?> = _subscribed

    val libraryArtist = database.artist(artistId)
        .stateIn(viewModelScope, SharingStarted.Lazily, null)
    val librarySongs = context.dataStore.data
        .map { (it[HideExplicitKey] ?: false) to (it[HideVideoSongsKey] ?: false) }
        .distinctUntilChanged()
        .flatMapLatest { (hideExplicit, hideVideoSongs) ->
            database.artistSongsPreview(artistId).map { it.filterExplicit(hideExplicit).filterVideoSongsLocal(hideVideoSongs) }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val libraryAlbums = context.dataStore.data
        .map { it[HideExplicitKey] ?: false }
        .distinctUntilChanged()
        .flatMapLatest { hideExplicit ->
            database.artistAlbumsPreview(artistId).map { it.filterExplicitAlbums(hideExplicit) }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val portrait = combine(_page, libraryArtist) { page, stored -> page to stored?.artist }
        .distinctUntilChanged().flatMapLatest { (page, stored) ->
            kotlinx.coroutines.flow.flow {
                val name = page?.artist?.title ?: stored?.name ?: return@flow
                val fallback = page?.profilePhotoUrl ?: page?.artist?.thumbnail ?: stored?.thumbnailUrl
                val portrait = ArtistImageResolver.resolve(artistId, name, fallback, page)
                emit(portrait.url)
                if (portrait.transient) {
                    kotlinx.coroutines.delay(31_000)
                    emit(ArtistImageResolver.resolve(artistId, name, fallback, page).url)
                }
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, ArtistImageResolver.rememberedApplePhoto(artistId))

    val header: StateFlow<ArtistHeader?> = combine(_page, libraryArtist, _apple, _canvasMotion, portrait) { page, library, apple, canvas, photo ->
        val name = page?.artist?.title ?: library?.artist?.name ?: return@combine null
        ArtistHeader(
            id = artistId,
            name = name,
            avatarUrl = photo?.resize(544, 544),
            bannerUrl = apple?.previewFrameUrl?.let { appleArtworkUrl(it, 1200, 1200) }
                ?: photo?.resize(1200, 1200)
                ?: apple?.bannerUrl?.let { appleArtworkUrl(it, 2400, 600) },
            motionUrl = apple?.motionSquareUrl ?: apple?.motionVideoUrl ?: canvas,
            logoUrl = apple?.logoUrl?.let { url ->
                val aspect = apple?.logoAspect ?: 3f
                appleArtworkUrl(url, 900, (900 / aspect).toInt().coerceAtLeast(1), format = "webp")
            },
            logoAspect = apple?.logoAspect,
        ).also(ArtistPageCache::putHeader)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ArtistPageCache.header(artistId))

    val release: StateFlow<ArtistRelease?> = combine(_page, _apple) { page, apple ->
        page?.let { pickRelease(it, apple) }
    }.distinctUntilChanged().transformLatest { release ->
        emit(release)
        val album = release?.album ?: return@transformLatest
        if (album.releaseKind != ReleaseKind.UNKNOWN) return@transformLatest
        val saved = database.album(album.browseId).first()?.album?.displayReleaseKind()
        val kind = saved?.takeUnless { it == ReleaseKind.UNKNOWN } ?: withTimeoutOrNull(5_000) {
            YouTube.album(album.browseId, withSongs = false).getOrNull()?.album?.releaseKind
        } ?: ReleaseKind.UNKNOWN
        if (kind != ReleaseKind.UNKNOWN) emit(release.copy(album = album.copy(releaseKind = kind)))
    }.stateIn(viewModelScope, SharingStarted.Lazily, null)

    /** whether the newest release is in the library, for the card's + button */
    val releaseSaved: StateFlow<Boolean> = release
        .flatMapLatest { rel ->
            val id = rel?.album?.browseId
            if (id == null) kotlinx.coroutines.flow.flowOf(false)
            else database.album(id).map { it?.album?.bookmarkedAt != null }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    init {
        viewModelScope.launch {
            context.dataStore.data
                .map {
                    Triple(
                        it[HideExplicitKey] ?: false,
                        it[HideVideoSongsKey] ?: false,
                        it[HideYoutubeShortsKey] ?: true
                    )
                }
                .distinctUntilChanged()
                .collect {
                    fetchArtistsFromYTM()
                }
        }

        // Apple only needs the name, so it starts as soon as the library or YouTube has one
        viewModelScope.launch {
            val name = combine(_page, libraryArtist) { page, library -> page?.artist?.title ?: library?.artist?.name }
                .filterNotNull()
                .first()
            val editorial = withContext(Dispatchers.IO) {
                AppleMusicArtistBackgroundProvider.cached(name)
                    ?: AppleMusicArtistBackgroundProvider.getArtistEditorial(name)
            }
            _apple.value = editorial
            val appleMotion = editorial?.motionSquareUrl != null || editorial?.motionVideoUrl != null
            if (!appleMotion) findCanvasMotion()
            val look = ArtistBannerLook(
                hasStill = editorial?.previewFrameUrl != null,
                hasMotion = appleMotion || _canvasMotion.value != null,
            )
            ArtistPageCache.putBannerLook(artistId, look)
            _bannerLook.value = look
        }
    }

    fun fetchArtistsFromYTM() {
        viewModelScope.launch {
            val hideExplicit = context.dataStore.get(HideExplicitKey, false)
            val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
            val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, true)
            YouTube.artist(artistId)
                .onSuccess { page ->
                    val filteredSections = page.sections
                        .map { section ->
                            section.copy(items = section.items.filterExplicit(hideExplicit).filterVideoSongs(hideVideoSongs).filterYoutubeShorts(hideYoutubeShorts))
                        }
                        .filter { section -> section.items.isNotEmpty() }

                    val filtered = page.copy(sections = filteredSections)
                    _page.value = filtered
                    _loadFailed.value = false
                    _subscribed.value = page.subscribed
                    ArtistPageCache.putPage(artistId, filtered)
                }.onFailure {
                    if (_page.value == null) _loadFailed.value = true
                    reportException(it)
                }
        }
    }

    /** the library's heart: kept on this device, apart from following the channel on YouTube */
    fun toggleLike() {
        val page = _page.value
        database.transaction {
            val artist = libraryArtist.value?.artist
            if (artist != null) {
                update(artist.localToggleLike())
            } else if (page != null) {
                insert(
                    ArtistEntity(
                        id = page.artist.id,
                        name = page.artist.title,
                        channelId = page.artist.channelId,
                        thumbnailUrl = page.artist.thumbnail,
                    ).localToggleLike()
                )
            }
        }
    }

    /** follows the channel on the signed-in YouTube account; flips at once and backs out on failure */
    fun toggleSubscribe() {
        val channelId = _page.value?.artist?.channelId ?: return
        val target = _subscribed.value != true
        _subscribed.value = target
        viewModelScope.launch(Dispatchers.IO) {
            YouTube.subscribeChannel(channelId, target).onFailure {
                _subscribed.value = !target
                reportException(it)
            }
        }
    }

    /** every top song, from the shelf's own page when there is one, else the five the shelf shows */
    suspend fun topSongs(): List<SongItem> {
        val section = _page.value?.sections?.firstOrNull { section ->
            (section.items.firstOrNull() as? SongItem)?.album != null
        } ?: return emptyList()
        val shown = section.items.filterIsInstance<SongItem>()
        val more = section.moreEndpoint ?: return shown
        val all = withContext(Dispatchers.IO) {
            withTimeoutOrNull(8_000) { YouTube.artistItems(more).getOrNull() }
        }?.items?.filterIsInstance<SongItem>()
        return all?.takeIf { it.isNotEmpty() } ?: shown
    }

    /** the + on the release card: saves the album to the library, fetching it first if it's new */
    fun toggleReleaseSaved() {
        val album = release.value?.album ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = database.album(album.browseId).first()
            if (existing != null) {
                database.query { update(existing.album.toggleLike()) }
                return@launch
            }
            YouTube.album(album.browseId).onSuccess { albumPage ->
                database.transaction { insert(albumPage) }
                database.album(album.browseId).first()?.let { saved ->
                    database.query { update(saved.album.toggleLike()) }
                }
            }.onFailure(::reportException)
        }
    }

    private suspend fun findCanvasMotion() {
        if (!context.dataStore.get(ShowArtistVideoKey, true)) return
        // a page that couldn't load (a local artist, no connection) has no songs to look through, and waiting on it would leave the banner unsettled forever
        val page = combine(_page, _loadFailed, ::Pair).first { (page, failed) -> page != null || failed }.first ?: return
        val songs = page.sections
            .firstOrNull { (it.items.firstOrNull() as? SongItem)?.album != null }
            ?.items?.filterIsInstance<SongItem>()
            ?.take(3)
            .orEmpty()
        for (song in songs) {
            val canvas = withContext(Dispatchers.IO) {
                runCatching {
                    ArtistVideoCanvasProvider.getBySongArtist(song = song.title, artist = page.artist.title)
                }.getOrNull()
            }
            canvas?.preferredAnimationUrl?.let {
                _canvasMotion.value = it
                return
            }
        }
    }

    private fun pickRelease(page: ArtistPage, apple: AppleArtistEditorial?): ArtistRelease? {
        val candidates = page.sections.flatMap { it.items.filterIsInstance<AlbumItem>().take(8) }
        val latest = apple?.latestRelease
        val matched = latest?.let { release ->
            val wanted = normalize(release.name)
            val year = release.releaseDate?.take(4)?.toIntOrNull()
            candidates.firstOrNull { normalize(it.title) == wanted && (year == null || it.year == null || it.year == year) }
        }
        val pick = matched ?: candidates.withIndex().maxWithOrNull(
            compareBy<IndexedValue<AlbumItem>> { it.value.year ?: 0 }.thenByDescending { it.index },
        )?.value

        if (pick == null) {
            val top = page.sections
                .firstOrNull { (it.items.firstOrNull() as? SongItem)?.album != null }
                ?.items?.firstOrNull() as? SongItem
                ?: return null
            return ArtistRelease(
                title = top.title,
                subtitle = top.album?.name,
                thumbnailUrl = top.thumbnail,
                dateLabel = null,
                song = top,
            )
        }

        val album = if (pick.releaseKind == ReleaseKind.UNKNOWN && matched != null) {
            pick.copy(releaseKind = when {
                latest?.isEp == true -> ReleaseKind.EP
                latest?.isSingle == true -> ReleaseKind.SINGLE
                else -> ReleaseKind.UNKNOWN
            })
        } else pick
        val date = if (matched != null) latest?.releaseDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } else null
        return ArtistRelease(
            title = album.title,
            trackCount = latest?.trackCount?.takeIf { matched != null && it > 0 },
            thumbnailUrl = album.thumbnail,
            dateLabel = date?.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))
                ?: album.year?.toString(),
            album = album,
        )
    }

    private fun normalize(title: String): String =
        java.text.Normalizer.normalize(
            title.replace(Regex("""\s+(?:[-–—]\s*|\()(EP|Single)\)?$""", RegexOption.IGNORE_CASE), "").lowercase(Locale.ROOT),
            java.text.Normalizer.Form.NFD,
        )
            .replace(Regex("\\p{M}+"), "")
            .replace(Regex("[^\\p{L}\\p{N}]+"), "")
}
