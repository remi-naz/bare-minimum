package dev.ridill.bareminimum.di

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import dev.ridill.bareminimum.feature.entry.api.EntryEditorRoute
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.verify
import kotlin.test.Test

internal class KoinModulesVerifyTest {

    /**
     * Checks that the constructor parameters of every type in [sharedModule] and [platformModule] have a definition.
     * Context comes from the app; the entry editor's route comes from `parametersOf`. Koin cannot see `get()` calls inside a definition's lambda, so
     * prefer the constructor DSL (`singleOf(::RepositoryImpl)`, `viewModelOf(::TodayViewModel)`).
     */
    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun koinModulesVerify() {
        module { includes(sharedModule, platformModule) }.verify(
            extraTypes = listOf(Context::class, EntryEditorRoute::class, SavedStateHandle::class),
        )
    }
}
