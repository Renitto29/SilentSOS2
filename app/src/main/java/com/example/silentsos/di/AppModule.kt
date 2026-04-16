package com.example.silentsos.di

import com.example.silentsos.data.SettingsRepositoryImpl
import com.example.silentsos.data.location.LocationRepositoryImpl
import com.example.silentsos.domain.usecase.LocationRepository
import com.example.silentsos.domain.usecase.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(
        impl: SettingsRepositoryImpl
    ): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindLocationRepository(
        impl: LocationRepositoryImpl
    ): LocationRepository
}
