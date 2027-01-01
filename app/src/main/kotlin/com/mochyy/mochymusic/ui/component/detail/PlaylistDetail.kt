// PlaylistDetail.kt

package com.mochyy.mochymusic.ui.component.detail

import com.mochyy.mochymusic.ui.component.ReadableAccent
import com.mochyy.mochymusic.ui.theme.LocalArtworkBackdrop
import com.mochyy.mochymusic.ui.theme.coverAtmosphere
import com.mochyy.mochymusic.ui.component.rememberHeaderField
import com.mochyy.mochymusic.ui.component.captureControlBackdrop
import com.mochyy.mochymusic.ui.component.homeArtwork
import com.mochyy.mochymusic.ui.component.artistArtworkOpacity
import com.mochyy.mochymusic.ui.component.rememberArtistArtworkScroll
import com.mochyy.mochymusic.utils.rememberArtistPortrait

import com.mochyy.mochymusic.ui.utils.collectionBackClick

import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.mochyy.mochymusic.ui.theme.DarkArtworkSystemBars
import com.mochyy.mochymusic.ui.theme.OpusAccent
import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground
import com.mochyy.mochymusic.ui.theme.podiumInspiredArtworkTone
import app.podium.NowPlayingBackdrop
import app.podium.rememberPlaybackBackdrop
import app.podium.rememberModernPalette
import com.mochyy.mochymusic.LocalPlayerConnection
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.layout.onGloballyPositioned
import com.mochyy.mochymusic.ui.component.rememberEdgeOpacity
import com.mochyy.mochymusic.ui.component.headerTop
import androidx.compose.ui.layout.positionInRoot
import com.mochyy.mochymusic.ui.theme.OpusPanel
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.draw.clipToBounds
import com.mochyy.mochymusic.ui.theme.LocalOpusDarkTheme
import com.mochyy.mochymusic.ui.theme.LocalArtworkForeground
import com.mochyy.mochymusic.ui.theme.artworkForeground
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.ui.theme.transitioningArtworkForeground
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import com.mochyy.mochymusic.ui.component.rememberCoverBlurAvailable
import com.mochyy.mochymusic.ui.screens.artist.ArtistBanner
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.transformations
import com.mochyy.mochymusic.LocalDatabase
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.PlaylistStyle
import com.mochyy.mochymusic.constants.PlaylistStyleKey
import com.mochyy.mochymusic.db.entities.ArtistEntity
import com.mochyy.mochymusic.ui.component.BlurDirection
import com.mochyy.mochymusic.ui.component.BoneColor
import com.mochyy.mochymusic.ui.component.Bone
import com.mochyy.mochymusic.ui.component.BonesHost
import com.mochyy.mochymusic.ui.component.GlassPillBackground
import com.mochyy.mochymusic.ui.component.GlassState
import com.mochyy.mochymusic.ui.component.HomeCardCornerRadius
import com.mochyy.mochymusic.ui.component.ItemThumbnail
import com.mochyy.mochymusic.ui.component.ProgressiveGlassBackground
import com.mochyy.mochymusic.ui.component.RoundedHighlight
import com.mochyy.mochymusic.ui.component.ScrollAwayCover
import com.mochyy.mochymusic.ui.component.containerTransformCover
import com.mochyy.mochymusic.ui.component.containerTransformTarget
import com.mochyy.mochymusic.ui.component.glassRoot
import com.mochyy.mochymusic.ui.component.rememberPageGlass
import com.mochyy.mochymusic.ui.component.TopFadeBlur
import com.mochyy.mochymusic.ui.component.LocalLiquidMode
import com.mochyy.mochymusic.ui.component.controlGlass
import com.mochyy.mochymusic.ui.component.LocalControlBackdrop
import com.mochyy.mochymusic.ui.component.liquidGlassRim
import com.mochyy.mochymusic.ui.component.MiniLens
import com.mochyy.mochymusic.ui.component.pressBounce
import com.mochyy.mochymusic.ui.component.rememberElementBlurAvailable
import com.mochyy.mochymusic.ui.component.smoothstep
import com.mochyy.mochymusic.ui.player.BackdropBlurTransformation
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import com.mochyy.mochymusic.ui.utils.SoftBlurTransformation
import com.mochyy.mochymusic.ui.utils.resize
import com.mochyy.mochymusic.utils.rememberEnumPreference
import com.mochyy.mochymusic.utils.rememberPreference
import com.music.innertube.YouTube
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import com.mochyy.mochymusic.ui.utils.stableStatusBars
import com.mochyy.mochymusic.ui.component.RemoteFocus
import com.mochyy.mochymusic.ui.component.opusCardShadow

// geometry and type from the Figma playlist frames (16:1162 open, 16:1354 scrolled). internal so
// the album, artist and generated pages line up on the same inset and type
internal val PlaylistInset = 22.dp
internal val PlaylistTracking = (-0.06).em
internal val PillContent = Color(0xFF2F2F2F)
internal val PillFill: Color
    @Composable get() = opusColor(Color.White.copy(alpha = 0.64f), OpusPanel)
internal val LocalCollectionInterpolatesForeground = staticCompositionLocalOf { false }
enum class CollectionPresentation { Existing, Album, Playlist, Liked, Songs }

internal val LocalCollectionPresentation = staticCompositionLocalOf { CollectionPresentation.Existing }
internal val LocalCollectionActions = staticCompositionLocalOf { false }
internal val TrackShape get() = RoundedCornerShape(com.mochyy.mochymusic.constants.ThumbnailCornerRadius)

// a pressed track lights a pill from one side of the screen to the other, like the swipe slab
private val TrackHighlight = RoundedHighlight(cornerRadius = 100.dp, spillX = (-10).dp)

private val PlaylistTitleStyleCache = com.mochyy.mochymusic.ui.theme.headingTextStyle(
    TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 28.sp, letterSpacing = PlaylistTracking),
)
internal val PlaylistTitleStyle: TextStyle get() = PlaylistTitleStyleCache.current()

private val PlaylistCreatorStyleCache = com.mochyy.mochymusic.ui.theme.subheadingTextStyle(
    TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 18.sp, letterSpacing = (-0.04).em),
)
internal val PlaylistCreatorStyle: TextStyle get() = PlaylistCreatorStyleCache.current()

private val PlaylistStatsStyleCache = com.mochyy.mochymusic.ui.theme.globalTextStyle(
    TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = (-0.02).em),
)
internal val PlaylistStatsStyle: TextStyle get() = PlaylistStatsStyleCache.current()

private val PillLabelStyleCache = com.mochyy.mochymusic.ui.theme.subheadingTextStyle(
    TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = PlaylistTracking),
)
internal val PillLabelStyle: TextStyle get() = PillLabelStyleCache.current()

private val TrackTitleStyleCache = com.mochyy.mochymusic.ui.theme.globalTextStyle(
    TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 17.sp, letterSpacing = (-0.03).em),
)
internal val TrackTitleStyle: TextStyle get() = TrackTitleStyleCache.current()

private val TrackSubtitleStyleCache = com.mochyy.mochymusic.ui.theme.globalTextStyle(
    TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.5.sp, lineHeight = 14.sp, letterSpacing = (-0.02).em),
)
internal val TrackSubtitleStyle: TextStyle get() = TrackSubtitleStyleCache.current()

private val SectionTitleStyleCache = com.mochyy.mochymusic.ui.theme.subheadingTextStyle(
    TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = PlaylistTracking),
)
internal val SectionTitleStyle: TextStyle get() = SectionTitleStyleCache.current()
internal val ReceiptSmallStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Medium,
    fontSize = 8.5.sp,
    letterSpacing = 0.04.em,
)
internal val ReceiptCenterStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Medium,
    fontSize = 10.sp,
    letterSpacing = 0.42.em,
)

/** who made a playlist. [artistId] lets the avatar be looked up when there's no url yet. */
data class CreatorUi(
    val name: String,
    val avatarUrl: String? = null,
    val artistId: String? = null,
)

data class FeaturedArtistUi(
    val id: String,
    val name: String,
    /** when the caller already has the photo (an artist page's shelves do), no lookup is made */
    val thumbnailUrl: String? = null,
)

/**
 * the artists a playlist leans on most, most frequent first. grouped by id alone: the same artist
 * can come back under two spellings, and a repeated id would crash the row's keys.
 */
fun <A> featuredArtistsOf(
    artists: List<A>,
    id: (A) -> String?,
    name: (A) -> String,
    limit: Int = 10,
    excludedIds: Set<String> = emptySet(),
): List<FeaturedArtistUi> =
    artists
        .mapNotNull { artist -> id(artist)?.takeUnless { it in excludedIds }?.let { it to name(artist) } }
        .groupBy({ it.first }, { it.second })
        .entries
        .sortedByDescending { it.value.size }
        .take(limit)
        .map { (artistId, names) -> FeaturedArtistUi(id = artistId, name = names.first()) }

// the featured artists counted off the main thread, liked songs and the cache run to thousands and made the page hitch as it opened
@Composable
fun <A> rememberFeaturedArtists(
    key: Any?,
    artists: () -> List<A>,
    id: (A) -> String?,
    name: (A) -> String,
    excludedIds: Set<String> = emptySet(),
): List<FeaturedArtistUi> = androidx.compose.runtime.key(excludedIds) {
    val featured by produceState(emptyList<FeaturedArtistUi>(), key) {
        value = withContext(Dispatchers.Default) { featuredArtistsOf(artists(), id, name, excludedIds = excludedIds) }
    }
    featured
}

// passes the scaffold's cover composable down to PlaylistHeader when classic or minimal style draws a framed cover
private val LocalOpusCollection = staticCompositionLocalOf { false }
private val LocalCollectionCoverVisible = staticCompositionLocalOf { false }

internal val LocalPlaylistFramedCover = staticCompositionLocalOf<(@Composable (Modifier) -> Unit)?> { null }

/** the cover band at the top of a playlist, shared by the header item and the backdrop behind it */
@Composable
fun playlistCoverHeight(): Dp = (LocalConfiguration.current.screenHeightDp * 0.6f).dp

/**
 * shell every playlist screen sits in. it's what grows out of the tapped Home card, it takes its
 * colour from the bottom of the cover, draws the cover behind the list (riding up, zooming in and
 * going soft as you scroll, then fading out), and runs the top bar where a small copy of the cover
 * springs out of the back button once the header has scrolled away.
 */
