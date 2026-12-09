package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.domain.model.UserProfile
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.domain.model.ProfileUpdate
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    fun observeProfile(): Flow<UserProfile?>
    suspend fun hasCachedProfile(): Boolean
    suspend fun refreshProfile(): AppResult<Unit>
    suspend fun updateProfile(update: ProfileUpdate): AppResult<UserProfile>
    suspend fun updatePassword(currentPassword: String, newPassword: String): AppResult<Unit>
    suspend fun updateLocation(location: PickedLocation): AppResult<Unit>
}
