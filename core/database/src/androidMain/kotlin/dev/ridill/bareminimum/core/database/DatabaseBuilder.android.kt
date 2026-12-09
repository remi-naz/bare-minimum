package dev.ridill.bareminimum.core.database

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase

fun databaseBuilder(context: Context): RoomDatabase.Builder<BareMinimumDatabase> {
    val appContext = context.applicationContext
    return Room.databaseBuilder<BareMinimumDatabase>(
        context = appContext,
        name = appContext.getDatabasePath(BareMinimumDatabase.NAME).absolutePath,
    )
}
