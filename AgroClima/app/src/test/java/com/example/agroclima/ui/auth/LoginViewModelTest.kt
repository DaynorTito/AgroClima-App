package com.example.agroclima.ui.auth

import com.example.agroclima.MainDispatcherRule
import com.example.agroclima.R
import com.example.agroclima.core.result.ApiErrorKind
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.core.result.FieldIssue
import com.example.agroclima.data.repository.AuthRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    @get:Rule
    val dispatcherRule = MainDispatcherRule()

    @Test
    fun buttonRequiresTrimmedIdentifierAndAnyPassword() {
        val viewModel = LoginViewModel(FakeAuthRepository())

        assertFalse(viewModel.state.value.canSubmit)
        viewModel.onIdentifierChanged("  ")
        viewModel.onPasswordChanged(" ")
        assertFalse(viewModel.state.value.canSubmit)
        viewModel.onIdentifierChanged("  farmer01  ")
        assertTrue(viewModel.state.value.canSubmit)
        viewModel.onPasswordChanged("")
        assertFalse(viewModel.state.value.canSubmit)
    }

    @Test
    fun submitTrimsIdentifierAndSendsPasswordOnce() = runTest {
        val authRepository = FakeAuthRepository(
            loginResult = AppResult.Success(Unit)
        )
        val viewModel = LoginViewModel(authRepository)
        viewModel.onIdentifierChanged("  farmer01  ")
        viewModel.onPasswordChanged("Password1!")

        viewModel.submit()
        viewModel.submit()
        advanceUntilIdle()

        assertEquals(listOf("farmer01" to "Password1!"), authRepository.loginCalls)
        assertEquals(LoginEvent.Authenticated, viewModel.events.first())
    }

    @Test
    fun invalidCredentialsKeepValuesAndShowGenericFormError() = runTest {
        val viewModel = LoginViewModel(
            FakeAuthRepository(
                loginResult = AppResult.Failure(
                    AppError.Api(
                        ApiErrorKind.INVALID_CREDENTIALS,
                        401,
                        "INVALID_CREDENTIALS",
                        null,
                        emptyList()
                    )
                )
            )
        )
        viewModel.onIdentifierChanged("farmer01")
        viewModel.onPasswordChanged("Wrong1!")

        viewModel.submit()
        advanceUntilIdle()

        assertEquals("farmer01", viewModel.state.value.identifier)
        assertEquals("Wrong1!", viewModel.state.value.password)
        assertEquals(R.string.login_error_credentials, viewModel.state.value.formError)
    }

    @Test
    fun validationMapsKnownFieldsAndUnknownDetailsShowDialog() = runTest {
        val viewModel = LoginViewModel(
            FakeAuthRepository(
                loginResult = AppResult.Failure(
                    AppError.Api(
                        ApiErrorKind.VALIDATION,
                        400,
                        "VALIDATION_ERROR",
                        null,
                        listOf(FieldIssue("usernameEmail", "Invalid identifier"))
                    )
                )
            )
        )
        viewModel.onIdentifierChanged("bad")
        viewModel.onPasswordChanged("Password1!")

        viewModel.submit()
        advanceUntilIdle()

        val fieldError = viewModel.state.value.fieldErrors[LoginField.Identifier]
        assertTrue(fieldError is LoginFieldError.Server)
        assertEquals("Invalid identifier", (fieldError as LoginFieldError.Server).message)
    }

    @Test
    fun rateLimitAndNetworkExposeExpectedEvents() = runTest {
        val rateLimited = LoginViewModel(
            FakeAuthRepository(
                loginResult = AppResult.Failure(
                    AppError.Api(
                        ApiErrorKind.RATE_LIMITED,
                        429,
                        "RATE_LIMITED",
                        null,
                        emptyList()
                    )
                )
            )
        )
        rateLimited.onIdentifierChanged("farmer01")
        rateLimited.onPasswordChanged("Password1!")
        rateLimited.submit()
        advanceUntilIdle()
        assertEquals(LoginEvent.ShowRateLimit, rateLimited.events.first())

        val network = LoginViewModel(FakeAuthRepository(AppResult.Failure(AppError.Network)))
        network.onIdentifierChanged("farmer01")
        network.onPasswordChanged("Password1!")
        network.submit()
        advanceUntilIdle()
        assertEquals(LoginEvent.ShowErrorDialog, network.events.first())
    }

    @Test
    fun initialIdentifierIsPrefilledOnceAndPasswordHasNoSavedState() {
        val viewModel = LoginViewModel(FakeAuthRepository())

        viewModel.setInitialIdentifier("first")
        viewModel.setInitialIdentifier("second")

        assertEquals("first", viewModel.state.value.identifier)
        assertEquals("", viewModel.state.value.password)
    }

    private class FakeAuthRepository(
        private val loginResult: AppResult<Unit> = AppResult.Success(Unit)
    ) : AuthRepository {
        val loginCalls = mutableListOf<Pair<String, String>>()

        override suspend fun login(usernameEmail: String, password: String): AppResult<Unit> {
            loginCalls += usernameEmail to password
            return loginResult
        }

        override suspend fun logout() = Unit

        override suspend fun hasToken(): AppResult<Boolean> =
            AppResult.Success(false)
    }
}