@Composable
fun PlaylistDetailScaffold(
    sharedElementKey: String?,
    coverUrl: String?,
    lazyListState: LazyListState,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMoreClick: (() -> Unit)? = null,
    showCover: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(),
    topBarOverride: (@Composable () -> Unit)? = null,
    /** picking songs or editing the order: the bar swaps its buttons but keeps its glass */
    modeBar: PlaylistModeBar? = null,
    overlay: @Composable BoxScope.() -> Unit = {},
    /**
     * how far the list scrolls before the top bar turns to glass. the cover band by default; a
     * page without a cover passes its shorter header so the bar frosts as the title slides under it
     */
    headerHeight: Dp? = null,
    /**
     * the generated pages (no cover of their own): the collapsed pill is a full capsule with a round
     * cover, like the Library's search capsule, and the theme colour sinks to black down the page
     */
    roundCapsule: Boolean = false,
    /**
     * a cover drawn in code instead of [coverUrl]'s picture (Liked songs). it fills the modifier
     * it's given; the backdrop and the small copy in the collapsed bar both draw it
     */
    cover: (@Composable (Modifier) -> Unit)? = null,
    /** the theme colour for a drawn [cover], which has no picture to sample one from */
    coverThemeColor: Color? = null,
    coverPalette: List<Color>? = null,
    coverFillsViewport: Boolean = false,
    collectionTitle: String? = null,
    isAlbum: Boolean = false,
    shareText: String? = null,
    onShareAlbum: (() -> Unit)? = null,
    // Fade the artwork field with the same header travel used by Liked Songs.
    fadeArtworkToSurface: Boolean = false,
    interpolateLikedForeground: Boolean = false,
    barTitle: String? = collectionTitle,
    pageColor: Color? = null,
    showBackAction: Boolean = true,
    headerBackStyle: CollectionBackStyle = CollectionBackStyle.Cover,
    headerPortraitUrl: String? = null,
    indexBackdrop: CollectionBackdrop? = null,
    /** Thumbnail only. The bar uses the same backdrop as the index. */
    headerArtworkUrl: String? = null,
    sideBySide: Boolean = true,
    useLibraryHeaderBackdrop: Boolean = false,
    topBarTrailing: (@Composable () -> Unit)? = null,
    topBarTrailingWidth: Dp = 0.dp,
    presentation: CollectionPresentation = CollectionPresentation.Existing,
    supportsImmersiveCover: Boolean = false,
    // A generated collection reserves room for the section labels before its third song.
    immersiveSectionCount: Int? = null,
    immersiveArtworkUrl: String? = null,
    content: LazyListScope.() -> Unit,
) {
    // A bar that replaces the top bar (the list's own song search) sits over the list rather than
    // above it, and there's no cover band then to push the first rows down: the first matches were
    // drawn under the search field (#128). The list starts below the bar's measured height while
    // it's up, and starts from the top when it opens - it used to keep the scroll from before, half
    // way down a long playlist.
    val overrideBarHeightPx = remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val searchBarUp = topBarOverride != null
    val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
    val overrideBarHeight = with(LocalDensity.current) { overrideBarHeightPx.intValue.toDp() }
    val keyboardPadding = if (searchBarUp) WindowInsets.ime.asPaddingValues().calculateBottomPadding() else 0.dp
    val listPadding = if (searchBarUp) {
        PaddingValues(
            start = contentPadding.calculateStartPadding(layoutDirection),
            top = contentPadding.calculateTopPadding() + overrideBarHeight,
            end = contentPadding.calculateEndPadding(layoutDirection),
            bottom = maxOf(contentPadding.calculateBottomPadding(), keyboardPadding),
        )
    } else {
        contentPadding
    }
    // the cover stays up behind the search, gone soft as if scrolled part way, so the results read over it
    val searchSoftness by animateFloatAsState(
        targetValue = if (searchBarUp) SearchCoverSoftness else 0f,
        animationSpec = tween(420),
        label = "playlistSearchCover",
    )

    // the tapped card's cover comes first: the screen grows out of that image, so it has to be
    // there from the first frame, and keeping it means the cover never swaps mid-way
    val handedCover = remember(sharedElementKey) { containerTransformCover(sharedElementKey) }
    val resolvedCover = coverUrl?.takeIf { it.isNotBlank() } ?: handedCover?.takeIf { it.isNotBlank() }
    var lastCover by remember(sharedElementKey) { mutableStateOf(resolvedCover) }
    androidx.compose.runtime.SideEffect { if (resolvedCover != null) lastCover = resolvedCover }
    val coverUrl = resolvedCover ?: lastCover
    val playlistStyle by rememberEnumPreference(PlaylistStyleKey, defaultValue = PlaylistStyle.FLOW)
    val (fullCovers) = rememberPreference(com.mochyy.mochymusic.constants.ImmersiveCollectionsKey, false)
    val image = immersiveArtworkUrl ?: headerArtworkUrl ?: coverUrl
    val immersive = supportsImmersiveCover && fullCovers && !coverFillsViewport
    var unavailable by remember(image, immersive) { mutableStateOf(false) }
    val hasSleeve = immersive && (cover != null || (!image.isNullOrBlank() && !unavailable))
    val headerIndex = indexBackdrop.takeUnless { hasSleeve && immersiveSectionCount != null }
    val config = LocalConfiguration.current
    val sleeveHeight = minOf(config.screenWidthDp.dp, config.screenHeightDp.dp * 0.62f)
    val opusCollection = showCover && !roundCapsule && collectionTitle != null && playlistStyle == PlaylistStyle.FLOW
    val effectiveShowCover = showCover && !opusCollection && (roundCapsule || playlistStyle == PlaylistStyle.FLOW)
    val effectiveRoundCapsule = roundCapsule || (showCover && playlistStyle == PlaylistStyle.MINIMAL)
    val classicBackdrop = showCover && !roundCapsule && playlistStyle == PlaylistStyle.CLASSIC
    val framedCover: (@Composable (Modifier) -> Unit)? = remember(cover, coverUrl) {
        when {
            cover != null -> cover
            !coverUrl.isNullOrEmpty() -> { mod ->
                AsyncImage(
                    model = coverUrl.resize(544, 544),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = mod,
                )
            }
            else -> null
        }
    }

    val darkTheme = LocalOpusDarkTheme.current
    val pageSurface = pageColor ?: MaterialTheme.colorScheme.background
    // Liked collections already supply their own palette and drawing rules.
    val fieldUrl = (if (hasSleeve) image else coverUrl).takeUnless { coverPalette != null }
    val vintageChrome = if (fieldUrl != null) rememberModernPalette(fieldUrl).top else null
    val ambientColors = remember(coverPalette) { mutableStateOf(coverPalette.orEmpty()) }
    val primaryTone = ambientColors.value.firstOrNull() ?: coverThemeColor ?: pageSurface
    // A mid-tone favourite can leave the scroll interpolation resting on grey text.
    // Keep the same hue, moving only that narrow band to the light-ink endpoint.
    val restingTone = if (interpolateLikedForeground && !coverFillsViewport &&
        primaryTone.luminance() in 0.145f..0.213f
    ) com.mochyy.mochymusic.ui.theme.ambientInk(primaryTone, .144f) else primaryTone
    val artworkBase = animateColorAsState(
        targetValue = restingTone,
        animationSpec = tween(600),
        label = "likedArtwork",
    )

    val coverHeight = playlistCoverHeight()
    val classicHeaderHeight = playlistClassicHeaderHeight(presentation)
    val effectiveHeaderHeight = when {
        hasSleeve -> sleeveHeight
        headerHeight != null -> headerHeight
        classicBackdrop || opusCollection || (showCover && collectionTitle != null && playlistStyle == PlaylistStyle.MINIMAL) -> classicHeaderHeight
        !effectiveShowCover -> playlistCompactHeaderHeight()
        else -> coverHeight
    }
    val topBarHeight = collectionTopBarHeight()
    val albumHeaderInset = if (isAlbum && !searchBarUp && !hasSleeve) topBarHeight else 0.dp
    val halfControls = with(LocalDensity.current) { 47.dp.toPx() / 2 }
    val titleRevealPx = with(LocalDensity.current) { topBarHeight.toPx() }
    var titleBottomPx by remember(collectionTitle, searchBarUp) { mutableStateOf<Float?>(null) }
    val showAlbumBarTitle = isAlbum && (lazyListState.firstVisibleItemIndex > 0 ||
        titleBottomPx?.let { it <= titleRevealPx } == true)
    val collapseHeightPx = with(LocalDensity.current) { (effectiveHeaderHeight - albumHeaderInset).toPx().coerceAtLeast(1f) }
    val searchOffset = remember(lazyListState) { mutableFloatStateOf(0f) }
    val searchScroll = remember(searchOffset, searchBarUp, collapseHeightPx) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (searchBarUp) {
                    searchOffset.floatValue = (searchOffset.floatValue - consumed.y).coerceIn(0f, collapseHeightPx)
                }
                return Offset.Zero
            }
        }
    }
    val normalProgress = remember(lazyListState, collapseHeightPx) {
        derivedStateOf {
            if (lazyListState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (lazyListState.firstVisibleItemScrollOffset / collapseHeightPx).coerceIn(0f, 1f)
            }
        }
    }
    val progressBeforeSearch = remember(lazyListState, searchBarUp) {
        if (searchBarUp) normalProgress.value else 0f
    }
    LaunchedEffect(searchBarUp) {
        if (searchBarUp) {
            searchOffset.floatValue = 0f
            lazyListState.scrollToItem(0)
        }
    }

    val searchTransition = animateFloatAsState(
        if (searchBarUp) 1f else 0f, animationSpec = tween(240), label = "collectionSearchTransition",
    )
    val scrollProgress = remember(normalProgress, searchBarUp, progressBeforeSearch, searchOffset, searchTransition, collapseHeightPx) {
        derivedStateOf {
            val blend = searchTransition.value
            val normal = if (searchBarUp) progressBeforeSearch else normalProgress.value
            val search = (searchOffset.floatValue / collapseHeightPx).coerceIn(0f, 1f)
            normal * (1f - blend) + search * blend
        }
    }
    val useUntintedGlass = useLibraryHeaderBackdrop && !isAlbum && fieldUrl != null
    val hasArtworkBackground = fieldUrl != null || coverPalette != null
    val scrollIndex = headerArtworkUrl != null || presentation == CollectionPresentation.Songs
    val artworkScroll = if (!coverFillsViewport && (hasArtworkBackground || scrollIndex)) {
        val tone = headerIndex?.top ?: vintageChrome ?: artworkBase.value
        if (hasSleeve) {
            // Keep the existing sampled field and contrast. Only the scroll-driven fade is disabled.
            remember(tone, pageSurface) {
                com.mochyy.mochymusic.ui.component.ArtistArtworkScroll(mutableStateOf(0f), tone, pageSurface)
            }
        } else rememberArtistArtworkScroll(lazyListState, tone, pageSurface)
    } else null
    val background = artworkScroll?.background ?: artworkBase
    val probe = remember(lazyListState, hasSleeve) { SleeveHeaderProbe() }
    val chrome = if (!hasSleeve) background else remember(background, pageSurface, lazyListState, probe, searchBarUp) {
        derivedStateOf {
            if (searchBarUp || lazyListState.firstVisibleItemIndex > 0) pageSurface
            else androidx.compose.ui.graphics.lerp(background.value, pageSurface, probe.mix.floatValue)
        }
    }
    val darkStatusSurface by remember(chrome) { derivedStateOf { chrome.value.luminance() < 0.18f } }
    val interpolateForeground = interpolateLikedForeground || fadeArtworkToSurface
    val artworkText = artworkScroll?.foreground?.value ?: when {
        ambientColors.value.isEmpty() && coverThemeColor == null -> null
        interpolateForeground -> transitioningArtworkForeground(background.value)
        else -> com.mochyy.mochymusic.ui.theme.artworkForeground(background.value)
    }

    // flips once the title has slid under the top bar; a soft spring with a little bounce on the
    // way in, a calmer one on the way out
    val collapseAt = if (artworkScroll != null) 0.62f else 0.55f
    val collapsed by remember(scrollProgress, collapseAt) { derivedStateOf { scrollProgress.value > collapseAt } }
    val morph = remember { Animatable(0f) }
    LaunchedEffect(collapsed) {
        morph.animateTo(
            targetValue = if (collapsed) 1f else 0f,
            animationSpec = spring(dampingRatio = if (collapsed) 0.62f else 0.9f, stiffness = 360f),
        )
    }
    val liquid = LocalLiquidMode.current != MiniLens.Frost
    val glassState = rememberPageGlass()
    val scope = rememberCoroutineScope()
    // the Edit order pill is frosted even with the cover still showing, so the glass has to run
    // before the bar collapses
    val pillNeedsGlass = rememberUpdatedState(modeBar is PlaylistModeBar.EditOrder || modeBar is PlaylistModeBar.MixIt)
    val selectionHeight = remember { mutableIntStateOf(0) }

    // on its side the cover stays at the left, and the title and the songs take the right
    if (!hasSleeve && sideBySide && com.mochyy.mochymusic.ui.utils.isLandscapeLayout()) {
        DarkArtworkSystemBars(hasArtworkBackground && (darkTheme || darkStatusSurface))
        CompositionLocalProvider(LocalCollectionPresentation provides presentation, LocalCollectionActions provides true) {
            PlaylistSideBySide(
                sharedElementKey = sharedElementKey,
                coverUrl = coverUrl,
                cover = cover,
                background = background,
                artworkScroll = artworkScroll,
                artworkBase = artworkBase,
                ambientColors = ambientColors,
                fieldUrl = fieldUrl,
                useLibraryHeaderBackdrop = useUntintedGlass,
                artworkText = artworkText,
                interpolateForeground = interpolateForeground,
                lazyListState = lazyListState,
                contentPadding = contentPadding,
                onBackClick = onBackClick,
                onMoreClick = onMoreClick,
                topBarOverride = topBarOverride,
                searchScroll = searchScroll,
                modeBar = modeBar,
                title = barTitle,
                headerBackStyle = headerBackStyle,
                headerPortraitUrl = headerPortraitUrl,
                isAlbum = isAlbum,
                morph = { morph.value },
                shareText = shareText,
                onShareAlbum = onShareAlbum,
                coverFillsViewport = coverFillsViewport,
                modifier = modifier,
                overlay = overlay,
                content = content,
            )
        }
        return
    }

    val surfaceColor = pageSurface
    val field = fieldUrl?.takeUnless { hasSleeve }?.let { rememberPlaybackBackdrop(it) }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    val indexBrush = remember(headerIndex, viewport) { headerIndex?.brush(viewport) }
    val sleeve = if (!hasSleeve) null else {
        val edgeBlur = rememberCoverBlurAvailable()
        CollectionSleeve(surfaceColor,
            viewport.height.takeIf { it > 0 } ?: with(LocalDensity.current) { config.screenHeightDp.dp.roundToPx() },
            listPadding.calculateBottomPadding(),
            compactDetail = presentation == CollectionPresentation.Album ||
                presentation == CollectionPresentation.Playlist || immersiveSectionCount != null,
            sectionInset = with(LocalDensity.current) {
                val count = immersiveSectionCount ?: 0
                if (count == 0) 0.dp else {
                    // The font's actual line box can exceed the specified line height.
                    val index = presentation == CollectionPresentation.Songs
                    val style = if (index) androidx.compose.material3.LocalTextStyle.current.copy(
                        fontFamily = com.mochyy.mochymusic.ui.theme.InterFontFamily,
                        fontSize = 37.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold,
                    ) else SectionTitleStyle
                    val text = androidx.compose.ui.text.rememberTextMeasurer().measure("M", style = style)
                    val padding = if (index) 8.dp else 28.dp
                    (text.size.height.toDp() + padding) * count
                }
            },
            artHeight = remember { mutableIntStateOf(0) },
            labels = remember { mutableIntStateOf(0) },
        ) {
            Box(Modifier.fillMaxWidth().height(sleeveHeight)) {
                if (cover != null) {
                    // Generated covers have no photo URL. Apply the artist's alpha mask to their own artwork.
                    Box(Modifier.matchParentSize().artworkEdgeFade()) {
                        if (presentation == CollectionPresentation.Liked) {
                            com.mochyy.mochymusic.ui.component.LikedCover(Modifier.fillMaxSize())
                        } else cover(Modifier.fillMaxSize())
                    }
                } else {
                    ArtistBanner(
                        photoUrl = image?.resize(1080, 1080),
                        onPhotoError = { unavailable = true },
                        stillUrl = null, motionUrl = null, playMotion = { false },
                        edgeBlur = edgeBlur, height = sleeveHeight,
                        scrollProgress = { 0f }, background = background,
                    )
                }
            }
        }
    }
    DarkArtworkSystemBars(hasArtworkBackground && (darkTheme || darkStatusSurface))
    CompositionLocalProvider(
        LocalArtworkBackdrop provides background.takeIf { artworkText != null },
        LocalArtworkForeground provides artworkText,
        LocalImmersiveSleeve provides sleeve,
        LocalSleeveHeaderProbe provides probe,
        LocalPlaylistFramedCover provides framedCover,
        LocalCollectionInterpolatesForeground provides interpolateForeground,
        LocalOpusCollection provides opusCollection,
        LocalCollectionCoverVisible provides (showCover && collectionTitle != null && !roundCapsule),
        LocalAlbumArtwork provides isAlbum,
        LocalCollectionPresentation provides presentation,
        LocalCollectionActions provides true,
        LocalPlaylistHeaderInset provides albumHeaderInset,
        LocalAlbumTitlePosition provides { bottom -> titleBottomPx = bottom },
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (indexBackdrop != null || hasSleeve) Modifier.onSizeChanged { viewport = it } else Modifier)
            .then(if (hasSleeve) Modifier.onGloballyPositioned {
                probe.center = it.positionInRoot().y + titleRevealPx - halfControls
            } else Modifier)
            .containerTransformTarget(sharedElementKey)
            .background(surfaceColor)
            .then(modifier)
    ) {
        // the frosted top bar samples the cover and the list together. it sits beside this box,
        // never inside it, so the capture can't end up containing the bar that draws it.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .glassRoot(glassState, isActive = { liquid || pillNeedsGlass.value || morph.value > 0.01f })
        ) {
            val fieldLayer = Modifier.matchParentSize().artistArtworkOpacity(artworkScroll)
            when {
                sleeve != null -> Spacer(
                    Modifier.matchParentSize().followSleeve(sleeve, lazyListState, darkTheme)
                        .then(if (darkTheme) {
                            Modifier.coverAtmosphere(fieldUrl, headerIndex?.top ?: vintageChrome ?: artworkBase.value, ambientColors.value)
                        } else {
                            Modifier.daylightSleeve(sleeve, fieldUrl, headerIndex?.top ?: vintageChrome ?: artworkBase.value)
                        })
                )
                indexBrush != null -> Spacer(fieldLayer.background(indexBrush))
                field != null -> NowPlayingBackdrop(field, fieldLayer)
                coverPalette != null && !coverFillsViewport -> Spacer(fieldLayer.ambientArtworkBackdrop(artworkBase, ambientColors))
            }
            if (coverFillsViewport && cover != null) {
                cover(Modifier.matchParentSize())
            } else if (effectiveShowCover && !hasSleeve) {
                PlaylistCoverBackdrop(
                    coverUrl = coverUrl,
                    cover = cover,
                    coverHeight = coverHeight,
                    scrollProgress = { maxOf(scrollProgress.value, searchSoftness) },
                    background = background,
                    bottomColor = surfaceColor.takeUnless { darkTheme },
                    continuousFade = fadeArtworkToSurface,
                )
            } else if (classicBackdrop && !hasSleeve) {
                PlaylistClassicBackdrop(
                    coverUrl = coverUrl,
                    cover = cover,
                    height = classicHeaderHeight,
                    scrollProgress = { maxOf(scrollProgress.value, searchSoftness) },
                    background = background,
                    continuousFade = fadeArtworkToSurface,
                )
            }

            CollectionList(
                artworkScroll = artworkScroll.takeUnless { hasSleeve },
                state = lazyListState,
                contentPadding = if (albumHeaderInset == 0.dp) listPadding else PaddingValues(
                    start = listPadding.calculateStartPadding(layoutDirection),
                    top = listPadding.calculateTopPadding() + albumHeaderInset,
                    end = listPadding.calculateEndPadding(layoutDirection),
                    bottom = listPadding.calculateBottomPadding(),
                ),
                modifier = Modifier.fillMaxSize().clipToBounds()
                    .nestedScroll(searchScroll)
                    .clipBehindSelection(searchBarUp || modeBar is PlaylistModeBar.Select) {
                        if (searchBarUp) overrideBarHeightPx.intValue else selectionHeight.intValue
                    },
                content = content,
            )
        }

        if (topBarOverride != null) {
            // The list is clipped below this bar, leaving the same artwork field visible behind it.
            Box(
                modifier = Modifier.fillMaxWidth()
                    .onSizeChanged { overrideBarHeightPx.intValue = it.height },
            ) {
                glassState.topEdge?.let {
                    TopFadeBlur(it, pageSurface, Modifier.matchParentSize(), opacity = rememberEdgeOpacity(lazyListState))
                }
                topBarOverride()
            }
        } else {
            PlaylistTopBar(
                glassState = glassState,
                morph = { morph.value },
                coverUrl = headerArtworkUrl ?: coverUrl,
                cover = cover,
                background = chrome,
                surface = pageSurface,
                edgeOpacity = rememberEdgeOpacity(lazyListState),
                artworkBehindBar = hasArtworkBackground,
                headerArtwork = indexBrush?.takeUnless { hasSleeve }?.let { brush ->
                    { layer ->
                        Box(layer.background(surfaceColor)) {
                            Spacer(Modifier.matchParentSize().artistArtworkOpacity(artworkScroll).background(brush))
                        }
                    }
                },
                untintedGlass = useUntintedGlass,
                onBackClick = onBackClick,
                onMoreClick = onMoreClick,
                onMiniCoverClick = { scope.launch { lazyListState.animateScrollToItem(0) } },
                roundCapsule = effectiveRoundCapsule,
                mode = modeBar,
                onSelectionHeightChanged = { selectionHeight.intValue = it },
                title = barTitle.takeIf { !isAlbum || showAlbumBarTitle },
                shareText = shareText,
                onShareAlbum = onShareAlbum,
                albumActions = isAlbum,
                showBackAction = showBackAction,
                headerBackStyle = headerBackStyle,
                headerPortraitUrl = headerPortraitUrl,
                trailing = topBarTrailing,
                trailingWidth = topBarTrailingWidth,
            )
        }

        overlay()
    }
    }
}

