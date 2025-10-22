package com.example.autoclicker.di

import com.example.autoclicker.data.AutoClickRepositoryImpl
import com.example.autoclicker.domain.AutoClickUseCase
import com.example.autoclicker.presentation.AutoClickViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module


val appModule = module {

    single<AutoClickUseCase> { AutoClickRepositoryImpl(androidContext()) }
    viewModel { AutoClickViewModel(get()) }
}
