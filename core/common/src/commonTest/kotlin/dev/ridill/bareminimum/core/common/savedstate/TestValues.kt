package dev.ridill.bareminimum.core.common.savedstate

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
internal enum class Period { WEEK, MONTH }

@Serializable
internal data class Selection(val day: LocalDate?, val period: Period)

internal const val PERIOD = "PERIOD"
internal const val SELECTED_DAY = "SELECTED_DAY"
internal const val SELECTION = "SELECTION"
