package dev.ridill.bareminimum.di

/** Called from Swift (`KoinIosKt.startDependencyInjection()`) before the first screen. */
fun startDependencyInjection() {
    initKoin()
}
