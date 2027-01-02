package com.mochyy.mochymusic.ui.screens.setup.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.db.entities.ArtistEntity
import com.mochyy.mochymusic.utils.rememberArtistPortrait
import com.mochyy.mochymusic.viewmodels.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
private fun rememberChoices(vm: OnboardingViewModel, results: List<ArtistEntity>?, term: String): List<ArtistEntity> {
    val saved by vm.savedArtists.collectAsState(initial = emptyList())
    LaunchedEffect(vm) { vm.loadArtistSuggestions() }
    return remember(saved, results, vm.selected, term) {
        artistChoices(saved.map { it.artist }, results.orEmpty(), vm.selected, term)
    }
}

@Composable
internal fun ArtistIntroPage(vm: OnboardingViewModel, onSkip: () -> Unit, onChoose: () -> Unit) {
    ArtistInvitation(rememberChoices(vm, vm.suggestedArtists, ""), onSkip, onChoose)
}

@Composable
internal fun ArtistInvitation(artists: List<ArtistEntity>, skip: () -> Unit, choose: () -> Unit) {
    val es = LocalConfiguration.current.locales[0].language == "es"
    BoxWithConstraints(Modifier.fillMaxSize().setupSky().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        val size = minOf(maxWidth - 32.dp, maxHeight * .53f, 410.dp).coerceAtLeast(160.dp)
        Column(Modifier.widthIn(max = Onb.MaxContentWidth).fillMaxSize().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                ArtistConstellation(artists, Modifier.size(size))
                Spacer(Modifier.height(20.dp))
                Text(if (es) "Selecciona artistas" else "Choose artists",
                    color = Onb.Title, fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = (-1).sp,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                Text(
                    if (es) "Elige tus artistas favoritos para personalizar las recomendaciones de Inicio."
                    else "Choose your favorite artists to personalize your Home recommendations.",
                    Modifier.padding(horizontal = 16.dp), color = Onb.Subtitle,
                    fontSize = 17.sp, lineHeight = 23.sp, textAlign = TextAlign.Center,
                )
            }
            Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OnbButton(if (es) "Omitir" else "Skip", skip, Modifier.weight(1f), OnbButtonStyle.Secondary)
                OnbButton(if (es) "¡Vamos!" else "Let's go!", choose, Modifier.weight(1f), OnbButtonStyle.Next)
            }
        }
    }
}

private data class PortraitSlot(val x: Float, val y: Float, val diameter: Float)

// Relative centres keep the group upright and the portraits circular at every window width.
private val portraitSlots = listOf(
    PortraitSlot(.50f, .46f, .37f), PortraitSlot(.16f, .49f, .24f),
    PortraitSlot(.80f, .26f, .25f), PortraitSlot(.28f, .19f, .23f),
    PortraitSlot(.69f, .77f, .26f), PortraitSlot(.29f, .76f, .26f),
    PortraitSlot(.54f, .13f, .16f), PortraitSlot(.87f, .54f, .19f),
    PortraitSlot(.48f, .92f, .12f),
)

@Composable
private fun ArtistConstellation(artists: List<ArtistEntity>, modifier: Modifier) {
    BoxWithConstraints(modifier.clearAndSetSemantics {}) {
        val edge = maxWidth
        portraitSlots.zip(artists).forEach { (slot, artist) ->
            key(artist.id) {
                val rim = Brush.linearGradient(listOf(Onb.Action, Onb.Action.copy(alpha = .32f)))
                ArtistPhoto(artist, Modifier.offset(edge * (slot.x - slot.diameter / 2), edge * (slot.y - slot.diameter / 2))
                    .size(edge * slot.diameter).border(2.dp, rim, CircleShape).padding(3.dp).clip(CircleShape))
            }
        }
    }
}

