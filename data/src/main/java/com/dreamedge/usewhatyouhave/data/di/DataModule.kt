package com.dreamedge.usewhatyouhave.data.di

import com.dreamedge.usewhatyouhave.data.db.UwyhDatabase
import com.dreamedge.usewhatyouhave.data.export.ExportMyDataUseCase
import com.dreamedge.usewhatyouhave.data.export.MyDataExporter
import com.dreamedge.usewhatyouhave.data.prefs.UwyhPreferences
import com.dreamedge.usewhatyouhave.data.repository.ChallengeRepositoryImpl
import com.dreamedge.usewhatyouhave.data.repository.CreationRepositoryImpl
import com.dreamedge.usewhatyouhave.data.repository.FavoriteRepositoryImpl
import com.dreamedge.usewhatyouhave.data.repository.ImpactRepositoryImpl
import com.dreamedge.usewhatyouhave.data.repository.ItemRepositoryImpl
import com.dreamedge.usewhatyouhave.data.repository.PreferencesRepositoryImpl
import com.dreamedge.usewhatyouhave.data.repository.ProjectRepositoryImpl
import com.dreamedge.usewhatyouhave.data.repository.ScanRepositoryImpl
import com.dreamedge.usewhatyouhave.data.seed.CatalogueSeeder
import com.dreamedge.usewhatyouhave.data.seed.SeedCatalogueUseCase
import com.dreamedge.usewhatyouhave.domain.repository.ChallengeRepository
import com.dreamedge.usewhatyouhave.domain.repository.CreationRepository
import com.dreamedge.usewhatyouhave.domain.repository.FavoriteRepository
import com.dreamedge.usewhatyouhave.domain.repository.ImpactRepository
import com.dreamedge.usewhatyouhave.domain.repository.ItemRepository
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository
import com.dreamedge.usewhatyouhave.domain.repository.ProjectRepository
import com.dreamedge.usewhatyouhave.domain.repository.ScanRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val dataModule = module {
    /** Application-scoped scope for preference writes and hot flows. */
    single<CoroutineScope> { CoroutineScope(SupervisorJob() + Dispatchers.Default) }

    single { UwyhPreferences(androidContext()) }
    singleOf(::PreferencesRepositoryImpl) bind PreferencesRepository::class

    single { UwyhDatabase.build(androidContext()) }
    single { get<UwyhDatabase>().itemDao() }
    single { get<UwyhDatabase>().projectDao() }
    single { get<UwyhDatabase>().stepDao() }
    single { get<UwyhDatabase>().creationDao() }
    single { get<UwyhDatabase>().favoriteDao() }
    single { get<UwyhDatabase>().challengeDao() }
    single { get<UwyhDatabase>().achievementDao() }
    single { get<UwyhDatabase>().scanDao() }
    single { get<UwyhDatabase>().impactDao() }

    single { CatalogueSeeder(androidContext(), get(), get()) }
    single { SeedCatalogueUseCase(get()) }

    single { MyDataExporter(androidContext(), get(), get()) }
    single { ExportMyDataUseCase(androidContext(), get()) }

    single<ItemRepository> { ItemRepositoryImpl(get(), androidContext()) }
    singleOf(::ProjectRepositoryImpl) bind ProjectRepository::class
    singleOf(::FavoriteRepositoryImpl) bind FavoriteRepository::class
    singleOf(::CreationRepositoryImpl) bind CreationRepository::class
    singleOf(::ChallengeRepositoryImpl) bind ChallengeRepository::class
    singleOf(::ImpactRepositoryImpl) bind ImpactRepository::class
    single<ScanRepository> { ScanRepositoryImpl(get(), get(), androidContext()) }
}
