package com.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.UrlBasedCorsConfigurationSource
import org.springframework.web.filter.CorsFilter

/**
 * CORS configuration for TUS protocol
 * Allows custom headers required by TUS specification
 */
@Configuration
class CorsConfig {

    @Bean
    fun corsFilter(): CorsFilter {
        val config = CorsConfiguration().apply {
            allowCredentials = true
            addAllowedOriginPattern("*")
            addAllowedHeader("*")
            addAllowedMethod("*")
            
            // Expose TUS-specific headers to clients
            addExposedHeader("Upload-Offset")
            addExposedHeader("Location")
            addExposedHeader("Upload-Length")
            addExposedHeader("Tus-Version")
            addExposedHeader("Tus-Resumable")
            addExposedHeader("Tus-Max-Size")
            addExposedHeader("Tus-Extension")
            addExposedHeader("Upload-Metadata")
        }

        val source = UrlBasedCorsConfigurationSource().apply {
            registerCorsConfiguration("/**", config)
        }

        return CorsFilter(source)
    }
}

