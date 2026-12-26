package com.fcitu.smartfix.ui.shared

import com.fcitu.smartfix.domain.exception.BadRequestException
import com.fcitu.smartfix.domain.exception.EmailAlreadyInUseException
import com.fcitu.smartfix.domain.exception.EmailNotVerifiedException
import com.fcitu.smartfix.domain.exception.InvalidEmailException
import com.fcitu.smartfix.domain.exception.InvalidPasswordException
import com.fcitu.smartfix.domain.exception.InvalidRequestException
import com.fcitu.smartfix.domain.exception.NoNetworkException
import com.fcitu.smartfix.domain.exception.NotFoundException
import com.fcitu.smartfix.domain.exception.PermissionDeniedException
import com.fcitu.smartfix.domain.exception.ProfileNotFoundException
import com.fcitu.smartfix.domain.exception.ServiceUnavailableException
import com.fcitu.smartfix.domain.exception.SessionExpiredException
import com.fcitu.smartfix.domain.exception.TooManyRequestsException
import com.fcitu.smartfix.domain.exception.UnauthorizedException
import com.fcitu.smartfix.domain.exception.UserDisabledException
import com.fcitu.smartfix.domain.exception.UserNotRegisteredException
import com.fcitu.smartfix.domain.exception.WeakPasswordException

/**
 * Maps any [Throwable] the UI layer can receive into a short,
 * user-friendly message. Every domain exception thrown by the data layer
 * (already mapped by [com.fcitu.smartfix.data.remote.firebase.mapper.mapFirebaseException])
 * has a dedicated message here, so every screen shows consistent wording.
 */
fun Throwable.toUiMessage(): String = when (this) {
    // Validation
    is InvalidEmailException -> "Invalid email format"
    is InvalidPasswordException -> "Invalid password format"
    is WeakPasswordException -> "Please choose a stronger password"

    // Credentials
    is UnauthorizedException,
    is UserNotRegisteredException -> "Incorrect email or password"

    // Account state
    is UserDisabledException -> "This account has been disabled"
    is EmailAlreadyInUseException -> "This email is already registered"
    is EmailNotVerifiedException -> "Please verify your email first"
    is SessionExpiredException -> "Please sign in again"
    is ProfileNotFoundException -> "Profile not found. Contact support."

    // Data
    is NotFoundException -> "The requested item was not found"

    // Authorization
    is PermissionDeniedException -> "You don't have permission to do this"

    // Connectivity / backend
    is NoNetworkException -> "Check your internet connection"
    is ServiceUnavailableException -> "Service unavailable. Please try again."
    is TooManyRequestsException -> "Too many attempts. Try again later."

    // Request problems
    is InvalidRequestException,
    is BadRequestException -> "Unable to complete this request"

    else -> "Something went wrong. Please try again."
}
