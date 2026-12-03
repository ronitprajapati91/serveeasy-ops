package com.ronit.serveeasyops.features.auth.presentation.viewmodel

import android.util.Patterns
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ronit.serveeasyops.core.error.AppError
import com.ronit.serveeasyops.core.push.DeviceRegistrar
import com.ronit.serveeasyops.features.auth.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val loading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val deviceRegistrar: DeviceRegistrar,
    private val savedState: SavedStateHandle
) : ViewModel() {
    // Email survives process death via SavedStateHandle (never the password).
    private val _state = MutableStateFlow(LoginUiState(email = savedState[KEY_EMAIL] ?: ""))
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    /** One-off events go through a Channel so they are delivered exactly once. */
    private val _loggedIn = Channel<Unit>(Channel.BUFFERED)
    val loggedIn = _loggedIn.receiveAsFlow()

    fun onEmailChange(value: String) {
        savedState[KEY_EMAIL] = value
        _state.update { it.copy(email = value, emailError = null, error = null) }
    }

    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, passwordError = null, error = null) }

    fun submit() {
        val s = _state.value
        val emailError = if (!Patterns.EMAIL_ADDRESS.matcher(s.email.trim()).matches()) "Enter a valid email" else null
        val passwordError = if (s.password.length < 6) "At least 6 characters" else null
        if (emailError != null || passwordError != null) {
            _state.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return
        }
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            authRepository.login(s.email, s.password)
                .onSuccess {
                    deviceRegistrar.registerCurrentToken()
                    _state.update { it.copy(loading = false, password = "") }
                    _loggedIn.send(Unit)
                }
                .onFailure { e ->
                    val message = when (e) {
                        AppError.Forbidden -> "Only ADMIN and STAFF users can sign in"
                        AppError.Network -> "No connection. Check your network."
                        is AppError.Validation -> "Invalid email or password"
                        else -> "Sign in failed. Try again."
                    }
                    _state.update { it.copy(loading = false, error = message) }
                }
        }
    }

    private companion object {
        const val KEY_EMAIL = "email"
    }
}
