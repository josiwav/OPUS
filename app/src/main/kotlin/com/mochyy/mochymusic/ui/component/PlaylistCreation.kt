package com.mochyy.mochymusic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.podium.core.designsystem.i18n.AppLanguage
import app.podium.core.model.PlaylistCovers
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.playlistcover.CoverChoice
import com.mochyy.mochymusic.playlistcover.PlaylistCoverStyle
import com.mochyy.mochymusic.ui.theme.*

internal enum class CreationPage { Name, Discs, Custom }

@Composable
internal fun PlaylistCreation(
    form: PlaylistFormState,
    seed: String,
    artworkUrl: String?,
    page: CreationPage,
    navigate: (CreationPage) -> Unit,
    onBack: () -> Unit,
    onCreate: () -> Unit,
    extra: (@Composable ColumnScope.() -> Unit)?,
) {
    val naming = page == CreationPage.Name
    val coverTitle = form.name.ifBlank { stringResource(R.string.pc_playlist_default_title) }
    val selected = (form.choice as? CoverChoice.Disc)?.key
    val colors = MaterialTheme.colorScheme
    val locale = LocalConfiguration.current.locales[0]
    val language = remember(locale) { AppLanguage.restore(locale.toLanguageTag()) }
    val focus = LocalFocusManager.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(OpusBackground).safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize().padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 68.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, enabled = !form.busy) {
                    Box(
                        Modifier.size(34.dp).background(if (naming) OpusPanel else OpusBackground, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(R.drawable.podium_chevron_left), stringResource(R.string.update_back_desc),
                            Modifier.size(18.dp), tint = OpusForeground)
                    }
                }
                Text(
                    stringResource(if (naming) R.string.opus_new_playlist else R.string.opus_choose_playlist_cover),
                    Modifier.weight(1f).padding(end = 8.dp),
                    color = OpusForeground, fontWeight = FontWeight.Bold,
                    fontSize = if (naming) 32.sp else 20.sp, lineHeight = if (naming) 36.sp else 24.sp,
                )
                if (page == CreationPage.Discs) PlaylistFormCover(form.choice, coverTitle, seed, artworkUrl)
            }
            when (page) {
                CreationPage.Name -> Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val requester = remember { FocusRequester() }
                    var focused by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) { requester.requestFocus() }
                    SheetTextField(
                        value = form.name,
                        onValueChange = { if (!form.busy) form.name = it.take(MaxNameLength) },
                        placeholder = if (language.isSpanish) language.text("Playlist name") else stringResource(R.string.playlist_name),
                        modifier = Modifier.focusRequester(requester).onFocusChanged { focused = it.isFocused }
                            .border(1.dp, if (focused) OpusAccent else OpusDivider, RoundedCornerShape(18.dp)),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                    )
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .clickable(!form.busy, role = Role.Button) {
                                focus.clearFocus()
                                navigate(CreationPage.Discs)
                            }.padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PlaylistFormCover(form.choice, coverTitle, seed, artworkUrl)
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.opus_choose_playlist_cover), color = OpusForeground,
                                fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                            Text(
                                if (selected == null) stringResource(R.string.song_edit_cover_custom)
                                else discLabel(selected, language),
                                color = OpusSecondaryForeground, fontSize = 14.sp,
                            )
                        }
                        Icon(painterResource(R.drawable.podium_chevron_right), null, Modifier.size(16.dp), OpusSecondaryForeground)
                    }
                    if (extra != null) extra()
                    if (expanded) {
                        SheetLabel(stringResource(R.string.pc_playlist_desc))
                        SheetTextField(
                            value = form.description,
                            onValueChange = { if (!form.busy) form.description = it.take(MaxDescriptionLength) },
                            placeholder = stringResource(R.string.pc_playlist_desc_hint),
                            singleLine = false, maxLines = 4,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        )
                    }
                    Button(
                        onClick = onCreate, enabled = form.name.isNotBlank() && !form.busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OpusAccent, contentColor = colors.onPrimary,
                            disabledContainerColor = OpusAccent.copy(alpha = .14f),
                            disabledContentColor = OpusSecondaryForeground,
                        ),
                    ) {
                        Text(when {
                            form.busy -> stringResource(R.string.pc_creating)
                            language.isSpanish -> language.text("Create playlist")
                            else -> stringResource(R.string.pc_create_playlist)
                        }, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                    if (!expanded) {
                        TextButton({ expanded = true }, Modifier.align(Alignment.CenterHorizontally), enabled = !form.busy) {
                            Text(stringResource(R.string.pc_playlist_desc), color = OpusSecondaryForeground)
                        }
                    }
                }
                CreationPage.Discs -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        modifier = Modifier.weight(1f, fill = false),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(PlaylistCovers.keys, key = { it }) { key ->
                            val active = key == selected
                            val label = discLabel(key, language)
                            val shape = RoundedCornerShape(10.dp)
                            Box(
                                Modifier.aspectRatio(1f).clip(shape)
                                    .border(if (active) 2.dp else 1.dp, if (active) OpusAccent else OpusDivider, shape)
                                    .selectable(active, role = Role.RadioButton) {
                                        form.choice = CoverChoice.Disc(key)
                                        navigate(CreationPage.Name)
                                    }
                                    .semantics { contentDescription = label }
                                    .padding(5.dp),
                            ) {
                                AsyncImage(PlaylistCovers.assetUri(key), null,
                                    Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp)), contentScale = ContentScale.Crop)
                                if (active) {
                                    Icon(painterResource(R.drawable.podium_check), null,
                                        Modifier.align(Alignment.BottomEnd).size(20.dp)
                                            .background(OpusBackground, CircleShape).border(1.dp, OpusAccent, CircleShape)
                                            .padding(3.dp), tint = OpusAccent)
                                }
                            }
                        }
                    }
                    TextButton({ navigate(CreationPage.Custom) }, Modifier.align(Alignment.CenterHorizontally)) {
                        Text(stringResource(R.string.more_options), color = OpusForeground)
                    }
                }
                CreationPage.Custom -> Column(Modifier.verticalScroll(rememberScrollState())) {
                    val image = (form.choice as? CoverChoice.Picked)?.uri
                    val style = (form.choice as? CoverChoice.Generated)?.style ?: PlaylistCoverStyle.GRADIENT_TOP
                    var draft by remember { mutableStateOf<CoverChoice?>(null) }
                    PlaylistCoverCarousel(
                        title = coverTitle, seed = seed, artworkUrl = artworkUrl,
                        startPage = if (image != null) PlaylistCoverStyle.entries.size else style.ordinal,
                        existingImage = null, keepAllowed = false, initialImage = image,
                        onChoice = { draft = it },
                    )
                    Spacer(Modifier.height(16.dp))
                    SheetPillButton(stringResource(R.string.lib_picker_done), enabled = draft != null, onClick = {
                        draft?.let {
                            form.choice = it
                            navigate(CreationPage.Name)
                        }
                    })
                }
            }
        }
    }
}

@Composable
private fun discLabel(key: String, language: AppLanguage): String {
    val index = PlaylistCovers.keys.indexOf(key) + 1
    return when {
        key == PlaylistCovers.DEFAULT && (language.isSpanish || language.tag.startsWith("en")) -> language.text("Default cover")
        language.isSpanish || language.tag.startsWith("en") -> language.text("Cover %d").format(index)
        else -> stringResource(R.string.opus_choose_playlist_cover) + " " + index
    }
}
