package com.dreamedge.usewhatyouhave.di

import com.dreamedge.usewhatyouhave.coreUtils.core.AppLocaleManager
import com.dreamedge.usewhatyouhave.presentation.screens.combine.CombineViewModel
import com.dreamedge.usewhatyouhave.presentation.screens.challenges.ChallengesViewModel
import com.dreamedge.usewhatyouhave.presentation.screens.combine.SelectionRepository
import com.dreamedge.usewhatyouhave.presentation.screens.discover.DiscoverViewModel
import com.dreamedge.usewhatyouhave.presentation.screens.home.HomeViewModel
import com.dreamedge.usewhatyouhave.presentation.screens.impact.ImpactViewModel
import com.dreamedge.usewhatyouhave.presentation.screens.library.LibraryViewModel
import com.dreamedge.usewhatyouhave.presentation.screens.modes.ModesViewModel
import com.dreamedge.usewhatyouhave.presentation.screens.profile.ProfileViewModel
import com.dreamedge.usewhatyouhave.presentation.screens.scan.ScanViewModel
import com.dreamedge.usewhatyouhave.presentation.screens.stuff.AddItemViewModel
import com.dreamedge.usewhatyouhave.presentation.screens.project.ProjectViewModel
import com.dreamedge.usewhatyouhave.presentation.screens.stuff.MyStuffViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    singleOf(::AppLocaleManager)

    // Application-scoped: the Combine selection has to survive navigating away and back.
    // Explicit rather than `singleOf`: the constructor's second parameter has a Kotlin
    // default, and Koin's reflective builder tries to resolve every parameter rather than
    // honouring defaults — it would look for a CoroutineScope nothing registers.
    single { SelectionRepository(get()) }

    viewModelOf(::HomeViewModel)
    viewModelOf(::MyStuffViewModel)
    viewModelOf(::CombineViewModel)
    viewModelOf(::DiscoverViewModel)
    viewModelOf(::ProjectViewModel)
    viewModelOf(::LibraryViewModel)
    viewModelOf(::ChallengesViewModel)
    viewModelOf(::ImpactViewModel)
    // Needs a Context to schedule/cancel the daily-idea work.
    viewModel {
        ProfileViewModel(androidContext(), get(), get(), get(), get(), get(), get(), get(), get())
    }
    viewModelOf(::ModesViewModel)
    viewModelOf(::AddItemViewModel)
    viewModelOf(::ScanViewModel)
}
