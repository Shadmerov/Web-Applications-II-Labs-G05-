package com.exception

/**
 * Base exception for TUS protocol errors
 */
sealed class TusException(message: String) : RuntimeException(message)

/**
 * Thrown when client uses unsupported TUS version
 */
class UnsupportedVersionException(message: String = "Unsupported TUS version") : TusException(message)

/**
 * Thrown when upload resource is not found
 */
class UploadNotFoundException(message: String = "Upload not found") : TusException(message)

/**
 * Thrown when Upload-Offset header doesn't match server's current offset
 */
class OffsetMismatchException(
    val expectedOffset: Long,
    val actualOffset: Long
) : TusException("Offset mismatch. Expected: $expectedOffset, Got: $actualOffset")

/**
 * Thrown when Content-Type is not application/offset+octet-stream
 */
class InvalidContentTypeException(message: String = "Invalid Content-Type header") : TusException(message)

/**
 * Thrown when upload size exceeds configured maximum
 */
class UploadTooLargeException(message: String = "Upload size exceeds maximum allowed") : TusException(message)

/**
 * Thrown when required TUS header is missing
 */
class MissingHeaderException(headerName: String) : TusException("Required header missing: $headerName")

/**
 * Thrown when upload is already complete
 */
class UploadCompleteException(message: String = "Upload is already complete") : TusException(message)

/**
 * Thrown when upload has been terminated/deleted
 */
class UploadTerminatedException(message: String = "Upload has been terminated") : TusException(message)

/**
 * Thrown when attempting concurrent uploads to same resource
 */
class ConcurrentUploadException(message: String = "Concurrent upload detected") : TusException(message)

