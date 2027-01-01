package com.mochyy.mochymusic.ui.screens.setup.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.db.entities.ArtistEntity
import com.mochyy.mochymusic.viewmodels.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
internal fun ArtistSelectionPage(vm: OnboardingViewModel, onBack: (() -> Unit)?, onSaved: () -> Unit) {
    val saved by vm.savedArtists.collectAsState(initial = emptyList())
    var query by rememberSaveable { mutableStateOf("") }
    var retry by remember { mutableIntStateOf(0) }
    val term = query.trim()
    var results by remember(term, retry) { mutableStateOf<List<ArtistEntity>?>(null) }
    LaunchedEffect(term, retry) {
        if (term.isNotEmpty()) delay(300)
        results = withContext(Dispatchers.IO) { artistSuggestions(term) }
    }
    val choices = remember(saved, vm.selected, results, term) {
        val local = saved.map { it.artist }.filter { it.id.startsWith("UC") && it.name.isNotBlank() }
        val available = (local + results.orEmpty() + offlineArtists + vm.selected).distinctBy { it.id }
        available.filter { it.name.contains(term, ignoreCase = true) || results.orEmpty().any { row -> row.id == it.id } }
    }
    ArtistPicker(query, { query = it }, choices, vm.selected, results == null, results?.isEmpty() == true,
        vm.savingArtists, vm.selectionError, vm::select, { retry++ }, onBack, { vm.finishArtists(onSaved) })
}

@Composable
internal fun ArtistPicker(
    query: String, search: (String) -> Unit, choices: List<ArtistEntity>, selected: List<ArtistEntity>,
    loading: Boolean, emptyResponse: Boolean, saving: Boolean, error: Boolean, select: (ArtistEntity) -> Unit,
    retry: () -> Unit, back: (() -> Unit)?, next: () -> Unit,
) {
    val es = LocalConfiguration.current.locales[0].language == "es"
    val focus = LocalFocusManager.current
    val compact = LocalConfiguration.current.screenHeightDp < 520
    OnboardingPage(
        badge = null, title = if (es) "Elige de 3 a 10 artistas" else "Pick 3 to 10 artists",
        subtitle = if (compact) null else if (es) "Los guardaremos en tu biblioteca para personalizar Inicio."
            else "We'll save them in your library to personalize Home.",
        sky = true, scrollable = false,
        footer = {
            if (error) Text(if (es) "No se pudo guardar. Inténtalo de nuevo." else "Couldn't save. Try again.", color = OnbError)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (back != null) OnbButton(if (es) "Volver" else "Back", back, Modifier.weight(1f), OnbButtonStyle.Back, !saving)
                OnbButton(stringResource(R.string.onb_next) + "  ·  ${selected.size}/$MaxInitialArtists",
                    next, Modifier.weight(1f), OnbButtonStyle.Next, selected.canFinishSelection() && !saving)
            }
        },
    ) {
        Spacer(Modifier.height(10.dp))
        OnbTextField(query, search, stringResource(R.string.lib_artists_search), onDone = { focus.clearFocus() },
            trailing = if (query.isEmpty()) null else {{
                IconButton(onClick = { search("") }) {
                    Icon(Icons.Rounded.Close, if (es) "Borrar búsqueda" else "Clear search", tint = Onb.Title)
                }
            }})
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Onb.Action)
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(choices, key = { it.id }) { artist ->
                val checked = selected.any { it.id == artist.id }
                val enabled = !saving && (checked || selected.size < MaxInitialArtists)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(if (checked) Onb.Action.copy(alpha = .16f) else Onb.Card)
                        .toggleable(checked, enabled, Role.Checkbox) { select(artist) }.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(Onb.Field), contentAlignment = Alignment.Center) {
                        Text(artist.name.take(1), color = Onb.Title)
                        AsyncImage(artist.thumbnailUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                    Text(artist.name, Modifier.weight(1f), color = if (enabled) Onb.Title else Onb.Subtitle)
                    Checkbox(checked, onCheckedChange = null, enabled = enabled, colors = CheckboxDefaults.colors(checkedColor = Onb.Action))
                }
            }
            if (emptyResponse) item {
                TextButton(onClick = retry) {
                    Text(if (es) "Sin más resultados · Reintentar" else "No more results · Retry", color = Onb.Title)
                }
            }
        }
    }
}
