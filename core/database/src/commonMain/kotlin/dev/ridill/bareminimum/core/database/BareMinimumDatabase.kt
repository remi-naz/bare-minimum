package dev.ridill.bareminimum.core.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import dev.ridill.bareminimum.core.database.converter.DateTimeConverters
import dev.ridill.bareminimum.core.database.dao.TimeEntryDao
import dev.ridill.bareminimum.core.database.dao.WorkScheduleDao
import dev.ridill.bareminimum.core.database.entity.TimeEntryEntity
import dev.ridill.bareminimum.core.database.entity.WorkDayEntity
import dev.ridill.bareminimum.core.database.entity.WorkScheduleEntity
import kotlin.coroutines.CoroutineContext

@Database(
    entities = [
        TimeEntryEntity::class,
        WorkScheduleEntity::class,
        WorkDayEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@ConstructedBy(BareMinimumDatabaseConstructor::class)
@TypeConverters(DateTimeConverters::class)
abstract class BareMinimumDatabase : RoomDatabase() {
    abstract fun timeEntryDao(): TimeEntryDao
    abstract fun workScheduleDao(): WorkScheduleDao

    companion object {
        const val NAME = "bareminimum.db"
    }
}

// The Room compiler generates the actual implementations.
@Suppress("KotlinNoActualForExpect")
internal expect object BareMinimumDatabaseConstructor : RoomDatabaseConstructor<BareMinimumDatabase> {
    override fun initialize(): BareMinimumDatabase
}

/**
 * Finishes a platform builder (see `databaseBuilder` in androidMain and iosMain) with the bundled
 * SQLite driver, so both platforms run the same SQLite version.
 */
fun RoomDatabase.Builder<BareMinimumDatabase>.build(
    queryContext: CoroutineContext,
): BareMinimumDatabase = setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(queryContext)
    .build()
