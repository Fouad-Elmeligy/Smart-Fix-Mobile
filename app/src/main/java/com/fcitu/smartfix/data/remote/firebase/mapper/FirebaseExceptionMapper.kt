package com.fcitu.smartfix.data.remote.firebase.mapper

import com.fcitu.smartfix.domain.exception.BadRequestException
import com.fcitu.smartfix.domain.exception.EmailAlreadyInUseException
import com.fcitu.smartfix.domain.exception.InvalidEmailException
import com.fcitu.smartfix.domain.exception.InvalidRequestException
import com.fcitu.smartfix.domain.exception.NoNetworkException
import com.fcitu.smartfix.domain.exception.NotFoundException
import com.fcitu.smartfix.domain.exception.PermissionDeniedException
import com.fcitu.smartfix.domain.exception.ServiceUnavailableException
import com.fcitu.smartfix.domain.exception.SessionExpiredException
import com.fcitu.smartfix.domain.exception.SmartFixException
import com.fcitu.smartfix.domain.exception.TooManyRequestsException
import com.fcitu.smartfix.domain.exception.UnauthorizedException
import com.fcitu.smartfix.domain.exception.UnknownException
import com.fcitu.smartfix.domain.exception.UserDisabledException
import com.fcitu.smartfix.domain.exception.UserNotRegisteredException
import com.fcitu.smartfix.domain.exception.WeakPasswordException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import java.io.IOException

/**
 * Single entry point for converting any Firebase/IO exception thrown inside
 * the data layer into a [SmartFixException] the UI layer can understand.
 *
 * Usage: wrap every `await()` call with
 * ```
 * try { ... .await() }
 * catch (e: CancellationException) { throw e }
 * catch (e: Exception) { throw mapFirebaseException(e) }
 * ```
 * so ViewModels only ever deal with [SmartFixException] types and never
 * with raw Firebase exceptions.
 */
fun mapFirebaseException(e: Exception): Exception = when (e) {
    // Never swallow cancellation: it must keep propagating so structured
    // concurrency (screen disposal, job cancellation) stays intact.
    is CancellationException -> throw e

    // Already a domain exception, pass it through untouched.
    is SmartFixException -> e

    is FirebaseNetworkException, is IOException ->
        NoNetworkException()

    is FirebaseTooManyRequestsException ->
        TooManyRequestsException()

    is FirebaseAuthException -> mapAuthCode(e.errorCode)

    is FirebaseFirestoreException -> mapFirestoreCode(e.code)

    else -> UnknownException()
}

private fun mapAuthCode(code: String): SmartFixException =
    when (code) {
        "ERROR_INVALID_EMAIL" -> InvalidEmailException("")

        "ERROR_WEAK_PASSWORD" -> WeakPasswordException()

        // Credentials problems: the user typed a wrong email or password.
        "ERROR_WRONG_PASSWORD",
        "ERROR_INVALID_CREDENTIAL",
        "ERROR_INVALID_LOGIN_CREDENTIALS" -> UnauthorizedException()

        // Account state problems: the account exists but cannot be used.
        "ERROR_USER_NOT_FOUND" -> UserNotRegisteredException()
        "ERROR_USER_DISABLED" -> UserDisabledException()

        "ERROR_EMAIL_ALREADY_IN_USE",
        "ERROR_CREDENTIAL_ALREADY_IN_USE",
        "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" -> EmailAlreadyInUseException()

        "ERROR_TOO_MANY_REQUESTS" -> TooManyRequestsException()

        "ERROR_NETWORK_REQUEST_FAILED" -> NoNetworkException()

        // Stale session: the token expired or a recent login is required.
        "ERROR_USER_TOKEN_EXPIRED",
        "ERROR_INVALID_USER_TOKEN",
        "ERROR_INVALID_ID_TOKEN",
        "ERROR_REQUIRES_RECENT_LOGIN" -> SessionExpiredException()

        "ERROR_EXPIRED_ACTION_CODE",
        "ERROR_INVALID_ACTION_CODE" -> InvalidRequestException()

        "ERROR_OPERATION_NOT_ALLOWED",
        "ERROR_APP_NOT_AUTHORIZED" -> PermissionDeniedException()

        else -> UnknownException()
    }

private fun mapFirestoreCode(
    code: FirebaseFirestoreException.Code,
): SmartFixException = when (code) {
    // Security rules rejected the request for a signed-in user.
    FirebaseFirestoreException.Code.PERMISSION_DENIED ->
        PermissionDeniedException()

    // The ID token is no longer valid: the session must be refreshed.
    FirebaseFirestoreException.Code.UNAUTHENTICATED ->
        SessionExpiredException()

    // Backend-side transient failures: retrying may succeed.
    FirebaseFirestoreException.Code.UNAVAILABLE,
    FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
    FirebaseFirestoreException.Code.ABORTED ->
        ServiceUnavailableException()

    FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
        TooManyRequestsException()

    FirebaseFirestoreException.Code.INVALID_ARGUMENT,
    FirebaseFirestoreException.Code.OUT_OF_RANGE ->
        BadRequestException()

    FirebaseFirestoreException.Code.NOT_FOUND ->
        NotFoundException()

    FirebaseFirestoreException.Code.ALREADY_EXISTS,
    FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
        InvalidRequestException()

    FirebaseFirestoreException.Code.CANCELLED,
    FirebaseFirestoreException.Code.DATA_LOSS,
    FirebaseFirestoreException.Code.INTERNAL,
    FirebaseFirestoreException.Code.UNIMPLEMENTED,
    FirebaseFirestoreException.Code.UNKNOWN,
    FirebaseFirestoreException.Code.OK ->
        UnknownException()
}
