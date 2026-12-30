package com.mochyy.mochymusic.ui.screens.settings

import androidx.compose.ui.text.style.TextAlign
import com.mochyy.mochymusic.ui.component.SettingsInk
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.component.opusCardShadow
import com.mochyy.mochymusic.ui.screens.setup.onboarding.IdCardAnchors
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground

internal const val ProfileCoverAspect = 2.775f

@Composable
internal fun ProfileCover(
    username: String,
    photo: Any?,
    joinedText: String,
    cardNumber: String,
    avatarSize: Dp,
    anchors: IdCardAnchors,
    partsAlpha: () -> Float,
    onViewProfile: () -> Unit,
    onRecap: () -> Unit,
) {
    Box(Modifier.fillMaxSize().onPlaced { anchors.root = it }) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth().clip(SettingsAppearance.groupShape)
                    .background(SettingsAppearance.card).padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(avatarSize)
                    .onPlaced { anchors.photo = it }
                    .graphicsLayer { alpha = partsAlpha() }
                    .clip(CircleShape)) {
                    ProfileVinyl(username, photo)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = username.ifBlank { stringResource(R.string.profile_greeting_fallback) },
                        color = OpusForeground, fontFamily = InterFontFamily, fontSize = 20.sp,
                        lineHeight = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.2).sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        onTextLayout = { anchors.nameLayout = it },
                        modifier = Modifier.onPlaced { anchors.name = it }.graphicsLayer { alpha = partsAlpha() },
                    )
                    Text(joinedText, color = SettingsInk, fontFamily = InterFontFamily,
                        fontSize = 14.sp, lineHeight = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                @Composable
                fun Action(label: Int, weight: Float, click: () -> Unit) {
                    Box(
                        Modifier.weight(weight).heightIn(min = 48.dp)
                            .clip(SettingsAppearance.groupShape).background(MaterialTheme.colorScheme.surface)
                            .clickable(onClick = click).padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.foundation.text.BasicText(
                            text = stringResource(label),
                            style = androidx.compose.ui.text.TextStyle(
                                fontFamily = InterFontFamily, color = OpusForeground, fontWeight = FontWeight.SemiBold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            ),
                            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(
                                minFontSize = 12.sp, maxFontSize = 16.sp,
                            ),
                            maxLines = 2,
                        )
                    }
                }
                Action(R.string.profile_view_personal, 0.39f, onViewProfile)
                Action(R.string.profile_listening_recap, 0.61f, onRecap)
            }
        }

        // The credential still owns its number. Keep a text anchor on the cover for the existing profile morph.
        Text(
            text = cardNumber,
            color = Color.Transparent,
            fontSize = 10.sp,
            maxLines = 1,
            onTextLayout = { anchors.numberLayout = it },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .onPlaced { anchors.number = it }
                .clearAndSetSemantics { },
        )
    }
}

@Composable
internal fun ProfileVinyl(username: String, photo: Any? = null) {
    Box(
        Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(Brush.sweepGradient(List(13) { if (it % 6 == 1) Color(0xFF48484D) else Color(0xFF101014) }))
            .drawBehind {
                val track = Color.White.copy(alpha = 0.13f)
                for (ring in 12..21) drawCircle(track, radius = size.minDimension * ring / 43f, style = Stroke(0.45.dp.toPx()))
                drawCircle(Color(0xFF353539), radius = size.minDimension * .26f)
            },
        contentAlignment = Alignment.Center,
    ) {
        val initials = username.trim().take(1).uppercase()
        if (initials.isEmpty()) {
            Icon(painterResource(R.drawable.podium_person), null, Modifier.size(30.dp), tint = Color.White)
        } else {
            Text(initials, color = Color.White, fontFamily = InterFontFamily, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
        if (photo != null) {
            AsyncImage(photo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}
