package com.example.agroclima.ui.auth.register

import com.example.agroclima.MainDispatcherRule
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.repository.RegistrationRepository
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.domain.model.RegistrationData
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
}
