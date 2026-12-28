package app.podium.space

import app.podium.core.designsystem.i18n.LocalAppLanguage
import app.podium.core.designsystem.i18n.uiText

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.podium.core.designsystem.component.KeyboardAction
import app.podium.core.designsystem.component.KeyboardStyle
import app.podium.core.designsystem.component.LocalKeyboardStyle
import app.podium.core.designsystem.component.PodiumTextField
import app.podium.core.designsystem.symbol.PodiumSymbol
import app.podium.core.designsystem.symbol.Symbol
import app.podium.core.designsystem.theme.CarbonColors
import app.podium.core.designsystem.theme.PodiumTheme
import app.podium.core.designsystem.theme.Spacing
import app.podium.core.designsystem.tonal.ContinuousShape
import app.podium.core.designsystem.type.PodiumText
import app.podium.stickers.ArtistStickers
import app.podium.stickers.Sticker
import app.podium.stickers.StickerStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.math.roundToInt

/** Personal cutouts stay first. Artist designs are grouped separately and never copied to storage. */
@Composable
fun ColumnScope.StickerGallery(
    store: StickerStore,
    query: String,
    onQueryChange: (String) -> Unit,
    expandedArtist: String?,
    onArtistChange: (String?) -> Unit,
    onAdd: () -> Unit,
    onOpen: (Sticker) -> Unit,
    onArrange: () -> Unit,
    firstStickerModifier: Modifier = Modifier,
) {
    val ink = CarbonColors
    val stickers by store.stickers.collectAsStateWithLifecycle()
    val placements by store.placements.collectAsStateWithLifecycle()
    val stuck = remember(placements) { placements.mapTo(HashSet()) { it.stickerId } }
    val personal = remember(store, stickers) {
        stickers.filterNot { store.isBundled(it.id) }.sortedByDescending { it.createdAt }
    }
    val packs = remember(store, query) { ArtistStickers.search(query).filter { store.isBundled(it.stickers.first().id) } }
    val folderIndex = packs.indexOfFirst { it.slug == expandedArtist }
    val personalTileCount = if (query.isBlank()) personal.size + 1 else 0
    val firstItem = if (folderIndex >= 0) personalTileCount + folderIndex else 0
    val grid = rememberLazyGridState()
    val focus = LocalFocusManager.current
    ArtistSearch(query, onQueryChange)
    Spacer(Modifier.height(Spacing.s))
    LazyVerticalGrid(
        state = grid,
        columns = GridCells.Adaptive(minSize = TileMin),
        modifier = Modifier.weight(1f).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        if (query.isBlank()) {
            item(key = "add") { AddTile(onAdd) }
            items(personal, key = { it.id }) { sticker ->
                StickerTile(
                    store, sticker, stuck = sticker.id in stuck,
                    modifier = if (sticker == personal.first()) firstStickerModifier else Modifier,
                ) { onOpen(sticker) }
            }
        } else if (packs.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                PodiumText(uiText("No results"), PodiumTheme.type.caption, ink.labelSecondary)
            }
        }
        packs.forEach { pack ->
            val expanded = pack.slug == expandedArtist
            item(key = pack.slug, span = { GridItemSpan(maxLineSpan) }) {
                ArtistFolder(pack.name, expanded) {
                    focus.clearFocus()
                    onArtistChange(if (expanded) null else pack.slug)
                }
            }
            if (expanded) {
                itemsIndexed(pack.stickers, key = { _, sticker -> sticker.id }) { index, sticker ->
                    StickerTile(
                        store, sticker, stuck = sticker.id in stuck,
                        modifier = if (personal.isEmpty() && index == 0) firstStickerModifier else Modifier,
                        label = "${pack.name} ${index + 1}",
                    ) {
                        focus.clearFocus()
                        onOpen(sticker)
                    }
                }
            }
        }
    }
    LaunchedEffect(query) { grid.scrollToItem(firstItem) }
    if (placements.isNotEmpty()) {
        Spacer(Modifier.height(Spacing.xs))
        PanelRow("Arrange stickers", "Move, resize, turn or take them off", onClick = onArrange)
    }
}

@Composable
private fun ArtistFolder(name: String, expanded: Boolean, onClick: () -> Unit) {
    val ink = CarbonColors
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .background(ink.canvas, TileShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                heading()
                selected = expanded
            }
            .padding(horizontal = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Symbol(PodiumSymbol.Folder, ink.labelSecondary, size = 20.dp)
        PodiumText(name, PodiumTheme.type.row, ink.labelPrimary, Modifier.weight(1f))
        Symbol(PodiumSymbol.ChevronRight, ink.labelSecondary, size = 18.dp, modifier = Modifier.rotate(if (expanded) 90f else 0f))
    }
}

