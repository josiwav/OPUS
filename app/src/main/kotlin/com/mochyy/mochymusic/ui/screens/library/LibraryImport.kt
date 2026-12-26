// LibraryImport.kt
//
// What the Library shows about importing: the banner at the top that opens the import sheet (see
// LibraryImportFlow.kt) - and turns into a progress bar while an import runs - and the import
// sources' icons, for their category cards.

package com.mochyy.mochymusic.ui.screens.library

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.importer.ImportProgress
import com.mochyy.mochymusic.importer.ImportSource
import com.mochyy.mochymusic.importer.account.AccountService
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.mochyy.mochymusic.ui.screens.search.SearchColors
import com.mochyy.mochymusic.ui.component.damageBoundary
import com.mochyy.mochymusic.ui.component.opusCardShadow
import com.mochyy.mochymusic.ui.screens.setup.onboarding.ProviderSquircle
import com.mochyy.mochymusic.ui.screens.setup.onboarding.SquircleShape
import com.mochyy.mochymusic.ui.theme.opusColor

/** The services the banner flows past - the ones an account can be imported from. */
private val BannerServices = listOf(
    AccountService.SPOTIFY,
    AccountService.APPLE_MUSIC,
    AccountService.YOUTUBE_MUSIC,
    AccountService.TIDAL,
)

private val BannerShape = RoundedCornerShape(24.dp)

/** How long the marquee takes to carry one service's icon past - the whole set is four of these. */
private const val MarqueeMsPerIcon = 2600

/** The account service a source stands for, where it has an app icon of its own to show. */
internal fun ImportSource.service(): AccountService? = when (this) {
    ImportSource.SPOTIFY -> AccountService.SPOTIFY
    ImportSource.APPLE_MUSIC -> AccountService.APPLE_MUSIC
    ImportSource.TIDAL -> AccountService.TIDAL
    ImportSource.YOUTUBE_MUSIC -> AccountService.YOUTUBE_MUSIC
    ImportSource.DEEZER, ImportSource.SOUNDCLOUD, ImportSource.OTHER -> null
}

/** The services the Imported tab always lists, in the mock's order, even before anything came from them. */
internal val ImportedTabServices = listOf(
    ImportSource.SPOTIFY,
    ImportSource.YOUTUBE_MUSIC,
    ImportSource.APPLE_MUSIC,
    ImportSource.TIDAL,
)

/** A service's name on a half-width card, where "YouTube Music" next to its icon would be cut off. */
internal val ImportSource.cardLabel: String
    get() = if (this == ImportSource.YOUTUBE_MUSIC) "YouTube" else label

