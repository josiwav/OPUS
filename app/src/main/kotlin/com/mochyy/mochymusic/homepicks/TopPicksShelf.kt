// Home art and shelves ported from TeamBitChord/BitChord 7709344, GPL-3.0.
// Kept OPUS branding, Coil images and playback. No external motion-video services.
package com.mochyy.mochymusic.homepicks

import com.mochyy.mochymusic.ui.component.homeArtwork
import com.mochyy.mochymusic.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.selection.selectable
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.compose.runtime.collectAsState
import com.music.innertube.pages.HomePage
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlin.random.Random
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.gestures.ScrollableState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.PathOperation
import kotlin.math.exp
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val PAGE_GUTTER = 16.dp
private val SHELF_CARD_WIDTH = 150.dp
private const val HEADER_ART_PX = 640
private const val CARD_ART_PX = 360
private const val MOTION_FRAME_GAP_MS = 40L

@Composable
private fun SectionHeader(title: String, onShowAll: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.padding(horizontal = PAGE_GUTTER)
            .then(if (onShowAll == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onShowAll))
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 26.sp), fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f, fill = false))
        if (onShowAll != null) Icon(painterResource(R.drawable.podium_chevron_right), null,
            modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun HomeChipRow(
    chips: List<HomePage.Chip>,
    selected: HomePage.Chip?,
    onSelect: (HomePage.Chip?) -> Unit,
) {
    LazyRow(contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(chips) { chip ->
            val active = selected == chip
            val ink = MaterialTheme.colorScheme.onSurface
            val fill by animateColorAsState(if (active) ink else ink.copy(alpha = 0.1f), label = "chipFill")
            val label by animateColorAsState(if (active) MaterialTheme.colorScheme.surface else ink, label = "chipLabel")
            Box(Modifier.heightIn(min = 48.dp).selectable(active, role = Role.Tab) {
                onSelect(if (active) null else chip)
            }, contentAlignment = Alignment.Center) {
                Text(chip.title, style = MaterialTheme.typography.labelLarge, color = label, maxLines = 1,
                    modifier = Modifier.clip(CircleShape).background(fill).padding(horizontal = 16.dp, vertical = 7.dp))
            }
        }
    }
}

/** Width over height: Apple's cards are a 3:4 portrait. */
private const val TOP_PICK_RATIO = 0.75f

/** Share of the row a card takes, so the next one shows past it. */
private const val TOP_PICK_FRACTION = 0.60f

/** Held back on a tablet, so a card doesn't blow up into a poster. */
private val TOP_PICK_MAX_WIDTH = 280.dp

private val TopPickShape = RoundedCornerShape(12.dp)

private fun topPickWidth(available: Dp): Dp = minOf(available * TOP_PICK_FRACTION, TOP_PICK_MAX_WIDTH)


@Composable
internal fun TopPicksShelf(
    picks: List<TopPick>,
    listenerName: String?,
    onClick: (TopPick, String) -> Unit,
    page: ScrollableState,
    pending: TopPick?,
    visible: Boolean,
) {
    val row = rememberLazyListState()
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val motion = visible && lifecycle == Lifecycle.State.RESUMED &&
        (android.os.Build.VERSION.SDK_INT < 26 || android.animation.ValueAnimator.areAnimatorsEnabled())
    CompositionLocalProvider(LocalArtworkMotion provides motion) {
        Column(Modifier.padding(bottom = 12.dp)) {
            SectionHeader(stringResource(R.string.bc_top_picks_for_you))
            BoxWithConstraints {
                val width = topPickWidth(maxWidth)
                PausedWhileScrolling(page) {
                    PausedWhileScrolling(row) {
                        LazyRow(state = row, contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(picks) { pick ->
                                Box {
                                    TopPickCard(pick, listenerName, onClick, Modifier.width(width))
                                    if (pending == pick) androidx.compose.material3.CircularProgressIndicator(
                                        modifier = Modifier.align(Alignment.Center).size(34.dp), color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** What a card says: the small coloured line, the title, and an optional line under it. */
private class CardText(val eyebrow: String, val title: String, val subtitle: String)

@Composable
private fun cardText(pick: TopPick, listenerName: String?): CardText {
    val artist = pick.artistName.orEmpty()
    return when (pick.kind) {
        TopPickKind.LATEST_RELEASE -> CardText(
            eyebrow = stringResource(R.string.bc_top_pick_new_from, artist),
            title = pick.title,
            subtitle = pick.subtitle,
        )
        TopPickKind.PERSONAL_STATION -> CardText(
            eyebrow = stringResource(R.string.bc_top_pick_made_for_you),
            title = listenerName?.substringBefore(' ')?.takeIf { it.isNotBlank() }
                ?.let { stringResource(R.string.bc_top_pick_named_station, it) }
                ?: stringResource(R.string.bc_top_pick_your_station),
            subtitle = "",
        )
        TopPickKind.MOOD -> {
            val mood = pick.mood ?: TopPickMood.FEEL_GOOD
            CardText(
                eyebrow = stringResource(R.string.bc_top_pick_mood_for_you),
                title = stringResource(mood.titleRes()),
                subtitle = stringResource(mood.lineRes()),
            )
        }
        TopPickKind.ARTIST_AND_SIMILAR -> CardText(
            eyebrow = stringResource(R.string.bc_top_pick_featuring, artist),
            title = stringResource(R.string.bc_top_pick_and_similar, artist),
            subtitle = "",
        )
        TopPickKind.FEATURED_ARTIST -> CardText(
            eyebrow = stringResource(R.string.bc_top_pick_featuring, artist),
            title = pick.title,
            subtitle = pick.subtitle,
        )
        TopPickKind.NEW_RELEASE_MIX -> CardText(
            eyebrow = stringResource(R.string.bc_top_pick_made_for_you),
            title = pick.title,
            subtitle = pick.subtitle,
        )
        TopPickKind.DISCOVERY_STATION -> CardText(
            eyebrow = stringResource(R.string.bc_top_pick_made_for_you),
            title = stringResource(R.string.bc_top_pick_discovery_station),
            subtitle = "",
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TopPickCard(
    pick: TopPick,
    listenerName: String?,
    onClick: (TopPick, String) -> Unit,
    modifier: Modifier,
) {
    val text = cardText(pick, listenerName)
    Box(
        modifier = modifier
            .aspectRatio(TOP_PICK_RATIO)
            .homeArtwork(TopPickShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(role = Role.Button) { onClick(pick, text.title) },
    ) {
        val eyebrowColor: Color
        val branded: Boolean
        when (pick.kind) {
            TopPickKind.PERSONAL_STATION -> {
                PersonalStationArt(Modifier.fillMaxSize())
                eyebrowColor = Color(0xFFFFD2DA)
                branded = true
            }
            TopPickKind.DISCOVERY_STATION -> {
                DiscoveryStationArt(Modifier.fillMaxSize())
                eyebrowColor = Color(0xFFCDBDFF)
                branded = true
            }
            TopPickKind.MOOD -> {
                val style = (pick.mood ?: TopPickMood.FEEL_GOOD).style()
                MoodArt(pick.mood ?: TopPickMood.FEEL_GOOD, style, Modifier.fillMaxSize())
                eyebrowColor = style.eyebrow
                branded = true
            }
            TopPickKind.ARTIST_AND_SIMILAR -> {
                val palette = collagePalette(pick.artistName.orEmpty())
                ArtistCollageArt(pick.images, palette, Modifier.fillMaxSize())
                eyebrowColor = palette.eyebrow
                branded = true
            }
            TopPickKind.LATEST_RELEASE, TopPickKind.NEW_RELEASE_MIX -> {
                ReleaseArt(
                    pick.images.firstOrNull(),
                    Modifier.fillMaxSize(),
                )
                eyebrowColor = PhotoEyebrow
                branded = false
            }
            TopPickKind.FEATURED_ARTIST -> {
                AsyncImage(
                    model = pick.images.firstOrNull().croppedAt(HEADER_ART_PX * 3 / 4, HEADER_ART_PX),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                // The caption sits on the picture's own darkened foot, as on
                // Apple's photo cards, rather than on a band of flat black.
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.45f to Color.Transparent,
                                0.72f to Color.Black.copy(alpha = 0.45f),
                                1f to Color.Black.copy(alpha = 0.82f),
                            ),
                        ),
                )
                eyebrowColor = PhotoEyebrow
                branded = false
            }
        }
        if (branded) {
            Icon(
                painter = painterResource(R.drawable.opus_adaptive_reduced_light),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 12.dp)
                    .height(15.dp)
                    .aspectRatio(1f),
            )
        }
        CardCaption(text, eyebrowColor, Modifier.align(Alignment.BottomStart))
    }
}

@Composable
private fun CardCaption(text: CardText, eyebrowColor: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
    ) {
        Text(
            text = text.eyebrow,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 16.sp),
            color = eyebrowColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = text.title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 17.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (text.subtitle.isNotBlank()) {
            Text(
                text = text.subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 16.sp),
                color = Color.White.copy(alpha = 0.86f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The line above the title on a photo card: white, let through, as on Apple Music's phone app. */
private val PhotoEyebrow = Color.White.copy(alpha = 0.62f)


@Composable
private fun ReleaseArt(url: String?, modifier: Modifier) {
    Box(modifier.background(Color.Black)) {
        AsyncImage(model = url.croppedAt(160), contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().blur(20.dp))
        AsyncImage(model = url.croppedAt(HEADER_ART_PX), contentDescription = null,
            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(1f))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0.50f to Color.Transparent, 0.78f to Color.Black.copy(alpha = 0.55f), 1f to Color.Black.copy(alpha = 0.78f),
        )))
    }
}

private val LocalArtworkMotion = compositionLocalOf { true }

/**
 * Whether the page, or the row the artwork sits in, is being scrolled: every
 * loop is a redraw each frame, and a scroll is when the page can least spare
 * one. Handed down as something to ask rather than as a value, because a
 * value would recompose everything under it as each scroll starts and again
 * as it ends — on the very frames the scroll needs. Asked from the loops'
 * own coroutines instead ([loopPhase]), it recomposes nothing.
 */
private val LocalArtworkScrolling = staticCompositionLocalOf<() -> Boolean> { { false } }

/** [content], with [state]'s scrolling added to what [LocalArtworkScrolling] answers. */
@Composable
internal fun PausedWhileScrolling(state: ScrollableState, content: @Composable () -> Unit) {
    val outer = LocalArtworkScrolling.current
    val scrolling = remember(outer, state) { { outer() || state.isScrollInProgress } }
    CompositionLocalProvider(LocalArtworkScrolling provides scrolling, content = content)
}

private const val STATION_PERIOD_MS = 9_000

/**
 * A 0→1 loop of [periodMs], held wherever it is while [LocalArtworkMotion] is
 * off or [LocalArtworkScrolling] says a scroll is on, and carried on from
 * there after: a loop that went back to its first frame at every scroll would
 * jump. Read it only inside a draw lambda: then a frame of the loop costs a
 * redraw of that one canvas and never a recomposition.
 */
@Composable
private fun loopPhase(periodMs: Int): State<Float> {
    val phase = remember { mutableFloatStateOf(0f) }
    val running = LocalArtworkMotion.current
    val scrolling = LocalArtworkScrolling.current
    LaunchedEffect(running, periodMs, scrolling) {
        if (!running) return@LaunchedEffect
        var last = Long.MIN_VALUE
        while (true) {
            if (scrolling()) {
                // No frames asked for until it's over, so nothing is redrawn;
                // the time spent waiting isn't counted toward the loop.
                snapshotFlow { scrolling() }.first { !it }
                last = Long.MIN_VALUE
            }
            withFrameNanos { now ->
                if (last != Long.MIN_VALUE) {
                    phase.floatValue = (phase.floatValue + (now - last) / (periodMs * 1_000_000f)) % 1f
                }
                last = now
            }
            // A nine-second breath doesn't need every vsync, and each frame of
            // it redraws the page under the glass — see MOTION_FRAME_GAP_MS.
            delay(MOTION_FRAME_GAP_MS)
        }
    }
    return phase
}

/**
 * Keeps a card's drawn artwork as a finished picture between its own frames.
 *
 * With its loop held still for a scroll or for Now Playing passing over, a card
 * still has to be put back on screen on every frame of that movement, and once
 * more for each blur sampling the page. Drawn outright, that was every one of
 * the card's stacked gradient paths each time, for a picture that hadn't
 * changed. As a layer it is one texture, and a frame of the loop itself redraws
 * this canvas without re-recording the card around it.
 */
private val RetainedArt = Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }

private fun wave(phase: Float, offset: Float): Float = sin(2f * PI.toFloat() * (phase + offset))

/**
 * Whatever a canvas can work out once per size rather than once per frame —
 * brushes, fixed paths — rebuilt only when the card's size changes.
 */
private class SizeCache<T : Any>(private val build: (Size) -> T) {
    private var size = Size.Unspecified
    private var value: T? = null

    fun get(current: Size): T {
        val cached = value
        if (cached != null && current == size) return cached
        size = current
        return build(current).also { value = it }
    }
}

/** Outermost to innermost: where each arrow's tip rests, and its fold's two tones. */
private val PersonalLayers = listOf(
    Triple(1.00f, Color(0xFFFE5E83), Color(0xFFFA6196)),
    Triple(0.66f, Color(0xFFFE5065), Color(0xFFFC657C)),
    Triple(0.43f, Color(0xFFFB594C), Color(0xFFFC776D)),
    Triple(0.21f, Color(0xFFFB6729), Color(0xFFF98A48)),
)

private class PersonalBrushes(val background: Brush, val layers: List<Brush>)

/**
 * The personal station: arrows nested inside one another, all on the left
 * edge and pointing right, warm orange in the middle out to pink. Their tips
 * drift in and out of step, so the stack seems to fold and unfold.
 */
@Composable
private fun PersonalStationArt(modifier: Modifier) {
    val phase by loopPhase(STATION_PERIOD_MS)
    val path = remember { Path() }
    val brushes = remember {
        SizeCache { size ->
            PersonalBrushes(
                background = Brush.horizontalGradient(
                    0f to Color(0xFFF7334F),
                    0.38f to Color(0xFFFA6094),
                    0.75f to Color(0xFFF02A4A),
                    1f to Color(0xFFEE213D),
                ),
                // Each fold's shading runs to where its tip rests; the tip's
                // swing is small enough that the shading needn't chase it.
                layers = PersonalLayers.map { (rest, deep, light) ->
                    Brush.horizontalGradient(listOf(deep, light), startX = 0f, endX = size.width * rest)
                },
            )
        }
    }
    Canvas(modifier.then(RetainedArt)) {
        val w = size.width
        val h = size.height
        val cached = brushes.get(size)
        drawRect(cached.background)
        PersonalLayers.forEachIndexed { index, (rest, _, _) ->
            // The outer arrow is pinned to the card's edge; the inner ones swing.
            val tip = if (index == 0) rest else rest + 0.07f * wave(phase, index * 0.19f)
            path.reset()
            path.moveTo(0f, 0f)
            path.lineTo(w * tip, h / 2f)
            path.lineTo(0f, h)
            path.close()
            drawPath(path, cached.layers[index])
        }
    }
}

private val DiscoveryTopColors = listOf(
    Color(0xFF3A2496), Color(0xFF2F4FB0), Color(0xFF3B30A0),
    Color(0xFF2E7FB8), Color(0xFF27988A), Color(0xFF3C8DA8),
)
private val DiscoveryBottomColors = listOf(
    Color(0xFF3A2496), Color(0xFF333EA4), Color(0xFF2F62B6),
    Color(0xFF288B99), Color(0xFF3477BA), Color(0xFF42A296),
)

/** Where each shard meets the edge, as a share of the width; the inner ones swing. */
private val DiscoveryEdges = listOf(0f, 0.24f, 0.44f, 0.62f, 0.78f, 0.91f, 1.02f)

private class DiscoveryBrushes(val background: Brush, val top: List<Brush>, val bottom: List<Brush>, val arrow: Brush)

/**
 * The discovery station: a violet arrow across the card with a fan of blue,
 * indigo and teal shards opening around its tip, which sweep slowly to and fro.
 */
@Composable
private fun DiscoveryStationArt(modifier: Modifier) {
    val phase by loopPhase(STATION_PERIOD_MS)
    val path = remember { Path() }
    val brushes = remember {
        SizeCache { size ->
            val apex = Offset(size.width, size.height / 2f)
            fun shards(edgeY: Float, colors: List<Color>) = (0 until DiscoveryEdges.lastIndex).map { i ->
                val mid = size.width * (DiscoveryEdges[i] + DiscoveryEdges[i + 1]) / 2f
                val base = colors[i % colors.size]
                Brush.linearGradient(listOf(lerp(base, Color.White, 0.10f), base), start = apex, end = Offset(mid, edgeY))
            }
            DiscoveryBrushes(
                background = Brush.linearGradient(
                    listOf(Color(0xFF2A869F), Color(0xFF3477BA)),
                    Offset.Zero,
                    Offset(size.width, size.height),
                ),
                top = shards(0f, DiscoveryTopColors),
                bottom = shards(size.height, DiscoveryBottomColors),
                arrow = Brush.horizontalGradient(
                    0f to Color(0xFF502798),
                    0.55f to Color(0xFF421C88),
                    1f to Color(0xFF4A2292),
                ),
            )
        }
    }
    Canvas(modifier.then(RetainedArt)) {
        val w = size.width
        val h = size.height
        val cached = brushes.get(size)
        drawRect(cached.background)
        fun fan(edgeY: Float, shards: List<Brush>, offset: Float) {
            var previous = DiscoveryEdges[0]
            for (i in 1..DiscoveryEdges.lastIndex) {
                val rest = DiscoveryEdges[i]
                val edge = if (i == DiscoveryEdges.lastIndex) rest else rest + 0.06f * wave(phase, offset + i * 0.11f)
                path.reset()
                path.moveTo(w, h / 2f)
                path.lineTo(w * previous, edgeY)
                path.lineTo(w * edge, edgeY)
                path.close()
                drawPath(path, shards[i - 1])
                previous = edge
            }
        }
        fan(0f, cached.top, 0f)
        fan(h, cached.bottom, 0.5f)

        // The arrow itself, with a darker inner arrow that breathes.
        path.reset()
        path.moveTo(0f, 0f)
        path.lineTo(w, h / 2f)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, cached.arrow)
        val inner = 0.08f + 0.04f * wave(phase, 0.25f)
        path.reset()
        path.moveTo(0f, h * inner)
        path.lineTo(w * (0.9f - inner), h / 2f)
        path.lineTo(0f, h * (1f - inner))
        path.close()
        drawPath(path, DiscoveryInnerArrow)
    }
}

private val DiscoveryInnerArrow = Color(0xFF3C1981).copy(alpha = 0.35f)

// ---- Mood for You -------------------------------------------------------------

/** OPUS emblems keep the BitChord palettes and motion periods. */
private class MoodStyle(
    val background: Color,
    val stroke: Color,
    val periodMs: Int,
    val eyebrow: Color = lerp(stroke, Color.White, 0.35f),
)

private fun TopPickMood.style(): MoodStyle = when (this) {
    TopPickMood.ENERGY -> MoodStyle(Color(0xFF1EBD38), Color(0xFFE2F6A2), 3_000, Color(0xFFE8FF9C))
    TopPickMood.RELAX -> MoodStyle(Color(0xFF31AFF3), Color(0xFFB4E9FF), 5_600, Color(0xFFD6F3FF))
    TopPickMood.FEELING_BLUE -> MoodStyle(Color(0xFF253AB2), Color(0xFF6CC4FF), 3_700, Color(0xFFA9DBFF))
    TopPickMood.FEEL_GOOD -> MoodStyle(Color(0xFFF2A900), Color(0xFFFFE8A0), 4_000, Color(0xFFFFF27A))
    TopPickMood.FOCUS -> MoodStyle(Color(0xFFF28400), Color(0xFFFFD6A4), 3_600, Color(0xFFFFE2B8))
    TopPickMood.HEARTBREAK -> MoodStyle(Color(0xFFEA3520), Color(0xFFFFA690), 2_700, Color(0xFFFFC9BC))
    TopPickMood.LOVE -> MoodStyle(Color(0xFFF34CA0), Color(0xFFFFB8DC), 1_700, Color(0xFFFFD0EA))
    TopPickMood.AFTER_HOURS -> MoodStyle(Color(0xFF3A1F78), Color(0xFFC9B6FF), 4_500)
    TopPickMood.ALONE_TIME -> MoodStyle(Color(0xFF2C6E8C), Color(0xFFA9E2F5), 4_000)
    TopPickMood.CHILL -> MoodStyle(Color(0xFF138A86), Color(0xFFA6F0E6), 5_000)
    TopPickMood.COMMUTING -> MoodStyle(Color(0xFF17855F), Color(0xFFA8EFD0), 2_400)
    TopPickMood.EATING_COOKING -> MoodStyle(Color(0xFFD9621A), Color(0xFFFFD3A8), 3_200)
    TopPickMood.EVENING -> MoodStyle(Color(0xFF2A3A8C), Color(0xFFB8C6FF), 6_000)
    TopPickMood.FITNESS -> MoodStyle(Color(0xFF8DB014), Color(0xFFEFFFA8), 2_000)
    TopPickMood.GAMING -> MoodStyle(Color(0xFF239A2A), Color(0xFFB8FFB0), 6_000)
    TopPickMood.HOME -> MoodStyle(Color(0xFF0E8A6C), Color(0xFFA8F2DB), 4_000)
    TopPickMood.MORNING -> MoodStyle(Color(0xFFF08C1A), Color(0xFFFFE2A6), 5_000)
    TopPickMood.MOTIVATION -> MoodStyle(Color(0xFFC01E4A), Color(0xFFFFB3C6), 1_800)
    TopPickMood.OUTDOORS -> MoodStyle(Color(0xFF4C8A1E), Color(0xFFD4F5A8), 6_000)
    TopPickMood.PARTY -> MoodStyle(Color(0xFFC2287A), Color(0xFFFFC0E0), 3_000)
    TopPickMood.SLEEP -> MoodStyle(Color(0xFF26266E), Color(0xFFC2C6FF), 4_500)
    TopPickMood.SOCIAL -> MoodStyle(Color(0xFFE0507A), Color(0xFFFFD0DE), 3_000)
    TopPickMood.SPORTS -> MoodStyle(Color(0xFF1C6CD0), Color(0xFFB8D8FF), 3_000)
    TopPickMood.SUMMERTIME -> MoodStyle(Color(0xFFFF8C00), Color(0xFFFFE6A8), 8_000)
    TopPickMood.HOLIDAY -> MoodStyle(Color(0xFFC62828), Color(0xFFFFC8C8), 8_000)
    TopPickMood.WEEKEND -> MoodStyle(Color(0xFF7A3CC2), Color(0xFFE2CCFF), 2_400)
    TopPickMood.WELLBEING -> MoodStyle(Color(0xFF36A98A), Color(0xFFC6F7E6), 5_000)
    TopPickMood.WORK -> MoodStyle(Color(0xFF3E63C9), Color(0xFFC4D2FF), 2_000)
}

internal fun TopPickMood.titleRes() = when (this) {
    TopPickMood.ENERGY -> R.string.bc_mood_energy
    TopPickMood.RELAX -> R.string.bc_mood_relax
    TopPickMood.FEELING_BLUE -> R.string.bc_mood_feeling_blue
    TopPickMood.FEEL_GOOD -> R.string.bc_mood_feel_good
    TopPickMood.FOCUS -> R.string.bc_mood_focus
    TopPickMood.HEARTBREAK -> R.string.bc_mood_heartbreak
    TopPickMood.LOVE -> R.string.bc_mood_love
    TopPickMood.AFTER_HOURS -> R.string.bc_mood_after_hours
    TopPickMood.ALONE_TIME -> R.string.bc_mood_alone_time
    TopPickMood.CHILL -> R.string.bc_mood_chill
    TopPickMood.COMMUTING -> R.string.bc_mood_commuting
    TopPickMood.EATING_COOKING -> R.string.bc_mood_eating_cooking
    TopPickMood.EVENING -> R.string.bc_mood_evening
    TopPickMood.FITNESS -> R.string.bc_mood_fitness
    TopPickMood.GAMING -> R.string.bc_mood_gaming
    TopPickMood.HOME -> R.string.bc_mood_home
    TopPickMood.MORNING -> R.string.bc_mood_morning
    TopPickMood.MOTIVATION -> R.string.bc_mood_motivation
    TopPickMood.OUTDOORS -> R.string.bc_mood_outdoors
    TopPickMood.PARTY -> R.string.bc_mood_party
    TopPickMood.SLEEP -> R.string.bc_mood_sleep
    TopPickMood.SOCIAL -> R.string.bc_mood_social
    TopPickMood.SPORTS -> R.string.bc_mood_sports
    TopPickMood.SUMMERTIME -> R.string.bc_mood_summertime
    TopPickMood.HOLIDAY -> R.string.bc_mood_holiday
    TopPickMood.WEEKEND -> R.string.bc_mood_weekend
    TopPickMood.WELLBEING -> R.string.bc_mood_wellbeing
    TopPickMood.WORK -> R.string.bc_mood_work
}

private fun TopPickMood.lineRes() = when (this) {
    TopPickMood.ENERGY -> R.string.bc_mood_energy_line
    TopPickMood.RELAX -> R.string.bc_mood_relax_line
    TopPickMood.FEELING_BLUE -> R.string.bc_mood_feeling_blue_line
    TopPickMood.FEEL_GOOD -> R.string.bc_mood_feel_good_line
    TopPickMood.FOCUS -> R.string.bc_mood_focus_line
    TopPickMood.HEARTBREAK -> R.string.bc_mood_heartbreak_line
    TopPickMood.LOVE -> R.string.bc_mood_love_line
    TopPickMood.AFTER_HOURS -> R.string.bc_mood_after_hours_line
    TopPickMood.ALONE_TIME -> R.string.bc_mood_alone_time_line
    TopPickMood.CHILL -> R.string.bc_mood_chill_line
    TopPickMood.COMMUTING -> R.string.bc_mood_commuting_line
    TopPickMood.EATING_COOKING -> R.string.bc_mood_eating_cooking_line
    TopPickMood.EVENING -> R.string.bc_mood_evening_line
    TopPickMood.FITNESS -> R.string.bc_mood_fitness_line
    TopPickMood.GAMING -> R.string.bc_mood_gaming_line
    TopPickMood.HOME -> R.string.bc_mood_home_line
    TopPickMood.MORNING -> R.string.bc_mood_morning_line
    TopPickMood.MOTIVATION -> R.string.bc_mood_motivation_line
    TopPickMood.OUTDOORS -> R.string.bc_mood_outdoors_line
    TopPickMood.PARTY -> R.string.bc_mood_party_line
    TopPickMood.SLEEP -> R.string.bc_mood_sleep_line
    TopPickMood.SOCIAL -> R.string.bc_mood_social_line
    TopPickMood.SPORTS -> R.string.bc_mood_sports_line
    TopPickMood.SUMMERTIME -> R.string.bc_mood_summertime_line
    TopPickMood.HOLIDAY -> R.string.bc_mood_holiday_line
    TopPickMood.WEEKEND -> R.string.bc_mood_weekend_line
    TopPickMood.WELLBEING -> R.string.bc_mood_wellbeing_line
    TopPickMood.WORK -> R.string.bc_mood_work_line
}

/** The emblem's square, in card pixels; [x] and [y] take shares of its side. */
private class Frame(val left: Float, val top: Float, val side: Float) {
    fun x(f: Float) = left + side * f
    fun y(f: Float) = top + side * f
    fun at(x: Float, y: Float) = Offset(x(x), y(y))
    val center get() = Offset(x(0.5f), y(0.5f))
}

/**
 * A mood's artwork. [square] is a Find Your Mood tile, where the emblem sits
 * in the middle; otherwise it's a tall Top Picks card and keeps to the part
 * above the caption.
 */
@Composable
private fun MoodArt(
    mood: TopPickMood,
    style: MoodStyle,
    modifier: Modifier,
    square: Boolean = false,
    /** Drawn at rest — see [stillPhase] — and never asks for a frame. */
    still: Boolean = false,
) {
    // Read only in the draw below, so a frame of the loop redraws this canvas
    // and recomposes nothing.
    val loop = if (still) null else loopPhase(style.periodMs)
    val cache = remember(mood) { EmblemCache() }
    Canvas(if (still) modifier else modifier.then(RetainedArt)) {
        drawMoodTile(mood, square, loop?.value ?: mood.stillPhase(), cache)
    }
}

internal fun DrawScope.drawMoodTile(mood: TopPickMood, square: Boolean, phase: Float, cache: EmblemCache) {
    val style = mood.style()
    drawRect(style.background)
    val w = size.width
    val h = size.height
    val f = if (square) {
        val side = w * 0.70f
        Frame(left = (w - side) / 2f, top = (h - side) / 2f, side = side)
    } else {
        // Most of the card's width, but never down into the caption: the
        // emblem keeps to the card's top two thirds whatever its proportions.
        val side = minOf(w * 0.84f, h * 0.62f)
        Frame(left = (w - side) / 2f, top = h * 0.37f - side / 2f, side = side)
    }
    val stroke = cache.stroke((f.side * 0.035f).coerceIn(1.65.dp.toPx(), 4.dp.toPx()))
    drawEmblem(mood, f, phase, style.stroke, stroke, cache)
}

/**
 * Where in its loop a mood's emblem is drawn when it holds still: its start,
 * where nearly every one is whole and at rest, but for the two that are only
 * part-way drawn there.
 */
private fun TopPickMood.stillPhase(): Float = when (this) {
    // The pulse partway along the trace, rather than not yet set out.
    TopPickMood.FITNESS -> 0.55f
    // A line half typed, with the cursor showing.
    TopPickMood.WORK -> 0.6f
    else -> 0f
}

private val TAU = 2f * PI.toFloat()

/**
 * One mood card's drawing state, kept across frames: the emblem's fixed
 * outline is built once per card size instead of on every frame of its loop
 * along with the stroke and any path measure.
 * [scratch] is for the parts that genuinely change frame to frame.
 */
internal class EmblemCache {
    private var builtFor = Size.Unspecified
    private val outline = Path()
    val scratch = Path()
    val segment = Path()
    val measure = PathMeasure()
    var length = 0f
        private set
    private var strokeWidth = -1f
    private var strokeStyle = Stroke()

    /** The mood's fixed outline at [size], built by [build] the first time. */
    fun outline(size: Size, measured: Boolean = false, build: (Path) -> Unit): Path {
        if (size != builtFor) {
            outline.reset()
            build(outline)
            if (measured) {
                measure.setPath(outline, false)
                length = measure.length
            }
            builtFor = size
        }
        return outline
    }

    fun stroke(width: Float): Stroke {
        if (width != strokeWidth) {
            strokeWidth = width
            strokeStyle = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
        }
        return strokeStyle
    }
}

private fun DrawScope.drawEmblem(
    mood: TopPickMood,
    f: Frame,
    phase: Float,
    color: Color,
    stroke: Stroke,
    cache: EmblemCache,
) {
    val side = f.side
    val path = cache.scratch
    val segment = cache.segment
    // Two ink weights and a translucent fill, in the station's own colours.
    val wash = color.copy(alpha = 0.20f)
    val fine = stroke.width * 0.56f
    fun mark(x: Float, y: Float, x2: Float, y2: Float) =
        drawLine(color, f.at(x, y), f.at(x2, y2), fine, StrokeCap.Round)
    fun ink(shape: Path) {
        drawPath(shape, wash)
        drawPath(shape, color, style = stroke)
    }
    when (mood) {
        TopPickMood.ENERGY -> {
            val path = cache.outline(size) { bolt(it, f) }
            // Every loop the bolt flickers: an echo jumps out to either side
            // of it and fades, like a strobe.
            val t = (phase - 0.28f) / 0.26f
            val flash = if (t in 0f..1f) sin(PI.toFloat() * t) else 0f
            if (flash > 0f) {
                translate(left = side * 0.07f * flash) { drawPath(path, color.copy(alpha = 0.55f * flash), style = stroke) }
                translate(left = -side * 0.05f * flash) { drawPath(path, color.copy(alpha = 0.35f * flash), style = stroke) }
            }
            ink(path)
        }
        TopPickMood.RELAX -> {
            // Three stones, balanced and swaying a little out of step.
            val stones = listOf(
                Triple(0.17f, 0.44f, 0.18f),
                Triple(0.38f, 0.68f, 0.28f),
                Triple(0.66f, 0.84f, 0.36f),
            )
            stones.forEachIndexed { index, (cy, width, height) ->
                val sway = wave(phase, index * 0.22f)
                val center = Offset(f.x(0.5f + 0.015f * sway), f.y(cy))
                rotate(degrees = 4f * sway, pivot = center) {
                    val corner = Offset(center.x - side * width / 2f, center.y - side * height / 2f)
                    val bounds = Size(side * width, side * height)
                    drawOval(color.copy(alpha = 0.12f + index * 0.11f), corner, bounds)
                    drawArc(color, 202f, 58f, false, corner + Offset(side * 0.045f, side * 0.045f),
                        Size(bounds.width - side * 0.09f, bounds.height - side * 0.09f), style = Stroke(fine, cap = StrokeCap.Round))
                    drawOval(
                        color = color,
                        topLeft = Offset(center.x - side * width / 2f, center.y - side * height / 2f),
                        size = Size(side * width, side * height),
                        style = stroke,
                    )
                }
            }
        }
        TopPickMood.FEELING_BLUE -> {
            // A rain cloud with three descending strokes, always readable at rest.
            val cloud = cache.outline(size) { out ->
                out.moveTo(f.x(.24f), f.y(.6f))
                out.cubicTo(f.x(-.02f), f.y(.6f), f.x(-.02f), f.y(.25f), f.x(.25f), f.y(.26f))
                out.cubicTo(f.x(.32f), f.y(-.04f), f.x(.73f), f.y(.02f), f.x(.74f), f.y(.28f))
                out.cubicTo(f.x(1.02f), f.y(.23f), f.x(1.03f), f.y(.6f), f.x(.78f), f.y(.6f))
                out.close()
            }
            ink(cloud)
            repeat(3) { k ->
                val y = .69f + .055f * wave(phase, k * .33f)
                val x = .35f + k * .18f
                drawLine(color, f.at(x, y), f.at(x - .07f, y + if (k == 1) .23f else .15f), stroke.width, StrokeCap.Round)
            }
        }
        TopPickMood.FEEL_GOOD -> {
            val path = cache.outline(size) { star(it, f) }
            val pulse = 0.9f + 0.1f * (0.5f + 0.5f * cos(TAU * phase))
            withTransform({
                rotate(8f * wave(phase, 0f), f.center)
                scale(pulse, pulse, f.center)
            }) { ink(path) }
        }
        TopPickMood.FOCUS -> {
            drawCircle(color, side * .045f, f.center)
            // Rings drawn in toward the centre: each one shrinks, the innermost
            // fades away and a new one fades in at the edge.
            for (i in 0 until 4) {
                val share = (i + 1 - phase) / 4
                drawCircle(color.copy(alpha = edgeFade(share)), radius = side * 0.5f * share, center = f.center, style = stroke)
            }
        }
        TopPickMood.HEARTBREAK -> {
            // The two edges of the fracture move apart, without a dashed contour.
            val half = cache.outline(size) { out ->
                out.moveTo(f.x(.50f), f.y(.22f))
                out.cubicTo(f.x(.27f), f.y(-.14f), f.x(-.08f), f.y(.20f), f.x(.14f), f.y(.49f))
                out.lineTo(f.x(.5f), f.y(.91f))
                out.lineTo(f.x(.42f), f.y(.58f))
                out.lineTo(f.x(.55f), f.y(.47f))
                out.lineTo(f.x(.44f), f.y(.37f))
                out.close()
            }
            val gap = .035f + .016f * wave(phase, 0f)
            translate(left = -gap * side) { ink(half) }
            path.reset()
            path.moveTo(f.x(.5f), f.y(.22f))
            path.cubicTo(f.x(.73f), f.y(-.14f), f.x(1.08f), f.y(.20f), f.x(.86f), f.y(.49f))
            path.lineTo(f.x(.50f), f.y(.91f))
            path.lineTo(f.x(.42f), f.y(.58f))
            path.lineTo(f.x(.55f), f.y(.47f))
            path.lineTo(f.x(.44f), f.y(.37f))
            path.close()
            translate(left = gap * side) { ink(path) }
        }
        TopPickMood.LOVE -> {
            val path = cache.outline(size) { heart(it, f) }
            // Lub-dub: two quick swells, then rest.
            fun bump(at: Float): Float {
                val d = (phase - at) / 0.06f
                return exp(-d * d)
            }
            val beat = 1f + 0.07f * (bump(0.15f) + 0.7f * bump(0.38f))
            scale(beat, beat, f.center) { ink(path) }
        }
        TopPickMood.AFTER_HOURS -> {
            ink(cache.outline(size) { crescent(it, f, 0.42f, 0.52f, 0.34f) })
            listOf(Triple(0.80f, 0.22f, 0.07f), Triple(0.86f, 0.58f, 0.05f), Triple(0.68f, 0.82f, 0.04f))
                .forEachIndexed { index, (x, y, r) ->
                    val twinkle = 0.25f + 0.75f * (0.5f + 0.5f * wave(phase, index / 3f))
                    sparkle(path, f.at(x, y), side * r)
                    drawPath(path, color.copy(alpha = twinkle), style = stroke)
                }
        }
        TopPickMood.ALONE_TIME -> {
            drawCircle(wash, side * .09f, f.at(.5f,.55f))
            // A drop's ripples spreading out across still water.
            val center = f.at(0.5f, 0.55f)
            for (i in 0 until 4) {
                val share = (i + phase) / 4
                val rx = side * 0.5f * share
                drawOval(
                    color.copy(alpha = edgeFade(share)),
                    topLeft = Offset(center.x - rx, center.y - rx * 0.42f),
                    size = Size(rx * 2f, rx * 0.84f),
                    style = stroke,
                )
            }
        }
        TopPickMood.CHILL -> {
            drawCircle(color, side * .082f, f.at(.7f,.135f))
            // Three waves rolling slowly sideways.
            clipRect(f.left, f.top, f.x(1f), f.y(1f)) {
                listOf(0.32f, 0.5f, 0.68f).forEachIndexed { row, y ->
                    path.reset()
                    for (k in 0..80) {
                        val u = k / 80f
                        val py = y + 0.05f * sin(TAU * (u / 0.33f - phase - row * 0.15f))
                        if (k == 0) path.moveTo(f.x(u), f.y(py)) else path.lineTo(f.x(u), f.y(py))
                    }
                    drawPath(path, color, style = stroke)
                }
            }
        }
        TopPickMood.COMMUTING -> {
            path.reset()
            path.moveTo(f.x(.06f),f.y(.95f))
            path.lineTo(f.x(.44f),f.y(.14f))
            path.lineTo(f.x(.56f),f.y(.14f))
            path.lineTo(f.x(.94f),f.y(.95f))
            drawPath(path, wash)
            // A road to the horizon, its centre line rushing toward you.
            drawLine(color, f.at(0.06f, 0.95f), f.at(0.44f, 0.14f), stroke.width, StrokeCap.Round)
            drawLine(color, f.at(0.94f, 0.95f), f.at(0.56f, 0.14f), stroke.width, StrokeCap.Round)
            drawLine(color, f.at(0.15f, 0.14f), f.at(0.85f, 0.14f), stroke.width, StrokeCap.Round)
            for (k in 0 until 5) {
                val u = (k / 5f + phase) % 1f
                val y0 = 0.18f + 0.77f * u * u
                val y1 = (y0 + 0.02f + 0.08f * u).coerceAtMost(0.95f)
                drawLine(color.copy(alpha = edgeFade(u)), f.at(0.5f, y0), f.at(0.5f, y1), stroke.width, StrokeCap.Round)
            }
        }
        TopPickMood.EATING_COOKING -> {
            // A bowl with steam curling up off it.
            path.reset()
            path.arcTo(Rect(f.x(0.12f), f.y(0.25f), f.x(0.88f), f.y(0.95f)), 0f, 180f, true)
            ink(path)
            mark(.39f,.98f,.61f,.98f)
            drawLine(color, f.at(0.05f, 0.6f), f.at(0.95f, 0.6f), stroke.width, StrokeCap.Round)
            listOf(0.36f, 0.5f, 0.64f).forEachIndexed { index, x ->
                val rise = (phase + index / 3f) % 1f
                path.reset()
                for (k in 0..30) {
                    val u = k / 30f
                    val px = x + 0.035f * sin(TAU * (u * 1.2f + rise))
                    val py = 0.5f - 0.3f * u - 0.1f * rise
                    if (k == 0) path.moveTo(f.x(px), f.y(py)) else path.lineTo(f.x(px), f.y(py))
                }
                drawPath(path, color.copy(alpha = sin(PI.toFloat() * rise)), style = stroke)
            }
        }
        TopPickMood.EVENING -> {
            // The sun sinking behind the horizon and rising back.
            val horizon = 0.62f
            val sink = 0.1f * (0.5f - 0.5f * cos(TAU * phase))
            clipRect(f.left - side, f.top - side, f.x(2f), f.y(horizon)) {
                drawCircle(wash, side * .26f, f.at(.5f, horizon - .02f + sink))
                drawCircle(color, radius = side * 0.26f, center = f.at(0.5f, horizon - 0.02f + sink), style = stroke)
            }
            drawLine(color, f.at(0.04f, horizon), f.at(0.96f, horizon), stroke.width, StrokeCap.Round)
            drawLine(color, f.at(0.2f, horizon + 0.11f), f.at(0.8f, horizon + 0.11f), stroke.width, StrokeCap.Round)
            drawLine(color, f.at(0.36f, horizon + 0.22f), f.at(0.64f, horizon + 0.22f), stroke.width, StrokeCap.Round)
        }
        TopPickMood.FITNESS -> {
            // A heartbeat trace, a bright pulse running along it.
            val trace = cache.outline(size, measured = true) { out ->
                listOf(0f to 0.55f, 0.28f to 0.55f, 0.36f to 0.42f, 0.44f to 0.76f, 0.52f to 0.18f, 0.6f to 0.84f, 0.67f to 0.55f, 1f to 0.55f)
                    .forEachIndexed { index, (x, y) -> if (index == 0) out.moveTo(f.x(x), f.y(y)) else out.lineTo(f.x(x), f.y(y)) }
            }
            drawPath(trace, color.copy(alpha = 0.62f), style = stroke)
            val length = cache.length
            val head = phase * 1.4f * length
            segment.reset()
            cache.measure.getSegment((head - 0.45f * length).coerceAtLeast(0f), head.coerceAtMost(length), segment, true)
            drawPath(segment, color, style = stroke)
        }
        TopPickMood.GAMING -> {
            val pad = cache.outline(size) { out ->
                out.moveTo(f.x(.28f),f.y(.22f))
                out.lineTo(f.x(.72f),f.y(.22f))
                out.cubicTo(f.x(.94f),f.y(.22f),f.x(1.05f),f.y(.86f),f.x(.85f),f.y(.82f))
                out.lineTo(f.x(.67f),f.y(.65f))
                out.lineTo(f.x(.33f),f.y(.65f))
                out.lineTo(f.x(.15f),f.y(.82f))
                out.cubicTo(f.x(-.05f),f.y(.86f),f.x(.06f),f.y(.22f),f.x(.28f),f.y(.22f))
            }
            ink(pad)
            mark(.21f,.44f,.4f,.44f)
            mark(.305f,.345f,.305f,.535f)
            drawCircle(color, side * .048f, f.at(.64f,.48f))
            drawCircle(color, side * (.046f + .012f * wave(phase,0f)), f.at(.76f,.38f))
        }
        TopPickMood.HOME -> {
            val house = cache.outline(size) { out ->
                listOf(0.5f to 0.1f, 0.94f to 0.5f, 0.82f to 0.5f, 0.82f to 0.92f, 0.18f to 0.92f, 0.18f to 0.5f, 0.06f to 0.5f)
                    .forEachIndexed { index, (x, y) -> if (index == 0) out.moveTo(f.x(x), f.y(y)) else out.lineTo(f.x(x), f.y(y)) }
                out.close()
            }
            ink(house)
            drawRect(color, topLeft = f.at(0.41f, 0.66f), size = Size(side * 0.18f, side * 0.26f), style = stroke)
            // A lamp coming on and off in the window.
            val glow = 0.5f + 0.5f * wave(phase, 0f)
            drawRect(color.copy(alpha = 0.15f + 0.45f * glow), topLeft = f.at(0.27f, 0.56f), size = Size(side * 0.1f, side * 0.1f))
            drawRect(color, topLeft = f.at(0.27f, 0.56f), size = Size(side * 0.1f, side * 0.1f), style = stroke)
        }
        TopPickMood.MORNING -> {
            // The sun coming up, its rays turning.
            val horizon = 0.72f
            val sun = f.at(0.5f, horizon - 0.03f - 0.05f * (0.5f + 0.5f * wave(phase, 0f)))
            clipRect(f.left - side, f.top - side, f.x(2f), f.y(horizon)) {
                drawCircle(wash, side * .2f, sun)
                drawCircle(color, radius = side * 0.2f, center = sun, style = stroke)
                for (k in 0 until 9) {
                    val angle = PI.toFloat() + (k + 0.5f) * PI.toFloat() / 9f + phase * 0.35f
                    val a = Offset(sun.x + side * 0.28f * cos(angle), sun.y + side * 0.28f * sin(angle))
                    val b = Offset(sun.x + side * 0.38f * cos(angle), sun.y + side * 0.38f * sin(angle))
                    drawLine(color, a, b, stroke.width, StrokeCap.Round)
                }
            }
            drawLine(color, f.at(0.04f, horizon), f.at(0.96f, horizon), stroke.width, StrokeCap.Round)
        }
        TopPickMood.MOTIVATION -> {
            // Chevrons climbing up and out of the frame.
            for (k in 0 until 3) {
                val u = (k / 3f + phase) % 1f
                val y = 0.82f - 0.66f * u
                path.reset()
                path.moveTo(f.x(0.22f), f.y(y + 0.17f))
                path.lineTo(f.x(0.5f), f.y(y))
                path.lineTo(f.x(0.78f), f.y(y + 0.17f))
                drawPath(path, wash.copy(alpha = .24f * sin(PI.toFloat() * u)))
                drawPath(path, color.copy(alpha = sin(PI.toFloat() * u)), style = stroke)
            }
        }
        TopPickMood.OUTDOORS -> {
            val ridge = cache.outline(size) { out ->
                listOf(0.02f to 0.86f, 0.36f to 0.36f, 0.55f to 0.62f, 0.7f to 0.44f, 0.98f to 0.86f)
                    .forEachIndexed { index, (x, y) -> if (index == 0) out.moveTo(f.x(x), f.y(y)) else out.lineTo(f.x(x), f.y(y)) }
            }
            ink(ridge)
            drawLine(color, f.at(0.02f, 0.86f), f.at(0.98f, 0.86f), stroke.width, StrokeCap.Round)
            drawCircle(color, radius = side * 0.09f, center = f.at(0.78f + 0.02f * wave(phase, 0.25f), 0.2f + 0.02f * wave(phase, 0f)), style = stroke)
        }
        TopPickMood.PARTY -> {
            // Confetti stars, spinning and popping.
            listOf(
                Triple(0.24f, 0.24f, 0.14f), Triple(0.72f, 0.18f, 0.11f), Triple(0.52f, 0.5f, 0.17f),
                Triple(0.2f, 0.72f, 0.1f), Triple(0.8f, 0.66f, 0.13f), Triple(0.56f, 0.88f, 0.08f),
            ).forEachIndexed { index, (x, y, r) ->
                val pop = 0.85f + 0.15f * wave(phase, index / 6f)
                val spin = (if (index % 2 == 0) 1f else -1f) * phase * 360f
                fivePointStar(path, f.at(x, y), side * r)
                withTransform({
                    rotate(spin, f.at(x, y))
                    scale(pop, pop, f.at(x, y))
                }) { ink(path) }
            }
        }
        TopPickMood.SLEEP -> {
            sparkle(path, f.at(.65f,.17f), side * .09f)
            ink(path)
            drawCircle(color, side * .026f, f.at(.42f,.25f))
            // A closed eye, breathing.
            val breath = 1f + 0.04f * wave(phase, 0f)
            scale(breath, breath, f.center) {
                path.reset()
                path.arcTo(Rect(f.x(0.12f), f.y(0.2f), f.x(0.88f), f.y(0.66f)), 10f, 160f, true)
                drawPath(path, color, style = stroke)
                for (k in 0 until 5) {
                    val angle = (30f + k * 30f) * PI.toFloat() / 180f
                    val base = Offset(f.x(0.5f + 0.38f * cos(angle)), f.y(0.43f + 0.23f * sin(angle)))
                    val tip = Offset(base.x + side * 0.08f * cos(angle), base.y + side * 0.1f * sin(angle))
                    drawLine(color, base, tip, stroke.width, StrokeCap.Round)
                }
            }
        }
        TopPickMood.SOCIAL -> {
            // Two circles drifting together and apart.
            val gap = 0.12f + 0.07f * wave(phase, 0f)
            drawCircle(wash, side * .27f, f.at(.5f - gap,.5f))
            drawCircle(wash, side * .27f, f.at(.5f + gap,.5f))
            drawCircle(color, radius = side * 0.27f, center = f.at(0.5f - gap, 0.5f), style = stroke)
            drawCircle(color, radius = side * 0.27f, center = f.at(0.5f + gap, 0.5f), style = stroke)
        }
        TopPickMood.SPORTS -> {
            drawCircle(wash, side * .44f, f.center)
            // A ball, spinning.
            val r = side * 0.44f
            drawCircle(color, radius = r, center = f.center, style = stroke)
            path.reset()
            path.addOval(Rect(f.center, r))
            clipPath(path) {
                rotate(phase * 360f, f.center) {
                    drawCircle(color, radius = r * 0.95f, center = Offset(f.center.x - r * 1.25f, f.center.y), style = stroke)
                    drawCircle(color, radius = r * 0.95f, center = Offset(f.center.x + r * 1.25f, f.center.y), style = stroke)
                }
            }
        }
        TopPickMood.SUMMERTIME -> {
            drawCircle(wash, side * .22f, f.center)
            drawCircle(color, radius = side * 0.22f, center = f.center, style = stroke)
            rotate(phase * 30f, f.center) {
                for (k in 0 until 12) {
                    val angle = k * TAU / 12f
                    drawLine(
                        color,
                        Offset(f.center.x + side * 0.31f * cos(angle), f.center.y + side * 0.31f * sin(angle)),
                        Offset(f.center.x + side * 0.46f * cos(angle), f.center.y + side * 0.46f * sin(angle)),
                        stroke.width,
                        StrokeCap.Round,
                    )
                }
            }
        }
        TopPickMood.HOLIDAY -> {
            drawCircle(wash, side * .13f, f.center)
            // A snowflake, turning.
            rotate(phase * 60f, f.center) {
                for (k in 0 until 6) {
                    val angle = k * TAU / 6f
                    val dir = Offset(cos(angle), sin(angle))
                    fun point(d: Float) = Offset(f.center.x + side * d * dir.x, f.center.y + side * d * dir.y)
                    drawLine(color, f.center, point(0.46f), stroke.width, StrokeCap.Round)
                    listOf(0.22f, 0.34f).forEach { d ->
                        val base = point(d)
                        listOf(-0.785f, 0.785f).forEach { turn ->
                            val a = angle + turn
                            drawLine(color, base, Offset(base.x + side * 0.1f * cos(a), base.y + side * 0.1f * sin(a)), stroke.width, StrokeCap.Round)
                        }
                    }
                }
            }
        }
        TopPickMood.WEEKEND -> {
            drawCircle(wash, side * .16f, f.center)
            // A record spinning.
            drawCircle(color, radius = side * 0.46f, center = f.center, style = stroke)
            drawCircle(color, radius = side * 0.16f, center = f.center, style = stroke)
            drawCircle(color, radius = side * 0.025f, center = f.center)
            rotate(phase * 360f, f.center) {
                listOf(0.36f, 0.27f).forEach { r ->
                    val box = Rect(f.center, side * r)
                    drawArc(color, 200f, 70f, false, box.topLeft, box.size, style = stroke)
                    drawArc(color, 20f, 70f, false, box.topLeft, box.size, style = stroke)
                }
            }
        }
        TopPickMood.WELLBEING -> {
            // A lotus, its petals opening with each breath.
            val open = 0.85f + 0.15f * wave(phase, 0f)
            val base = f.at(0.5f, 0.84f)
            listOf(-62f, -31f, 0f, 31f, 62f).forEach { angle ->
                rotate(angle * open, base) {
                    path.reset()
                    path.moveTo(base.x, base.y)
                    path.quadraticTo(f.x(0.66f), f.y(0.52f), f.x(0.5f), f.y(0.14f + (1f - open) * 0.3f))
                    path.quadraticTo(f.x(0.34f), f.y(0.52f), base.x, base.y)
                    ink(path)
                }
            }
        }
        TopPickMood.WORK -> {
            drawRect(wash, f.at(.16f,.18f), Size(side * .68f, side * .48f))
            // A laptop, a line of text being typed and the cursor blinking.
            drawRoundRect(
                color,
                topLeft = f.at(0.16f, 0.18f),
                size = Size(side * 0.68f, side * 0.48f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(side * 0.03f),
                style = stroke,
            )
            drawLine(color, f.at(0.04f, 0.78f), f.at(0.96f, 0.78f), stroke.width, StrokeCap.Round)
            drawLine(color, f.at(0.16f, 0.66f), f.at(0.04f, 0.78f), stroke.width, StrokeCap.Round)
            drawLine(color, f.at(0.84f, 0.66f), f.at(0.96f, 0.78f), stroke.width, StrokeCap.Round)
            val typed = 0.28f + 0.36f * (phase * 1.25f).coerceAtMost(1f)
            drawLine(color, f.at(0.28f, 0.36f), f.at(0.64f, 0.36f), stroke.width, StrokeCap.Round)
            drawLine(color, f.at(0.28f, 0.48f), f.at(typed, 0.48f), stroke.width, StrokeCap.Round)
            if ((phase * 4f).toInt() % 2 == 0) {
                drawLine(color, f.at(typed + 0.04f, 0.43f), f.at(typed + 0.04f, 0.53f), stroke.width, StrokeCap.Round)
            }
        }
    }
}

/** Fades a ring in at the outer edge and out at the centre. */
private fun edgeFade(share: Float): Float = when {
    share > 0.85f -> (1f - share) / 0.15f
    share < 0.15f -> share / 0.15f
    else -> 1f
}.coerceIn(0f, 1f)

private fun easeInOut(t: Float): Float = 0.5f - 0.5f * cos(PI.toFloat() * t.coerceIn(0f, 1f))

/** Apple's slanted bolt, corner by corner off their artwork. */
private fun bolt(path: Path, f: Frame) {
    val points = listOf(
        0.486f to 0.123f, 0.886f to 0.123f, 0.532f to 0.509f, 0.877f to 0.509f,
        0.114f to 0.895f, 0.409f to 0.614f, 0.105f to 0.614f,
    )
    path.reset()
    points.forEachIndexed { index, (x, y) ->
        if (index == 0) path.moveTo(f.x(x), f.y(y)) else path.lineTo(f.x(x), f.y(y))
    }
    path.close()
}

/** Four points joined by inward curves. */
private fun star(path: Path, f: Frame) {
    path.reset()
    path.moveTo(f.x(0.5f), f.y(0.06f))
    path.quadraticTo(f.x(0.56f), f.y(0.44f), f.x(0.94f), f.y(0.5f))
    path.quadraticTo(f.x(0.56f), f.y(0.56f), f.x(0.5f), f.y(0.94f))
    path.quadraticTo(f.x(0.44f), f.y(0.56f), f.x(0.06f), f.y(0.5f))
    path.quadraticTo(f.x(0.44f), f.y(0.44f), f.x(0.5f), f.y(0.06f))
    path.close()
}

/** The same four-pointed star, small, around [center]. */
private fun sparkle(path: Path, center: Offset, r: Float) {
    path.reset()
    path.moveTo(center.x, center.y - r)
    path.quadraticTo(center.x + r * 0.12f, center.y - r * 0.12f, center.x + r, center.y)
    path.quadraticTo(center.x + r * 0.12f, center.y + r * 0.12f, center.x, center.y + r)
    path.quadraticTo(center.x - r * 0.12f, center.y + r * 0.12f, center.x - r, center.y)
    path.quadraticTo(center.x - r * 0.12f, center.y - r * 0.12f, center.x, center.y - r)
    path.close()
}

private fun fivePointStar(path: Path, center: Offset, r: Float) {
    path.reset()
    for (i in 0 until 10) {
        val radius = if (i % 2 == 0) r else r * 0.45f
        val angle = i * PI.toFloat() / 5f - PI.toFloat() / 2f
        val x = center.x + radius * cos(angle)
        val y = center.y + radius * sin(angle)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
}

/** A crescent: a disc with a bite taken out of its upper right. */
private fun crescent(path: Path, f: Frame, cx: Float, cy: Float, r: Float) {
    val disc = Path().apply { addOval(Rect(f.at(cx, cy), f.side * r)) }
    val bite = Path().apply { addOval(Rect(f.at(cx + r * 0.5f, cy - r * 0.3f), f.side * r * 0.88f)) }
    path.reset()
    path.op(disc, bite, PathOperation.Difference)
}

/** Two round lobes and straight sides down to a point. */
private fun heart(path: Path, f: Frame) {
    val r = 0.24f
    path.reset()
    path.moveTo(f.x(0.5f), f.y(0.92f))
    path.lineTo(f.x(0.28f - r * 0.707f), f.y(0.30f + r * 0.707f))
    path.arcTo(Rect(f.x(0.28f - r), f.y(0.30f - r), f.x(0.28f + r), f.y(0.30f + r)), 135f, 195f, false)
    path.arcTo(Rect(f.x(0.72f - r), f.y(0.30f - r), f.x(0.72f + r), f.y(0.30f + r)), 210f, 195f, false)
    path.close()
}

// ---- Find Your Mood -----------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MoodStations(onPlay: (TopPick, String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val seed = remember { Random.nextInt() }
    val start: (TopPickMood, String) -> Unit = { mood, title ->
        expanded = false
        onPlay(TopPicks.moodStation(mood), title)
    }
    FindYourMoodShelf(start, { expanded = true }, seed)
    if (expanded) ModalBottomSheet(onDismissRequest = { expanded = false }) {
        SectionHeader(stringResource(R.string.bc_find_your_mood))
        LazyVerticalGrid(columns = GridCells.Adaptive(136.dp), contentPadding = PaddingValues(20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            gridItems(TopPickMood.entries, key = { it.name }) { mood -> MoodTile(mood, start, Modifier.fillMaxWidth()) }
        }
    }
}

@Composable
internal fun FindYourMoodShelf(
    onClick: (TopPickMood, String) -> Unit,
    onShowAll: () -> Unit,
    seed: Int = 0,
) {
    val rowState = rememberLazyListState()
    val moods = remember(seed) { TopPickMood.entries.filter { it.isCoreMood }.shuffled(Random(seed)) }
    LaunchedEffect(seed) { rowState.scrollToItem(0) }
    Column(Modifier.padding(bottom = 26.dp)) {
        SectionHeader(stringResource(R.string.bc_find_your_mood), onShowAll = onShowAll)
        LazyRow(
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            state = rowState,
        ) {
            items(moods, key = { it.name }) { mood ->
                MoodTile(mood, onClick, Modifier.width(SHELF_CARD_WIDTH))
            }
        }
    }
}
/** A mood's square tile and its name under it, sized like a [ShelfCard]. */
@Composable
private fun MoodTile(mood: TopPickMood, onClick: (TopPickMood, String) -> Unit, modifier: Modifier) {
    val title = stringResource(mood.titleRes())
    Column(modifier.clickable { onClick(mood, title) }) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .homeArtwork(RoundedCornerShape(12.dp)),
        ) {
            // Still. A shelf of tiles each breathing on its own loop kept the
            // page under the glass bars redrawing — and the bars' blur with
            // it — for as long as the shelf was in view; the motion is Top
            // Picks' own, one card at a time.
            MoodArt(mood, mood.style(), Modifier.fillMaxSize(), square = true, still = true)
            Icon(
                painter = painterResource(R.drawable.opus_adaptive_reduced_light),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp)
                    .height(11.dp)
                    .aspectRatio(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---- Featuring … & Similar Artists ----------------------------------------------

private class CollagePalette(val top: Color, val bottom: Color, val eyebrow: Color)

/** Vivid backdrops, one per artist and the same one every day. */
private val CollagePalettes = listOf(
    CollagePalette(Color(0xFF8F3F00), Color(0xFFFF6A0F), Color(0xFFFFC48A)),
    CollagePalette(Color(0xFF2D8A20), Color(0xFF4FD22C), Color(0xFFCBFFA3)),
    CollagePalette(Color(0xFF173E9E), Color(0xFF2F7BFF), Color(0xFFC0D8FF)),
    CollagePalette(Color(0xFF4A1E99), Color(0xFF8A4BFF), Color(0xFFDCC8FF)),
    CollagePalette(Color(0xFF0B6E6E), Color(0xFF14B8A6), Color(0xFFB5FFF3)),
    CollagePalette(Color(0xFF8E1426), Color(0xFFF0364F), Color(0xFFFFC4CC)),
)

private fun collagePalette(name: String): CollagePalette = CollagePalettes[(name.hashCode() and Int.MAX_VALUE) % CollagePalettes.size]

/**
 * The artist in a large circle, with up to two related artists in smaller
 * ones beneath it, on a colour that brightens toward the caption.
 *
 * Still, unlike the single-artist photo card: an artist's clip is shot for a
 * full portrait frame, and cut down to a circle among other faces it reads as
 * a small moving tile rather than the artist.
 */
@Composable
private fun ArtistCollageArt(
    images: List<String>,
    palette: CollagePalette,
    modifier: Modifier,
) {
    BoxWithConstraints(
        modifier.background(Brush.verticalGradient(listOf(palette.top, palette.bottom))),
    ) {
        val w = maxWidth
        val h = maxHeight
        // Centre x, centre y (as shares of the card) and diameter (of its width).
        val slots = when (images.size) {
            0 -> emptyList()
            1 -> listOf(Triple(0.5f, 0.34f, 0.66f))
            2 -> listOf(Triple(0.40f, 0.28f, 0.60f), Triple(0.72f, 0.52f, 0.36f))
            else -> listOf(Triple(0.37f, 0.257f, 0.594f), Triple(0.76f, 0.48f, 0.333f), Triple(0.457f, 0.608f, 0.29f))
        }
        slots.zip(images).forEach { (slot, url) ->
            val (cx, cy, d) = slot
            val diameter = w * d
            val circle = Modifier
                .offset(x = w * cx - diameter / 2, y = h * cy - diameter / 2)
                .size(diameter)
                .homeArtwork(CircleShape)
            AsyncImage(
                model = url.croppedAt(if (d > 0.5f) HEADER_ART_PX else CARD_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = circle.background(Color.Black.copy(alpha = 0.18f)),
            )
        }
    }
}

private val GOOGLE_SIZE_SUFFIX = Regex("""=w\d+-h\d+[^/?]*$""")

/**
 * Artwork cut to the card's own shape by Google's image server rather than by
 * the view. An artist's header picture is a wide banner; asked for a portrait
 * or a square with `-p`, the server crops it around the subject, which a
 * centre crop of the banner does not. Anything else is sized as usual.
 */
private fun String?.croppedAt(width: Int, height: Int = width): String? {
    if (this == null) return null
    // Apple Music's photos: the last path segment is the size. Their artist
    // portraits are square, and asking for a portrait crop gets the square
    // back anyway, so the square is asked for and the card crops it.
    if ("mzstatic.com/image/thumb/" in this) {
        val side = maxOf(width, height)
        return substringBeforeLast('/') + "/${side}x${side}cc.jpg"
    }
    return if (GOOGLE_SIZE_SUFFIX.containsMatchIn(this)) {
        replace(GOOGLE_SIZE_SUFFIX, "=w$width-h$height-p-l90-rj")
    } else {
        this
    }
}
