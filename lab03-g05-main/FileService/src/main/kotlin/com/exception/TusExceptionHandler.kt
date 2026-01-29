package com.exception

import org.slf4j.LoggerFactory
import org.springframework.dao.DataAccessException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler

/**
 * Global exception handler for TUS protocol exceptions
 * Maps exceptions to appropriate HTTP status codes and Problem Details (RFC 7807)
 */
@RestControllerAdvice
class TusExceptionHandler : ResponseEntityExceptionHandler() {

    companion object {
        private const val TUS_VERSION = "1.0.0"
    }

    @ExceptionHandler(UnsupportedVersionException::class)
    fun handleUnsupportedVersion(ex: UnsupportedVersionException): ResponseEntity<ProblemDetail> {
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.PRECONDITION_FAILED,
            ex.message ?: "Unsupported TUS version"
        )
        problemDetail.title = "Unsupported Version"
        
        return ResponseEntity
            .status(HttpStatus.PRECONDITION_FAILED)
            .header("Tus-Version", TUS_VERSION)
            .body(problemDetail)
    }

    @ExceptionHandler(UploadNotFoundException::class)
    fun handleUploadNotFound(ex: UploadNotFoundException): ResponseEntity<ProblemDetail> {
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.NOT_FOUND,
            ex.message ?: "Upload resource not found"
        )
        problemDetail.title = "Upload Not Found"
        
        return ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .header("Tus-Resumable", TUS_VERSION)
            .body(problemDetail)
    }

    @ExceptionHandler(OffsetMismatchException::class)
    fun handleOffsetMismatch(ex: OffsetMismatchException): ResponseEntity<ProblemDetail> {
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.CONFLICT,
            ex.message ?: "Upload offset mismatch"
        )
        problemDetail.title = "Offset Mismatch"
        problemDetail.setProperty("expectedOffset", ex.expectedOffset)
        problemDetail.setProperty("actualOffset", ex.actualOffset)
        
        return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .header("Tus-Resumable", TUS_VERSION)
            .body(problemDetail)
    }

    @ExceptionHandler(InvalidContentTypeException::class)
    fun handleInvalidContentType(ex: InvalidContentTypeException): ResponseEntity<ProblemDetail> {
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            ex.message ?: "Invalid Content-Type header"
        )
        problemDetail.title = "Invalid Content Type"
        
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .header("Tus-Resumable", TUS_VERSION)
            .body(problemDetail)
    }

    @ExceptionHandler(UploadTooLargeException::class)
    fun handleUploadTooLarge(ex: UploadTooLargeException): ResponseEntity<ProblemDetail> {
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.PAYLOAD_TOO_LARGE,
            ex.message ?: "Upload size exceeds maximum allowed"
        )
        problemDetail.title = "Upload Too Large"
        
        return ResponseEntity
            .status(HttpStatus.PAYLOAD_TOO_LARGE)
            .header("Tus-Resumable", TUS_VERSION)
            .body(problemDetail)
    }

    @ExceptionHandler(MissingHeaderException::class)
    fun handleMissingHeader(ex: MissingHeaderException): ResponseEntity<ProblemDetail> {
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            ex.message ?: "Required header missing"
        )
        problemDetail.title = "Missing Header"
        
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .header("Tus-Resumable", TUS_VERSION)
            .body(problemDetail)
    }

    @ExceptionHandler(UploadCompleteException::class)
    fun handleUploadComplete(ex: UploadCompleteException): ResponseEntity<ProblemDetail> {
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            ex.message ?: "Upload is already complete"
        )
        problemDetail.title = "Upload Complete"
        
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .header("Tus-Resumable", TUS_VERSION)
            .body(problemDetail)
    }

    @ExceptionHandler(UploadTerminatedException::class)
    fun handleUploadTerminated(ex: UploadTerminatedException): ResponseEntity<ProblemDetail> {
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.GONE,
            ex.message ?: "Upload has been terminated"
        )
        problemDetail.title = "Upload Terminated"
        
        return ResponseEntity
            .status(HttpStatus.GONE)
            .header("Tus-Resumable", TUS_VERSION)
            .body(problemDetail)
    }

    @ExceptionHandler(ConcurrentUploadException::class)
    fun handleConcurrentUpload(ex: ConcurrentUploadException): ResponseEntity<ProblemDetail> {
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.CONFLICT,
            ex.message ?: "Concurrent upload detected"
        )
        problemDetail.title = "Concurrent Upload"
        
        return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .header("Tus-Resumable", TUS_VERSION)
            .body(problemDetail)
    }

    @ExceptionHandler(DataAccessException::class)
    fun handleDataAccessException(ex: DataAccessException): ResponseEntity<ProblemDetail> {
        logger.error("Database error occurred", ex)
        
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Database error: ${ex.message}"
        )
        problemDetail.title = "Database Error"
        problemDetail.setProperty("cause", ex.cause?.message ?: "Unknown")
        
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(problemDetail)
    }
    
    @ExceptionHandler(IllegalArgumentException::class)
    fun handleIllegalArgumentException(ex: IllegalArgumentException): ResponseEntity<ProblemDetail> {
        logger.warn("Invalid argument: {}", ex.message)
        
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            ex.message ?: "Invalid argument"
        )
        problemDetail.title = "Bad Request"
        
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .header("Tus-Resumable", TUS_VERSION)
            .body(problemDetail)
    }
    
    @ExceptionHandler(RuntimeException::class)
    fun handleRuntimeException(ex: RuntimeException): ResponseEntity<ProblemDetail> {
        logger.error("Runtime error occurred: {}", ex.message, ex)
        
        // Check if it's a MinIO or storage related error
        val message = ex.message ?: "An error occurred"
        val isStorageError = message.contains("MinIO", ignoreCase = true) || 
                            message.contains("bucket", ignoreCase = true) ||
                            message.contains("storage", ignoreCase = true)
        
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.INTERNAL_SERVER_ERROR,
            if (isStorageError) "Storage error: $message" else "Error: $message"
        )
        problemDetail.title = if (isStorageError) "Storage Error" else "Internal Server Error"
        
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(problemDetail)
    }
    
    @ExceptionHandler(Exception::class)
    fun handleGenericException(ex: Exception): ResponseEntity<ProblemDetail> {
        logger.error("Unexpected error occurred", ex)
        
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "An unexpected error occurred: ${ex.message}"
        )
        problemDetail.title = "Internal Server Error"
        problemDetail.setProperty("exceptionType", ex.javaClass.simpleName)
        
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(problemDetail)
    }
    
    private val logger = LoggerFactory.getLogger(TusExceptionHandler::class.java)
}

