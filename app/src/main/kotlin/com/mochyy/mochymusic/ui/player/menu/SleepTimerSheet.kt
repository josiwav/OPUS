// SleepTimerSheet.kt

package com.mochyy.mochymusic.ui.player.menu

import com.mochyy.mochymusic.ui.component.ReadableAccent
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.IconButton
import com.mochyy.mochymusic.ui.theme.OpusAccent
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.playback.SleepFadeKey
import kotlin.math.roundToInt
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.theme.OpusDivider
import com.mochyy.mochymusic.ui.theme.OpusPanel
import com.mochyy.mochymusic.ui.theme.OpusBackground
import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground
import com.mochyy.mochymusic.ui.theme.OpusForeground
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.playback.SleepTimer
import com.mochyy.mochymusic.ui.component.AppSwitch
import com.mochyy.mochymusic.ui.component.RemoteFocus
import com.mochyy.mochymusic.ui.component.SheetIcon
import kotlinx.coroutines.delay
import com.mochyy.mochymusic.ui.component.sheetHandleRoom

private val CardSurface: Color
    @Composable get() = SettingsAppearance.card
private val SheetEasing = MenuEasing
private val Muted: Color
    @Composable get() = opusColor(Color(0xFFAAAAAA), OpusSecondaryForeground)
private val PresetMinutes = listOf(1, 5, 10, 15, 25, 30, 45, 60)

@Composable
fun SleepTimerSheet(onDismiss: () -> Unit) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val sleepTimer = playerConnection.service.sleepTimer

    var custom by rememberSaveable { mutableStateOf(false) }
    val (fade, setFade) = rememberPreference(SleepFadeKey, false)
    MenuSheetSurface(onDismiss = onDismiss, exclusive = true, wrapHeight = true) {
        val close = LocalMenuSheetClose.current
        BackHandler(enabled = custom) { custom = false }
        val mainScroll = rememberScrollState()
        val customScroll = rememberScrollState()
        Column(
            Modifier.fillMaxWidth().verticalScroll(if (custom) customScroll else mainScroll)
                .padding(top = sheetHandleRoom()).padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!custom) IconButton(onClick = { close() }) {
                    Icon(painterResource(R.drawable.podium_chevron_left), stringResource(R.string.back_button_desc),
                        tint = OpusForeground, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text(stringResource(if (custom) R.string.sleep_timer_custom else R.string.sleep_timer),
                        color = OpusForeground, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.opus_sleep_hint), color = Muted, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            if (custom) {
                CustomTimeCard { seconds ->
                    sleepTimer.startSeconds(seconds)
                    custom = false
                }
            } else {
                if (sleepTimer.isActive) {
                    if (!sleepTimer.pauseWhenSongEnd) {
                        CountdownCard(sleepTimer, sleepTimer.totalDurationMillis)
                        Spacer(Modifier.height(10.dp))
                        TimerControls(sleepTimer)
                    }
                    Spacer(Modifier.height(10.dp))
                    SheetButton(stringResource(R.string.sleep_timer_cancel), true) { sleepTimer.clear() }
                    Spacer(Modifier.height(12.dp))
                }
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CardSurface)) {
                    TimerOption(stringResource(R.string.sleep_timer_end_after_song), sleepTimer.pauseWhenSongEnd) {
                        if (sleepTimer.pauseWhenSongEnd) sleepTimer.clear() else sleepTimer.start(-1)
                    }
                    for (minutes in PresetMinutes) {
                        val label = if (minutes == 60) stringResource(R.string.sleep_timer_preset_hour)
                            else pluralStringResource(R.plurals.sleep_timer_preset_minutes, minutes, minutes)
                        TimerOption(label, sleepTimer.totalDurationMillis == minutes * 60_000L) {
                            sleepTimer.start(minutes)
                        }
                    }
                    TimerOption(stringResource(R.string.sleep_timer_custom), false, more = true) { custom = true }
                    androidx.compose.material3.HorizontalDivider(color = SettingsAppearance.divider)
                    Row(Modifier.fillMaxWidth().clickable { setFade(!fade) }.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.opus_sleep_fade), Modifier.weight(1f), color = OpusForeground)
                        AppSwitch(checked = fade, onCheckedChange = setFade)
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerOption(label: String, checked: Boolean, more: Boolean = false, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = if (checked) ReadableAccent else OpusForeground,
            fontSize = 16.sp, fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium)
        if (checked || more) {
            Icon(painterResource(if (checked) R.drawable.podium_check else R.drawable.podium_chevron_right),
                null, Modifier.size(16.dp), tint = if (checked) ReadableAccent else Muted)
        }
    }
}

