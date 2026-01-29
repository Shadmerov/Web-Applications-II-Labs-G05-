package com.exception

import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.net.URI

/**
 * Global exception handler for FileService
 * Provides consistent error responses using RFC 7807 Problem Details format
 */
@RestControllerAdvice
class GlobalExceptionHandler {
    private val logger = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

    @ExceptionHandler(FileNotFoundException::class)
    fun handleFileNotFoundException(ex: FileNotFoundException): ProblemDetail {
        logger.warn("File not found: {}", ex.message)
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.NOT_FOUND,
            ex.message ?: "File not found"
        )
        problemDetail.type = URI.create("https://api.example.com/problems/file-not-found")
        problemDetail.title = "File Not Found"
        return problemDetail
    }

    @ExceptionHandler(FileVersionNotFoundException::class)
    fun handleFileVersionNotFoundException(ex: FileVersionNotFoundException): ProblemDetail {
        logger.warn("File version not found: {}", ex.message)
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.NOT_FOUND,
            ex.message ?: "File version not found"
        )
        problemDetail.type = URI.create("https://api.example.com/problems/file-version-not-found")
        problemDetail.title = "File Version Not Found"
        return problemDetail
    }

    @ExceptionHandler(FileShareNotFoundException::class)
    fun handleFileShareNotFoundException(ex: FileShareNotFoundException): ProblemDetail {
        logger.warn("File share not found: {}", ex.message)
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.NOT_FOUND,
            ex.message ?: "File share not found"
        )
        problemDetail.type = URI.create("https://api.example.com/problems/file-share-not-found")
        problemDetail.title = "File Share Not Found"
        return problemDetail
    }

    @ExceptionHandler(IllegalArgumentException::class)
    fun handleIllegalArgumentException(ex: IllegalArgumentException): ProblemDetail {
        logger.warn("Invalid request: {}", ex.message)
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            ex.message ?: "Invalid request"
        )
        problemDetail.type = URI.create("https://api.example.com/problems/invalid-request")
        problemDetail.title = "Invalid Request"
        return problemDetail
    }

    @ExceptionHandler(Exception::class)
    fun handleGenericException(ex: Exception): ProblemDetail {
        logger.error("Unexpected error: {}", ex.message, ex)
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "An unexpected error occurred"
        )
        problemDetail.type = URI.create("https://api.example.com/problems/internal-error")
        problemDetail.title = "Internal Server Error"
        return problemDetail
    }
}

