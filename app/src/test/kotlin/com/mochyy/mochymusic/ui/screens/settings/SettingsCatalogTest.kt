package com.mochyy.mochymusic.ui.screens.settings

import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsCatalogTest {
    @Test fun searchResultsUseLocalizableTitlesAndCategories() {
        val names = setOf(
            "AutoEQ", "Dolby Atmos", "Apple Music", "Monochrome", "YouTube Music",
            "Discord", "Last.fm", "Libre.fm", "ListenBrainz",
        )
        for (entry in SettingsIndex) {
            assertTrue(
                "Untranslated settings title: ${entry.title}",
                entry.titleRes != null || entry.title in LocalizedSettingsTitles || entry.title in names,
            )
            assertTrue(
                "Untranslated settings category: ${entry.page}",
                entry.pageRes != null || entry.page in LocalizedSettingsPages,
            )
        }
    }
}