@Composable
private fun ArtistPhoto(artist: ArtistEntity, modifier: Modifier) {
    val photo = artist.thumbnailUrl?.takeIf { it.isNotBlank() } ?: rememberArtistPortrait(artist.id, artist.name, null)
    Box(modifier.background(Brush.linearGradient(listOf(Onb.Card, Onb.Action.copy(alpha = .28f))))
        .clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        Text(artist.name.take(1), fontWeight = FontWeight.Bold, color = Onb.Title, fontSize = 22.sp)
        if (photo != null) AsyncImage(photo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

@Composable
internal fun ArtistSelectionPage(vm: OnboardingViewModel, onBack: () -> Unit, onSaved: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var retry by remember { mutableIntStateOf(0) }
    val term = query.trim()
    var matches by remember(term, retry) { mutableStateOf<List<ArtistEntity>?>(null) }
    LaunchedEffect(term, retry) {
        if (term.isNotEmpty()) {
            delay(300)
            matches = withContext(Dispatchers.IO) { artistSuggestions(term) }
        }
    }
    val results = if (term.isEmpty()) vm.suggestedArtists else matches
    val choices = rememberChoices(vm, results, term)
    ArtistPicker(query, { query = it }, choices, vm.selected, results == null, results?.isEmpty() == true,
        vm.savingArtists, vm.selectionError, vm::select,
        { if (term.isEmpty()) vm.loadArtistSuggestions(retry = true) else retry++ },
        onBack, { vm.finishArtists(onSaved) })
}

@Composable
internal fun ArtistPicker(
    query: String, search: (String) -> Unit, choices: List<ArtistEntity>, selected: List<ArtistEntity>,
    loading: Boolean, emptyResponse: Boolean, saving: Boolean, error: Boolean, select: (ArtistEntity) -> Unit,
    retry: () -> Unit, back: () -> Unit, next: () -> Unit,
) {
    val es = LocalConfiguration.current.locales[0].language == "es"
    val focus = LocalFocusManager.current
    val grid = rememberLazyGridState()
    val canContinue = selected.canFinishSelection() && !saving
    LaunchedEffect(query) { grid.scrollToItem(0) }
    OnboardingPage(
        badge = null, title = if (es) "Elige tus artistas" else "Choose your artists",
        sky = true, scrollable = false,
        footer = {
            if (error) Text(if (es) "No se pudo guardar. Inténtalo de nuevo." else "Couldn't save. Try again.", color = OnbError)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OnbButton(if (es) "Volver" else "Back", { focus.clearFocus(); back() }, Modifier.weight(1f), OnbButtonStyle.Secondary, !saving)
                OnbButton(stringResource(R.string.onb_next), { focus.clearFocus(); next() },
                    Modifier.weight(1f), if (canContinue) OnbButtonStyle.Next else OnbButtonStyle.Primary, canContinue)
            }
        },
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (es) "Elige al menos tres artistas" else "Choose at least three artists",
                Modifier.weight(1f), color = Onb.Subtitle, fontSize = 15.sp)
            Text("${selected.size}/$MaxInitialArtists", color = Onb.Title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        OnbTextField(query, search, stringResource(R.string.lib_artists_search), onDone = { focus.clearFocus() },
            trailing = if (query.isEmpty()) null else {{
                IconButton(onClick = { search("") }) {
                    Icon(Icons.Rounded.Close, if (es) "Borrar búsqueda" else "Clear search", tint = Onb.Title)
                }
            }})
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Onb.Action)
        val columns = if (LocalConfiguration.current.screenWidthDp < 330 || LocalConfiguration.current.fontScale > 1.4f) 2 else 3
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns), state = grid, modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(choices, key = { it.id }) { artist ->
                val checked = selected.any { it.id == artist.id }
                val enabled = !saving && (checked || selected.size < MaxInitialArtists)
                val interactions = remember { MutableInteractionSource() }
                Column(
                    Modifier.fillMaxWidth().toggleable(
                        value = checked, enabled = enabled, role = Role.Checkbox,
                        interactionSource = interactions, indication = null,
                        onValueChange = { select(artist) },
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ArtistPhoto(
                        artist,
                        Modifier.fillMaxWidth().aspectRatio(1f)
                            .then(if (checked) Modifier.border(3.dp, Onb.Action, CircleShape) else Modifier)
                            .padding(5.dp).clip(CircleShape).indication(interactions, ripple()),
                    )
                    Text(artist.name, Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 4.dp),
                        color = if (enabled) Onb.Title else Onb.Subtitle, textAlign = TextAlign.Center,
                        fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 17.sp,
                        minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            if (emptyResponse) item(span = { GridItemSpan(maxLineSpan) }) {
                TextButton(onClick = retry) {
                    Text(if (es) "Sin más resultados · Reintentar" else "No more results · Retry", color = Onb.Title)
                }
            }
        }
    }
}