/** Keep scrolling rows below the selector without covering the page's own artwork field. */
internal fun Modifier.clipBehindSelection(active: Boolean, height: () -> Int): Modifier =
    if (!active) this else drawWithContent {
        clipRect(top = height().toFloat().coerceAtMost(size.height)) { this@drawWithContent.drawContent() }
    }

internal val LocalAlbumArtwork = staticCompositionLocalOf { false }
// Read the two measured columns of the expanded header. Neither artwork nor
// list layout is redrawn or resized by this observer.
private class SleeveHeaderProbe {
    var center = 0f
    val mix = mutableFloatStateOf(0f)
}

private val LocalSleeveHeaderProbe = staticCompositionLocalOf<SleeveHeaderProbe?> { null }

@Composable
private fun sleevePosition(compact: Boolean, labels: androidx.compose.runtime.IntState?): Modifier {
    val probe = LocalSleeveHeaderProbe.current ?: return Modifier
    val density = LocalDensity.current
    return Modifier.onGloballyPositioned { info ->
        // Both columns share a parent ending at the bottom of the actions.
        val body = info.parentLayoutCoordinates ?: return@onGloballyPositioned
        val top = info.positionInRoot().y + if (compact) 0f else info.size.height.toFloat()
        val bottom = body.positionInRoot().y + body.size.height
        val y = probe.center - top
        with(density) {
            val clearance = if (compact) 4.dp else SleeveClearance
            val height = (bottom - top - clearance.toPx()).coerceAtLeast(1f)
            val text = if (compact) labels?.intValue?.toFloat() else null
            val end = if (compact) minOf(height, (text ?: 0f) + SleeveFadeLength.toPx()) else height
            probe.mix.floatValue = if (text == null) sleeveMix(y, 0f, end)
                else lightDetailMix(y, text, end, 74.dp.toPx())
        }
    }
}

