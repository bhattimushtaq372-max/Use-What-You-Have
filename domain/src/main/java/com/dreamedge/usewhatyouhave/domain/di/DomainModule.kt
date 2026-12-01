package com.dreamedge.usewhatyouhave.domain.di

import com.dreamedge.usewhatyouhave.domain.usecase.GetStoredLanguageUseCase
import com.dreamedge.usewhatyouhave.domain.usecase.GetThemeModeUseCase
import com.dreamedge.usewhatyouhave.domain.usecase.IsFirstSessionUseCase
import com.dreamedge.usewhatyouhave.domain.usecase.MarkFirstSessionCompletedUseCase
import com.dreamedge.usewhatyouhave.domain.usecase.ObserveThemeModeUseCase
import com.dreamedge.usewhatyouhave.domain.usecase.ResolveSplashDestinationUseCase
import com.dreamedge.usewhatyouhave.domain.usecase.SaveSelectedLanguageUseCase
import com.dreamedge.usewhatyouhave.domain.usecase.SetThemeModeUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val domainModule = module {
    factoryOf(::GetThemeModeUseCase)
    factoryOf(::ObserveThemeModeUseCase)
    factoryOf(::SetThemeModeUseCase)
    factoryOf(::GetStoredLanguageUseCase)
    factoryOf(::SaveSelectedLanguageUseCase)
    factoryOf(::IsFirstSessionUseCase)
    factoryOf(::MarkFirstSessionCompletedUseCase)
    factoryOf(::ResolveSplashDestinationUseCase)
}
