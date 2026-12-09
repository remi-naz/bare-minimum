package dev.ridill.bareminimum.di

import android.content.Context
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.verify
import kotlin.test.Test

class AppModulesVerifyTest {

    /**
     * Checks that the constructor parameters of every type in [appModules] have a definition.
     * Context comes from the app. Koin cannot see `get()` calls inside a definition's lambda, so
     * prefer the constructor DSL (`singleOf(::RepositoryImpl)`, `viewModelOf(::TodayViewModel)`).
     */
    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun appModulesVerify() {
        module { includes(appModules) }.verify(
            extraTypes = listOf(Context::class),
        )
    }
}
