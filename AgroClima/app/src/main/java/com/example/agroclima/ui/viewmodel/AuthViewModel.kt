package com.example.agroclima.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.domain.network.LoginRequest
import com.example.agroclima.domain.network.RegistrationRequest
import com.example.agroclima.domain.network.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class AuthUiState {
    object Idle : AuthUiState()
    object Loading : AuthUiState()
    object Success : AuthUiState()
    data class Error(val message: String) : AuthUiState()
}

class AuthViewModel() : ViewModel() {

    private val _authState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val authState: StateFlow<AuthUiState> = _authState

    //TODO: Replace these with UserPreferences implementation later
    var placeholderToken: String? = null
    var placeholderUsername: String? = null

    fun login(email: String, pass: String) {
        _authState.value = AuthUiState.Loading
        viewModelScope.launch {
            try {
                val response = RetrofitClient.api.login(LoginRequest(email, pass))
                if (response.isSuccessful && response.body()?.token != null) {

                    placeholderToken = response.body()!!.token
                    placeholderUsername = response.body()?.user?.usernameEmail ?: ""

                    _authState.value = AuthUiState.Success
                } else {
                    _authState.value = AuthUiState.Error("Invalid credentials")
                }
            } catch (e: Exception) {
                _authState.value = AuthUiState.Error(e.message ?: "Network error")
            }
        }
    }

    var regFirstName = ""
    var regLastName = ""
    var regEmail = ""
    var regPassword = ""
    var regAlerts = true

    fun register(lat: Double, lon: Double, city: String, country: String) {
        _authState.value = AuthUiState.Loading
        viewModelScope.launch {
            try {
                val req = RegistrationRequest(
                    firstName = regFirstName,
                    lastName = regLastName,
                    usernameEmail = regEmail,
                    password = regPassword,
                    locationLatitude = lat,
                    locationLongitude = lon,
                    alerts = regAlerts,
                    city = city,
                    country = country
                )
                val response = RetrofitClient.api.register(req)
                if (response.isSuccessful) {
                    _authState.value = AuthUiState.Success
                } else {
                    _authState.value = AuthUiState.Error("Registration failed: ${response.code()}")
                }
            } catch (e: Exception) {
                _authState.value = AuthUiState.Error(e.message ?: "Network error")
            }
        }
    }

    fun resetState() {
        _authState.value = AuthUiState.Idle
    }
}