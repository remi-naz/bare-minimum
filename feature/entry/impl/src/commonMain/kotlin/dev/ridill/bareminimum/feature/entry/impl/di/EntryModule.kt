package dev.ridill.bareminimum.feature.entry.impl.di

import dev.ridill.bareminimum.feature.entry.impl.editor.EntryEditorViewModel
import dev.ridill.bareminimum.feature.entry.impl.undo.EntryDeletions
import dev.ridill.bareminimum.feature.entry.impl.undo.EntryUndoViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * The entry editor's ViewModels and the deletions it reports for Undo. Included in
 * `sharedModule`. [EntryEditorViewModel] takes its `EntryEditorRoute` from `parametersOf`.
 */
public val entryModule: Module = module {
    singleOf(::EntryDeletions)
    viewModelOf(::EntryEditorViewModel)
    viewModelOf(::EntryUndoViewModel)
}
