package com.fcitu.smartfix.ui.screen.shared.login

import com.fcitu.smartfix.domain.entity.User
import com.fcitu.smartfix.domain.exception.InvalidEmailException
import com.fcitu.smartfix.domain.useCase.LoginUseCase
import com.fcitu.smartfix.ui.shared.BaseViewModel
import com.fcitu.smartfix.ui.shared.toUiMessage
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

    // Every Firebase exception thrown by the repository has already been
    // mapped to a domain exception; this just converts it to one shared,
    // user-friendly message used by all screens.
    private fun mapError(throwable: Throwable) {
        emitEffect(LoginScreenUiEffect.ShowSnackBar(message = throwable.toUiMessage(), isError = true))
    }
}
