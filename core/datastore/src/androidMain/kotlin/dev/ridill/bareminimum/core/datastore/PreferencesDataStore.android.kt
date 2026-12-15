package dev.ridill.bareminimum.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

internal fun createPreferencesDataStore(context: Context): DataStore<Preferences> =
    preferencesDataStoreAt {
        context.applicationContext.filesDir.resolve(PREFERENCES_FILE_NAME).absolutePath
    }
