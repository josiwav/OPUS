package com.mochyy.mochymusic.ui.utils

import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role

// Consume a hold so releasing it cannot perform the regular Back action.
internal fun Modifier.collectionBackClick(onClick: () -> Unit): Modifier =
    combinedClickable(
        role = Role.Button,
        onClick = onClick,
        onLongClick = {},
        hapticFeedbackEnabled = false,
    )