private val LocalPlaylistHeaderInset = staticCompositionLocalOf { 0.dp }
private val LocalAlbumTitlePosition = staticCompositionLocalOf<(Float) -> Unit> { {} }

@Composable
internal fun collectionTopBarHeight(): Dp =
    WindowInsets.stableStatusBars.union(WindowInsets.displayCutout).asPaddingValues().calculateTopPadding() + headerTop(47.dp) + 47.dp

internal fun Modifier.collectionHeaderGradient(background: State<Color>, progress: () -> Float): Modifier = drawWithCache {
    val base = background.value
    val backdrop = Brush.verticalGradient(0f to base, 0.62f to base, 1f to Color.Transparent)
    onDrawBehind { drawRect(backdrop, alpha = progress().coerceIn(0f, 1f)) }
}

private fun Modifier.albumHeaderGradient(background: State<Color>, progress: () -> Float): Modifier = drawWithCache {
    val base = background.value
    val brush = albumHeaderBrush(base, size.height, 22.dp.toPx())
    onDrawBehind { drawRect(brush, alpha = progress().coerceIn(0f, 1f)) }
}

private fun albumHeaderBrush(color: Color, height: Float, length: Float): Brush {
    val stops = Array(9) { index ->
        val t = index / 8f
        t to color.copy(alpha = color.alpha * (1f - smoothstep(0f, 1f, t)))
    }
    return Brush.verticalGradient(*stops, startY = height - length.coerceAtMost(height), endY = height)
}

private fun Modifier.fadeCollectionHeaderBottom(album: Boolean): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
        val mask = if (album) albumHeaderBrush(Color.Black, size.height, 22.dp.toPx())
        else Brush.verticalGradient(0f to Color.Black, 0.62f to Color.Black, 1f to Color.Transparent)
        onDrawWithContent {
            drawContent()
            drawRect(mask, blendMode = BlendMode.DstIn)
        }
    }

internal fun Modifier.collectionArtworkBackdrop(artwork: State<Color>, surface: Color): Modifier = drawWithCache {
    val top = artwork.value
    val gradient = Brush.verticalGradient(
        0f to top,
        0.26f to top,
        0.60f to androidx.compose.ui.graphics.lerp(top, surface, 0.12f),
        0.86f to androidx.compose.ui.graphics.lerp(top, surface, 0.66f),
        1f to surface,
    )
    onDrawBehind { drawRect(gradient) }
}

// the backdrop is pinned behind the list, so it has to travel most of the way up on its own
private const val CoverFollow = 0.8f
// how far "scrolled" the cover looks behind the song search: soft and a little up, still there like the design
private const val SearchCoverSoftness = 0.42f
private const val CoverSoftBy = 0.55f

@Composable
private fun PlaylistCoverBackdrop(
    coverUrl: String?,
    cover: (@Composable (Modifier) -> Unit)?,
    coverHeight: Dp,
    scrollProgress: () -> Float,
    background: State<Color>,
    bottomColor: Color?,
    continuousFade: Boolean,
) {
    val context = LocalContext.current
    // the card already holds the 544px copy in memory, so that shows instantly while the sharp one loads
    val request = remember(coverUrl) {
        ImageRequest.Builder(context)
            .data(coverUrl?.resize(1200, 1200))
            .placeholderMemoryCacheKey(coverUrl?.resize(544, 544))
            .build()
    }
    // before android 12 the whole frame can't blur, so the picture alone goes soft from a copy blurred once off the main thread
    val frameBlur = rememberElementBlurAvailable()
    val (elementBlur) = rememberPreference(com.mochyy.mochymusic.constants.ElementBlurKey, defaultValue = true)
    val softRequest = remember(coverUrl, frameBlur, elementBlur, cover != null) {
        // a drawn cover is soft already, and with element blur off the cover stays sharp
        if (frameBlur || !elementBlur || cover != null) {
            null
        } else {
            ImageRequest.Builder(context)
                .data(coverUrl?.resize(544, 544))
                .size(192)
                .transformations(SoftBlurTransformation())
                .build()
        }
    }

    val topScrim = opusColor(Color.Black.copy(alpha = 0.34f), Color.White.copy(alpha = 0.84f))
    ScrollAwayCover(
        progress = scrollProgress,
        follow = -CoverFollow,
        modifier = Modifier
            .fillMaxWidth()
            .height(coverHeight),
    ) {
        Box(Modifier.fillMaxSize().artworkEdgeFade(continuousFade) { 1f - smoothstep(0.1f, 0.95f, scrollProgress()) }) {
            if (cover != null) {
                cover(Modifier.fillMaxSize())
            } else {
                if (softRequest != null && !continuousFade) {
                    AsyncImage(
                        model = softRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = if (scrollProgress() > 0f) 1f else 0f },
                    )
                }
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().then(
                        if (softRequest != null && !continuousFade) {
                            Modifier.graphicsLayer {
                                alpha = 1f - smoothstep(0f, CoverSoftBy, scrollProgress())
                                compositingStrategy = CompositingStrategy.ModulateAlpha
                            }
                        } else Modifier,
                    ),
                )
                if (softRequest != null && continuousFade) {
                    AsyncImage(
                        model = softRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            alpha = smoothstep(0f, CoverSoftBy, scrollProgress())
                        },
                    )
                }
            }
        }
    }
}

private const val ClassicBackdropOpenZoom = 1.12f
private const val ClassicBackdropScrollZoom = 0.22f

