package com.example.agroclima.di

import android.content.Context
import android.util.Log
import androidx.work.WorkManager
import com.example.agroclima.BuildConfig
import com.example.agroclima.core.dispatch.AppDispatchers
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.dataStore
import com.example.agroclima.data.local.AgroClimaDatabase
import com.example.agroclima.data.local.db.RoomDataCleaner
import com.example.agroclima.data.work.PhotoDataCleaner
import com.example.agroclima.data.work.PhotoUploadScheduler
import com.example.agroclima.data.local.preferences.PreferencesDataCleaner
import com.example.agroclima.data.repository.AlertPreferencesRepository
import com.example.agroclima.data.repository.AlertPreferencesRepositoryImpl
import com.example.agroclima.data.repository.ThemePreferencesRepository
import com.example.agroclima.data.local.session.DataStoreSessionStore
import com.example.agroclima.data.location.DeviceLocationProvider
import com.example.agroclima.data.location.GeocoderPlaceSearchRepository
import com.example.agroclima.data.location.LocationManagerProvider
import com.example.agroclima.data.location.PlaceSearchRepository
import com.example.agroclima.data.remote.ApiClientFactory
import com.example.agroclima.data.remote.JsonProvider
import com.example.agroclima.data.remote.api.AuthApi
import com.example.agroclima.data.remote.api.CropApi
import com.example.agroclima.data.remote.api.UserApi
import com.example.agroclima.data.remote.api.PhotoApi
import com.example.agroclima.data.remote.api.SpeciesApi
import com.example.agroclima.data.remote.api.PlantApi
import com.example.agroclima.data.remote.api.ForecastApi
import com.example.agroclima.data.remote.api.AlertApi
import com.example.agroclima.data.repository.AuthRepository
import com.example.agroclima.data.repository.AuthRepositoryImpl
import com.example.agroclima.data.repository.CropRepository
import com.example.agroclima.data.repository.CropRepositoryImpl
import com.example.agroclima.data.repository.RegistrationRepository
import com.example.agroclima.data.repository.RegistrationRepositoryImpl
import com.example.agroclima.data.repository.UserRepository
import com.example.agroclima.data.repository.UserRepositoryImpl
import com.example.agroclima.data.repository.PhotoRepository
import com.example.agroclima.data.repository.PhotoRepositoryImpl
import com.example.agroclima.data.repository.SpeciesRepository
import com.example.agroclima.data.repository.SpeciesRepositoryImpl
import com.example.agroclima.data.repository.PlantManagementRepository
import com.example.agroclima.data.repository.PlantManagementRepositoryImpl
import com.example.agroclima.data.repository.ForecastRepository
import com.example.agroclima.data.repository.ForecastRepositoryImpl
import com.example.agroclima.data.repository.AlertRepository
import com.example.agroclima.data.repository.AlertRepositoryImpl
import com.example.agroclima.data.work.PreferenceSyncScheduler
import com.example.agroclima.data.session.SessionEvents
import com.example.agroclima.data.session.SessionHooks
import com.example.agroclima.data.session.SessionManager
import com.example.agroclima.data.session.PostLoginHook
import okhttp3.OkHttpClient
import retrofit2.Retrofit

class AppContainer(
    context: Context,
    val dispatchers: AppDispatchers = AppDispatchers()
) {
    private val appContext = context.applicationContext
    val sessionStore = DataStoreSessionStore(appContext)
    val sessionManager = SessionManager(sessionStore)
    val sessionEvents: SessionEvents = sessionManager
    val sessionHooks = SessionHooks()
    val json = JsonProvider.json
    val workManager: WorkManager by lazy { WorkManager.getInstance(appContext) }
    val photoUploadScheduler by lazy { PhotoUploadScheduler(workManager) }
    val preferenceSyncScheduler by lazy { PreferenceSyncScheduler(workManager) }
    val themePreferencesRepository by lazy { ThemePreferencesRepository(appContext.dataStore) }

    val okHttpClient: OkHttpClient by lazy {
        ApiClientFactory.createOkHttpClient(sessionManager, BuildConfig.DEBUG)
    }
    val retrofit: Retrofit by lazy {
        ApiClientFactory.createRetrofit(BuildConfig.API_BASE_URL, okHttpClient)
    }
    val authApi: AuthApi by lazy {
        retrofit.create(AuthApi::class.java)
    }
    val userApi: UserApi by lazy {
        retrofit.create(UserApi::class.java)
    }
    val cropApi: CropApi by lazy {
        retrofit.create(CropApi::class.java)
    }
    val photoApi: PhotoApi by lazy {
        retrofit.create(PhotoApi::class.java)
    }
    val speciesApi: SpeciesApi by lazy {
        retrofit.create(SpeciesApi::class.java)
    }
    val plantApi: PlantApi by lazy {
        retrofit.create(PlantApi::class.java)
    }
    val forecastApi: ForecastApi by lazy {
        retrofit.create(ForecastApi::class.java)
    }
    val alertApi: AlertApi by lazy {
        retrofit.create(AlertApi::class.java)
    }
    val database: AgroClimaDatabase by lazy {
        AgroClimaDatabase.getInstance(appContext)
    }
    val userRepository: UserRepository by lazy {
        UserRepositoryImpl(userApi, database.userDao())
    }
    val cropRepository: CropRepository by lazy {
        CropRepositoryImpl(
            cropApi,
            database.cropCacheDao(),
            database.cropDraftDao(),
            database.plantDao(),
            plantCacheDao = database.plantCacheDao()
        )
    }
    val plantManagementRepository: PlantManagementRepository by lazy {
        PlantManagementRepositoryImpl(
            plantApi,
            database.plantCacheDao(),
            database
        )
    }
    val forecastRepository: ForecastRepository by lazy {
        ForecastRepositoryImpl(forecastApi, database.forecastCacheDao())
    }
    val alertRepository: AlertRepository by lazy {
        AlertRepositoryImpl(
            alertApi,
            cropRepository,
            database.alertCacheDao(),
            database.seenAlertDao()
        )
    }
    val photoRepository: PhotoRepository by lazy {
        PhotoRepositoryImpl(
            photoApi,
            database.pendingUploadDao(),
            photoUploadScheduler::enqueue
        )
    }
    val speciesRepository: SpeciesRepository by lazy {
        SpeciesRepositoryImpl(speciesApi, database.plantCareDao())
    }
    val alertPreferencesRepository: AlertPreferencesRepository by lazy {
        AlertPreferencesRepositoryImpl(appContext.dataStore, userApi)
    }
    val registrationRepository: RegistrationRepository by lazy {
        RegistrationRepositoryImpl(userApi)
    }
    val placeSearchRepository: PlaceSearchRepository by lazy {
        GeocoderPlaceSearchRepository(appContext)
    }
    val deviceLocationProvider: DeviceLocationProvider by lazy {
        LocationManagerProvider(appContext)
    }
    val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(authApi, sessionManager, sessionHooks)
    }

    init {
        sessionHooks.postLogin += PostLoginHook {
            when (userRepository.refreshProfile()) {
                is AppResult.Success -> Unit
                is AppResult.Failure ->
                    Log.e(TAG, "The profile could not be refreshed after login.")
            }
        }
        sessionHooks.localDataCleaners += PhotoDataCleaner(
            appContext,
            database.pendingUploadDao(),
            workManager
        )
        sessionHooks.localDataCleaners += RoomDataCleaner(database)
        sessionHooks.localDataCleaners += PreferencesDataCleaner(
            appContext.dataStore,
            workManager
        )
    }

    private companion object {
        const val TAG = "AgroClimaSession"
    }
}
