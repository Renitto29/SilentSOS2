package com.example.silentsos.domain.usecase

import com.example.silentsos.domain.model.LocationData
import kotlinx.coroutines.flow.Flow

interface LocationRepository {
    suspend fun getLastKnownLocation(): LocationData?
    fun observeLocation(): Flow<LocationData>
}