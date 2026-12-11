package com.example.agroclima.ui.auth

import com.example.agroclima.MainDispatcherRule
import com.example.agroclima.core.result.ApiErrorKind
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.core.result.FieldIssue
import com.example.agroclima.data.repository.AuthRepository
import com.example.agroclima.data.repository.UserRepository
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.domain.model.ProfileUpdate
import com.example.agroclima.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SplashViewModelTest {
    @get:Rule
    val dispatcherRule = MainDispatcherRule()

    @Test
    fun noTokenOpensWelcomeAfterMinimumDisplay() = runTest {
        val viewModel = SplashViewModel(
            FakeAuthRepository(hasToken = false),
            FakeUserRepository()
        )

        viewModel.start()
        advanceUntilIdle()

        assertEquals(SplashEvent.OpenWelcome(sessionExpired = false), viewModel.events.first())
    }

    @Test
    fun validTokenAndProfileOpensHome() = runTest {
        val viewModel = SplashViewModel(
            FakeAuthRepository(hasToken = true),
            FakeUserRepository(refreshResult = AppResult.Success(Unit))
        )

        viewModel.start()
        advanceUntilIdle()

        assertEquals(SplashEvent.OpenHome, viewModel.events.first())
    }

    @Test
    fun expiredSessionOpensWelcomeAndShowsSessionMessage() = runTest {
        val viewModel = SplashViewModel(
            FakeAuthRepository(hasToken = true),
            FakeUserRepository(
                refreshResult = AppResult.Failure(
                    AppError.Api(
                        kind = ApiErrorKind.SESSION_EXPIRED,
                        status = 401,
                        code = "SESSION_EXPIRED",
                        message = null,
                        details = emptyList<FieldIssue>()
                    )
                )
            )
        )

        viewModel.start()
        advanceUntilIdle()

        assertEquals(SplashEvent.OpenWelcome(sessionExpired = true), viewModel.events.first())
    }

    @Test
    fun networkFailureWithTokenOpensHome() = runTest {
        val viewModel = SplashViewModel(
            FakeAuthRepository(hasToken = true),
            FakeUserRepository(refreshResult = AppResult.Failure(AppError.Network))
        )

        viewModel.start()
        advanceUntilIdle()

        assertEquals(SplashEvent.OpenHome, viewModel.events.first())
    }

    private class FakeAuthRepository(
        private val hasToken: Boolean
    ) : AuthRepository {
        override suspend fun login(usernameEmail: String, password: String): AppResult<Unit> =
            AppResult.Success(Unit)

        override suspend fun logout() = Unit

        override suspend fun hasToken(): AppResult<Boolean> =
            AppResult.Success(hasToken)
    }

    private class FakeUserRepository(
        private val refreshResult: AppResult<Unit> = AppResult.Success(Unit)
    ) : UserRepository {
        private val profile = MutableStateFlow<UserProfile?>(null)

        override fun observeProfile(): Flow<UserProfile?> = profile

        override suspend fun hasCachedProfile(): Boolean = profile.value != null

        override suspend fun refreshProfile(): AppResult<Unit> = refreshResult

        override suspend fun updateProfile(update: ProfileUpdate): AppResult<UserProfile> =
            error("Not used")

        override suspend fun updatePassword(
            currentPassword: String,
            newPassword: String
        ): AppResult<Unit> = AppResult.Success(Unit)

        override suspend fun updateLocation(location: PickedLocation): AppResult<Unit> =
            AppResult.Success(Unit)
    }
}
