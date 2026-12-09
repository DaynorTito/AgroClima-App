package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.core.result.safeApiCall
import com.example.agroclima.data.local.db.dao.UserDao
import com.example.agroclima.data.mapper.toDomain
import com.example.agroclima.data.mapper.toEntity
import com.example.agroclima.data.remote.api.UserApi
import com.example.agroclima.data.remote.PatchBodyBuilder
import com.example.agroclima.data.remote.patchBody
import com.example.agroclima.data.remote.dto.UpdateLocationRequestDto
import com.example.agroclima.data.remote.dto.UpdatePasswordRequestDto
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.domain.model.FieldUpdate
import com.example.agroclima.domain.model.ProfileUpdate
import com.example.agroclima.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class UserRepositoryImpl(
    private val userApi: UserApi,
    private val userDao: UserDao,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis
) : UserRepository {
    override fun observeProfile(): Flow<UserProfile?> =
        userDao.observeProfile().map { it?.toDomain() }

    override suspend fun hasCachedProfile(): Boolean =
        userDao.getProfile() != null

    override suspend fun refreshProfile(): AppResult<Unit> =
        safeApiCall {
            val profile = userApi.getProfile().user
            userDao.upsert(profile.toEntity(currentTimeMillis()))
        }

    override suspend fun updateProfile(update: ProfileUpdate): AppResult<UserProfile> =
        safeApiCall {
            val changes = patchBody {
                update.firstName?.let { set("firstName", it) }
                update.lastName?.let { set("lastName", it) }
                apply(update.city, "city")
                apply(update.country, "country")
            }
            require(changes.isNotEmpty()) { "Profile updates must contain a changed field." }
            val now = currentTimeMillis()
            val profile = userApi.updateProfile(changes).user
            userDao.upsert(profile.toEntity(now))
            profile.toEntity(now).toDomain()
        }

    override suspend fun updatePassword(
        currentPassword: String,
        newPassword: String
    ): AppResult<Unit> =
        safeApiCall {
            userApi.updatePassword(
                UpdatePasswordRequestDto(
                    currentPassword = currentPassword,
                    newPassword = newPassword
                )
            )
            Unit
        }

    override suspend fun updateLocation(location: PickedLocation): AppResult<Unit> =
        safeApiCall {
            val response = userApi.updateLocation(
                UpdateLocationRequestDto(
                    locationLatitude = location.latitude,
                    locationLongitude = location.longitude,
                    city = location.city,
                    country = location.country
                )
            ).user
            val cached = requireNotNull(userDao.getProfile()) {
                "A cached profile is required to update the profile location."
            }
            userDao.upsert(
                cached.copy(
                    locationLatitude = response.locationLatitude,
                    locationLongitude = response.locationLongitude,
                    city = response.city,
                    country = response.country,
                    fetchedAt = currentTimeMillis()
                )
            )
        }

    private fun PatchBodyBuilder.apply(update: FieldUpdate<String>, field: String) {
        when (update) {
            FieldUpdate.Unchanged -> Unit
            FieldUpdate.Clear -> setNull(field)
            is FieldUpdate.Set -> set(field, update.value)
        }
    }
}