// the squared style's backdrop: its own cover blurred big behind the square, fading down into the page colour and zooming as it scrolls away
@Composable
private fun PlaylistClassicBackdrop(
    coverUrl: String?,
    cover: (@Composable (Modifier) -> Unit)?,
    height: Dp,
    scrollProgress: () -> Float,
    background: State<Color>,
    continuousFade: Boolean,
) {
    val context = LocalContext.current
    // blurred once, tiny and off the main thread; stretched over the band it's a heavy blur for almost nothing, on every android version
    val request = remember(coverUrl) {
        ImageRequest.Builder(context)
            .data(coverUrl?.resize(544, 544))
            .size(96)
            .transformations(BackdropBlurTransformation(radiusPx = 6))
            .build()
    }
    val settle = remember { Animatable(ClassicBackdropOpenZoom) }
    LaunchedEffect(Unit) { settle.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {
                val p = scrollProgress()
                translationY = -p * size.height * CoverFollow
                val zoom = settle.value + p * ClassicBackdropScrollZoom
                scaleX = zoom
                scaleY = zoom
                transformOrigin = TransformOrigin(0.5f, 0.35f)
            }
            .artworkEdgeFade(continuousFade) { 1f - smoothstep(0.12f, 0.95f, scrollProgress()) },
    ) {
        if (cover != null) {
            cover(Modifier.fillMaxSize())
        } else {
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

    }
}

@Composable
internal fun PlaylistTopBar(
    edgeOpacity: () -> Float,
    surface: Color,
    glassState: GlassState,
    morph: () -> Float,
    coverUrl: String?,
    cover: (@Composable (Modifier) -> Unit)?,
    background: State<Color>,
    onBackClick: () -> Unit,
    onMoreClick: (() -> Unit)?,
    onMiniCoverClick: () -> Unit,
    roundCapsule: Boolean = false,
    mode: PlaylistModeBar? = null,
    title: String? = null,
    shareText: String? = null,
    onShareAlbum: (() -> Unit)? = null,
    albumActions: Boolean = false,
    artworkBehindBar: Boolean = false,
    headerArtwork: (@Composable (Modifier) -> Unit)? = null,
    untintedGlass: Boolean = false,
    onSelectionHeightChanged: (Int) -> Unit = {},
    showBackAction: Boolean = true,
    headerBackStyle: CollectionBackStyle = CollectionBackStyle.Cover,
    headerPortraitUrl: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    trailingWidth: Dp = 0.dp,
) {
    val showChrome by remember { derivedStateOf { morph() > 0.01f } }
    val safeInsets = WindowInsets.stableStatusBars.union(WindowInsets.displayCutout)
    val safePadding = safeInsets.asPaddingValues()
    val direction = androidx.compose.ui.platform.LocalLayoutDirection.current
    val statusBarTop = safePadding.calculateTopPadding()
    val safeSide = maxOf(safePadding.calculateLeftPadding(direction), safePadding.calculateRightPadding(direction))
    val barModifier = Modifier
        .fillMaxWidth()
        .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Top))
        .padding(top = headerTop(if (mode is PlaylistModeBar.Select) 48.dp else 47.dp))
        .then(if (mode is PlaylistModeBar.Select) Modifier else Modifier.height(47.dp))
        .padding(horizontal = 12.dp + safeSide)

    val album = albumActions && mode !is PlaylistModeBar.Select
    val layer = Modifier.fillMaxWidth().height(statusBarTop + if (album) 69.dp else 96.dp)
    Box(modifier = Modifier.fillMaxWidth()) {
        val edge = glassState.topEdge
        val headerField = rememberHeaderField(glassState)
        if (edge == null && !album && showChrome && mode !is PlaylistModeBar.Select) {
            // the theme colour underneath keeps the sharp rows from showing through the frost
            ProgressiveGlassBackground(
                state = glassState,
                maxBlurRadius = { 34f * morph().coerceIn(0f, 1f) },
                tint = when {
                    untintedGlass || artworkBehindBar -> Color.Transparent
                    else -> background.value.copy(alpha = 0.4f)
                },
                // The captured collection already contains the artwork field.
                foundationColor = if (artworkBehindBar || untintedGlass) null else background.value,
                direction = BlurDirection.BottomToTop,
                steps = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(statusBarTop + 96.dp)
                    .graphicsLayer { alpha = morph().coerceIn(0f, 1f) }
            )
        }
        if (edge == null && (album || (showChrome && mode !is PlaylistModeBar.Select))) {
            val fieldLayer = layer.captureControlBackdrop(headerField)
            val backdrop = fieldLayer.graphicsLayer { alpha = morph().coerceIn(0f, 1f) }
                .fadeCollectionHeaderBottom(album)
            when {
                headerArtwork != null -> headerArtwork(backdrop)
                album -> Box(fieldLayer.albumHeaderGradient(background, morph))
                else -> Box(fieldLayer.collectionHeaderGradient(background, morph))
            }
        }

        // Only the captured page contributes colour. Never lay the extracted
        // cover tone over the same pixels a second time.
        if (edge != null) {
            TopFadeBlur(edge, surface, Modifier.matchParentSize(), opacity = edgeOpacity)
        }

        // keyed on the kind of mode only: a new count or a new lambda updates the bar in place,
        // only going in or out of a mode plays the swap
        AnimatedContent(
            targetState = mode,
            contentKey = { it?.javaClass },
            transitionSpec = {
                (fadeIn(tween(180, delayMillis = 60)) + slideInVertically(spring(dampingRatio = 0.8f, stiffness = 500f)) { -it / 3 })
                    .togetherWith(fadeOut(tween(110)) + slideOutVertically(tween(160)) { -it / 4 })
                    .using(SizeTransform(clip = false))
            },
            label = "playlistTopBarMode",
            modifier = when (mode) {
                is PlaylistModeBar.Select -> Modifier.onSizeChanged { onSelectionHeightChanged(it.height) }
                null, is PlaylistModeBar.MixIt -> Modifier
                else -> Modifier.background(background.value)
            },
        ) { shownMode ->
            if (shownMode != null) {
                PlaylistModeBarRow(
                    mode = shownMode,
                    glassState = glassState,
                    coverUrl = coverUrl,
                    cover = cover,
                    tint = background,
                    modifier = barModifier,
                )
            } else {
                PlaylistNormalBarRow(
                    titleInk = com.mochyy.mochymusic.ui.theme.artworkForeground(background.value),
                    modifier = barModifier,
                    morph = morph,
                    glassState = headerField.takeIf { album || showChrome } ?: glassState,
                    coverUrl = coverUrl,
                    cover = cover,
                    background = background,
                    onBackClick = onBackClick,
                    onMoreClick = onMoreClick,
                    onMiniCoverClick = onMiniCoverClick,
                    roundCapsule = roundCapsule,
                    title = title,
                    shareText = shareText,
                    onShareAlbum = onShareAlbum,
                    albumActions = albumActions,
                    showBackAction = showBackAction,
                    headerBackStyle = headerBackStyle,
                    headerPortraitUrl = headerPortraitUrl,
                    trailing = trailing,
                    trailingWidth = trailingWidth,
                )
            }
        }
    }
}

enum class CollectionBackStyle { Cover, Plain, ArtistTopSongs }

