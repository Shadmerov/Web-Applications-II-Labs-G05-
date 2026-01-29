package com.exception

/**
 * Exception thrown when a file is not found
 */
class FileNotFoundException(message: String) : RuntimeException(message)

/**
 * Exception thrown when a file version is not found
 */
class FileVersionNotFoundException(message: String) : RuntimeException(message)

/**
 * Exception thrown when a file share is not found
 */
class FileShareNotFoundException(message: String) : RuntimeException(message)

