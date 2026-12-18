package com.vinodsakala.firebaseagent.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

data class AuthUiState(
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

sealed interface AuthIntent {
    data class UpdateName(val value: String) : AuthIntent
    data class UpdateEmail(val value: String) : AuthIntent
    data class UpdatePassword(val value: String) : AuthIntent
    data object TogglePasswordVisibility : AuthIntent
    data object SubmitLogin : AuthIntent
    data object SubmitRegister : AuthIntent
    data object ClearError : AuthIntent
}

sealed interface AuthEffect {
    data object NavigateToDashboard : AuthEffect
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val firebaseAuth: FirebaseAuth
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    private val _effect = MutableSharedFlow<AuthEffect>()
    val effect: SharedFlow<AuthEffect> = _effect.asSharedFlow()

    fun isUserLoggedIn(): Boolean = firebaseAuth.currentUser != null

    fun onIntent(intent: AuthIntent) {
        when (intent) {
            is AuthIntent.UpdateName -> _state.update { it.copy(fullName = intent.value, errorMessage = null) }
            is AuthIntent.UpdateEmail -> _state.update { it.copy(email = intent.value, errorMessage = null) }
            is AuthIntent.UpdatePassword -> _state.update { it.copy(password = intent.value, errorMessage = null) }
            AuthIntent.TogglePasswordVisibility -> _state.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
            AuthIntent.ClearError -> _state.update { it.copy(errorMessage = null) }
            AuthIntent.SubmitLogin -> login()
            AuthIntent.SubmitRegister -> register()
        }
    }

    private fun login() {
        val current = _state.value
        if (current.email.isBlank() || current.password.length < 6) {
            _state.update { it.copy(errorMessage = "Enter a valid email and 6+ character password.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                firebaseAuth.signInWithEmailAndPassword(current.email.trim(), current.password).await()
            }.onSuccess {
                _state.update { it.copy(isLoading = false) }
                _effect.emit(AuthEffect.NavigateToDashboard)
            }.onFailure { e ->
                _state.update { it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Authentication failed") }
            }
        }
    }

    private fun register() {
        val current = _state.value
        if (current.fullName.isBlank() || current.email.isBlank() || current.password.length < 6) {
            _state.update { it.copy(errorMessage = "Complete all fields (password min 6 chars).") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                firebaseAuth.createUserWithEmailAndPassword(current.email.trim(), current.password).await()
            }.onSuccess {
                _state.update { it.copy(isLoading = false) }
                _effect.emit(AuthEffect.NavigateToDashboard)
            }.onFailure { e ->
                _state.update { it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Registration failed") }
            }
        }
    }

    fun signOut() {
        firebaseAuth.signOut()
    }
}