/** back (with the mini cover once collapsed where applicable) on the left, the dots on the right */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlaylistNormalBarRow(
    titleInk: Color,
    modifier: Modifier,
    morph: () -> Float,
    glassState: GlassState,
    coverUrl: String?,
    cover: (@Composable (Modifier) -> Unit)?,
    background: State<Color>,
    onBackClick: () -> Unit,
    onMoreClick: (() -> Unit)?,
    onMiniCoverClick: () -> Unit,
    roundCapsule: Boolean,
    title: String?,
    shareText: String?,
    onShareAlbum: (() -> Unit)?,
    albumActions: Boolean,
    showBackAction: Boolean,
    headerBackStyle: CollectionBackStyle,
    headerPortraitUrl: String?,
    trailing: (@Composable () -> Unit)?,
    trailingWidth: Dp,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val artistTopSongs = headerBackStyle == CollectionBackStyle.ArtistTopSongs
    val plainBack = headerBackStyle == CollectionBackStyle.Plain
    val leftWidth = if (!showBackAction) 0.dp else if (plainBack) 40.dp else 114.dp
    val rightWidth = trailingWidth + (if (onShareAlbum == null && shareText.isNullOrBlank()) 0.dp else 48.dp) +
        (if (onMoreClick == null) 0.dp else 48.dp)
    val titleInset = maxOf(leftWidth, rightWidth) + 4.dp
    Box(modifier = modifier) {
        if (showBackAction) Box(Modifier.align(Alignment.CenterStart)) {
            BackPill(
                morph = if (plainBack) ({ 0f }) else morph,
                glassState = glassState,
                coverUrl = if (artistTopSongs) headerPortraitUrl else coverUrl,
                cover = cover.takeUnless { plainBack || artistTopSongs },
                onBackClick = onBackClick,
                onMiniCoverClick = onMiniCoverClick,
                round = roundCapsule || artistTopSongs,
            )
        }
        if (title != null) {
            Text(
                text = title,
                color = titleInk,
                style = TrackTitleStyle,
                maxLines = if (artistTopSongs) 1 else 2,
                overflow = if (artistTopSongs) TextOverflow.Clip else TextOverflow.Ellipsis,
                textAlign = if (artistTopSongs) TextAlign.Start else TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).fillMaxWidth()
                    .then(if (artistTopSongs) Modifier.padding(start = leftWidth + 4.dp, end = rightWidth + 4.dp)
                        .basicMarquee(iterations = Int.MAX_VALUE) else Modifier.padding(horizontal = titleInset))
                    .graphicsLayer { alpha = morph().coerceIn(0f, 1f) },
            )
        }
        val isDark = LocalOpusDarkTheme.current
        val actionFill = OpusPanel
        val shareFill = opusColor(Color.White.copy(alpha = 0.16f), OpusPanel)
        val actionTint = opusColor(Color.White, Color(0xFF0B0F1A))
        Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
            CompositionLocalProvider(LocalControlBackdrop provides glassState) { trailing?.invoke() }
            if (onShareAlbum != null || !shareText.isNullOrBlank()) {
                androidx.compose.material3.IconButton(onClick = onShareAlbum ?: {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(intent, null))
                }) {
                    Box(
                        modifier = Modifier.size(30.dp).controlGlass(
                            if (albumActions) Modifier.albumHeaderActionFill(isDark, actionFill, morph)
                            else Modifier.background(shareFill, CircleShape),
                            state = glassState,
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.podium_share),
                            contentDescription = stringResource(R.string.share),
                            tint = actionTint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            if (onMoreClick != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .controlGlass(Modifier.albumHeaderActionFill(isDark, actionFill, morph), glassState)
                        .clickable(onClick = onMoreClick)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.podium_more),
                        contentDescription = stringResource(R.string.options),
                        tint = actionTint,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

private fun Modifier.albumHeaderActionFill(
    dark: Boolean, lightFill: Color, morph: () -> Float, capsule: Boolean = false,
): Modifier =
    drawBehind {
        fun fill(color: Color) = if (capsule) drawRect(color) else drawCircle(color)
        if (dark) {
            val progress = morph().coerceIn(0f, 1f)
            fill(Color.Black.copy(alpha = 0.28f * (1f - progress)))
            fill(Color.White.copy(alpha = 0.18f * progress))
        } else {
            fill(lightFill)
        }
    }

/**
 * expanded it's only the back button. collapsed it's the 99x47 glass pill from the Figma, with a
 * small copy of the cover that grows out of the back button and settles beside it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BackPill(
    morph: () -> Float,
    glassState: GlassState,
    coverUrl: String?,
    cover: (@Composable (Modifier) -> Unit)?,
    onBackClick: () -> Unit,
    onMiniCoverClick: () -> Unit,
    round: Boolean = false,
) {
    val lightActions = !LocalOpusDarkTheme.current
    val actionFill = OpusPanel
    val actionTint = opusColor(Color.White, Color(0xFF0B0F1A))
    val density = LocalDensity.current
    val miniShape = if (round) CircleShape else TrackShape
    // Radius of the rendered 37dp thumbnail, clamped as Compose clamps it, plus the inset.
    val miniSide = 37.dp
    val hasArt = cover != null || !coverUrl.isNullOrEmpty()
    val showMini = hasArt && morph() > 0.02f
    val amount = if (showMini) morph().coerceIn(0f, 1f) else 0f
    val pillShape = if (round || !showMini) CircleShape else RoundedCornerShape(
        lerp(lerp(30.dp, 47.dp, amount) / 2, backPillCorner(miniShape, density, miniSide, 47.dp), amount)
    )

    Box(
        modifier = Modifier
            .size(width = 99.dp, height = 47.dp)
            .graphicsLayer { translationX = with(density) { 10.dp.toPx() } * morph() }
    ) {
        // the pill's size follows the spring in the layout pass, so it stretches out of the back
        // button (and overshoots a hair) without recomposing anything
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .layout { measurable, _ ->
                    val m = if (showMini) morph().coerceAtLeast(0f) else 0f
                    val width = lerp(30.dp, 99.dp, m).roundToPx()
                    val height = lerp(30.dp, 47.dp, m).roundToPx()
                    val placeable = measurable.measure(Constraints.fixed(width, height))
                    layout(width, height) { placeable.place(0, 0) }
                }
                .controlGlass(
                    fallback = Modifier.clip(pillShape).albumHeaderActionFill(!lightActions, actionFill, morph, capsule = true),
                    state = glassState,
                    shape = pillShape,
                )
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .graphicsLayer { translationX = with(density) { 11.dp.toPx() } * if (showMini) morph() else 0f }
                .size(30.dp)
                .clip(CircleShape)
                .collectionBackClick(onBackClick)
        ) {
            Icon(
                painter = painterResource(R.drawable.podium_chevron_left),
                contentDescription = stringResource(R.string.back_button_desc),
                tint = actionTint,
                modifier = Modifier.size(16.dp),
            )
        }

        if (showMini) {
            val miniModifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = 56.dp)
                .graphicsLayer {
                    // starts tucked under the back button, small, and springs out to its slot;
                    // the spring overshoots a touch, so it lands with a little give
                    val m = morph()
                    translationX = with(density) { (-45).dp.toPx() } * (1f - m)
                    val s = 0.35f + 0.65f * m
                    scaleX = s
                    scaleY = s
                    alpha = m.coerceIn(0f, 1f)
                    shape = miniShape
                    clip = true
                }
                .size(miniSide)
                .homeArtwork(miniShape)
                .clickable(onClick = onMiniCoverClick)
            if (cover != null) {
                cover(miniModifier)
            } else {
                AsyncImage(
                    model = coverUrl?.resize(240, 240),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = miniModifier,
                )
            }
        }
    }
}

/**
 * title, who made it, a stats line, then Play / shuffle (sf) / add to library (rn).
 *
 * [description] is kept below the controls. [compact] is for the pages with no cover of their own:
 * the block sits at the top under
 * the bar instead of at the foot of a cover band, with a bigger title, and [below] can hang a search
 * capsule under the buttons.
 */
@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
fun PlaylistHeader(
    title: String,
    creators: List<CreatorUi>,
    stats: String,
    isPlaying: Boolean,
    onPlayClick: (() -> Unit)? = null,
    onShuffleClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    isSaved: Boolean? = null,
    onSaveClick: () -> Unit = {},
    sortControl: (@Composable () -> Unit)? = null,
    description: String? = null,
    onCreatorClick: ((CreatorUi) -> Unit)? = null,
    compact: Boolean = false,
    below: (@Composable () -> Unit)? = null,
    // opens the list's own song search, from a round button beside shuffle
    onSearchClick: (() -> Unit)? = null,
    // sits at the far end of the button row, like the library pages' grid and list switch
    actionsEnd: (@Composable () -> Unit)? = null,
    shuffleSelected: Boolean? = null,
    actionOpacity: Float = 1f,
    aboveActions: (@Composable () -> Unit)? = null,
    titleEnd: (@Composable () -> Unit)? = null,
    actionsStart: (@Composable () -> Unit)? = null,
) {
    val playlistStyle by rememberEnumPreference(PlaylistStyleKey, defaultValue = PlaylistStyle.FLOW)
    val framedCover = LocalPlaylistFramedCover.current
    val isAlbum = LocalAlbumArtwork.current
    val presentation = LocalCollectionPresentation.current
    val onAlbumTitlePosition = LocalAlbumTitlePosition.current
    val shuffleEnabled = onShuffleClick != null &&
        (shuffleSelected ?: (LocalPlayerConnection.current?.shuffleModeEnabled?.collectAsState()?.value == true))
    // on its side the cover is already at the left, so the block heads the songs without a band or a framed cover of its own
    val sideBySide = LocalPlaylistSideBySide.current
    val sleeve = LocalImmersiveSleeve.current
    val compactDetail = sleeve?.compactDetail == true
    val lightLabels = sleeve?.labels
    val useMinimal = sleeve == null && (compact || (!sideBySide && playlistStyle == PlaylistStyle.MINIMAL))
    val opusCollection = sleeve != null || (LocalOpusCollection.current && !sideBySide && !compact)
    val useClassic = !sideBySide && !compact && (opusCollection || playlistStyle == PlaylistStyle.CLASSIC ||
        (LocalCollectionCoverVisible.current && playlistStyle == PlaylistStyle.MINIMAL))

    val body: @Composable () -> Unit = {
        val alignment = if (opusCollection) Alignment.CenterHorizontally else Alignment.Start
        val insets = Modifier.padding(start = PlaylistInset + 1.dp, end = PlaylistInset)
        val position = if (sleeve == null) Modifier else sleevePosition(compactDetail, lightLabels)
        Column(horizontalAlignment = alignment, modifier = Modifier.fillMaxWidth().then(position).then(insets)) {
            if (sleeve == null && useClassic && framedCover != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 22.dp),
                ) {
                    val shape = RoundedCornerShape(HomeCardCornerRadius)
                    Box(
                        modifier = Modifier
                            .size(playlistClassicCoverSize(presentation))
                            .then(if (presentation != CollectionPresentation.Existing) {
                                Modifier.opusCardShadow(shape, radius = 9.dp, offset = 4.dp, opacity = 0.16f)
                            } else Modifier)
                            .homeArtwork(shape)
                            .background(if (presentation == CollectionPresentation.Liked) Color.Transparent else BoneColor),
                    ) {
                        framedCover(Modifier.fillMaxSize())
                    }
                }
            }
            val heading: @Composable (Modifier) -> Unit = { titleModifier ->
                Text(
                    text = title,
                    style = when {
                        useMinimal -> PlaylistCompactTitleStyle
                        opusCollection && presentation == CollectionPresentation.Album ->
                            PlaylistTitleStyle.copy(fontSize = 27.sp, lineHeight = 29.sp)
                        opusCollection && (compactDetail || presentation != CollectionPresentation.Existing) ->
                            PlaylistTitleStyle.copy(fontSize = 34.sp, lineHeight = 36.sp)
                        else -> PlaylistTitleStyle
                    },
                    color = CollectionText,
                    textAlign = if (opusCollection && presentation != CollectionPresentation.Songs) TextAlign.Center else TextAlign.Start,
                    maxLines = if (presentation == CollectionPresentation.Album && opusCollection) 3 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (isAlbum) titleModifier.onGloballyPositioned {
                        onAlbumTitlePosition(it.localToWindow(Offset.Zero).y + it.size.height)
                    } else if (presentation == CollectionPresentation.Songs) titleModifier.fillMaxWidth() else titleModifier,
                )
            }
            val information: @Composable () -> Unit = {
                if (titleEnd == null) {
                    heading(Modifier)
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        heading(Modifier.weight(1f))
                        titleEnd()
                    }
                }
                if (creators.isNotEmpty()) {
                    Spacer(Modifier.height(3.dp))
                    CreatorRow(creators, onCreatorClick)
                }
                if (stats.isNotEmpty()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = stats,
                        style = PlaylistStatsStyle,
                        color = when {
                            lightLabels != null -> CollectionText.copy(alpha = 0.94f)
                            isAlbum -> CollectionText.copy(alpha = 0.9f)
                            LocalCollectionInterpolatesForeground.current -> CollectionText.copy(alpha = 0.78f)
                            else -> LocalCollectionText.current?.secondary ?: opusColor(Color.White.copy(alpha = 0.62f), OpusSecondaryForeground)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (lightLabels != null) {
                Column(
                    horizontalAlignment = alignment,
                    modifier = Modifier.fillMaxWidth().onSizeChanged { lightLabels.intValue = it.height },
                ) { information() }
            } else information()
            Spacer(Modifier.height(when {
                compactDetail -> 20.dp
                sleeve != null -> SleeveActionGap
                titleEnd == null -> 16.dp
                else -> 24.dp
            }))
            if (aboveActions != null) {
                aboveActions()
                Spacer(Modifier.height(10.dp))
            }
        }
        Column(
            horizontalAlignment = alignment,
            modifier = Modifier.fillMaxWidth()
                .then(if (sleeve != null && !compactDetail) Modifier.heightIn(min = SleeveFadeLength + SleeveClearance) else Modifier)
                .then(insets).padding(bottom = if (compactDetail) 8.dp else 14.dp),
        ) {
            val actions: @Composable () -> Unit = {
                if (onPlayClick != null) {
                    PlayPill(isPlaying = isPlaying, onClick = onPlayClick, fillOpacity = actionOpacity)
                }
                if (onShuffleClick != null) {
                    CircleAction(
                        icon = R.drawable.podium_shuffle,
                        contentDescription = stringResource(if (shuffleEnabled) R.string.action_shuffle_off else R.string.action_shuffle_on),
                        onClick = onShuffleClick,
                        spinOnClick = true,
                        selected = shuffleEnabled,
                        isToggle = shuffleSelected != null,
                        fillOpacity = actionOpacity,
                    )
                }
                if (onSearchClick != null) {
                    CircleAction(
                        icon = R.drawable.podium_search,
                        contentDescription = stringResource(R.string.search_this_list),
                        onClick = onSearchClick,
                        fillOpacity = actionOpacity,
                    )
                }
                if (isSaved != null) {
                    CircleAction(
                        icon = if (isSaved) R.drawable.library_add_check else R.drawable.library_add,
                        contentDescription = stringResource(if (isSaved) R.string.pc_in_library else R.string.add_to_library),
                        onClick = onSaveClick,
                        fillOpacity = actionOpacity,
                    )
                }
            }
            val detailInk = if (sleeve != null) artworkForeground(sleeve.surface) else null
            if (opusCollection || presentation == CollectionPresentation.Songs) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = collectionActionArrangement(presentation),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (detailInk == null) {
                        actionsStart?.invoke()
                        actions()
                        actionsEnd?.invoke()
                    } else CompositionLocalProvider(
                        LocalArtworkForeground provides detailInk,
                        LocalCollectionText provides CollectionInk(detailInk),
                    ) {
                        actionsStart?.invoke()
                        actions()
                        actionsEnd?.invoke()
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    actionsStart?.invoke()
                    actions()
                    if (actionsEnd != null) {
                        Spacer(Modifier.weight(1f))
                        actionsEnd()
                    }
                }
            }
            val details: @Composable () -> Unit = {
                if (sortControl != null) {
                    Spacer(Modifier.height(12.dp))
                    sortControl()
                }
                if (!description.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    val divider = OpusForeground.copy(alpha = 0.16f)
                    Box(Modifier.fillMaxWidth().height(1.dp).background(divider))
                    PlaylistDescription(
                        description,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                    )
                    Box(Modifier.fillMaxWidth().height(1.dp).background(divider))
                }
            }
            if (detailInk == null) details() else CompositionLocalProvider(
                LocalArtworkForeground provides detailInk, LocalCollectionText provides CollectionInk(detailInk), content = details,
            )
        }
        if (below != null) {
            if (!compactDetail) Spacer(Modifier.height(4.dp))
            below()
            if (!compactDetail) Spacer(Modifier.height(10.dp))
        }
    }

    if (sideBySide) {
        // the list already starts under the back button on its side, so the block needs no gap above it
        Column(modifier = modifier.fillMaxWidth()) { body() }
    } else if (sleeve != null) {
        SleeveHeader(sleeve, modifier, body)
    } else if (useMinimal || useClassic) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(top = (playlistCompactHeaderTop() - LocalPlaylistHeaderInset.current).coerceAtLeast(0.dp))
        ) {
            body()
        }
    } else {
        val coverHeight = playlistCoverHeight()
        Box(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = coverHeight * 0.975f),
            contentAlignment = Alignment.BottomStart,
        ) {
            Column { body() }
        }
    }
}

/** where a compact header's title starts: under the status bar and the back button's row */
@Composable
fun playlistCompactHeaderTop(): Dp =
    WindowInsets.stableStatusBars.asPaddingValues().calculateTopPadding() + 78.dp

/** a compact header's rough height, for [PlaylistDetailScaffold]'s headerHeight */
@Composable
fun playlistCompactHeaderHeight(): Dp = playlistCompactHeaderTop() + 120.dp

