package com.mochyy.mochymusic.ui.component

import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mochyy.mochymusic.constants.BlurStrengthPxKey
import com.mochyy.mochymusic.constants.DisableBlurKey

internal val MiniLensKey = stringPreferencesKey("miniPlayerLens")
internal val PreviousLensKey = stringPreferencesKey("previousMiniPlayerLens")
internal val LiquidEdgeKey = booleanPreferencesKey("liquidTopFade")

internal fun MutablePreferences.selectLens(requested: MiniLens) {
    val before = MiniLens.read(this[MiniLensKey].orEmpty())
    val next = if (this[DisableBlurKey] == true) MiniLens.Frost else requested
    if (before != next) {
        this[PreviousLensKey] = before.name
        this[MiniLensKey] = next.name
        // Changing quality keeps a manual choice. Switching Glass back on starts progressive.
        if (before == MiniLens.Frost) this[LiquidEdgeKey] = true
    }
    if (next == MiniLens.Frost) this[LiquidEdgeKey] = false
}

internal object BlurMigration : DataMigration<Preferences> {
    override suspend fun shouldMigrate(currentData: Preferences): Boolean {
        val glass = MiniLens.read(currentData[MiniLensKey].orEmpty()) != MiniLens.Frost
        return currentData.contains(BlurStrengthPxKey) ||
            (currentData[DisableBlurKey] == true && glass) ||
            (!glass && currentData[LiquidEdgeKey] == true)
    }

    override suspend fun migrate(currentData: Preferences): Preferences =
        currentData.toMutablePreferences().apply {
            remove(BlurStrengthPxKey)
            selectLens(MiniLens.read(this[MiniLensKey].orEmpty()))
        }.toPreferences()

    override suspend fun cleanUp() = Unit
}

// The setup wizard, module looks and backup imports can also write the master switch.
// Repair dependent values in the same transaction, before any observer can see them.
internal class BlurSettingsStore(private val source: DataStore<Preferences>) : DataStore<Preferences> by source {
    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
        source.updateData { original ->
            val next = transform(original)
            if (BlurMigration.shouldMigrate(next)) BlurMigration.migrate(next) else next
        }
}
