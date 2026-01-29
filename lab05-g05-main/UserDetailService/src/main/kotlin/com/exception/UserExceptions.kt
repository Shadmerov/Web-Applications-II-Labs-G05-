package com.exception

/**
 * Exception thrown when a user is not found
 */
class UserNotFoundException(message: String) : RuntimeException(message)

