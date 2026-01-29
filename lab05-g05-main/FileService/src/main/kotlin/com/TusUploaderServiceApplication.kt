package com

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

/**
 * TUS Upload Server - A resumable file upload server implementing the TUS protocol
 * 
 * This application provides endpoints for:
 * - OPTIONS: Capability discovery
 * - POST: Creating new upload resources
 * - HEAD: Querying upload progress
 * - PATCH: Uploading file chunks
 * - DELETE: Terminating uploads
 * 
 * Supported TUS extensions: creation, termination, expiration
 */
@SpringBootApplication
class TusUploaderServiceApplication

fun main(args: Array<String>) {
    runApplication<TusUploaderServiceApplication>(*args)
}

