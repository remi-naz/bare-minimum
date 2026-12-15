package dev.ridill.bareminimum.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath

/** File name of the app's preferences. Create only one DataStore per file for the whole app. */
internal const val PREFERENCES_FILE_NAME = "bareminimum.preferences_pb"

/** Creates the preferences DataStore at the path the platform gives (see `createPreferencesDataStore`). */
internal fun preferencesDataStoreAt(producePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        produceFile = { producePath().toPath() },
    )
