package dev.ridill.bareminimum.di

import dev.ridill.bareminimum.core.common.DispatcherProvider
import dev.ridill.bareminimum.core.common.di.commonModule
import dev.ridill.bareminimum.core.common.time.TimeProvider
import org.koin.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertNotNull

internal class CommonModuleTest {

    @Test
    fun commonModuleResolves() {
        val koin = koinApplication { modules(commonModule) }.koin

        assertNotNull(koin.getOrNull<TimeProvider>())
        assertNotNull(koin.getOrNull<DispatcherProvider>())
    }
}
