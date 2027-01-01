// SongSharePages.kt

package com.mochyy.mochymusic.ui.player.share.song

import com.mochyy.mochymusic.ui.theme.OpusAccent
import com.mochyy.mochymusic.ui.component.ReadableAccent
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.mochyy.mochymusic.ui.theme.*
import com.mochyy.mochymusic.ui.player.share.shareLabel
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.shadow
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.mochyy.mochymusic.ui.component.sheetHandleRoom
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.component.AppSwitch
import com.mochyy.mochymusic.ui.component.PopupSheetHandle
import com.mochyy.mochymusic.ui.component.PopupSheetState
import com.mochyy.mochymusic.ui.component.SheetPillButton
import com.mochyy.mochymusic.ui.component.TopToaster
import com.mochyy.mochymusic.ui.component.pressBounce
import com.mochyy.mochymusic.ui.player.share.ShareStyle
import com.mochyy.mochymusic.ui.player.share.ShareTitle
import com.mochyy.mochymusic.ui.player.share.shake
import com.mochyy.mochymusic.ui.player.share.song.export.copySongLink
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import com.mochyy.mochymusic.ui.component.RemoteFocus

// from a menu: the song on a card, its lyrics, or just the link
internal fun PopupSheetState.showKindPage(session: SongShareSession, onVerses: () -> Unit): PopupSheetHandle {
    val popup = this
    return showWithHandle(buttonBar = {
        TextButton(onClick = popup::dismiss, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.cancel), color = OpusForeground)
        }
    }) {
        val context = LocalContext.current
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = sheetHandleRoom())) {
            ShareTitle(shareLabel("Compartir música", "Share music"), session.share.title)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 20.dp)) {
                ChoiceTile(
                    title = shareLabel("Canción", "Song"),
                    subtitle = shareLabel("Portada y datos de la canción", "Artwork and song details"),
                    onClick = {
                        session.kind = SongShareKind.MusicOnly
                        popup.showEditor(session)
                    },
                ) { TilePicture(session, SongShareKind.MusicOnly) }
                ChoiceTile(
                    title = shareLabel("Letra", "Lyrics"),
                    subtitle = when (session.lyrics) {
                        Fetched.Looking -> shareLabel("Buscando la letra…", "Looking for lyrics…")
                        Fetched.Missing -> shareLabel("Letra no disponible", "Lyrics unavailable")
                        else -> shareLabel("Selecciona las líneas que quieras", "Choose lines to share")
                    },
                    enabled = session.lyrics.found?.any { it.text.isNotBlank() } == true,
                    onClick = onVerses,
                ) { TilePicture(session, SongShareKind.Lyrics, ShareStyle.Card) }
                ChoiceTile(
                    title = shareLabel("Copiar enlace", "Copy link"),
                    subtitle = if (session.link != null) "YouTube Music" else shareLabel("Sin enlace disponible", "No link available"),
                    enabled = session.link != null,
                    onClick = {
                        if (copySongLink(context, session)) {
                            TopToaster.show(context.getString(R.string.song_share_link_copied), thumbnail = session.song.thumbnailUrl)
                        }
                        popup.dismissAll()
                    },
                ) {
                    Icon(
                        painterResource(R.drawable.link),
                        contentDescription = null,
                        tint = ReadableAccent,
                        modifier = Modifier.align(Alignment.Center).size(40.dp),
                    )
                }
            }
        }
    }
}

// after the lines: on a card, or the cinematic words straight on the picture; a style that can't hold that many words shakes
internal fun PopupSheetState.showStylePage(session: SongShareSession) {
    val popup = this
    show(buttonBar = { GoBackButton(popup::dismiss) }) {
        val pick = session.pick ?: return@show
        ShareTitle(stringResource(R.string.song_share_style_title), stringResource(R.string.song_share_style_subtitle))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 20.dp)) {
            ShareStyle.entries.forEach { style ->
                val fits = pick.fits(style)
                ChoiceTile(
                    title = stringResource(if (style == ShareStyle.Card) R.string.song_share_style_card else R.string.song_share_style_cinematic),
                    subtitle = if (fits) stringResource(R.string.song_share_style_fits, style.maxWords) else stringResource(R.string.song_share_style_too_many),
                    enabled = fits,
                    selected = pick.style == style,
                    onClick = {
                        pick.style = style
                        popup.showEditor(session)
                    },
                ) { TilePicture(session, SongShareKind.Lyrics, style) }
            }
        }
        ReadingSwitches(session)
    }
}

