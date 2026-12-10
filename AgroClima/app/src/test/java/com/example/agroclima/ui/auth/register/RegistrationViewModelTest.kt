package com.example.agroclima.ui.auth.register

import com.example.agroclima.MainDispatcherRule
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.core.result.ApiErrorKind
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.FieldIssue
import com.example.agroclima.data.repository.RegistrationRepository
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.domain.model.RegistrationData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RegistrationViewModelTest {
    @get:Rule
    val dispatcherRule = MainDispatcherRule()

    @Test
    fun continueDisabledUntilWholeFormIsValid() {
        val viewModel = RegistrationViewModel(FakeRegistrationRepository())

        assertFalse(viewModel.state.value.canContinue)
        viewModel.onFieldChanged(RegistrationField.FirstName, "Ana")
        viewModel.onFieldChanged(RegistrationField.LastName, "Farmer")
        viewModel.onFieldChanged(RegistrationField.Identifier, "farmer01")
        viewModel.onFieldChanged(RegistrationField.Password, "Abcdef1!")
        viewModel.onFieldChanged(RegistrationField.Confirmation, "Abcdef1!")

        assertTrue(viewModel.state.value.canContinue)
        assertTrue(viewModel.state.value.alerts)
    }

    @Test
    fun fieldBlurShowsValidationErrorAndEditingClearsIt() {
        val viewModel = RegistrationViewModel(FakeRegistrationRepository())

        viewModel.onFieldBlur(RegistrationField.FirstName)
        assertTrue(
            viewModel.state.value.fieldErrors[RegistrationField.FirstName]
                is RegistrationFieldError.Resource
        )

        viewModel.onFieldChanged(RegistrationField.FirstName, "Ana")
        assertFalse(
            viewModel.state.value.fieldErrors.containsKey(RegistrationField.FirstName)
        )
    }

    @Test
    fun continueToLocationEmitsOneOpenLocationEvent() = runTest {
        val viewModel = RegistrationViewModel(FakeRegistrationRepository())
        fillValidForm(viewModel)

        viewModel.continueToLocation()
        advanceUntilIdle()

        assertEquals(RegistrationEvent.OpenLocation, viewModel.events.first())
        assertTrue(viewModel.state.value.isOpeningLocation)
    }

    @Test
    fun successfulConfirmClearsPasswordsAndKeepsCompletedIdentifier() = runTest {
        val viewModel = RegistrationViewModel(
            FakeRegistrationRepository(AppResult.Success("farmer01"))
        )
        fillValidForm(viewModel)

        val result = viewModel.confirm(
            PickedLocation(-17.39, -66.16, null, null)
        )
        advanceUntilIdle()

        assertEquals(
            com.example.agroclima.domain.location.LocationConfirmResult.Done,
            result
        )
        assertEquals("", viewModel.state.value.password)
        assertEquals("", viewModel.state.value.confirmation)
        assertEquals("farmer01", viewModel.state.value.completedIdentifier)
    }

    @Test
    fun conflictFailureMarksIdentifierAndKeepsForm() = runTest {
        val viewModel = RegistrationViewModel(
            FakeRegistrationRepository(
                AppResult.Failure(
                    AppError.Api(
                        ApiErrorKind.CONFLICT,
                        409,
                        "ALREADY_EXISTS",
                        null,
                        emptyList()
                    )
                )
            )
        )
        fillValidForm(viewModel)

        val result = viewModel.confirm(
            PickedLocation(-17.39, -66.16, null, null)
        )
        advanceUntilIdle()

        assertEquals(
            com.example.agroclima.domain.location.LocationConfirmResult.Failed(
                AppError.Api(
                    ApiErrorKind.CONFLICT,
                    409,
                    "ALREADY_EXISTS",
                    null,
                    emptyList()
                )
            ),
            result
        )
        assertEquals("farmer01", viewModel.state.value.identifier)
        assertEquals("Abcdef1!", viewModel.state.value.password)
        assertTrue(
            viewModel.state.value.fieldErrors.containsKey(
                RegistrationField.Identifier
            )
        )
        assertFalse(viewModel.state.value.isSubmitting)
    }

    @Test
    fun validationFailureMapsPasswordAndIdentifierFields() = runTest {
        val viewModel = RegistrationViewModel(
            FakeRegistrationRepository(
                AppResult.Failure(
                    AppError.Api(
                        ApiErrorKind.VALIDATION,
                        400,
                        "VALIDATION_ERROR",
                        null,
                        listOf(
                            FieldIssue("password", "Password is invalid"),
                            FieldIssue("usernameEmail", "Identifier is invalid")
                        )
                    )
                )
            )
        )
        fillValidForm(viewModel)

        viewModel.confirm(
            PickedLocation(-17.39, -66.16, null, null)
        )
        advanceUntilIdle()

        assertTrue(
            viewModel.state.value.fieldErrors.containsKey(RegistrationField.Password)
        )
        assertTrue(
            viewModel.state.value.fieldErrors.containsKey(RegistrationField.Identifier)
        )
        assertEquals("Abcdef1!", viewModel.state.value.password)
        assertFalse(viewModel.state.value.isSubmitting)
    }

    @Test
    fun duplicateConfirmCallsArePrevented() = runTest {
        val repository = BlockingRegistrationRepository()
        val viewModel = RegistrationViewModel(repository)
        fillValidForm(viewModel)

        val first = async {
            viewModel.confirm(PickedLocation(-17.39, -66.16, null, null))
        }
        advanceUntilIdle()
        val second = viewModel.confirm(
            PickedLocation(-17.39, -66.16, null, null)
        )

        assertEquals(1, repository.callCount)
        assertTrue(second is com.example.agroclima.domain.location.LocationConfirmResult.Failed)

        repository.complete()
        first.await()
    }

    private fun fillValidForm(viewModel: RegistrationViewModel) {
        viewModel.onFieldChanged(RegistrationField.FirstName, "Ana")
        viewModel.onFieldChanged(RegistrationField.LastName, "Farmer")
        viewModel.onFieldChanged(RegistrationField.Identifier, "farmer01")
        viewModel.onFieldChanged(RegistrationField.Password, "Abcdef1!")
        viewModel.onFieldChanged(RegistrationField.Confirmation, "Abcdef1!")
    }

    private class FakeRegistrationRepository(
        private val result: AppResult<String> = AppResult.Success("farmer01")
    ) : RegistrationRepository {
        override suspend fun register(
            data: RegistrationData,
            location: PickedLocation
        ): AppResult<String> = result
    }

    private class BlockingRegistrationRepository : RegistrationRepository {
        var callCount = 0
        private val result = CompletableDeferred<AppResult<String>>()

        override suspend fun register(
            data: RegistrationData,
            location: PickedLocation
        ): AppResult<String> {
            callCount++
            return result.await()
        }

        fun complete() {
            result.complete(AppResult.Success("farmer01"))
        }
    }
}
