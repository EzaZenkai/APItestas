package lt.vu.meteomap.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import lt.vu.meteomap.data.repository.AuthRepository
import javax.inject.Inject

data class AuthUiState(
    val isLoginMode: Boolean = true,
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onModeChange(isLoginMode: Boolean) {
        _uiState.update {
            it.copy(
                isLoginMode = isLoginMode,
                errorMessage = null,
                emailError = null,
                passwordError = null,
                confirmPasswordError = null
            )
        }
    }

    fun onEmailChange(email: String) {
        _uiState.update { it.copy(email = email, emailError = null, errorMessage = null) }
    }

    fun onPasswordChange(password: String) {
        _uiState.update { it.copy(password = password, passwordError = null, errorMessage = null) }
    }

    fun onConfirmPasswordChange(confirmPassword: String) {
        _uiState.update {
            it.copy(confirmPassword = confirmPassword, confirmPasswordError = null, errorMessage = null)
        }
    }

    fun submit() {
        val state = _uiState.value
        val trimmedEmail = state.email.trim()

        val emailError = when {
            trimmedEmail.isEmpty() -> "Įveskite el. paštą."
            !EMAIL_REGEX.matches(trimmedEmail) -> "Neteisingas el. pašto formatas."
            else -> null
        }
        val passwordError = when {
            state.password.isEmpty() -> "Įveskite slaptažodį."
            state.password.length < 6 -> "Slaptažodis turi būti bent 6 simbolių."
            else -> null
        }
        val confirmPasswordError = if (!state.isLoginMode && state.confirmPassword != state.password) {
            "Slaptažodžiai nesutampa."
        } else {
            null
        }

        if (emailError != null || passwordError != null || confirmPasswordError != null) {
            _uiState.update {
                it.copy(
                    emailError = emailError,
                    passwordError = passwordError,
                    confirmPasswordError = confirmPasswordError
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = if (state.isLoginMode) {
                authRepository.signIn(trimmedEmail, state.password)
            } else {
                authRepository.register(trimmedEmail, state.password)
            }
            result.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Nepavyko prisijungti."
                    )
                }
            }.onSuccess {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    companion object {
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }
}