/** A source's app icon, or - for one with no icon of ours - a neutral squircle with a note in it. */
@Composable
internal fun ImportSourceIcon(source: ImportSource, size: Dp, modifier: Modifier = Modifier) {
    val service = source.service()
    if (service != null) {
        ProviderSquircle(service, size = size, modifier = modifier)
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(size)
                .clip(SquircleShape)
                .background(SearchColors.TileHigh),
        ) {
            Icon(
                painter = painterResource(R.drawable.podium_library),
                contentDescription = source.label,
                tint = SearchColors.Secondary,
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

/**
 * The banner at the top of the All and Imported tabs. Idle, it invites an import - the services'
 * icons flowing past, "Import your music here!" - and opens the import sheet. While an import runs
 * it is replaced by its progress.
 */
@Composable
fun LibraryImportBanner(
    progress: ImportProgress,
    onOpenSheet: () -> Unit,
    onOpenProgress: () -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
) {
    Crossfade(
        targetState = progress.isRunning,
        label = "libraryImportBanner",
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
    ) { running ->
        if (running) {
            ImportProgressBanner(progress = progress, onClick = onOpenProgress)
        } else {
            ImportPromoBanner(onClick = onOpenSheet, onDismiss = onDismiss)
        }
    }
}

@Composable
private fun ImportPromoBanner(onClick: () -> Unit, onDismiss: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(17.dp)
    val colors = opusColor(Color(0xFF202B41), Color(0xFFE2EBFB)) to
        opusColor(Color(0xFF1F1F22), Color(0xFFECECF2))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 100.dp)
            .opusCardShadow(shape)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(colors.first, colors.second)))
            .border(0.5.dp, LibraryCardBorder, shape)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 13.dp),
        ) {
            ProviderMarquee(Modifier.padding(start = 12.dp, end = if (onDismiss != null) 45.dp else 12.dp))
            Spacer(Modifier.height(9.dp))
            Text(
                text = stringResource(R.string.lib_import_banner_title),
                color = SearchColors.Primary,
                fontSize = 17.sp,
                lineHeight = 20.sp,
                letterSpacing = (-0.4).sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 12.dp, end = if (onDismiss != null) 40.dp else 12.dp),
            )
        }
        if (onDismiss != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(25.dp)
                    .clip(CircleShape)
                    .background(opusColor(Color(0xFF111113), Color.White))
                    .clickable(role = Role.Button, onClick = onDismiss),
            ) {
                Icon(
                    painter = painterResource(R.drawable.podium_close),
                    contentDescription = stringResource(R.string.close),
                    tint = SearchColors.Primary,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

// Let an entering edge overlap the departing one without ever duplicating a complete logo.
internal fun providerPeriod(viewport: Float, tile: Float): Float =
    maxOf(viewport + tile * 0.35f, tile * 1.16f * BannerServices.size)

@Composable
private fun ProviderMarquee(modifier: Modifier = Modifier) {
    val tile = 56.dp
    val travel = rememberInfiniteTransition(label = "providerMarquee").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(MarqueeMsPerIcon * BannerServices.size, easing = LinearEasing)),
        label = "providerMarqueeTravel",
    )
    BoxWithConstraints(modifier.fillMaxWidth().height(tile).clipToBounds().damageBoundary()) {
        val period = with(LocalDensity.current) {
            providerPeriod(maxWidth.toPx(), tile.roundToPx().toFloat())
        }
        BannerServices.forEachIndexed { index, service ->
            repeat(2) { copy ->
                ProviderSquircle(service, size = tile, modifier = Modifier.align(Alignment.CenterStart).graphicsLayer {
                    translationX = providerPosition(index, travel.value, period, size.width) + copy * period
                })
            }
        }
    }
}

internal fun providerPosition(index: Int, travel: Float, period: Float, width: Float): Float {
    val left = ((index.toFloat() / BannerServices.size - travel + 1f) % 1f) * period
    return if (left >= period - width) left - period else left
}

/** The banner while an import runs: a white bar and what it is doing. */
@Composable
private fun ImportProgressBanner(progress: ImportProgress, onClick: () -> Unit) {
    val total = progress.totalTracks
    val done = minOf(progress.processedTracks, total)
    val fraction = animateFloatAsState(
        targetValue = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f,
        animationSpec = tween(350),
        label = "libraryImportFraction",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BannerShape)
            .background(SearchColors.Tile)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 26.dp),
    ) {
        // Drawn from the animated value in the draw phase: the bar moves without recomposing.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.14f))
                .drawBehind {
                    drawRoundRect(
                        color = Color.White,
                        size = Size(size.width * fraction.value.coerceAtLeast(0.02f), size.height),
                        cornerRadius = CornerRadius(size.height / 2f),
                    )
                },
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = when {
                progress.resync != null && total <= 0 ->
                    stringResource(R.string.lib_import_checking_resync, progress.resync.playlistName)
                progress.resync != null ->
                    stringResource(R.string.lib_import_adding_resync, done, total, progress.resync.playlistName)
                total <= 0 -> stringResource(R.string.lib_import_getting_ready)
                progress.source != null ->
                    stringResource(R.string.lib_import_adding_from, done, total, progress.source.label)
                else -> stringResource(R.string.lib_import_adding, done, total)
            },
            color = SearchColors.Primary,
            fontSize = 21.sp,
            lineHeight = 25.sp,
            letterSpacing = (-0.4).sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
