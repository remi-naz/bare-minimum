package dev.ridill.bareminimum

import android.app.Application
import dev.ridill.bareminimum.di.initKoin
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger

class BareMinimumApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidLogger()
            androidContext(this@BareMinimumApplication)
        }
    }
}
