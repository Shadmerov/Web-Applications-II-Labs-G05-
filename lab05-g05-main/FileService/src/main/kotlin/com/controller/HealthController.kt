package com.controller

import com.service.UploadService
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestMethod
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

/**
 * Health check and status endpoints
 */
@RestController
@RequestMapping("/")
class HealthController(
    private val uploadService: UploadService,
    @Value("\${tus.supported-version:1.0.0}") private val tusVersion: String,
    @Value("\${tus.supported-extensions:creation,termination}") private val tusExtensions: String,
    @Value("\${tus.max-upload-size:104857600}") private val maxUploadSize: Long
) {

    /**
     * OPTIONS /
     * TUS protocol capability discovery endpoint at root
     */
    @RequestMapping(method = [RequestMethod.OPTIONS])
    fun options(): ResponseEntity<Void> {
        return ResponseEntity
            .ok()
            .header("Tus-Resumable", tusVersion)
            .header("Tus-Version", tusVersion)
            .header("Tus-Extension", tusExtensions)
            .header("Tus-Max-Size", maxUploadSize.toString())
            .header("Access-Control-Allow-Methods", "POST,HEAD,PATCH,DELETE,OPTIONS,GET")
            .header("Access-Control-Allow-Headers",
                "Upload-Offset,Upload-Length,Tus-Resumable,Upload-Metadata,Content-Type,Authorization")
            .header("Access-Control-Expose-Headers",
                "Upload-Offset,Location,Upload-Length,Tus-Version,Tus-Resumable,Tus-Extension,Tus-Max-Size")
            .header("Access-Control-Max-Age", "86400")
            .build()
    }

    /**
     * GET /
     * Redirect root to the upload client UI
     */
    @GetMapping("")
    fun root(): ResponseEntity<Void> {
        return ResponseEntity
            .status(302)
            .header("Location", "/index.html")
            .build()
    }

    @GetMapping("/health")
    fun health(): ResponseEntity<Map<String, Any>> {
        val response = mapOf(
            "status" to "up",
            "timestamp" to Instant.now().toString(),
            "service" to "TusUploaderService",
            "activeUploads" to uploadService.getActiveUploadCount()
        )
        return ResponseEntity.ok(response)
    }

    @GetMapping("/status")
    fun status(): ResponseEntity<Map<String, Any>> {
        val response = mapOf(
            "service" to "TUS Upload Server",
            "version" to "1.0.0",
            "tusVersion" to "1.0.0",
            "extensions" to listOf("creation", "termination", "expiration"),
            "maxUploadSize" to uploadService.getMaxUploadSize(),
            "activeUploads" to uploadService.getActiveUploadCount()
        )
        return ResponseEntity.ok(response)
    }
}