@Composable
private fun ArtistSearch(query: String, onChange: (String) -> Unit) {
    val ink = CarbonColors
    val focus = LocalFocusManager.current
    val clear = uiText("Clear search")
    Row(
        Modifier.fillMaxWidth().background(ink.canvas, TileShape).padding(start = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Symbol(PodiumSymbol.Search, ink.labelSecondary, size = 18.dp)
        Box(Modifier.weight(1f).padding(Spacing.s)) {
            if (query.isEmpty()) PodiumText(uiText("Search artist"), PodiumTheme.type.caption, ink.labelSecondary)
            // The wheel is miniaturised while the outer sticker panel is active.
            CompositionLocalProvider(LocalKeyboardStyle provides KeyboardStyle.PHONE) {
                PodiumTextField(
                    value = query,
                    onValueChange = onChange,
                    textStyle = PodiumTheme.type.row.copy(color = ink.labelPrimary),
                    description = "Search artist",
                    modifier = Modifier.fillMaxWidth(),
                    action = KeyboardAction.SEARCH,
                    onAction = { focus.clearFocus() },
                    cursorColor = ink.highlightText,
                )
            }
        }
        if (query.isNotEmpty()) {
            Box(
                Modifier.size(40.dp).clickable(role = Role.Button) { onChange("") }
                    .semantics { contentDescription = clear },
                contentAlignment = Alignment.Center,
            ) { Symbol(PodiumSymbol.Close, ink.labelSecondary, size = 18.dp) }
        }
    }
}

/** One sticker, larger: is it on the Podium, stick it on (again), arrange, take it off, delete it. */
@Composable
fun ColumnScope.StickerDetail(
    store: StickerStore,
    stickerId: String?,
    onStick: (Sticker) -> Unit,
    onArrange: () -> Unit,
    onDeleted: () -> Unit,
    applyModifier: Modifier = Modifier,
) {
    val ink = CarbonColors
    val stickers by store.stickers.collectAsStateWithLifecycle()
    val placements by store.placements.collectAsStateWithLifecycle()
    val sticker = stickers.firstOrNull { it.id == stickerId }
    if (sticker == null) {
        PodiumText(uiText("This sticker is gone."), PodiumTheme.type.caption, ink.labelTertiary)
        return
    }
    val times = placements.count { it.stickerId == sticker.id }
    var confirming by remember(sticker.id) { mutableStateOf(false) }
    Box(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .background(ink.canvas, TileShape),
        contentAlignment = Alignment.Center,
    ) {
        StickerImage(store, sticker.id, Modifier.fillMaxSize().padding(Spacing.m), maxSide = 512)
    }
    Spacer(Modifier.height(Spacing.s))
    PodiumText(
        uiText(when (times) {
            0 -> "Not on your Podium yet"
            1 -> "On your Podium"
            else -> "On your Podium $times times"
        }),
        PodiumTheme.type.caption,
        ink.labelSecondary,
        Modifier.padding(bottom = Spacing.s),
    )
    PanelButton(if (times == 0) "Stick it on your Podium" else "Stick on another", { onStick(sticker) }, modifier = applyModifier)
    if (times > 0) {
        PanelRow("Arrange stickers", null, onClick = onArrange)
        PanelRow("Take it off your Podium", null, chevron = false) {
            placements.filter { it.stickerId == sticker.id }.forEach { store.removePlacement(it.id) }
        }
    }
    if (!store.isBundled(sticker.id)) PanelRow(
        if (confirming) "Tap again to delete it" else "Delete sticker",
        if (confirming) "It comes off your Podium too" else null,
        tint = ink.critical,
        chevron = false,
    ) {
        if (!confirming) {
            confirming = true
        } else {
            store.deleteSticker(sticker.id)
            onDeleted()
        }
    }
}

@Composable
private fun AddTile(onAdd: () -> Unit) {
    val copyLanguage = LocalAppLanguage.current
    val ink = CarbonColors
    Column(
        Modifier
            .aspectRatio(1f)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onAdd)
            .semantics {
                role = Role.Button
                contentDescription = copyLanguage.text("Add a sticker")
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
          Canvas(Modifier.fillMaxSize()) {
            val r = 14.dp.toPx()
            drawRoundRect(
                ink.labelTertiary,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(r),
                style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
            )
          }
          app.podium.core.designsystem.symbol.Symbol(app.podium.core.designsystem.symbol.PodiumSymbol.Add, ink.labelPrimary, size = 48.dp)
        }
        PodiumText(uiText("Add a sticker"), PodiumTheme.type.caption, ink.labelSecondary, Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun StickerTile(store: StickerStore, sticker: Sticker, stuck: Boolean, modifier: Modifier, label: String? = null, onOpen: () -> Unit) {
    val language = LocalAppLanguage.current
    val ink = CarbonColors
    Column(
        modifier
            .aspectRatio(1f)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onOpen)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                val status = language.text(if (stuck) "Sticker, on your Podium" else "Sticker")
                contentDescription = if (label == null) status else "$label, $status"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(ink.canvas, TileShape)
                .border(1.dp, ink.separator, TileShape),
        ) {
            StickerImage(store, sticker.id, Modifier.fillMaxSize().padding(6.dp), maxSide = 256)
            if (stuck) Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(6.dp).background(ink.highlightText, CircleShape))
        }
        // Keeps tiles the same height as the Add tile's label row.
        if (label == null) Spacer(Modifier.height(TileLabel))
    }
}

/** A sticker's picture, decoded off the main thread at [maxSide], fitted and centred. */
@Composable
internal fun StickerImage(store: StickerStore, id: String, modifier: Modifier, maxSide: Int) {
    var image by remember(id) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(store, id, maxSide) {
        image = withContext(Dispatchers.IO) { store.image(id, maxSide)?.asImageBitmap() }
    }
    Canvas(modifier) {
        val img = image ?: return@Canvas
        val s = min(size.width / img.width, size.height / img.height)
        val w = img.width * s
        val h = img.height * s
        drawImage(
            img,
            IntOffset.Zero,
            IntSize(img.width, img.height),
            IntOffset(((size.width - w) / 2).roundToInt(), ((size.height - h) / 2).roundToInt()),
            IntSize(w.roundToInt().coerceAtLeast(1), h.roundToInt().coerceAtLeast(1)),
            filterQuality = FilterQuality.Medium,
        )
    }
}

private val TileShape = ContinuousShape(14.dp)
private val TileMin = 76.dp
private val TileLabel = 18.dp
