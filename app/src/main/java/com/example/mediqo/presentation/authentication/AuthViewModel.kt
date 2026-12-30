package com.example.mediqo.presentation.authentication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mediqo.domain.model.AuthSession
import com.example.mediqo.domain.model.UserRole
import com.example.mediqo.domain.repository.AuthRepository
import com.example.mediqo.domain.usecase.ValidateAuthInputUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val fullName: String = "",
    val phone: String = "",
    val licenseNumber: String = "",
    val selectedRole: UserRole = UserRole.PHARMACIST,
    val verificationCode: String = "",
    val demoCodeBanner: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmError: String? = null,
    val generalError: String? = null,
    val infoMessage: String? = null,
    val isLoading: Boolean = false
)

sealed interface AuthUiEvent {
    data object NavigateToLoginSuccess : AuthUiEvent
    data class NavigateToReset(val email: String, val demoCode: String) : AuthUiEvent
    data object NavigateToLogin : AuthUiEvent
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val validator: ValidateAuthInputUseCase
) : ViewModel() {

    private val _isSessionChecked = MutableStateFlow(false)
    val isSessionChecked: StateFlow<Boolean> = _isSessionChecked.asStateFlow()

    val session: StateFlow<AuthSession?> = authRepository.currentSession
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch {
            authRepository.currentSession.collect {
                _isSessionChecked.value = true
            }
        }
    }

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<AuthUiEvent>()
    val events = _events.asSharedFlow()

    fun updateEmail(value: String) = _uiState.update { it.copy(email = value, emailError = null, generalError = null) }
    fun updatePassword(value: String) = _uiState.update { it.copy(password = value, passwordError = null, generalError = null) }
    fun updateConfirmPassword(value: String) = _uiState.update { it.copy(confirmPassword = value, confirmError = null, generalError = null) }
    fun updateFullName(value: String) = _uiState.update { it.copy(fullName = value, generalError = null) }
    fun updatePhone(value: String) = _uiState.update { it.copy(phone = value, generalError = null) }
    fun updateLicense(value: String) = _uiState.update { it.copy(licenseNumber = value, generalError = null) }
    fun updateRole(role: UserRole) = _uiState.update { it.copy(selectedRole = role) }
    fun updateVerificationCode(value: String) = _uiState.update { it.copy(verificationCode = value, generalError = null) }
    fun clearMessages() = _uiState.update { it.copy(generalError = null, infoMessage = null) }

    fun login() {
        val state = _uiState.value
        val emailErr = validator.validateEmail(state.email)
        val passErr = if (state.password.isBlank()) "Password is required" else null
        if (emailErr != null || passErr != null) {
            _uiState.update { it.copy(emailError = emailErr, passwordError = passErr) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            authRepository.login(state.email, state.password)
                .onSuccess {
                    _uiState.update { s -> s.copy(isLoading = false, password = "") }
                    _events.emit(AuthUiEvent.NavigateToLoginSuccess)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, generalError = err.message ?: "Sign-in failed") }
                }
        }
    }

    fun register() {
        val state = _uiState.value
        val emailErr = validator.validateEmail(state.email)
        val passErr = validator.validatePassword(state.password)
        val confirmErr = validator.validateConfirmPassword(state.password, state.confirmPassword)
        if (state.fullName.isBlank()) {
            _uiState.update { it.copy(generalError = "Full name is required") }
            return
        }
        if (emailErr != null || passErr != null || confirmErr != null) {
            _uiState.update { it.copy(emailError = emailErr, passwordError = passErr, confirmError = confirmErr) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            authRepository.register(
                fullName = state.fullName,
                email = state.email,
                phone = state.phone,
                licenseNumber = state.licenseNumber,
                password = state.password,
                role = state.selectedRole
            ).onSuccess {
                _uiState.update { s -> s.copy(isLoading = false, password = "", confirmPassword = "") }
                _events.emit(AuthUiEvent.NavigateToLoginSuccess)
            }.onFailure { err ->
                _uiState.update { it.copy(isLoading = false, generalError = err.message ?: "Registration failed") }
            }
        }
    }

    fun launchLocalDemoWorkspace() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            authRepository.initializeLocalDemoSession(
                displayName = _uiState.value.fullName.ifBlank { "Dr. Ananya Rao" },
                email = _uiState.value.email.ifBlank { "owner@mediqo-demo.local" }
            ).onSuccess {
                _uiState.update { s -> s.copy(isLoading = false) }
                _events.emit(AuthUiEvent.NavigateToLoginSuccess)
            }.onFailure { err ->
                _uiState.update { it.copy(isLoading = false, generalError = err.message ?: "Could not start demo workspace") }
            }
        }
    }

    fun requestPasswordReset() {
        val email = _uiState.value.email
        val emailErr = validator.validateEmail(email)
        if (emailErr != null) {
            _uiState.update { it.copy(emailError = emailErr) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            authRepository.requestPasswordReset(email)
                .onSuccess { codeOrMsg ->
                    _uiState.update { it.copy(isLoading = false, demoCodeBanner = codeOrMsg) }
                    _events.emit(AuthUiEvent.NavigateToReset(email, codeOrMsg))
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, generalError = err.message ?: "Unable to request reset") }
                }
        }
    }

    fun resetPassword(emailFromRoute: String) {
        val state = _uiState.value
        val passErr = validator.validatePassword(state.password)
        val confirmErr = validator.validateConfirmPassword(state.password, state.confirmPassword)
        if (state.verificationCode.isBlank()) {
            _uiState.update { it.copy(generalError = "Enter the 6-digit verification code") }
            return
        }
        if (passErr != null || confirmErr != null) {
            _uiState.update { it.copy(passwordError = passErr, confirmError = confirmErr) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            authRepository.resetPassword(emailFromRoute, state.verificationCode, state.password)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            password = "",
                            confirmPassword = "",
                            verificationCode = "",
                            infoMessage = "Password reset successfully. Sign in with your new password."
                        )
                    }
                    _events.emit(AuthUiEvent.NavigateToLogin)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, generalError = err.message ?: "Reset failed") }
                }
        }
    }

    fun logout() {
        viewModelScope.launch { authRepository.logout() }
    }
}
