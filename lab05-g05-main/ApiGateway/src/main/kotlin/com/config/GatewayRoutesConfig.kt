package com.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.web.client.RestClient
import org.springframework.web.servlet.function.RequestPredicates.path
import org.springframework.web.servlet.function.RouterFunction
import org.springframework.web.servlet.function.RouterFunctions.route
import org.springframework.web.servlet.function.ServerRequest
import org.springframework.web.servlet.function.ServerResponse

/**
 * Gateway routing configuration with JWT token propagation
 * Routes authenticated requests to backend microservices
 */
@Configuration
class GatewayRoutesConfig(
    private val backendServiceProperties: BackendServiceProperties,
    private val authorizedClientService: OAuth2AuthorizedClientService
) {
    private val fileServiceUrl: String get() = backendServiceProperties.fileserviceUrl
    private val userDetailServiceUrl: String get() = backendServiceProperties.userdetailserviceUrl
    private val aiProcessingServiceUrl: String get() = backendServiceProperties.aiprocessingServiceUrl

    @Bean
    fun gatewayRoutes(): RouterFunction<ServerResponse> {
        return route()
            // Route /api/uploads/** to FileService /uploads (TUS Protocol)
            .nest(path("/api/uploads/**")) { builder ->
                builder
                    .GET("/**") { proxyRequest(it, fileServiceUrl, HttpMethod.GET) }
                    .POST("/**") { proxyRequest(it, fileServiceUrl, HttpMethod.POST) }
                    .PUT("/**") { proxyRequest(it, fileServiceUrl, HttpMethod.PUT) }
                    .DELETE("/**") { proxyRequest(it, fileServiceUrl, HttpMethod.DELETE) }
                    .PATCH("/**") { proxyRequest(it, fileServiceUrl, HttpMethod.PATCH) }
                    .HEAD("/**") { proxyRequest(it, fileServiceUrl, HttpMethod.HEAD) }
                    .OPTIONS("/**") { proxyRequest(it, fileServiceUrl, HttpMethod.OPTIONS) }
                    .build()
            }
            // Route /api/files/** to FileService /api/v1/files (Metadata)
            .nest(path("/api/files/**")) { builder ->
                builder
                    .GET("/**") { proxyRequest(it, fileServiceUrl, HttpMethod.GET) }
                    .POST("/**") { proxyRequest(it, fileServiceUrl, HttpMethod.POST) }
                    .PUT("/**") { proxyRequest(it, fileServiceUrl, HttpMethod.PUT) }
                    .DELETE("/**") { proxyRequest(it, fileServiceUrl, HttpMethod.DELETE) }
                    .PATCH("/**") { proxyRequest(it, fileServiceUrl, HttpMethod.PATCH) }
                    .HEAD("/**") { proxyRequest(it, fileServiceUrl, HttpMethod.HEAD) }
                    .OPTIONS("/**") { proxyRequest(it, fileServiceUrl, HttpMethod.OPTIONS) }
                    .build()
            }
            // Route /api/ai/** to AIProcessingService /api/v1/ai (RAG/Search)
            .nest(path("/api/ai/**")) { builder ->
                builder
                    .GET("/**") { proxyRequest(it, aiProcessingServiceUrl, HttpMethod.GET) }
                    .POST("/**") { proxyRequest(it, aiProcessingServiceUrl, HttpMethod.POST) }
                    .PUT("/**") { proxyRequest(it, aiProcessingServiceUrl, HttpMethod.PUT) }
                    .DELETE("/**") { proxyRequest(it, aiProcessingServiceUrl, HttpMethod.DELETE) }
                    .PATCH("/**") { proxyRequest(it, aiProcessingServiceUrl, HttpMethod.PATCH) }
                    .HEAD("/**") { proxyRequest(it, aiProcessingServiceUrl, HttpMethod.HEAD) }
                    .OPTIONS("/**") { proxyRequest(it, aiProcessingServiceUrl, HttpMethod.OPTIONS) }
                    .build()
            }
            // Route /api/users/** to UserDetailService
            .nest(path("/api/users/**")) { builder ->
                builder
                    .GET("/**") { proxyRequest(it, userDetailServiceUrl, HttpMethod.GET) }
                    .POST("/**") { proxyRequest(it, userDetailServiceUrl, HttpMethod.POST) }
                    .PUT("/**") { proxyRequest(it, userDetailServiceUrl, HttpMethod.PUT) }
                    .DELETE("/**") { proxyRequest(it, userDetailServiceUrl, HttpMethod.DELETE) }
                    .PATCH("/**") { proxyRequest(it, userDetailServiceUrl, HttpMethod.PATCH) }
                    .HEAD("/**") { proxyRequest(it, userDetailServiceUrl, HttpMethod.HEAD) }
                    .OPTIONS("/**") { proxyRequest(it, userDetailServiceUrl, HttpMethod.OPTIONS) }
                    .build()
            }
            .build()
    }

    /**
     * Proxy a request to backend service with OAuth2 access token
     */
    private fun proxyRequest(
        request: ServerRequest,
        backendUrl: String,
        method: HttpMethod
    ): ServerResponse {
        // Transform the path: 
        // /api/uploads -> /uploads
        // /api/files -> /api/v1/files
        // /api/users -> /api/v1/users
        val originalPath = request.uri().path
        val transformedPath = when {
            originalPath.startsWith("/api/uploads") -> originalPath.replace("/api/uploads", "/uploads")
            originalPath.startsWith("/api/ai") -> originalPath.replace("/api/ai", "/api/v1/rag")
            originalPath.startsWith("/api/files") -> originalPath.replace("/api/files", "/api/v1/files")
            originalPath.startsWith("/api/users") -> originalPath.replace("/api/users", "/api/v1/users")
            else -> originalPath
        }
        
        val targetUrl = "$backendUrl$transformedPath"
        val queryString = request.uri().query
        val fullUrl = if (queryString.isNullOrBlank()) targetUrl else "$targetUrl?$queryString"
        
        // Extract OAuth2 access token
        val accessToken = extractAccessToken()
        
        // Build RestClient
        val restClient = RestClient.create()
        
        try {
            // Forward the request to backend service
            val responseEntity = restClient.method(method)
                .uri(fullUrl)
                .headers { headers ->
                    // Add Bearer token
                    if (accessToken != null) {
                        headers.setBearerAuth(accessToken)
                    }
                    
                    // Copy relevant headers from original request
                    request.headers().asHttpHeaders().forEach { (name, values) ->
                        if (shouldForwardHeader(name)) {
                            values.forEach { value -> headers.add(name, value) }
                        }
                    }
                }
                .body(request.body(ByteArray::class.java))
                .retrieve()
                .toEntity(ByteArray::class.java)
            
            // Build response with backend's status, headers, and body
            return ServerResponse
                .status(responseEntity.statusCode)
                .headers { headers ->
                    responseEntity.headers.forEach { (name, values) ->
                        if (name.equals(HttpHeaders.LOCATION, ignoreCase = true)) {
                            values.forEach { value ->
                                // Rewrite Location header to point to Gateway
                                // Replace backend URL (e.g. http://localhost:8082) with Gateway path prefix (/api)
                                // This ensures TUS client sends subsequent requests to Gateway
                                var rewritten = value
                                if (rewritten.contains(backendUrl)) {
                                    rewritten = rewritten.replace(backendUrl, "/api")
                                } else if (rewritten.contains("localhost:8082")) {
                                    rewritten = rewritten.replace("http://localhost:8082", "/api")
                                }
                                
                                // Ensure we have the correct prefix for uploads
                                if (rewritten.contains("/uploads/") && !rewritten.contains("/api/uploads/")) {
                                    rewritten = rewritten.replace("/uploads/", "/api/uploads/")
                                }
                                
                                headers.add(name, rewritten)
                            }
                        } else {
                            values.forEach { value -> headers.add(name, value) }
                        }
                    }
                }
                .body(responseEntity.body ?: byteArrayOf())
        } catch (e: Exception) {
            // Return error response with proper content type
            return ServerResponse.status(502)
                .contentType(MediaType.APPLICATION_JSON)
                .body("""{"error": "Bad Gateway", "message": "Error connecting to backend service", "details": "${e.message}"}""")
        }
    }

    /**
     * Extract OAuth2 access token from current security context
     */
    private fun extractAccessToken(): String? {
        val authentication = SecurityContextHolder.getContext().authentication
        
        if (authentication is OAuth2AuthenticationToken) {
            val authorizedClient: OAuth2AuthorizedClient? = authorizedClientService.loadAuthorizedClient(
                authentication.authorizedClientRegistrationId,
                authentication.name
            )
            
            return authorizedClient?.accessToken?.tokenValue
        } else if (authentication is JwtAuthenticationToken) {
            return authentication.token.tokenValue
        }
        
        return null
    }

    /**
     * Determine if a header should be forwarded to backend service
     */
    private fun shouldForwardHeader(headerName: String): Boolean {
        val name = headerName.lowercase()
        // Don't forward hop-by-hop headers or host
        return name != "host" && 
               name != "connection" && 
               name != "keep-alive" &&
               name != "proxy-authenticate" &&
               name != "proxy-authorization" &&
               name != "te" &&
               name != "trailers" &&
               name != "transfer-encoding" &&
               name != "upgrade" &&
               name != "authorization" // We add this ourselves
    }
}