@Composable
private fun CountdownCard(sleepTimer: SleepTimer, idleMillis: Long) {
    val accent = OpusAccent
    val isRunning = sleepTimer.isRunning
    val isPaused = sleepTimer.isPaused
    val now by rememberSecondTick(if (isRunning) sleepTimer.triggerTime else null)

    val remainingMillis = when {
        isRunning -> (sleepTimer.triggerTime - now).coerceAtLeast(0L)
        isPaused -> sleepTimer.remainingMillisWhenPaused
        else -> idleMillis
    }
    val totalMillis = sleepTimer.totalDurationMillis.takeIf { it > 0L } ?: idleMillis
    val progress = if (totalMillis > 0L) (remainingMillis.toFloat() / totalMillis).coerceIn(0f, 1f) else 0f

    // rounded up, so a fresh 5 minute timer reads 05:00 and not 04:59
    val totalSeconds = (remainingMillis + 999L) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    val showHours = hours > 0L || totalMillis >= 3_600_000L

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(CardSurface)
            .padding(horizontal = 16.dp, vertical = 24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showHours) {
                ClockDigits(hours)
                ClockColon(pulsing = isRunning)
            }
            ClockDigits(minutes)
            ClockColon(pulsing = isRunning)
            ClockDigits(seconds)
        }
        Spacer(modifier = Modifier.height(18.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .drawBehind {
                    val radius = CornerRadius(size.height / 2f)
                    drawRoundRect(accent.copy(alpha = 0.12f), cornerRadius = radius)
                    drawRoundRect(accent, size = Size(size.width * progress, size.height), cornerRadius = radius)
                }
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(
                when {
                    sleepTimer.pauseWhenSongEnd -> R.string.sleep_timer_until_song_ends
                    isRunning -> R.string.sleep_timer_running
                    isPaused -> R.string.sleep_timer_paused
                    else -> R.string.sleep_timer_ready
                }
            ),
            color = Muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

// wakes right as the next whole second ticks over, so the clock never skips or repeats a digit
@Composable
private fun rememberSecondTick(triggerTime: Long?): State<Long> {
    val now = remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(triggerTime) {
        if (triggerTime == null) return@LaunchedEffect
        while (true) {
            val time = System.currentTimeMillis()
            now.longValue = time
            val left = triggerTime - time
            if (left <= 0L) break
            delay(left % 1000L + 1L)
        }
    }
    return now
}

@Composable
private fun ClockDigits(value: Long) {
    Text(
        text = "%02d".format(value),
        color = OpusForeground,
        fontSize = 38.sp,
        fontWeight = FontWeight.Light,
        style = TextStyle(fontFeatureSettings = "tnum"),
    )
}

// the pulse is read while drawing, so blinking never recomposes the clock
@Composable
private fun ClockColon(pulsing: Boolean) {
    if (pulsing) {
        val pulse = rememberInfiniteTransition(label = "sleepColon").animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(tween(500, easing = LinearEasing), RepeatMode.Reverse),
            label = "sleepColonAlpha",
        )
        ColonText(Modifier.graphicsLayer { alpha = pulse.value })
    } else {
        ColonText(Modifier.graphicsLayer { alpha = 0.4f })
    }
}

@Composable
private fun ColonText(modifier: Modifier) {
    Text(
        text = ":",
        color = OpusForeground,
        fontSize = 38.sp,
        fontWeight = FontWeight.Light,
        modifier = modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun TimerControls(sleepTimer: SleepTimer) {
    val isRunning = sleepTimer.isRunning
    val isPaused = sleepTimer.isPaused
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinePill(stringResource(R.string.sleep_timer_minus_minute)) {
            sleepTimer.adjust(-60)
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .height(56.dp)
                .clip(RoundedCornerShape(50))
                .background(OpusForeground)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = RemoteFocus,
                    onClick = {
                        when {
                            isRunning -> sleepTimer.pause()
                            isPaused -> sleepTimer.resume()
                        }
                    },
                )
                .padding(horizontal = 14.dp)
        ) {
            Text(
                text = stringResource(
                    when {
                        isRunning -> R.string.sleep_timer_pause
                        isPaused -> R.string.sleep_timer_resume
                        else -> R.string.sleep_timer_start
                    }
                ),
                color = OpusBackground,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        OutlinePill(stringResource(R.string.sleep_timer_plus_minute)) {
            sleepTimer.adjust(60)
        }
    }
}

@Composable
private fun OutlinePill(label: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .border(1.dp, opusColor(Color(0xFF555555), OpusDivider), RoundedCornerShape(50))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = RemoteFocus,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp)
    ) {
        Text(label, color = OpusForeground, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun CustomTimeCard(onSet: (Long) -> Unit) {
    var hours by rememberSaveable { mutableStateOf("") }
    var minutes by rememberSaveable { mutableStateOf("30") }
    var seconds by rememberSaveable { mutableStateOf("00") }

    val totalSeconds = (hours.toLongOrNull() ?: 0L) * 3600L +
        (minutes.toLongOrNull() ?: 0L) * 60L +
        (seconds.toLongOrNull() ?: 0L)
    fun update(requested: Long) {
        val value = requested.coerceIn(1L, 359999L)
        hours = (value / 3600).toString()
        minutes = (value / 60 % 60).toString().padStart(2, '0')
        // Keep second-level precision when changing by a minute.
        seconds = (value % 60).toString().padStart(2, '0')
    }

    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CardSurface)
        .padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("%02d:%02d:%02d".format(totalSeconds / 3600, totalSeconds / 60 % 60, totalSeconds % 60),
            color = OpusForeground, fontSize = 34.sp, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinePill("−") { update(totalSeconds - 60) }
            LineSlider(
                value = ((totalSeconds - 60) / 10740f).coerceIn(0f, 1f),
                onValueChange = { update((1 + (it * 179f).roundToInt()) * 60L) },
                modifier = Modifier.weight(1f), touchHeight = 48.dp, thumbVisible = true, activeColor = OpusAccent,
            )
            OutlinePill("+") { update(totalSeconds + 60) }
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.sleep_timer_custom_desc), color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TimeField(hours, { hours = it }, stringResource(R.string.sleep_timer_hours), max = 99, modifier = Modifier.weight(1f))
            FieldColon()
            TimeField(minutes, { minutes = it }, stringResource(R.string.sleep_timer_minutes), max = 59, modifier = Modifier.weight(1f))
            FieldColon()
            TimeField(seconds, { seconds = it }, stringResource(R.string.sleep_timer_seconds), max = 59, modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(14.dp))

        androidx.compose.material3.Button(
            onClick = { onSet(totalSeconds) }, enabled = totalSeconds > 0,
            modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp),
        ) {
            Icon(painterResource(R.drawable.podium_sleep), null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.opus_sleep_start), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun FieldColon() {
    Text(
        text = ":",
        color = Muted,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 16.dp),
    )
}

// two digits at most, and never past the unit's max, so 75 minutes turns into 59
@Composable
private fun TimeField(value: String, onValueChange: (String) -> Unit, label: String, max: Int, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(opusColor(Color(0xFF0F0F12), Color.White))
                .border(1.dp, opusColor(Color(0xFF2C2C30), OpusDivider), RoundedCornerShape(14.dp))
        ) {
            BasicTextField(
                value = value,
                onValueChange = { input ->
                    val digits = input.filter { it.isDigit() }.take(2)
                    val number = digits.toIntOrNull()
                    onValueChange(if (number != null && number > max) max.toString() else digits)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = TextStyle(color = OpusForeground, fontSize = 24.sp, textAlign = TextAlign.Center),
                cursorBrush = SolidColor(OpusForeground),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (value.isEmpty()) {
                Text(text = "00", color = Muted, fontSize = 24.sp, textAlign = TextAlign.Center)
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun SheetButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardSurface)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = RemoteFocus,
                onClick = onClick,
            )
            .padding(vertical = 14.dp)
    ) {
        Text(
            text = label,
            color = OpusForeground.copy(alpha = if (enabled) 1f else 0.35f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}
