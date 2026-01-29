package com.config

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.context.annotation.Configuration

/**
 * Configuration properties for backend service URLs
 * Eliminates "unknown property" warnings in application.properties
 */
@Configuration
@ConfigurationProperties(prefix = "backend")
data class BackendServiceProperties(
    var fileserviceUrl: String = "http://127.0.0.1:8082",
    var userdetailserviceUrl: String = "http://127.0.0.1:8081",
    var aiprocessingServiceUrl: String = "http://127.0.0.1:8083"
)
