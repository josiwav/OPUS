package com.mochyy.mochymusic.ui.screens.library

import com.mochyy.mochymusic.ui.component.detail.CollectionBackdrop
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.component.HomeCardHighlight
import com.mochyy.mochymusic.ui.component.containerTransformSource
import com.mochyy.mochymusic.ui.component.opusCardShadow
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import com.mochyy.mochymusic.ui.theme.LocalOpusDarkTheme
import com.mochyy.mochymusic.ui.component.detail.LocalCollectionText
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.theme.rememberCoverThemeColor
import com.mochyy.mochymusic.ui.utils.resize
import com.mochyy.mochymusic.utils.rememberArtistPortrait

internal enum class LibraryCollectionDesign { Albums, Artists, Playlists, Songs }

@Composable
internal fun libraryCollectionAccent(design: LibraryCollectionDesign): Color = when (design) {
    LibraryCollectionDesign.Albums, LibraryCollectionDesign.Songs ->
        opusColor(Color(0xFFBDD9FC), Color(0xFF2B5688))
    LibraryCollectionDesign.Artists -> opusColor(Color(0xFFF0C3AE), Color(0xFF86503A))
    LibraryCollectionDesign.Playlists -> opusColor(Color(0xFFFFBDA7), Color(0xFF8A392F))
}

@Composable
internal fun libraryCollectionBackdrop(design: LibraryCollectionDesign, artworkUrl: String?): CollectionBackdrop {
    val sample = artworkUrl?.let { app.podium.rememberModernPalette(it).top }
    return libraryIndexColors(design, sample ?: libraryCollectionAccent(design), LocalOpusDarkTheme.current)
}

internal fun libraryIndexColors(design: LibraryCollectionDesign, glow: Color, dark: Boolean): CollectionBackdrop {
    val base = if (dark) Color.Black else Color(0xFFF5F6F7)
    val top = lerp(base, glow, if (dark) 0.21f else 0.12f)
    val lower = if (design == LibraryCollectionDesign.Songs) {
        if (dark) base else Color(0xFFE8F6F7)
    } else base
    return CollectionBackdrop(top, base, lower)
}

@Composable
internal fun LibraryCollectionSearchButton(onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(34.dp).clip(CircleShape)
            .background(opusColor(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.68f)))
            .border(1.dp, OpusForeground.copy(alpha = 0.09f), CircleShape)
            .clickable(onClick = onClick),
    ) {
        Icon(
            painterResource(R.drawable.podium_search), stringResource(R.string.opus_search_collection),
            tint = opusColor(OpusForeground, Color(0xFF0B0F1A)), modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
internal fun LibraryFeaturedCollection(
    entry: CollectionEntry,
    design: LibraryCollectionDesign,
    onOpen: () -> Unit,
    onMenu: () -> Unit,
) {
    val playlist = design == LibraryCollectionDesign.Playlists
    val shape = RoundedCornerShape(16.dp)
    val fallback = libraryCollectionAccent(design)
    val artwork = if (playlist) entry.thumbnailUrl else rememberArtistPortrait(entry.id, entry.title, entry.thumbnailUrl)
    val artworkTone by rememberCoverThemeColor(artwork)
    val tint = artworkTone ?: fallback
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 14.dp)) {
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(1.66f).opusCardShadow(shape)
                .clip(shape)
                .background(Brush.horizontalGradient(listOf(lerp(tint, Color(0xFFCE5834), 0.38f), lerp(tint, Color.Black, 0.58f))))
                .border(1.dp, OpusForeground.copy(alpha = 0.10f), shape)
                .combinedClickable(interactionSource = null, indication = HomeCardHighlight, onClick = onOpen, onLongClick = onMenu),
            contentAlignment = Alignment.Center,
        ) {
            if (playlist) {
                Box(
                    Modifier.fillMaxSize().padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    LibraryFeatureArtwork(
                        url = artwork,
                        entry = entry,
                        modifier = Modifier.aspectRatio(1f, matchHeightConstraintsFirst = true),
                    )
                }
                Box(
                    Modifier.align(Alignment.TopEnd).padding(10.dp).size(36.dp).clip(CircleShape)
                        .background(Color(0xC9181315)).border(1.dp, Color.White.copy(alpha = 0.19f), CircleShape)
                        .clickable(onClick = onMenu),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.podium_more), stringResource(R.string.more_options),
                        tint = Color.White, modifier = Modifier.size(18.dp))
                }
            } else {
                AsyncImage(
                    model = artwork?.resize(680, 460), contentDescription = null,
                    contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().combinedClickable(onClick = onOpen, onLongClick = onMenu).padding(vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LibraryFeatureCaption(entry, Modifier.weight(1f))
            if (playlist) LibraryFeatureArrow(tint = fallback)
        }
        HorizontalDivider(color = OpusForeground.copy(alpha = 0.11f))
    }
}