// what the picked lines carry on the picture: their romanisation, which of the two sings on the card, and their translation
@Composable
private fun ReadingSwitches(session: SongShareSession) {
    val choice = session.readingChoice
    // english lyrics, say, have nothing to romanise
    val canRomanize = session.lineReadings.isNotEmpty()
    val change = { next: ShareReadingChoice ->
        session.readingChoiceTouched = true
        session.readingChoice = next
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 20.dp)) {
        ShareSwitchRow(
            title = stringResource(R.string.customise_lyrics_romanisation),
            hint = stringResource(if (canRomanize) R.string.song_share_romanisation_hint else R.string.song_share_romanisation_none),
            checked = canRomanize && choice.romanize,
            enabled = canRomanize,
            onCheckedChange = { change(choice.copy(romanize = it)) },
        )
        ShareSwitchRow(
            title = stringResource(R.string.settings_romanize_as_main),
            hint = stringResource(R.string.song_share_romanisation_main_hint),
            checked = canRomanize && choice.romanize && choice.asMain,
            enabled = canRomanize && choice.romanize,
            onCheckedChange = { change(choice.copy(asMain = it)) },
        )
        ShareSwitchRow(
            title = stringResource(R.string.customise_lyrics_translation),
            hint = stringResource(R.string.song_share_translation_hint),
            checked = choice.translate,
            enabled = true,
            onCheckedChange = { change(choice.copy(translate = it)) },
        )
    }
}

// one switch in the share's sheets: what it does, a line on what that means, and the switch
@Composable
internal fun ShareSwitchRow(title: String, hint: String, checked: Boolean, enabled: Boolean, switchOnly: Boolean = false, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .clip(RoundedCornerShape(16.dp))
            .background(OpusPanel)
            .then(if (switchOnly) Modifier else Modifier.toggleable(
                value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = OpusForeground)
            Text(hint, fontFamily = InterFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = OpusSecondaryForeground)
        }
        AppSwitch(checked = checked, onCheckedChange = if (switchOnly) onCheckedChange else null,
            modifier = if (switchOnly) Modifier.semantics { contentDescription = title } else Modifier,
            enabled = enabled)
    }
}

@Composable
internal fun GoBackButton(onClick: () -> Unit) {
    SheetPillButton(text = stringResource(R.string.song_share_go_back), onClick = onClick)
}

// the picture as it stands, small and still, cropped to fill a tile
@Composable
private fun TilePicture(session: SongShareSession, kind: SongShareKind, style: ShareStyle? = null) {
    SharePictureFit(Modifier.fillMaxSize(), corner = 0.dp, fill = true) {
        SongSharePicture(
            session = session,
            positionMs = { session.windowStartMs },
            layers = ShareLayers.Everything,
            moving = false,
            kind = kind,
            style = style,
        )
    }
}

// a big tile like the mock: a picture peeking up from the bottom on the left, the choice on the right; one that can't be picked shakes
@Composable
internal fun ChoiceTile(
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    enabled: Boolean = true,
    selected: Boolean = false,
    preview: @Composable BoxScope.() -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val shake = remember { Animatable(0f) }
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = Modifier
            .pressBounce(interaction, pressedScale = 0.97f)
            .fillMaxWidth()
            .heightIn(min = 94.dp)
            .shadow(5.dp, shape, spotColor = Color.Black.copy(alpha = 0.20f))
            .graphicsLayer {
                alpha = if (enabled) 1f else 0.45f
                translationX = shake.value
            }
            .clip(shape)
            .background(OpusPanel)
            .border(if (selected) 2.dp else 0.dp, if (selected) ReadableAccent else Color.Transparent, shape)
            .clickable(interactionSource = interaction, indication = RemoteFocus) {
                if (enabled) {
                    onClick()
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    scope.shake(shake)
                }
            },
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterVertically)
                .padding(12.dp)
                .size(70.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(OpusAccent.copy(alpha = 0.12f)),
            content = preview,
        )
        Spacer(Modifier.width(4.dp))
        Column(Modifier.weight(1f).align(Alignment.CenterVertically).padding(end = 16.dp, top = 12.dp, bottom = 12.dp)) {
            Text(
                title,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                lineHeight = 23.sp,
                letterSpacing = (-0.7).sp,
                color = OpusForeground,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(4.dp))
                Text(subtitle, fontFamily = InterFontFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, color = OpusSecondaryForeground)
            }
        }
    }
}
