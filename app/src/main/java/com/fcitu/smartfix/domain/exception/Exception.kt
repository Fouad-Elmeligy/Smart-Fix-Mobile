package com.fcitu.smartfix.domain.exception


open class SmartFixException(message: String) : Exception(message)

class NoNetworkException : SmartFixException("No Internet Connection")
class InvalidRequestException(message: String = "Invalid request") : SmartFixException(message)
class UnknownException : SmartFixException("Unknown Exception")

open class AuthenticationException(message: String) : SmartFixException(message)
class UserNotRegisteredException : AuthenticationException("email not registered")
class UserDisabledException : AuthenticationException("this account has been disabled")
class EmailAlreadyInUseException : AuthenticationException("email is already in use")
class EmailNotVerifiedException : AuthenticationException("email is not verified")
class WeakPasswordException(reason: String? = null) :
    AuthenticationException(reason ?: "password is too weak")
class TooManyRequestsException : AuthenticationException("too many requests, try again later")
class SessionExpiredException : AuthenticationException("session expired, please sign in again")
class ProfileNotFoundException : AuthenticationException("user profile not found in Firestore")
class UnauthorizedException(message: String = "Incorrect email or password") : AuthenticationException(message)
class NotFoundException(message: String = "No account found") : SmartFixException(message)
class BadRequestException(message: String = "Invalid request body") : SmartFixException(message)
class PermissionDeniedException : SmartFixException("you don't have permission to do this")
class ServiceUnavailableException : SmartFixException("service is unavailable, please try again later")
class InvalidCountryCodeException(countryCode: String) :
    AuthenticationException("country code: $countryCode is not valid or not supported yet")
class InvalidEmailException(
    email: String
) : AuthenticationException("email: $email doesn't match validation")
class InvalidPasswordException : AuthenticationException("password doesn't match validations")