@Composable
internal fun LibraryAlbumFeature(
    entry: CollectionEntry,
    artOnStart: Boolean,
    onOpen: () -> Unit,
    onMenu: () -> Unit,
) {
    val palette by rememberCoverThemeColor(entry.thumbnailUrl)
    val tone = palette ?: libraryCollectionAccent(LibraryCollectionDesign.Albums)
    val disc = opusColor(lerp(tone, Color(0xFF132036), 0.46f), lerp(tone, Color(0xFF172338), 0.63f))
    val art: @Composable (Modifier) -> Unit = { modifier ->
        Box(modifier.aspectRatio(1.30f)) {
            Canvas(Modifier.fillMaxSize()) {
                val radius = size.height * 0.43f
                val center = Offset(if (artOnStart) size.width - radius else radius, size.height / 2f)
                val lacquer = lerp(disc, Color(0xFF090A0D), 0.82f)
                drawCircle(lacquer, radius, center)
                val groove = 0.35.dp.toPx()
                for (ring in 16..57) {
                    val band = ring % 9 == 0
                    drawCircle(
                        if (band) Color.Black.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.09f + (ring % 3) * 0.025f),
                        radius * ring / 60f, center, style = Stroke(if (band) groove * 2 else groove),
                    )
                }
                val glint = Color(0xFFDCEAFF)
                drawCircle(
                    Brush.sweepGradient(
                        0f to Color.Transparent, 0.06f to glint.copy(alpha = 0.24f),
                        0.13f to Color.Transparent, 0.39f to Color.Transparent,
                        0.44f to glint.copy(alpha = 0.12f), 0.48f to Color.Transparent,
                        0.56f to glint.copy(alpha = 0.27f), 0.63f to Color.Transparent,
                        0.89f to Color.Transparent, 0.94f to glint.copy(alpha = 0.14f), 1f to Color.Transparent,
                        center = center,
                    ), radius, center,
                )
                drawCircle(glint.copy(alpha = 0.32f), radius - groove, center, style = Stroke(groove * 2))
            }
            LibraryFeatureArtwork(
                entry = entry,
                url = entry.thumbnailUrl,
                modifier = Modifier.align(if (artOnStart) Alignment.CenterStart else Alignment.CenterEnd)
                    .aspectRatio(1f, matchHeightConstraintsFirst = true),
            )
        }
    }
    val caption: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
            LibraryFeatureCaption(entry)
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Row(
            Modifier.fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color.Transparent, tone.copy(alpha = 0.10f), Color.Transparent)))
                .combinedClickable(onClick = onOpen, onLongClick = onMenu).padding(vertical = 23.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (artOnStart) {
                art(Modifier.weight(1.55f))
                caption(Modifier.weight(1f))
            } else {
                caption(Modifier.weight(1f))
                art(Modifier.weight(1.55f))
            }
        }
        HorizontalDivider(color = OpusForeground.copy(alpha = 0.12f))
    }
}

@Composable
private fun LibraryFeatureArtwork(entry: CollectionEntry, url: String?, modifier: Modifier) {
    val shape = RoundedCornerShape(com.mochyy.mochymusic.constants.GridThumbnailCornerRadius)
    val shared = entry.sharedElementKey?.let { Modifier.containerTransformSource(it, cornerRadius = 9.dp) } ?: Modifier
    Box(
        modifier.then(shared).opusCardShadow(shape, radius = 7.dp, offset = 4.dp, opacity = 0.15f)
            .clip(shape).background(OpusForeground.copy(alpha = 0.08f))
            .border(1.dp, OpusForeground.copy(alpha = 0.10f), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isNullOrBlank()) {
            Icon(painterResource(R.drawable.podium_note), null, tint = OpusSecondaryForeground, modifier = Modifier.size(34.dp))
        } else {
            AsyncImage(model = url.resize(480, 480), contentDescription = null,
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun LibraryFeatureCaption(entry: CollectionEntry, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            entry.title, fontFamily = InterFontFamily, fontSize = 27.sp, lineHeight = 28.sp,
            letterSpacing = (-0.05).em, fontWeight = FontWeight.Bold, color = LocalCollectionText.current?.primary ?: OpusForeground,
            maxLines = 3, overflow = TextOverflow.Ellipsis,
        )
        entry.subtitle?.let {
            Spacer(Modifier.size(2.dp))
            Text(it, fontFamily = InterFontFamily, fontSize = 12.sp, color = LocalCollectionText.current?.secondary ?: OpusSecondaryForeground,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun LibraryFeatureArrow(tint: Color) {
    Box(
        Modifier.size(28.dp).clip(CircleShape).background(tint.copy(alpha = 0.08f))
            .border(1.dp, OpusForeground.copy(alpha = 0.13f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(R.drawable.podium_chevron_right), null, tint = OpusForeground, modifier = Modifier.size(13.dp))
    }
}

@Composable
internal fun LibrarySongSectionHeader(label: String) {
    Column(Modifier.fillMaxWidth().padding(start = 22.dp, end = 37.dp, top = 3.dp, bottom = 4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Text(label, fontFamily = InterFontFamily, fontSize = 37.sp, lineHeight = 40.sp,
                fontWeight = FontWeight.Bold, color = libraryCollectionAccent(LibraryCollectionDesign.Songs))
            Text(stringResource(R.string.sort_by_length), fontFamily = InterFontFamily,
                fontSize = 10.sp, color = LocalCollectionText.current?.secondary ?: OpusSecondaryForeground, modifier = Modifier.padding(end = 25.dp, bottom = 4.dp))
        }
        HorizontalDivider(color = OpusForeground.copy(alpha = 0.13f))
    }
}
