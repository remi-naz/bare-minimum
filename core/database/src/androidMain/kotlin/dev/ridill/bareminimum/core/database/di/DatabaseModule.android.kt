package dev.ridill.bareminimum.core.database.di

import android.content.Context
import dev.ridill.bareminimum.core.database.databaseBuilder
import org.koin.core.module.Module
import org.koin.dsl.module

// Context comes from androidContext() in the app's startKoin.
actual val databasePlatformModule: Module = module {
    single { databaseBuilder(get<Context>()) }
}
