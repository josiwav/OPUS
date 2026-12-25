package com.mochyy.mochymusic.ui.screens.settings.integrations

import com.mochyy.mochymusic.ui.theme.opusColor
import androidx.compose.material3.Icon
import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground
import com.mochyy.mochymusic.ui.theme.OpusForeground
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val IconShape = RoundedCornerShape(8.dp)

/** grey line under a settings page's big title, as in the integrations and discord mocks */
@Composable
internal fun IntegrationPageSubtitle(text: String) {
    Text(
        text = text,
        color = opusColor(Color.White.copy(alpha = 0.5f), OpusSecondaryForeground),
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 2.dp, bottom = 18.dp),
    )
}

/** one service on the integrations page: its app icon, its name and one short line about it */
@Composable
internal fun IntegrationRow(
    name: String,
    description: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    // the colour behind the icon, for a round logo that should still read as a square tile
    iconBackground: Color = Color.Transparent,
    // room around a plain glyph, so it sits inside its tile instead of filling it like a logo does
    iconPadding: Dp = 0.dp,
    featured: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (featured) 100.dp else 70.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(if (featured) 46.dp else 35.dp)
                .clip(if (featured) RoundedCornerShape(12.dp) else IconShape)
                .background(iconBackground)
                .padding(iconPadding),
        )
        Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) {
            Text(
                text = name,
                color = OpusForeground,
                fontSize = if (featured) 19.sp else 15.sp,
                lineHeight = if (featured) 23.sp else 19.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = description,
                color = opusColor(Color.White.copy(alpha = 0.55f), OpusSecondaryForeground),
                fontSize = 12.sp,
                lineHeight = 15.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            painter = painterResource(com.mochyy.mochymusic.R.drawable.podium_chevron_right),
            contentDescription = null,
            tint = OpusSecondaryForeground,
            modifier = Modifier.size(14.dp),
        )
    }
}
