package com.dreamedge.usewhatyouhave

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.dreamedge.usewhatyouhave.coreUtils.core.AppLocaleManager
import com.dreamedge.usewhatyouhave.data.di.dataModule
import com.dreamedge.usewhatyouhave.data.seed.SeedCatalogueUseCase
import com.dreamedge.usewhatyouhave.di.appModule
import com.dreamedge.usewhatyouhave.domain.di.domainModule
import com.dreamedge.usewhatyouhave.domain.usecase.GetThemeModeUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

/**
 * No analytics, no crash SDK, no remote config, no Firebase — there is nothing to
 * initialise here but Koin, the stored locale and the stored theme.
 */
class UwyhApp : Application() {

    private val getThemeMode: GetThemeModeUseCase by inject()
    private val appLocaleManager: AppLocaleManager by inject()
    private val seedCatalogue: SeedCatalogueUseCase by inject()
    private val appScope: CoroutineScope by inject()

    override fun onCreate() {
        super.onCreate()

        startKoin {
            androidContext(this@UwyhApp)
            modules(appModule, domainModule, dataModule)
        }

        appLocaleManager.applyStoredLocale()
        AppCompatDelegate.setDefaultNightMode(getThemeMode().nightMode)

        // Import the bundled catalogue off the main thread. It is a no-op after the
        // first run, and the splash animation covers the one time it is not.
        appScope.launch { seedCatalogue() }
    }
}
