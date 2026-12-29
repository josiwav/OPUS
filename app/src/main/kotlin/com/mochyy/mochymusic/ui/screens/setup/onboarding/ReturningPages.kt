// the fork after the terms: someone new goes on to importing and their profile, someone coming back gets their backup from a cloud or a file

package com.mochyy.mochymusic.ui.screens.setup.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.backup.CloudKind
import com.mochyy.mochymusic.ui.component.revealOnAppear
import com.mochyy.mochymusic.ui.component.rememberRevealSeenState

// the clouds a backup can come back from, the same ones the backup page offers
internal val OnboardingClouds = listOf(CloudKind.Dropbox, CloudKind.WebDav)

// each card lands a beat after the one above it
private const val CardStaggerMillis = 70

@Composable
internal fun BeforeThatPage(onGoogle: () -> Unit, onNew: () -> Unit, onReturning: () -> Unit) {
    OnboardingPage(
        centered = true, sky = true,
        badge = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(painterResource(R.drawable.opus_isotipo_reducido), null, Modifier.size(88.dp), tint = Color.Unspecified)
                Text("OPUS", color = Onb.Title, fontSize = 16.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            }
        },
        title = stringResource(R.string.opus_setup_access),
        subtitle = stringResource(R.string.opus_setup_choose),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BackRow(painterResource(R.drawable.opus_google), null, stringResource(R.string.opus_setup_google),
                false, onGoogle, iconTint = Color.Unspecified, ink = Color(0xFF1B1B1D), surface = Modifier.background(Color.White))
            BackRow(painterResource(R.drawable.podium_person), null, stringResource(R.string.opus_setup_create), false, onNew, ink = Color.White, surface = Modifier.opusRegistration())
            BackRow(painterResource(R.drawable.history), null, stringResource(R.string.opus_setup_login), false, onReturning)
        }
    }
}

/** [waiting] is the cloud being signed in to, [message] a line under the choices (a problem, or where to finish signing in) */
@Composable
internal fun WelcomeBackPage(
    waiting: CloudKind?,
    message: String?,
    isProblem: Boolean,
    onCloud: (CloudKind) -> Unit,
    onLocal: () -> Unit,
    onBack: () -> Unit,
) {
    val seen = rememberRevealSeenState()
    OnboardingPage(
        centered = true, sky = true,
        badge = {
            Icon(painterResource(R.drawable.opus_isotipo_reducido), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(76.dp))
        },
        title = stringResource(R.string.onb_welcome_back_title),
        subtitle = stringResource(R.string.onb_welcome_back_subtitle),
        footer = { OnbButton(stringResource(R.string.onb_go_back), onClick = onBack, style = OnbButtonStyle.Secondary) },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OnboardingClouds.forEachIndexed { index, kind ->
                BackRow(
                    icon = painterResource(if (kind == CloudKind.WebDav) R.drawable.storage else R.drawable.cloud),
                    label = stringResource(R.string.onb_log_in_to),
                    title = kind.label,
                    busy = waiting == kind,
                    onClick = { onCloud(kind) },
                    modifier = Modifier.revealOnAppear("cloud_$kind", seen, delayMillis = index * CardStaggerMillis),
                )
            }
            OrDivider()
            BackRow(
                icon = painterResource(R.drawable.restore),
                label = null,
                title = stringResource(R.string.onb_import_local_title),
                description = stringResource(R.string.onb_import_local_desc),
                busy = false,
                onClick = onLocal,
                modifier = Modifier.revealOnAppear("local", seen, delayMillis = OnboardingClouds.size * CardStaggerMillis),
            )
            AnimatedContent(
                targetState = message,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                label = "welcomeBackMessage",
            ) { shown ->
                if (shown != null) {
                    Text(
                        shown,
                        color = if (isProblem) OnbError else Onb.Subtitle,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                    )
                }
            }
        }
    }
}

// a row with a square glyph, a small line above its name or a line of detail under it, and a spinner while it works
@Composable
private fun BackRow(
    icon: Painter,
    label: String?,
    title: String,
    busy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    ink: Color = Onb.Title,
    iconTint: Color = ink,
    surface: Modifier? = null,
) {
    OnbCard(modifier.fillMaxWidth(), onClick, if (label == null && description == null) RoundedCornerShape(50) else RoundedCornerShape(22.dp), outlined = true, surface = surface) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(horizontal = 20.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.spacedBy(13.dp, if (label != null) Alignment.Start else Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, Modifier.size(if (label == null) 23.dp else 28.dp), tint = iconTint)
            if (label != null) {
                Column(Modifier.weight(1f)) {
                    Text(label, color = ink, fontSize = 13.sp, lineHeight = 17.sp)
                    Text(title, color = ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Text(title, color = ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f, fill = false))
            }
            if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Onb.Title)
        }
    }
    if (description != null) Text(description, color = Onb.Muted, fontSize = 13.sp,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
}

// Both paths in drawable/opus_isotipo.xml use this vector and these stops.
private fun Modifier.opusRegistration() = drawWithCache {
    val logo = Brush.linearGradient(
        0f to Color(0xFF00C6FF), .28f to Color(0xFF008FFA),
        .56f to Color(0xFF2563FF), 1f to Color(0xFF00C6FF),
        start = Offset.Zero, end = Offset(size.width, size.width * 40f / 242f),
    )
    onDrawBehind { drawRect(logo) }
}
