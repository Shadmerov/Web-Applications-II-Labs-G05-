package com.exception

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

    @ExceptionHandler(Exception::class)
    fun handleGenericException(ex: Exception): ResponseEntity<ProblemDetail> {
        logger.error("Unexpected error occurred", ex)
        
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "An unexpected error occurred"
        )
        problemDetail.title = "Internal Server Error"
        
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(problemDetail)
    }
}