// the squared style's cover, most of the screen's width so it reads as the page's picture and not a thumbnail
@Composable
private fun playlistClassicCoverSize(presentation: CollectionPresentation): Dp {
    val fraction = when (presentation) {
        CollectionPresentation.Liked -> 0.45f
        CollectionPresentation.Album, CollectionPresentation.Playlist -> 0.66f
        else -> 0.72f
    }
    return (LocalConfiguration.current.screenWidthDp * fraction).dp.coerceAtMost(340.dp)
}

// the squared style's header: the cover, the gap under it and the title block
@Composable
private fun playlistClassicHeaderHeight(presentation: CollectionPresentation): Dp =
    playlistCompactHeaderTop() + playlistClassicCoverSize(presentation) + 22.dp + 120.dp

private val PlaylistCompactTitleStyleCache = com.mochyy.mochymusic.ui.theme.headingTextStyle(
    TextStyle(fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = PlaylistTracking),
)
internal val PlaylistCompactTitleStyle: TextStyle get() = PlaylistCompactTitleStyleCache.current()

/**
 * Two lines of collection description; a tap opens the rest in
 * place. the height eases with the text so the rows below glide down instead of jumping.
 */
@Composable
internal fun PlaylistDescription(text: String, modifier: Modifier = Modifier) {
    var expanded by remember(text) { mutableStateOf(false) }
    var overflows by remember(text) { mutableStateOf(false) }
    val foreground = LocalCollectionText.current?.secondary ?: if (LocalAlbumArtwork.current) OpusForeground.copy(alpha = 0.9f)
    else opusColor(Color.White.copy(alpha = 0.74f), OpusSecondaryForeground)
    Text(
        text = text,
        style = PlaylistStatsStyle.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
        color = foreground,
        maxLines = if (expanded) Int.MAX_VALUE else 2,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow },
        modifier = modifier
            .animateContentSize(spring(dampingRatio = 0.9f, stiffness = 420f))
            .clickable(
                enabled = overflows || expanded,
                interactionSource = null,
                indication = RemoteFocus,
            ) { expanded = !expanded },
    )
}

/** play and pause swap with a little pop, and the pill eases to the new label's width */
@Composable
internal fun PlayPill(isPlaying: Boolean, onClick: () -> Unit, fillOpacity: Float = 1f) {
    val styled = LocalCollectionActions.current
    val fill = if (styled) Color.White else PillFill
    val contentColor = if (fill.luminance() > 0.48f) Color(0xFF18212B) else Color.White
    val shape = if (styled) RoundedCornerShape(11.dp) else CircleShape
    val interaction = remember { MutableInteractionSource() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .pressBounce(interaction)
            .height(if (!styled) 33.dp else 40.dp)
            .clip(shape)
            .background(fill.copy(alpha = if (!styled) fill.alpha * fillOpacity else fill.alpha))
            .clickable(interactionSource = interaction, indication = RemoteFocus, onClick = onClick)
            .animateContentSize(spring(dampingRatio = 0.7f, stiffness = 500f))
            .padding(start = 21.dp, end = 17.dp)
    ) {
        AnimatedContent(
            targetState = isPlaying,
            transitionSpec = { glyphSwap() },
            label = "playPillGlyph",
        ) { playing ->
            Icon(
                painter = painterResource(if (playing) R.drawable.podium_pause else R.drawable.podium_play),
                contentDescription = null,
                tint = if (!styled) PillContent else contentColor,
                modifier = Modifier.size(15.dp),
            )
        }
        Spacer(Modifier.width(9.dp))
        AnimatedContent(
            targetState = isPlaying,
            transitionSpec = { labelSwap() },
            label = "playPillLabel",
        ) { playing ->
            Text(
                text = stringResource(if (playing) R.string.pause else R.string.play),
                style = if (!styled) PillLabelStyle else PillLabelStyle.copy(fontSize = 14.sp),
                color = if (!styled) PillContent else contentColor,
            )
        }
    }
}

/** the round buttons squish when pressed; shuffle gives its arrows a spin, and a changed icon pops in */
@Composable
internal fun CircleAction(
    icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    spinOnClick: Boolean = false,
    selected: Boolean = false,
    isToggle: Boolean = false,
    fillOpacity: Float = 1f,
) {
    val interaction = remember { MutableInteractionSource() }
    val styled = LocalCollectionActions.current
    val fill = when {
        selected -> OpusAccent
        styled -> OpusForeground.copy(alpha = 0.07f)
        else -> PillFill
    }
    val shape = if (styled) RoundedCornerShape(10.dp) else CircleShape
    val spin = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .pressBounce(interaction)
            .size(if (styled) 40.dp else 33.dp)
            .clip(shape)
            .background(fill.copy(alpha = fill.alpha * fillOpacity))
            .liquidGlassRim(shape)
            .then(if (styled) Modifier.border(1.dp, OpusForeground.copy(alpha = 0.09f), shape) else Modifier)
            .then(if (isToggle) Modifier.semantics {
                role = Role.Switch
                toggleableState = ToggleableState(selected)
            } else Modifier)
            .clickable(interactionSource = interaction, indication = RemoteFocus) {
                if (spinOnClick) {
                    scope.launch {
                        spin.snapTo(0f)
                        spin.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                    }
                }
                onClick()
            }
    ) {
        AnimatedContent(
            targetState = icon,
            transitionSpec = { glyphSwap() },
            label = "circleActionIcon",
        ) { res ->
            Icon(
                painter = painterResource(res),
                contentDescription = contentDescription,
                tint = when {
                    selected && styled -> com.mochyy.mochymusic.ui.theme.artworkForeground(fill)
                    selected -> Color(0xFF0B0F1A)
                    styled -> OpusForeground
                    else -> PillContent
                },
                modifier = Modifier
                    .size(17.dp)
                    .graphicsLayer { rotationZ = spin.value * 360f },
            )
        }
    }
}

/** an icon swap: the new one springs up from small while the old one shrinks away */
private fun <S> AnimatedContentTransitionScope<S>.glyphSwap(): ContentTransform =
    (scaleIn(initialScale = 0.4f, animationSpec = spring(dampingRatio = 0.5f, stiffness = 700f)) + fadeIn(tween(120)))
        .togetherWith(scaleOut(targetScale = 0.4f, animationSpec = tween(110)) + fadeOut(tween(90)))
        .using(SizeTransform(clip = false))

/** a label swap: the new word rises in as the old one lifts out */
private fun <S> AnimatedContentTransitionScope<S>.labelSwap(): ContentTransform =
    (slideInVertically(spring(dampingRatio = 0.75f, stiffness = 600f)) { it / 2 } + fadeIn(tween(140)))
        .togetherWith(slideOutVertically(tween(120)) { -it / 2 } + fadeOut(tween(100)))
        .using(SizeTransform(clip = false))

