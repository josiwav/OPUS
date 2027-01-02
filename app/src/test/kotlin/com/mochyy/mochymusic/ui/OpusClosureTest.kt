package com.mochyy.mochymusic.ui

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.constants.ThumbnailCornerRadius
import com.mochyy.mochymusic.playback.showNextPlaceholder
import com.mochyy.mochymusic.ui.component.RouteBubble
import com.mochyy.mochymusic.ui.screens.search.TopResultCardRadius
import com.mochyy.mochymusic.ui.screens.setup.Step
import com.mochyy.mochymusic.ui.screens.setup.afterProfileOrImport
import org.junit.Assert.*
import org.junit.Test

class OpusClosureTest {
    @Test fun systemNextPlaceholderTracksEndAndRefill() {
        for (api in listOf(33, 35, 36)) {
            assertEquals(listOf(false, true, false), listOf(true, false, true).map {
                showNextPlaceholder(api, hasCurrent = true, hasNext = it)
            })
            assertFalse(showNextPlaceholder(api, hasCurrent = false, hasNext = false))
        }
        assertFalse(showNextPlaceholder(32, hasCurrent = true, hasNext = false))
    }

    @Test fun onlyNewProfilesAskToImport() {
        assertEquals(Step.ImportAsk, Step.CreateProfile.afterProfileOrImport(false))
        for (step in listOf(Step.ImportAsk, Step.Providers, Step.WhatToSync, Step.SyncOptions)) {
            assertEquals(Step.ArtistIntro, step.afterProfileOrImport(false))
        }
        val csvProfile = Step.WelcomeBack.afterProfileOrImport(false)
        assertEquals(Step.Profile, csvProfile)
        assertEquals(Step.ArtistIntro, csvProfile.afterProfileOrImport(false))
        assertEquals(Step.BlurWarning, csvProfile.afterProfileOrImport(true))
    }

    @Test fun pointerMatchesTheOuterClipAtReducedLensResolution() {
        for (scale in listOf(1f, 0.33f, 0.25f)) {
            val (height, halfTip, radius, center) = RouteBubble.geometry(Size(618f, 114f) * scale, Density(3f * scale))
            assertEquals(18f, height / scale, .001f)
            assertEquals(21f, halfTip / scale, .001f)
            assertEquals(48f, radius / scale, .001f)
            assertEquals(309f, center / scale, .001f)
        }
    }

    @Test fun featuredRadiusIgnoresArtworkPreferences() {
        val saved = ThumbnailCornerRadius
        try {
            for (radius in listOf(0, 8, 20, 48)) {
                ThumbnailCornerRadius = radius.dp
                assertEquals(17.dp, TopResultCardRadius)
                assertEquals(radius.dp, ThumbnailCornerRadius)
            }
        } finally {
            ThumbnailCornerRadius = saved
        }
    }
}
