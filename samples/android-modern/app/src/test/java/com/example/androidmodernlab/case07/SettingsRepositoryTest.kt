package com.example.androidmodernlab.case07

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SettingsRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun themeDefaultsToSystemAndPersistsUpdates() = runTest {
        val file = File(temporaryFolder.root, "settings.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { file }
        )
        val repository = SettingsRepository(dataStore)

        assertEquals("system", repository.theme.first())
        repository.setTheme("dark")
        assertEquals("dark", repository.theme.first())
    }
}
