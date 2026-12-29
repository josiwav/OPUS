package com.mochyy.mochymusic.ui

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.mochyy.mochymusic.constants.*
import com.mochyy.mochymusic.ui.component.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class BlurSettingsTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun legacyCombinations() = runBlocking {
        for (mode in MiniLens.entries) for (disabled in listOf(true, false)) for (edge in listOf(true, false)) {
            val old = mutablePreferencesOf(
                MiniLensKey to mode.name, DisableBlurKey to disabled, LiquidEdgeKey to edge,
                BlurStrengthPxKey to 38f, ElementBlurKey to false,
            )
            val migrated = BlurMigration.migrate(old)
            assertFalse(BlurMigration.shouldMigrate(migrated))
            assertEquals(if (disabled) "Frost" else mode.name, migrated[MiniLensKey])
            assertEquals(!disabled && mode != MiniLens.Frost && edge, migrated[LiquidEdgeKey])
            assertFalse(migrated.contains(BlurStrengthPxKey))
            assertEquals(false, migrated[ElementBlurKey])
        }
    }

    @Test fun switchesSurviveReopeningTheFile() = runBlocking {
        val path = File(folder.root, "settings.preferences_pb")
        suspend fun session(block: suspend (BlurSettingsStore) -> Unit) {
            val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            val raw = PreferenceDataStoreFactory.create(migrations = listOf(BlurMigration), scope = scope) { path }
            try { block(BlurSettingsStore(raw)) } finally { scope.coroutineContext.job.cancelAndJoin() }
        }
        session { store ->
            assertEquals(true, store.edit { it.selectLens(MiniLens.Deep) }[LiquidEdgeKey])
            store.edit { it[LiquidEdgeKey] = false }
            assertEquals(false, store.edit { it.selectLens(MiniLens.Soft) }[LiquidEdgeKey])
        }
        session { store ->
            assertEquals(false, store.data.first()[LiquidEdgeKey])
            assertEquals(false, store.edit { it.selectLens(MiniLens.Frost) }[LiquidEdgeKey])
            assertEquals(true, store.edit { it.selectLens(MiniLens.Soft) }[LiquidEdgeKey])
            store.edit { it[DisableBlurKey] = true }
        }
        session { store ->
            val enabled = store.edit { it[DisableBlurKey] = false }
            assertEquals("Frost", enabled[MiniLensKey])
            assertEquals("Soft", enabled[PreviousLensKey])
            assertEquals(false, enabled[LiquidEdgeKey])
            assertEquals(true, store.edit { it.selectLens(MiniLens.Deep) }[LiquidEdgeKey])
        }
    }
}