/** creator avatars side by side, overlapping when there's more than one */
@Composable
private fun CreatorRow(creators: List<CreatorUi>, onClick: ((CreatorUi) -> Unit)? = null) {
    val shown = creators.take(3)
    val avatar = 16.dp
    val step = 11.dp
    Row(
        verticalAlignment = Alignment.CenterVertically,
        // the lead creator opens; an album by several artists leads with the first of them
        modifier = if (onClick != null) {
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onClick(creators.first()) }
        } else {
            Modifier
        },
    ) {
        Box(modifier = Modifier.size(width = avatar + step * (shown.size - 1), height = avatar)) {
            shown.forEachIndexed { index, creator ->
                CreatorAvatar(
                    creator = creator,
                    size = avatar,
                    modifier = Modifier
                        .offset(x = step * index)
                        .zIndex((shown.size - index).toFloat())
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = when (creators.size) {
                1 -> creators[0].name
                2 -> "${creators[0].name} & ${creators[1].name}"
                else -> "${creators[0].name}, ${creators[1].name} & ${creators.size - 2} more"
            },
            style = PlaylistCreatorStyle,
            color = CollectionText.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CreatorAvatar(creator: CreatorUi, size: Dp, modifier: Modifier = Modifier) {
    val url = if (creator.artistId == null) creator.avatarUrl
        else rememberArtistPortrait(creator.artistId, creator.name, creator.avatarUrl)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.28f))
            .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
    ) {
        if (url != null) {
            AsyncImage(
                model = url.resize(120, 120),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = creator.name.take(1).uppercase(),
                style = PlaylistStatsStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = CollectionText,
            )
        }
    }
}

/** the "last added ⌄" label under the buttons; opens a small menu of sort orders */
@Composable
fun <T : Enum<T>> PlaylistSortControl(
    current: T,
    descending: Boolean,
    options: List<T>,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onToggleDirection: () -> Unit,
    showDirection: (T) -> Boolean = { true },
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { expanded = true }
                .padding(vertical = 4.dp)
        ) {
            Text(
                text = label(current).lowercase(),
                style = PlaylistStatsStyle.copy(fontSize = 12.sp),
                color = CollectionText.copy(alpha = 0.72f),
            )
            Icon(
                painter = painterResource(R.drawable.expand_more),
                contentDescription = null,
                tint = OpusForeground.copy(alpha = 0.72f),
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer { rotationZ = if (showDirection(current) && !descending) 180f else 0f }
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(18.dp),
            containerColor = opusColor(Color(0xFF1E1F23), Color(0xFFF0F3F7)),
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label(option),
                            style = TrackTitleStyle,
                            color = if (option == current) OpusForeground else OpusForeground.copy(alpha = 0.7f),
                        )
                    },
                    trailingIcon = if (option == current && showDirection(option)) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.expand_more),
                                contentDescription = stringResource(if (descending) R.string.pc_sort_descending else R.string.pc_sort_ascending),
                                tint = OpusForeground,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { rotationZ = if (descending) 0f else 180f }
                            )
                        }
                    } else null,
                    onClick = {
                        if (option == current) onToggleDirection() else onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

/** a song row as drawn in the Figma playlist: 39dp cover, two lines, the dots on the right */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlaylistTrackRow(
    thumbnailUrl: String?,
    title: String,
    subtitle: String,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    /** an artist's row: a round photo instead of the rounded square */
    coverShape: androidx.compose.ui.graphics.Shape = TrackShape,
    /** applied to the cover itself, e.g. to open an album growing out of it */
    coverModifier: Modifier = Modifier,
    /** a song's id: marks the row when the song is downloaded or an imported file */
    songId: String? = null,
    /** Optional like action; hidden when a selection-mode trailing control is present. */
    liked: Boolean? = null,
    onLikeClick: (() -> Unit)? = null,
    explicit: Boolean = false,
    showCover: Boolean = true,
    trackNumber: Int? = null,
    duration: String? = null,
    showRule: Boolean = false,
    ruleAlpha: (() -> Float)? = null,
) {
    val playback = com.mochyy.mochymusic.ui.component.rowPlayback(songId, isActive, isPlaying)
    val presentation = LocalCollectionPresentation.current
    val opusCollection = LocalOpusCollection.current
    val rowRule = CollectionText.copy(alpha = 0.22f)
    // Keep album rows as compact as the other tracks while giving the heart a 48dp tap target.
    val verticalPadding = if (trailing == null && liked != null && onLikeClick != null) 5.dp else 9.dp
    val accented = playback.active && presentation != CollectionPresentation.Existing && presentation != CollectionPresentation.Liked
    val controlColor = if (accented) {
        opusColor(Color(0xFF9EC9FA), Color(0xFF23599C))
    } else {
        OpusForeground.copy(alpha = if (playback.active) 1f else 0.94f)
    }
    val text = LocalCollectionText.current
    val titleColor = when {
        songId != null && playback.active -> com.mochyy.mochymusic.ui.theme.rememberPlaybackInk()
        accented -> controlColor
        else -> text?.primary ?: controlColor
    }
    val metadataColor = if (LocalImmersiveSleeve.current?.compactDetail == true && !LocalOpusDarkTheme.current) {
        OpusForeground.copy(alpha = 0.7f)
    } else text?.secondary
    val subtitleStyle = TrackSubtitleStyle
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (showRule || opusCollection || presentation != CollectionPresentation.Existing) Modifier.drawBehind {
                    drawLine(
                        color = rowRule,
                        alpha = ruleAlpha?.invoke() ?: 1f,
                        start = androidx.compose.ui.geometry.Offset(PlaylistInset.toPx(), size.height - 1f),
                        end = androidx.compose.ui.geometry.Offset(size.width - 16.dp.toPx(), size.height - 1f),
                    )
                } else Modifier
            )
            .combinedClickable(
                interactionSource = null,
                indication = TrackHighlight,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(start = PlaylistInset, end = 24.dp, top = verticalPadding, bottom = verticalPadding)
    ) {
        if (showCover) Box(
            modifier = Modifier
                .size(if (presentation == CollectionPresentation.Existing && opusCollection) 48.dp else 39.dp)
                .then(coverModifier)
                .background(BoneColor, coverShape)
        ) {
            ItemThumbnail(
                thumbnailUrl = songId?.let {
                    com.mochyy.mochymusic.models.rememberRecordingArtwork(it, null, thumbnailUrl)
                } ?: thumbnailUrl,
                isActive = playback.active,
                isPlaying = playback.playing,
                shape = coverShape,
                imageSizePx = 256,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(Modifier.size(width = 24.dp, height = 39.dp), contentAlignment = Alignment.Center) {
                if (playback.active && playback.playing) {
                    com.mochyy.mochymusic.ui.component.PlayingIndicator(
                        color = titleColor,
                        modifier = Modifier.height(18.dp),
                    )
                } else if (trackNumber != null) {
                    Text(trackNumber.toString(), style = subtitleStyle, color = metadataColor ?: OpusForeground.copy(alpha = 0.61f))
                }
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = if (showCover) 11.dp else 5.dp, end = 11.dp)
        ) {
            com.mochyy.mochymusic.ui.component.TitleWithMarks(
                text = title,
                songId = songId,
                style = TrackTitleStyle,
                explicit = explicit,
                color = titleColor,
                showFileFormat = !LocalAlbumArtwork.current,
            )
            Text(
                text = subtitle,
                style = subtitleStyle,
                color = metadataColor ?: OpusForeground.copy(alpha = 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!duration.isNullOrEmpty()) {
            Text(duration, style = subtitleStyle, color = metadataColor ?: OpusForeground.copy(alpha = 0.61f), maxLines = 1)
        }
        if (trailing == null && liked != null && onLikeClick != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onLikeClick),
            ) {
                Icon(
                    painter = painterResource(if (liked) R.drawable.opus_collection_heart_filled else R.drawable.opus_collection_heart),
                    contentDescription = stringResource(if (liked) R.string.action_remove_like else R.string.action_like),
                    tint = if (liked) ReadableAccent else opusColor(Color.Unspecified, controlColor),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onMenuClick)
            ) {
                Icon(
                    painter = painterResource(R.drawable.podium_more),
                    contentDescription = stringResource(R.string.more_options),
                    tint = CollectionText.copy(alpha = 0.78f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** stand-in rows while the songs are still loading */
@Composable
fun PlaylistTrackBones(rows: Int = 7) {
    BonesHost(modifier = Modifier.fillMaxWidth()) {
        repeat(rows) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = PlaylistInset, top = 9.dp, bottom = 9.dp)
            ) {
                Bone(width = 39.dp, height = 39.dp, shape = TrackShape)
                Spacer(Modifier.width(11.dp))
                Column {
                    Bone(width = 78.dp, height = 13.dp)
                    Spacer(Modifier.height(4.dp))
                    Bone(width = 45.dp, height = 9.dp)
                }
            }
        }
    }
}

/** The two rules mark the end of the songs, above the existing collection totals. */
@Composable
internal fun CollectionLineLabel(@androidx.annotation.StringRes label: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        ReceiptRule(Modifier.weight(1f))
        Text(
            text = stringResource(label),
            style = ReceiptCenterStyle.copy(letterSpacing = 0.15.em),
            color = CollectionText,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 5.dp),
        )
        ReceiptRule(Modifier.weight(1f))
    }
}

@Composable
fun CollectionEndOfLine(
    songCount: Int,
    totalSeconds: Int,
    @androidx.annotation.StringRes label: Int = R.string.pc_end_of_playlist,
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = PlaylistInset).padding(top = 18.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CollectionLineLabel(label)
        val minutes = (totalSeconds + 30) / 60
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        ) {
            val totals = listOf(
                pluralStringResource(R.plurals.pc_detail_songs, songCount, songCount),
                pluralStringResource(R.plurals.pc_detail_minutes, minutes, minutes),
            )
            Text(
                totals.joinToString(" · "), style = TrackSubtitleStyle.copy(fontSize = 10.sp),
                color = LocalCollectionText.current?.secondary ?: OpusSecondaryForeground, textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun PlaylistEndOfLine(songCount: Int, totalSeconds: Int) {
    CollectionEndOfLine(songCount, totalSeconds, label = R.string.pc_detail_end_of_line)
}

@Composable
private fun ReceiptRule(modifier: Modifier = Modifier) {
    val ruleColor = CollectionText.copy(alpha = 0.24f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .drawBehind {
                drawLine(
                    color = ruleColor,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 0.75.dp.toPx(),
                )
            }
    )
}

/** header for the sections after the list, like "Featured Artist >" */
@Composable
fun PlaylistSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = true,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .padding(start = PlaylistInset - 4.dp, end = PlaylistInset)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Text(text = title, style = SectionTitleStyle, color = CollectionText, maxLines = 1)
        if (showChevron) {
            Spacer(Modifier.width(6.dp))
            Icon(
                painter = painterResource(R.drawable.podium_chevron_right),
                contentDescription = null,
                tint = OpusForeground.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** big round artist photos under the list, most featured first */
@Composable
fun FeaturedArtistsRow(
    artists: List<FeaturedArtistUi>,
    onArtistClick: (FeaturedArtistUi) -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.pc_featured_artist),
    onTitleClick: (() -> Unit)? = null,
    showChevron: Boolean = true,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        PlaylistSectionTitle(title = title, onClick = onTitleClick, showChevron = showChevron)
        Spacer(Modifier.height(9.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = PlaylistInset),
            horizontalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            items(items = artists, key = { it.id }) { artist ->
                val thumbnail = rememberArtistPortrait(artist.id, artist.name, artist.thumbnailUrl)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(95.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onArtistClick(artist) }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(95.dp)
                            .clip(CircleShape)
                            .background(BoneColor)
                    ) {
                        val url = thumbnail
                        if (url != null) {
                            AsyncImage(
                                model = url.resize(300, 300),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.podium_person),
                                contentDescription = null,
                                tint = OpusForeground.copy(alpha = 0.6f),
                                modifier = Modifier.size(38.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = artist.name,
                        style = TrackTitleStyle.copy(fontSize = 13.sp),
                        color = LocalCollectionText.current?.primary ?: OpusForeground.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** One continuous artwork field shared by the list and its header. */
internal fun Modifier.ambientArtworkBackdrop(
    base: State<Color>,
    palette: State<List<Color>>,
): Modifier = drawWithCache {
    val fieldSize = size
    val root = base.value
    val colors = palette.value
    val foreground = com.mochyy.mochymusic.ui.theme.artworkForeground(root)
    // Retain the exact primary color. Limit only the contribution of extreme secondary colors
    // to the background when necessary for text contrast; this is identical in both themes.
    fun tone(index: Int, fallback: Color): Color = colors.getOrNull(index)?.let {
        com.mochyy.mochymusic.ui.theme.readableArtworkColor(it, root, foreground)
    } ?: fallback
    val a = tone(0, root)
    val b = tone(1, a)
    val c = tone(2, b)
    val d = tone(3, c)
    val e = tone(4, d)
    val vertical = Brush.verticalGradient(0f to root, 0.24f to a, 0.54f to b, 0.79f to c, 1f to d, endY = fieldSize.height)
    val radius = maxOf(fieldSize.width, fieldSize.height) * 0.82f
    val left = Brush.radialGradient(
        colors = listOf(d.copy(alpha = 0.68f), d.copy(alpha = 0f)),
        center = Offset(fieldSize.width * 0.10f, fieldSize.height * 0.36f),
        radius = radius.coerceAtLeast(1f),
    )
    val right = Brush.radialGradient(
        colors = listOf(e.copy(alpha = 0.60f), e.copy(alpha = 0f)),
        center = Offset(fieldSize.width * 0.95f, fieldSize.height * 0.57f),
        radius = radius.coerceAtLeast(1f),
    )
    onDrawBehind {
        drawRect(root)
        drawRect(vertical)
        drawRect(left)
        drawRect(right)
    }
}

/** Mask the entire header layer, including its blurred edges, into the shared field. */
internal fun Modifier.artworkEdgeFade(continuous: Boolean = false, strength: () -> Float = { 1f }): Modifier =
    graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
        if (continuous) alpha = strength().coerceIn(0f, 1f)
    }
        .drawWithCache {
            val mask = Brush.verticalGradient(
                0f to Color.White, 0.36f to Color.White,
                0.65f to Color.White.copy(alpha = 0.65f),
                0.85f to Color.White.copy(alpha = 0.14f),
                1f to Color.Transparent,
            )
            onDrawWithContent {
                drawContent()
                drawRect(
                    mask,
                    alpha = if (continuous) 1f else strength().coerceIn(0f, 1f),
                    blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                )
            }
        }

internal fun backPillCorner(
    image: androidx.compose.foundation.shape.CornerBasedShape,
    density: androidx.compose.ui.unit.Density,
    side: Dp,
    height: Dp,
): Dp = with(density) {
    val size = androidx.compose.ui.geometry.Size(side.toPx(), side.toPx())
    val corner = image.topStart.toPx(size, this).toDp().coerceIn(0.dp, side / 2)
    corner + (height - side) / 2
}
