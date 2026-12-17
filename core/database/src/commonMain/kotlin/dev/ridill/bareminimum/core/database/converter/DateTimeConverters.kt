package dev.ridill.bareminimum.core.database.converter

import androidx.room.TypeConverter
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.format.char

/**
 * Stores local dates and times as fixed-width ISO text, so that text order matches time order
 * and SQL comparisons (`<`, `BETWEEN`, `MIN`, `ORDER BY`) on these columns stay correct.
 *
 * - [LocalDate]: `yyyy-MM-dd`
 * - [LocalTime]: `HH:mm:ss.SSSSSSSSS`
 * - [LocalDateTime]: `yyyy-MM-ddTHH:mm:ss.SSSSSSSSS`
 *
 * The time formats always write seconds and nine fraction digits. The default `toString()` drops
 * zero seconds and fractions, and those variable-width strings would not sort correctly.
 */
internal object DateTimeConverters {

    private val TimeFormat = LocalTime.Format {
        hour()
        char(':')
        minute()
        char(':')
        second()
        char('.')
        secondFraction(fixedLength = 9)
    }

    private val DateTimeFormat = LocalDateTime.Format {
        date(LocalDate.Formats.ISO)
        char('T')
        time(TimeFormat)
    }

    @TypeConverter
    fun fromLocalDate(date: LocalDate?): String? = date?.let(LocalDate.Formats.ISO::format)

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let(LocalDate.Formats.ISO::parse)

    @TypeConverter
    fun fromLocalTime(time: LocalTime?): String? = time?.let(TimeFormat::format)

    @TypeConverter
    fun toLocalTime(value: String?): LocalTime? = value?.let(TimeFormat::parse)

    @TypeConverter
    fun fromLocalDateTime(dateTime: LocalDateTime?): String? = dateTime?.let(DateTimeFormat::format)

    @TypeConverter
    fun toLocalDateTime(value: String?): LocalDateTime? = value?.let(DateTimeFormat::parse)
}
