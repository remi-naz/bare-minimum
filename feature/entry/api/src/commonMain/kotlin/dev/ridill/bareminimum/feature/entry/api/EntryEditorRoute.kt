package dev.ridill.bareminimum.feature.entry.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

/**
 * The entry editor (spec "Entry editor"), opened on top of any tab. With an [entryId] it edits
 * that entry; without one it adds an entry by hand on [date] (ISO `yyyy-MM-dd`), or today when
 * [date] is null.
 */
@Serializable
public data class EntryEditorRoute(
    val entryId: Long? = null,
    val date: String? = null,
) : NavKey

/**
 * Registers every entry editor route key for saving the back stack. iOS has no reflection, so the
 * app's navigation state needs each key's serializer listed.
 */
public fun PolymorphicModuleBuilder<NavKey>.entryNavKeys() {
    subclass(EntryEditorRoute::class, EntryEditorRoute.serializer())
}
