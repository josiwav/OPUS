package com.mochyy.mochymusic.ui.screens.settings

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
import com.mochyy.mochymusic.ui.theme.opusColor

internal const val ProfileCoverAspect = 2.775f

@Composable
internal fun ProfileCover(
    username: String,
    greeting: String,
    photo: Any?,
    joinedText: String,
    cardNumber: String,
    coverHeight: Dp,
    avatarSize: Dp,
    anchors: IdCardAnchors,
    partsAlpha: () -> Float,
    onViewProfile: () -> Unit,
    onRecap: () -> Unit,
) {
    val shape = RoundedCornerShape(11.dp)
    val surface = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
    val avatarRim = androidx.compose.material3.MaterialTheme.colorScheme.outline
    Box(Modifier.fillMaxSize().onPlaced { anchors.root = it }) {
        Image(
            painter = painterResource(R.drawable.opus_profile_cover),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = coverHeight, max = coverHeight)
                .opusCardShadow(shape, radius = 9.dp, offset = 5.dp, opacity = 0.13f)
                .clip(shape)
                .background(Color(0xFF141414)),
        )
        Box(
            Modifier.fillMaxWidth().heightIn(min = coverHeight, max = coverHeight)
                .clip(shape)
                .background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.74f), Color.Transparent)))
                .padding(start = 18.dp, end = 16.dp, bottom = avatarSize * 0.20f),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                greeting, color = Color.White, fontFamily = InterFontFamily, fontSize = 32.sp,
                lineHeight = 35.sp, fontWeight = FontWeight.Bold, maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer { alpha = partsAlpha() },
            )
        }
        Box(
            Modifier
                .offset(x = avatarSize * 0.10f, y = coverHeight - avatarSize * 0.36f)
                .size(avatarSize)
                .onPlaced { anchors.photo = it }
                .graphicsLayer { alpha = partsAlpha() }
                .opusCardShadow(CircleShape, radius = 8.dp, offset = 4.dp, opacity = 0.13f)
                .border(1.dp, avatarRim, CircleShape)
                .clip(CircleShape)
                .background(surface)
                .padding(4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFF535356), Color(0xFF252527))))
                    .drawBehind {
                        val track = Color.White.copy(alpha = 0.13f)
                        for (ring in 1..10) drawCircle(track, radius = size.minDimension * ring / 21f, style = Stroke(0.7.dp.toPx()))
                    },
                contentAlignment = Alignment.Center,
            ) {
                val initials = username.trim().split(Regex("\\s+")).take(2).mapNotNull { it.firstOrNull()?.uppercase() }.joinToString("")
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

        Column(
            Modifier.padding(start = avatarSize * 1.23f, top = coverHeight + 7.dp, end = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = username.ifBlank { stringResource(R.string.profile_greeting_fallback) },
                    color = OpusForeground,
                    fontFamily = InterFontFamily,
                    fontSize = 34.sp,
                    lineHeight = 39.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { anchors.nameLayout = it },
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .onPlaced { anchors.name = it }
                        .graphicsLayer { alpha = partsAlpha() },
                )

            }
            Text(joinedText, color = OpusSecondaryForeground, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val chip = androidx.compose.material3.MaterialTheme.colorScheme.surface
            Row(
                Modifier.fillMaxWidth().padding(top = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                @Composable
                fun Action(label: Int, weight: Float, click: () -> Unit) {
                    Box(
                        Modifier.weight(weight).heightIn(min = 34.dp)
                            .clip(CircleShape).background(chip)
                            .border(1.dp, avatarRim.copy(alpha = 0.32f), CircleShape)
                            .clickable(onClick = click).padding(horizontal = 6.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.foundation.text.BasicText(
                            text = stringResource(label),
                            style = androidx.compose.ui.text.TextStyle(
                                fontFamily = InterFontFamily, color = OpusForeground, fontWeight = FontWeight.Bold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            ),
                            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(
                                minFontSize = 10.sp, maxFontSize = 12.sp,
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
