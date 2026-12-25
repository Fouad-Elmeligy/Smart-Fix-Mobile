package com.fcitu.smartfix.ui.screen.shared.login

import com.fcitu.smartfix.domain.entity.User
import com.fcitu.smartfix.domain.exception.BadRequestException
import com.fcitu.smartfix.domain.exception.EmailAlreadyInUseException
import com.fcitu.smartfix.domain.exception.EmailNotVerifiedException
import com.fcitu.smartfix.domain.exception.InvalidEmailException
import com.fcitu.smartfix.domain.exception.InvalidPasswordException
import com.fcitu.smartfix.domain.exception.NoNetworkException
import com.fcitu.smartfix.domain.exception.NotFoundException
import com.fcitu.smartfix.domain.exception.ProfileNotFoundException
import com.fcitu.smartfix.domain.exception.TooManyRequestsException
import com.fcitu.smartfix.domain.exception.UnauthorizedException
import com.fcitu.smartfix.domain.exception.UserDisabledException
import com.fcitu.smartfix.domain.exception.UserNotRegisteredException
import com.fcitu.smartfix.domain.exception.WeakPasswordException
import com.fcitu.smartfix.domain.useCase.LoginUseCase
import com.fcitu.smartfix.ui.shared.BaseViewModel
import kotlinx.coroutines.delay

class LoginScreenViewModel(
    private val loginUseCase: LoginUseCase,
) : BaseViewModel<LoginScreenUiState, LoginScreenUiEffect>(
    LoginScreenUiState()
), LoginScreenInteractionListener {

    override fun onEmailChanged(email: String) {
        updateState { it.copy(email = email) }
        changeIsLoginEnabled()
    }

    override fun onPasswordChanged(password: String) {
        updateState { it.copy(password = password) }
        changeIsLoginEnabled()
    }

    override fun onPasswordVisibilityToggled() {
        updateState { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    override fun onLoginClicked() {
        tryToExecute(
            onStart = ::onLoginStart,
            execute = ::onLogin,
            onSuccess = ::onLoginSuccess,
            onError = ::onLoginError
        )
    }

    override fun onForgotPasswordClicked() {
        val email = state.value.email.trim()
        tryToExecute(
            onStart = { updateState { it.copy(isLoading = true) } },
            execute = { loginUseCase.resetPassword(email) },
            onSuccess = {
                updateState { it.copy(isLoading = false) }
                emitEffect(
                    LoginScreenUiEffect.ShowSnackBar(
                        message = "Password reset email sent to $email",
                        isError = false
                    )
                )
            },
            onError = { throwable ->
                updateState { it.copy(isLoading = false) }
                // A validation failure here means the email field is empty/invalid
                if (throwable is InvalidEmailException) {
                    emitEffect(
                        LoginScreenUiEffect.ShowSnackBar(
                            message = "Type your email above first, then tap Forgot Password",
                            isError = true
                        )
                    )
                } else {
                    mapError(throwable)
                }
            }
        )
    }

    private fun changeIsLoginEnabled() {
        updateState {
            val emailValid = loginUseCase.isEmailValid(email = it.email)
            val passwordValid = loginUseCase.isPasswordValid(password = it.password)
            it.copy(isLoginEnabled = passwordValid && emailValid)
        }
    }

    private fun onLoginStart() {
        updateState { it.copy(isLoading = true) }
    }

    private suspend fun onLogin() = loginUseCase.login(
        email = state.value.email,
        password = state.value.password
    )

    private suspend fun onLoginSuccess(user: User) {
        updateState { it.copy(isLoading = false) }
        emitEffect(LoginScreenUiEffect.ShowSnackBar("Login successful", isError = false))
        delay(100)
        emitEffect(LoginScreenUiEffect.NavigateToHome(user.role))
    }

    private fun onLoginError(throwable: Throwable) {
        updateState { it.copy(isLoading = false) }
        mapError(throwable)
    }

    // Single mapping from domain exceptions to user-friendly messages.
    // Covers all Firebase-mapped errors thrown by AuthRepositoryImpl.
    private fun mapError(throwable: Throwable) {
        val message = when (throwable) {
            // Validation
            is InvalidEmailException -> "Invalid email format"
            is InvalidPasswordException -> "Invalid password format"

            // Account state
            is UserNotRegisteredException -> "Email not registered"
            is UserDisabledException -> "This account has been disabled. Contact support."
            is EmailAlreadyInUseException -> "This email is already registered. Try logging in."
            is EmailNotVerifiedException -> "Please verify your email first"
            is WeakPasswordException -> throwable.message ?: "Password is too weak"
            is NotFoundException -> "No account found with this email"
            is ProfileNotFoundException -> "Profile not found. Please contact support."

            // Credentials
            is UnauthorizedException -> throwable.message

            // Throttling / connectivity
            is TooManyRequestsException -> "Too many attempts. Please try again later."
            is NoNetworkException -> "No Internet Connection"

            // Generic
            is BadRequestException -> "Invalid request. Please check your inputs."
            else -> "An unknown error occurred, please try again"
        }
        emitEffect(LoginScreenUiEffect.ShowSnackBar(message = message, isError = true))
    }
}